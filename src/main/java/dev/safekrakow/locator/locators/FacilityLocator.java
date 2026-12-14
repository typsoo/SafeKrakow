package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FacilityLocator implements Locator<Facility, LocatedFacility<Facility>> {

  private static final String SKIPPING_LOG_TEMPLATE = "Skipping {} '{}': {}";

  private final AddressGeocoder addressGeocoder;
  private final DistrictPolygonLocator districtPolygonLocator;

  @Override
  public Optional<LocatedFacility<Facility>> locate(
      Facility facility, List<DistrictBoundary> districts) {
    if (facility == null) {
      return Optional.empty();
    }
    return locate(List.of(facility), districts).located().stream().findFirst();
  }

  @Override
  public LocationReport<LocatedFacility<Facility>, Facility> locate(
      List<Facility> facilities, List<DistrictBoundary> districts) {
    if (facilities == null || facilities.isEmpty()) {
      return new LocationReport<>(List.of(), List.of());
    }

    List<DistrictBoundary> safeDistricts = districts == null ? List.of() : districts;
    List<LocatedFacility<Facility>> located = new ArrayList<>();
    List<UnlocatedItem<Facility>> unlocated = new ArrayList<>();

    try {
      facilities.stream()
          .filter(Objects::nonNull)
          .forEach(facility -> locateSingle(facility, safeDistricts, located, unlocated));
    } finally {
      addressGeocoder.flush();
    }

    log.info(
        "Located {}/{} facilities ({} skipped)",
        located.size(),
        located.size() + unlocated.size(),
        unlocated.size());

    return new LocationReport<>(located, unlocated);
  }

  private void locateSingle(
      Facility facility,
      List<DistrictBoundary> districts,
      List<LocatedFacility<Facility>> located,
      List<UnlocatedItem<Facility>> unlocated) {
    Address address = facility.address();
    if (!hasLocatableAddress(address)) {
      String details = "Missing street or house number in address: " + address;
      log.warn(SKIPPING_LOG_TEMPLATE, facility.categoryLabel(), facility.name(), details);
      unlocated.add(
          new UnlocatedItem<>(facility, null, LocationFailureReason.INCOMPLETE_ADDRESS, details));
      return;
    }

    GeocodingResult geocodingResult = addressGeocoder.geocode(address);
    switch (geocodingResult) {
      case GeocodingResult.Found(Point2D coordinates, _) -> {
        Optional<DistrictBoundary> matchedDistrict =
            districtPolygonLocator.findDistrict(coordinates, districts);
        if (matchedDistrict.isPresent()) {
          located.add(new LocatedFacility<>(facility, matchedDistrict.get()));
        } else {
          String details =
              "Geocoded point (x=%.2f, y=%.2f) did not match any district boundary"
                  .formatted(coordinates.x(), coordinates.y());
          log.warn(SKIPPING_LOG_TEMPLATE, facility.categoryLabel(), facility.name(), details);
          unlocated.add(
              new UnlocatedItem<>(
                  facility, coordinates, LocationFailureReason.DISTRICT_NOT_FOUND, details));
        }
      }
      case GeocodingResult.NotFound(String details) -> {
        log.warn(SKIPPING_LOG_TEMPLATE, facility.categoryLabel(), facility.name(), details);
        unlocated.add(
            new UnlocatedItem<>(
                facility, null, LocationFailureReason.GEOCODING_NOT_FOUND, details));
      }
      case GeocodingResult.Error(String details, _) -> {
        log.warn(SKIPPING_LOG_TEMPLATE, facility.categoryLabel(), facility.name(), details);
        unlocated.add(
            new UnlocatedItem<>(facility, null, LocationFailureReason.GEOCODING_ERROR, details));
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
