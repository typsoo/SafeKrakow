package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ParkLocator implements Locator<Park, LocatedPark> {

  private static final Pattern DELIMITER_SPLIT_PATTERN = Pattern.compile("[,;/&|]");
  private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
  private static final Pattern PREFIX_PATTERN =
      Pattern.compile("^(?:dzielnice|dzielnica|dz\\.|dz|d-)\\s*", Pattern.CASE_INSENSITIVE);
  private static final Pattern LEADING_CODE_PATTERN =
      Pattern.compile("^([IVXLCDM]+|\\d+)([\\s\\-–].*)?$", Pattern.CASE_INSENSITIVE);
  private static final Pattern NUMERAL_RANGE_SPLIT_PATTERN =
      Pattern.compile("^([IVXLCDM]+|\\d+)\\s*[-–]\\s*([IVXLCDM]+|\\d+)$", Pattern.CASE_INSENSITIVE);
  private static final Pattern COMBINING_MARKS_PATTERN = Pattern.compile("\\p{M}+");

  @Override
  public Optional<LocatedPark> locate(Park park, List<DistrictBoundary> districts) {
    if (park == null) {
      return Optional.empty();
    }
    return locate(List.of(park), districts).located().stream().findFirst();
  }

  @Override
  public LocationReport<LocatedPark, Park> locate(
      List<Park> parks, List<DistrictBoundary> districts) {
    if (parks == null || parks.isEmpty()) {
      return new LocationReport<>(List.of(), List.of());
    }

    DistrictLookup lookup = DistrictLookup.from(districts);
    List<LocatedPark> located = new ArrayList<>();
    List<UnlocatedItem<Park>> unlocated = new ArrayList<>();

    for (Park park : parks) {
      if (park != null) {
        locateSingle(park, lookup, located, unlocated);
      }
    }

    log.info(
        "Located {}/{} parks ({} skipped)",
        located.size(),
        located.size() + unlocated.size(),
        unlocated.size());

    return new LocationReport<>(located, unlocated);
  }

  private void locateSingle(
      Park park,
      DistrictLookup lookup,
      List<LocatedPark> located,
      List<UnlocatedItem<Park>> unlocated) {
    String rawDistrict = park.district();
    if (rawDistrict == null || rawDistrict.isBlank()) {
      String details = "Park is missing district value";
      log.warn("Skipping park '{}': {}", park.name(), details);
      unlocated.add(
          new UnlocatedItem<>(park, null, LocationFailureReason.INCOMPLETE_ADDRESS, details));
      return;
    }

    List<String> tokens = splitTokens(rawDistrict);
    Set<DistrictBoundary> matched = new LinkedHashSet<>();
    List<String> unmatchedTokens = new ArrayList<>();

    for (String token : tokens) {
      resolveToken(token, lookup, matched, unmatchedTokens);
    }

    if (matched.isEmpty() || !unmatchedTokens.isEmpty()) {
      String details =
          "Could not match district value '%s' (unmatched tokens: %s)"
              .formatted(rawDistrict, unmatchedTokens);
      log.warn("Skipping park '{}': {}", park.name(), details);
      unlocated.add(
          new UnlocatedItem<>(park, null, LocationFailureReason.DISTRICT_NOT_FOUND, details));
      return;
    }

    located.add(
        new LocatedPark(
            park.name(), park.type(), List.copyOf(matched), park.areaHa(), park.category()));
  }

  private static void resolveToken(
      String token,
      DistrictLookup lookup,
      Set<DistrictBoundary> matched,
      List<String> unmatchedTokens) {
    Optional<DistrictBoundary> singleMatch = lookup.resolve(token);
    if (singleMatch.isPresent()) {
      matched.add(singleMatch.get());
      return;
    }

    String stripped = stripPrefix(token);
    Matcher rangeMatcher = NUMERAL_RANGE_SPLIT_PATTERN.matcher(stripped);
    if (rangeMatcher.matches()) {
      Optional<DistrictBoundary> first = lookup.resolve(rangeMatcher.group(1));
      Optional<DistrictBoundary> second = lookup.resolve(rangeMatcher.group(2));
      if (first.isPresent() && second.isPresent()) {
        matched.add(first.get());
        matched.add(second.get());
        return;
      }
    }

    unmatchedTokens.add(token);
  }

  private static List<String> splitTokens(String rawDistrict) {
    List<String> result = new ArrayList<>();
    for (String segment : DELIMITER_SPLIT_PATTERN.split(rawDistrict.trim())) {
      String collapsed = WHITESPACE_PATTERN.matcher(segment.trim()).replaceAll(" ");
      if (collapsed.isEmpty()) {
        continue;
      }
      for (String part : collapsed.split(" i ")) {
        String token = part.trim();
        if (!token.isEmpty()) {
          result.add(token);
        }
      }
    }
    return result;
  }

  private static String stripPrefix(String token) {
    return PREFIX_PATTERN.matcher(token.trim()).replaceFirst("").trim();
  }

  private static final class DistrictLookup {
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
}
