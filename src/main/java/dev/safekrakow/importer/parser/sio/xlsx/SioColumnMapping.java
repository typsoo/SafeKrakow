package dev.safekrakow.importer.parser.sio.xlsx;

import dev.safekrakow.importer.exception.DataParsingException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.dhatim.fastexcel.reader.Row;

record SioColumnMapping(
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

  static final int MIN_AGE = 2;
  static final int MAX_AGE = 9;

  static SioColumnMapping fromHeaderRow(String sourceName, Row headerRow) {
    Map<String, Integer> headerIndex = parseHeaderIndex(sourceName, headerRow);

    Map<Integer, Integer> ageIndices = new LinkedHashMap<>();
    for (int age = MIN_AGE; age <= MAX_AGE; age++) {
      Integer colIdx = findOptional(headerIndex, "u_wiek_" + age);
      if (colIdx != null) {
        ageIndices.put(age, colIdx);
      }
    }

    return new SioColumnMapping(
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

  private static Map<String, Integer> parseHeaderIndex(String sourceName, Row headerRow) {
    Map<String, Integer> index = new HashMap<>();
    for (int i = 0; i < headerRow.getCellCount(); i++) {
      String rawHeader = headerRow.getCellText(i);
      String normalized = rawHeader == null ? "" : rawHeader.trim().toLowerCase(Locale.ROOT);
      if (!normalized.isEmpty()) {
        index.putIfAbsent(normalized, i);
      }
    }
    if (index.isEmpty()) {
      throw new DataParsingException("Missing XLSX header row for '%s'".formatted(sourceName));
    }
    return index;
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
