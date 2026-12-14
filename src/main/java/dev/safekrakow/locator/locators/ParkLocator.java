package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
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
  private static final Pattern NUMERAL_RANGE_SPLIT_PATTERN =
      Pattern.compile("^([IVXLCDM]+|\\d+)\\s*[-–]\\s*([IVXLCDM]+|\\d+)$", Pattern.CASE_INSENSITIVE);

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

    String stripped = DistrictLookup.stripPrefix(token);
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
}
