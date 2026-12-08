package dev.safekrakow.importer.parser.sio;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.domain.model.sio.PreschoolYearStats;
import dev.safekrakow.domain.model.sio.SchoolYear;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.ParsingUtils;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ExcelReaderException;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SioXlsxStreamParser {

  private static final String KRAKOW_POWIAT = "m. kraków";
  private static final int MIN_AGE = 2;
  private static final int MAX_AGE = 9;

  private final AddressNormalizer addressNormalizer;

  public record ParsedXlsxStream(List<Preschool> krakowPreschools, int totalRows) {}

  public ParsedXlsxStream parse(String sourceName, SchoolYear schoolYear, InputStream inputStream) {
    try (ReadableWorkbook workbook = new ReadableWorkbook(inputStream)) {
      Sheet sheet = workbook.getFirstSheet();
      if (sheet == null) {
        throw new IncompleteDataException(sourceName, null, 0, "XLSX workbook contains no sheets");
      }

      List<Preschool> krakowPreschools = new ArrayList<>();
      int totalRows = 0;

      try (Stream<Row> rows = sheet.openStream()) {
        Iterator<Row> iterator = rows.iterator();
        if (!iterator.hasNext()) {
          throw new IncompleteDataException(sourceName, null, 0, "Empty XLSX sheet");
        }

        Row headerRow = iterator.next();
        Map<String, Integer> headerIndex = parseHeaderIndex(sourceName, headerRow);
        ColumnMapping columns = ColumnMapping.resolve(sourceName, headerIndex);

        while (iterator.hasNext()) {
          Row row = iterator.next();
          if (row.getCellCount() > 0) {
            totalRows++;
            if (isKrakowRow(row, columns.powiatIndex)) {
              krakowPreschools.add(
                  extractWhitelistedPreschool(sourceName, schoolYear, row, columns));
            }
          }
        }
      }

      log.info(
          "Parsed '{}' XLSX stream: {} total rows, {} Krakow rows",
          sourceName,
          totalRows,
          krakowPreschools.size());
      return new ParsedXlsxStream(List.copyOf(krakowPreschools), totalRows);
    } catch (ExcelReaderException | IOException ex) {
      throw new IncompleteDataException(
          sourceName, null, 0, "Interrupted or corrupted XLSX stream: " + ex.getMessage());
    }
  }

  private static boolean isKrakowRow(Row row, int powiatIndex) {
    String powiat = getTextValue(row, powiatIndex);
    return powiat != null && KRAKOW_POWIAT.equals(powiat.trim().toLowerCase(Locale.ROOT));
  }

  private Preschool extractWhitelistedPreschool(
      String sourceName, SchoolYear schoolYear, Row row, ColumnMapping columns) {
    String rawRspo = getTextValue(row, columns.rspoIndex);
    if (rawRspo == null || rawRspo.isBlank()) {
      throw new DataParsingException(
          "SIO preschool record in '%s' is missing required RSPO ('idPodmiot')"
              .formatted(sourceName));
    }
    String rspo = rawRspo.trim();

    String rawName = getTextValue(row, columns.nameIndex);
    if (rawName == null || rawName.isBlank()) {
      throw new DataParsingException(
          "SIO preschool RSPO '%s' in '%s' is missing required 'Nazwa placówki'"
              .formatted(rspo, sourceName));
    }
    String name = ParsingUtils.normalizeWhitespace(rawName);

    Address address =
        addressNormalizer.normalize(
            getTextValue(row, columns.streetIndex),
            getTextValue(row, columns.houseNumberIndex),
            getTextValue(row, columns.apartmentNumberIndex),
            getTextValue(row, columns.postcodeIndex));

    Map<Integer, Integer> childrenByAge = new LinkedHashMap<>();
    for (int age = MIN_AGE; age <= MAX_AGE; age++) {
      Integer index = columns.ageIndices.get(age);
      int count = index == null ? 0 : getOptionalInt(sourceName, row, index);
      if (count > 0) {
        childrenByAge.put(age, count);
      }
    }

    PreschoolYearStats stats =
        new PreschoolYearStats(
            getOptionalInt(sourceName, row, columns.capacityIndex),
            getOptionalInt(sourceName, row, columns.groupsCountIndex),
            getOptionalInt(sourceName, row, columns.totalChildrenIndex),
            childrenByAge);

    return new Preschool(
        rspo,
        name,
        address,
        cleanOptional(getTextValue(row, columns.institutionTypeIndex)),
        cleanOptional(getTextValue(row, columns.specificityIndex)),
        cleanOptional(getTextValue(row, columns.publicityIndex)),
        Map.of(schoolYear, stats));
  }

  private Map<String, Integer> parseHeaderIndex(String sourceName, Row headerRow) {
    Map<String, Integer> index = new HashMap<>();
    for (int i = 0; i < headerRow.getCellCount(); i++) {
      String rawHeader = headerRow.getCellText(i);
      String normalized = normalizeHeader(rawHeader);
      if (!normalized.isEmpty()) {
        index.putIfAbsent(normalized, i);
      }
    }
    if (index.isEmpty()) {
      throw new DataParsingException("Missing XLSX header row for '%s'".formatted(sourceName));
    }
    return index;
  }

  private static String getTextValue(Row row, Integer index) {
    if (index == null) {
      return null;
    }
    Optional<Cell> optionalCell = row.getOptionalCell(index);
    if (optionalCell.isEmpty()) {
      return null;
    }
    Cell cell = optionalCell.get();
    if (cell.getType() == CellType.EMPTY) {
      return null;
    }
    if (cell.getType() == CellType.NUMBER) {
      BigDecimal number = cell.asNumber();
      return number == null ? null : number.stripTrailingZeros().toPlainString();
    }
    String text = cell.getText();
    return text == null || text.isBlank() ? null : text;
  }

  private static int getOptionalInt(String sourceName, Row row, Integer index) {
    if (index == null) {
      return 0;
    }
    Optional<Cell> optionalCell = row.getOptionalCell(index);
    if (optionalCell.isEmpty()) {
      return 0;
    }
    Cell cell = optionalCell.get();
    if (cell.getType() == CellType.EMPTY) {
      return 0;
    }
    if (cell.getType() == CellType.NUMBER) {
      BigDecimal number = cell.asNumber();
      if (number == null) {
        return 0;
      }
      if (number.signum() < 0) {
        throw new DataParsingException(
            "Invalid negative numeric value '%s' in '%s'".formatted(number, sourceName));
      }
      return number.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
    return parseOptionalInt(sourceName, cell.getText());
  }

  private static int parseOptionalInt(String sourceName, String rawValue) {
    if (rawValue == null || rawValue.isBlank()) {
      return 0;
    }
    String cleaned = rawValue.trim().replace(",", ".");
    try {
      double parsed = Double.parseDouble(cleaned);
      if (!Double.isFinite(parsed) || parsed < 0) {
        throw new DataParsingException(
            "Invalid negative numeric value '%s' in '%s'".formatted(rawValue, sourceName));
      }
      return (int) Math.round(parsed);
    } catch (NumberFormatException ex) {
      throw new DataParsingException(
          "Invalid integer value '%s' in '%s'".formatted(rawValue, sourceName), ex);
    }
  }

  private static String cleanOptional(String value) {
    return value == null ? "" : ParsingUtils.normalizeWhitespace(value);
  }

  private static String normalizeHeader(String rawHeader) {
    return rawHeader == null ? "" : rawHeader.trim().toLowerCase(Locale.ROOT);
  }

  private record ColumnMapping(
      int powiatIndex,
      int rspoIndex,
      int nameIndex,
      Integer streetIndex,
      Integer houseNumberIndex,
      Integer apartmentNumberIndex,
      Integer postcodeIndex,
      Integer institutionTypeIndex,
      Integer specificityIndex,
      Integer publicityIndex,
      int capacityIndex,
      int groupsCountIndex,
      int totalChildrenIndex,
      Map<Integer, Integer> ageIndices) {

    static ColumnMapping resolve(String sourceName, Map<String, Integer> headerIndex) {
      Map<Integer, Integer> ageIndices = new LinkedHashMap<>();
      for (int age = MIN_AGE; age <= MAX_AGE; age++) {
        Integer colIdx = findOptional(headerIndex, "u_wiek_" + age);
        if (colIdx != null) {
          ageIndices.put(age, colIdx);
        }
      }

      return new ColumnMapping(
          findRequired(sourceName, headerIndex, "powiat"),
          findRequired(sourceName, headerIndex, "idpodmiot", "numer rspo", "rspo"),
          findRequired(sourceName, headerIndex, "nazwa placówki", "nazwa"),
          findOptional(headerIndex, "ulica"),
          findOptional(headerIndex, "numer domu", "numer budynku"),
          findOptional(headerIndex, "numer lokalu"),
          findOptional(headerIndex, "kod pocztowy"),
          findOptional(headerIndex, "typ podmiotu"),
          findOptional(headerIndex, "specyfika szkoły", "specyfika"),
          findOptional(headerIndex, "publiczność"),
          findRequired(sourceName, headerIndex, "liczba miejsc"),
          findRequired(sourceName, headerIndex, "lba_oddz", "liczba oddziałów"),
          findRequired(sourceName, headerIndex, "lba_ucz", "liczba uczniów", "liczba dzieci"),
          Map.copyOf(ageIndices));
    }

    private static int findRequired(
        String sourceName, Map<String, Integer> headerIndex, String... candidates) {
      Integer index = findOptional(headerIndex, candidates);
      if (index == null) {
        throw new DataParsingException(
            "Missing required XLSX column %s in '%s'".formatted(List.of(candidates), sourceName));
      }
      return index;
    }

    private static Integer findOptional(Map<String, Integer> headerIndex, String... candidates) {
      for (String candidate : candidates) {
        Integer index = headerIndex.get(candidate.toLowerCase(Locale.ROOT));
        if (index != null) {
          return index;
        }
      }
      return null;
    }
  }
}
