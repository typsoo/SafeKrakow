package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class DistrictLookup {

  private static final Pattern PREFIX_PATTERN =
      Pattern.compile("^(?:dzielnice|dzielnica|dz\\.|dz|d-)\\s*", Pattern.CASE_INSENSITIVE);
  private static final Pattern LEADING_CODE_PATTERN =
      Pattern.compile("^([IVXLCDM]+|\\d+)([\\s\\-–].*)?$", Pattern.CASE_INSENSITIVE);
  private static final Pattern COMBINING_MARKS_PATTERN = Pattern.compile("\\p{M}+");

  private final Map<String, DistrictBoundary> byRoman;
  private final Map<Integer, DistrictBoundary> byId;
  private final Map<String, DistrictBoundary> byNormalizedName;

  private DistrictLookup(
      Map<String, DistrictBoundary> byRoman,
      Map<Integer, DistrictBoundary> byId,
      Map<String, DistrictBoundary> byNormalizedName) {
    this.byRoman = byRoman;
    this.byId = byId;
    this.byNormalizedName = byNormalizedName;
  }

  static DistrictLookup from(List<DistrictBoundary> districts) {
    Map<String, DistrictBoundary> byRoman = new HashMap<>();
    Map<Integer, DistrictBoundary> byId = new HashMap<>();
    Map<String, DistrictBoundary> byNormalizedName = new HashMap<>();

    if (districts != null) {
      for (DistrictBoundary district : districts) {
        if (district == null) {
          continue;
        }
        byId.put(district.id(), district);
        if (district.romanNumber() != null && !district.romanNumber().isBlank()) {
          byRoman.put(district.romanNumber().trim().toUpperCase(Locale.ROOT), district);
        }
        if (district.name() != null && !district.name().isBlank()) {
          byNormalizedName.put(normalizeName(district.name()), district);
        }
      }
    }
    return new DistrictLookup(byRoman, byId, byNormalizedName);
  }

  static String stripPrefix(String token) {
    return PREFIX_PATTERN.matcher(token.trim()).replaceFirst("").trim();
  }

  Optional<DistrictBoundary> resolve(String rawToken) {
    String cleaned = stripPrefix(rawToken);
    if (cleaned.isEmpty()) {
      return Optional.empty();
    }

    DistrictBoundary direct = matchCodeOrName(cleaned);
    if (direct != null) {
      return Optional.of(direct);
    }

    Matcher leadingCode = LEADING_CODE_PATTERN.matcher(cleaned);
    if (leadingCode.matches()) {
      String code = leadingCode.group(1);
      String remainder = stripLeadingDash(leadingCode.group(2));
      DistrictBoundary byCode = matchCode(code);
      if (byCode != null
          && (remainder.isEmpty()
              || normalizeName(byCode.name()).equals(normalizeName(remainder)))) {
        return Optional.of(byCode);
      }
    }

    return Optional.empty();
  }

  private DistrictBoundary matchCodeOrName(String value) {
    DistrictBoundary byCode = matchCode(value);
    if (byCode != null) {
      return byCode;
    }
    return byNormalizedName.get(normalizeName(value));
  }

  private DistrictBoundary matchCode(String value) {
    DistrictBoundary romanMatch = byRoman.get(value.toUpperCase(Locale.ROOT));
    if (romanMatch != null) {
      return romanMatch;
    }
    try {
      int id = Integer.parseInt(value);
      return byId.get(id);
    } catch (NumberFormatException _) {
      return null;
    }
  }

  private static String stripLeadingDash(String value) {
    if (value == null) {
      return "";
    }
    String trimmed = value.trim();
    if (!trimmed.isEmpty() && (trimmed.charAt(0) == '-' || trimmed.charAt(0) == '–')) {
      return trimmed.substring(1).trim();
    }
    return trimmed;
  }

  private static String normalizeName(String value) {
    String replaced =
        value
            .trim()
            .replace('ł', 'l')
            .replace('Ł', 'L')
            .replace('–', '-')
            .replace('—', '-')
            .replaceAll("\\s+", " ")
            .replace(" - ", "-")
            .replace(" -", "-")
            .replace("- ", "-");
    String decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD);
    return COMBINING_MARKS_PATTERN.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
  }
}
