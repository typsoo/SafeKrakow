package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import java.util.List;

public record LocatedDataset(
    List<LocatedFacility<Facility>> facilities,
    List<LocatedPark> parks,
    List<ResidentRecord> residents,
    List<DistrictBoundary> districtBoundaries,
    DatasetLocationReport report) {

  public LocatedDataset {
    facilities = copyOrEmpty(facilities);
    parks = copyOrEmpty(parks);
    residents = copyOrEmpty(residents);
    districtBoundaries = copyOrEmpty(districtBoundaries);
    report = report == null ? new DatasetLocationReport(List.of(), List.of()) : report;
  }

  public List<LocatedFacility<KidsClub>> kidsClubs() {
    return facilitiesOfType(KidsClub.class);
  }

  public List<LocatedFacility<Nursery>> nurseries() {
    return facilitiesOfType(Nursery.class);
  }

  public List<LocatedFacility<Preschool>> preschools() {
    return facilitiesOfType(Preschool.class);
  }

  private <T extends Facility> List<LocatedFacility<T>> facilitiesOfType(Class<T> type) {
    return facilities.stream()
        .filter(located -> type.isInstance(located.facility()))
        .map(located -> new LocatedFacility<>(type.cast(located.facility()), located.district()))
        .toList();
  }

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
