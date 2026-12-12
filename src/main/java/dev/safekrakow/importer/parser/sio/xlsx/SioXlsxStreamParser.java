package dev.safekrakow.importer.parser.sio.xlsx;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.ParsingUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

  private final AddressNormalizer addressNormalizer;

  public record ParsedXlsxStream(List<Preschool> krakowPreschools, int totalRows) {}

  public ParsedXlsxStream parse(String sourceName, SchoolYear schoolYear, InputStream inputStream) {
    try (ReadableWorkbook workbook = new ReadableWorkbook(inputStream)) {
      Sheet sheet = workbook.getFirstSheet();
      if (sheet == null) {
        throw new IncompleteDataException(sourceName, null, 0, "XLSX workbook contains no sheets");
      }
      return parseSheet(sourceName, schoolYear, sheet);
    } catch (ExcelReaderException | IOException ex) {
      throw new IncompleteDataException(
          sourceName, null, 0, "Interrupted or corrupted XLSX stream: " + ex.getMessage());
    }
  }

  private ParsedXlsxStream parseSheet(String sourceName, SchoolYear schoolYear, Sheet sheet)
      throws IOException {
    List<Preschool> krakowPreschools = new ArrayList<>();
    int totalRows = 0;

    try (Stream<Row> rows = sheet.openStream()) {
      Iterator<Row> iterator = rows.iterator();
      if (!iterator.hasNext()) {
        throw new IncompleteDataException(sourceName, null, 0, "Empty XLSX sheet");
      }

      SioColumnMapping columns = SioColumnMapping.fromHeaderRow(sourceName, iterator.next());

      while (iterator.hasNext()) {
        Row row = iterator.next();
        if (row.getCellCount() > 0) {
          totalRows++;
          if (isKrakowRow(row, columns.powiatIndex())) {
            krakowPreschools.add(buildPreschool(sourceName, schoolYear, row, columns));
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
  }

  private static boolean isKrakowRow(Row row, int powiatIndex) {
    String powiat = XlsxCellReader.readText(row, powiatIndex);
    return powiat != null && KRAKOW_POWIAT.equals(powiat.trim().toLowerCase(Locale.ROOT));
  }

  private Preschool buildPreschool(
      String sourceName, SchoolYear schoolYear, Row row, SioColumnMapping columns) {
    String rspo = requireText(row, columns.rspoIndex(), "RSPO ('idPodmiot')", sourceName);
    String name =
        ParsingUtils.normalizeWhitespace(
            requireText(row, columns.nameIndex(), "'Nazwa placówki'", sourceName));

    Address address =
        addressNormalizer.normalize(
            XlsxCellReader.readText(row, columns.streetIndex()),
            XlsxCellReader.readText(row, columns.houseNumberIndex()),
            XlsxCellReader.readText(row, columns.apartmentNumberIndex()),
            XlsxCellReader.readText(row, columns.postcodeIndex()));

    PreschoolYearStats stats = readYearStats(sourceName, row, columns);

    return new Preschool(
        rspo,
        name,
        address,
        cleanOptional(XlsxCellReader.readText(row, columns.institutionTypeIndex())),
        cleanOptional(XlsxCellReader.readText(row, columns.specificityIndex())),
        cleanOptional(XlsxCellReader.readText(row, columns.publicityIndex())),
        Map.of(schoolYear, stats));
  }

  private static PreschoolYearStats readYearStats(
      String sourceName, Row row, SioColumnMapping columns) {
    Map<Integer, Integer> childrenByAge = new LinkedHashMap<>();
    for (int age = SioColumnMapping.MIN_AGE; age <= SioColumnMapping.MAX_AGE; age++) {
      Integer index = columns.ageIndices().get(age);
      int count = index == null ? 0 : XlsxCellReader.readOptionalInt(sourceName, row, index);
      if (count > 0) {
        childrenByAge.put(age, count);
      }
    }

    return new PreschoolYearStats(
        XlsxCellReader.readOptionalInt(sourceName, row, columns.capacityIndex()),
        XlsxCellReader.readOptionalInt(sourceName, row, columns.groupsCountIndex()),
        XlsxCellReader.readOptionalInt(sourceName, row, columns.totalChildrenIndex()),
        childrenByAge);
  }

  private static String requireText(Row row, int index, String fieldLabel, String sourceName) {
    String value = XlsxCellReader.readText(row, index);
    if (value == null || value.isBlank()) {
      throw new DataParsingException(
          "SIO preschool record in '%s' is missing required %s".formatted(sourceName, fieldLabel));
    }
    return value.trim();
  }

  private static String cleanOptional(String value) {
    return value == null ? "" : ParsingUtils.normalizeWhitespace(value);
  }
}
