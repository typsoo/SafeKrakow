package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import java.util.List;

public record LocatedDataset(
    List<LocatedKidsClub> kidsClubs,
    List<LocatedNursery> nurseries,
    List<LocatedPark> parks,
    List<ResidentRecord> residents,
    List<DistrictBoundary> districtBoundaries,
    List<LocatedPreschool> preschools,
    DatasetLocationReport report) {

  public LocatedDataset {
    kidsClubs = copyOrEmpty(kidsClubs);
    nurseries = copyOrEmpty(nurseries);
    parks = copyOrEmpty(parks);
    residents = copyOrEmpty(residents);
    districtBoundaries = copyOrEmpty(districtBoundaries);
    preschools = copyOrEmpty(preschools);
    report =
        report == null
            ? new DatasetLocationReport(List.of(), List.of(), List.of(), List.of())
            : report;
  }

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
