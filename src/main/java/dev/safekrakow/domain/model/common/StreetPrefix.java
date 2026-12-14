package dev.safekrakow.domain.model.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.List;
import java.util.Locale;

public enum StreetPrefix {
  NONE("", "", List.of()),
  ULICA("ul.", "", List.of("ul. ", "ul ", "ulica ")),
  ALEJA("al.", "Aleja ", List.of("al. ", "al ", "aleja ")),
  OSIEDLE("os.", "Osiedle ", List.of("os. ", "os ", "osiedle ")),
  PLAC("pl.", "Plac ", List.of("pl. ", "pl ", "plac "));

  private final String abbreviation;
  private final String geocodingPrefix;
  private final List<String> rawPrefixes;

  StreetPrefix(String abbreviation, String geocodingPrefix, List<String> rawPrefixes) {
    this.abbreviation = abbreviation;
    this.geocodingPrefix = geocodingPrefix;
    this.rawPrefixes = rawPrefixes;
  }

  public String abbreviation() {
    return abbreviation;
  }

  public String geocodingPrefix() {
    return geocodingPrefix;
  }

  public List<String> rawPrefixes() {
    return rawPrefixes;
  }

  @JsonCreator
  public static StreetPrefix fromValue(String raw) {
    if (raw == null || raw.isBlank()) {
      return NONE;
    }
    String normalized = raw.trim().toLowerCase(Locale.ROOT);
    for (StreetPrefix candidate : values()) {
      if (candidate.name().equalsIgnoreCase(normalized)
          || (!candidate.abbreviation.isEmpty() && candidate.abbreviation.equals(normalized))) {
        return candidate;
      }
      for (String prefix : candidate.rawPrefixes) {
        if (prefix.trim().equals(normalized)) {
          return candidate;
        }
      }
    }
    return NONE;
  }
}
