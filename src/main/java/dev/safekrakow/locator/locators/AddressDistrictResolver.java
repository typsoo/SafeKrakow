package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class AddressDistrictResolver {

  private final AddressGeocoder addressGeocoder;
  private final DistrictPolygonLocator districtPolygonLocator;

  <S, L> LocationReport<L, S> locateAll(
      String entityType,
      List<S> items,
      List<DistrictBoundary> districts,
      Function<S, String> nameExtractor,
      Function<S, Address> addressExtractor,
      BiFunction<S, DistrictBoundary, L> mapper) {
    if (items == null || items.isEmpty()) {
      return new LocationReport<>(List.of(), List.of());
    }

    List<DistrictBoundary> safeDistricts = districts == null ? List.of() : districts;
    List<L> located = new ArrayList<>();
    List<UnlocatedItem<S>> unlocated = new ArrayList<>();

    for (S item : items) {
      if (item == null) {
        continue;
      }
      locateSingle(
          entityType,
          item,
          nameExtractor.apply(item),
          addressExtractor.apply(item),
          safeDistricts,
          mapper,
          located,
          unlocated);
    }

    log.info(
        "Located {}/{} {} ({} skipped)",
        located.size(),
        located.size() + unlocated.size(),
        entityType,
        unlocated.size());

    return new LocationReport<>(located, unlocated);
  }

  private <S, L> void locateSingle(
      String entityType,
      S item,
      String itemName,
      Address address,
      List<DistrictBoundary> districts,
      BiFunction<S, DistrictBoundary, L> mapper,
      List<L> located,
      List<UnlocatedItem<S>> unlocated) {
    if (!hasLocatableAddress(address)) {
      String details = "Missing street or house number in address: " + address;
      log.warn("Skipping {} '{}': {}", entityType, itemName, details);
      unlocated.add(
          new UnlocatedItem<>(item, null, LocationFailureReason.INCOMPLETE_ADDRESS, details));
      return;
    }

    GeocodingResult geocodingResult = addressGeocoder.geocode(address);
    switch (geocodingResult) {
      case GeocodingResult.Found found -> {
        Point2D coordinates = found.coordinates();
        Optional<DistrictBoundary> matchedDistrict =
            districtPolygonLocator.findDistrict(coordinates, districts);
        if (matchedDistrict.isPresent()) {
          located.add(mapper.apply(item, matchedDistrict.get()));
        } else {
          String details =
              "Geocoded point (x=%.2f, y=%.2f) did not match any district boundary"
                  .formatted(coordinates.x(), coordinates.y());
          log.warn("Skipping {} '{}': {}", entityType, itemName, details);
          unlocated.add(
              new UnlocatedItem<>(
                  item, coordinates, LocationFailureReason.DISTRICT_NOT_FOUND, details));
        }
      }
      case GeocodingResult.NotFound notFound -> {
        log.warn("Skipping {} '{}': {}", entityType, itemName, notFound.details());
        unlocated.add(
            new UnlocatedItem<>(
                item, null, LocationFailureReason.GEOCODING_NOT_FOUND, notFound.details()));
      }
      case GeocodingResult.Error error -> {
        log.warn("Skipping {} '{}': {}", entityType, itemName, error.details());
        unlocated.add(
            new UnlocatedItem<>(
                item, null, LocationFailureReason.GEOCODING_ERROR, error.details()));
      }
    }
  }

  private static boolean hasLocatableAddress(Address address) {
    if (address == null) {
      return false;
    }
    boolean hasStreet =
        (address.normalizedStreet() != null && !address.normalizedStreet().isBlank())
            || (address.rawStreet() != null && !address.rawStreet().isBlank());
    boolean hasHouseNumber = address.houseNumber() != null && !address.houseNumber().isBlank();
    return hasStreet && hasHouseNumber;
  }
}
