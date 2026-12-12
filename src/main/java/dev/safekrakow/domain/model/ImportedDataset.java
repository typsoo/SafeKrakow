package dev.safekrakow.domain.model;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import java.util.List;
import java.util.stream.Stream;

public record ImportedDataset(
    List<KidsClub> kidsClubs,
    List<Nursery> nurseries,
    List<Park> parks,
    List<ResidentRecord> residents,
    List<DistrictBoundary> districtBoundaries,
    List<Preschool> preschools) {

  public ImportedDataset {
    kidsClubs = copyOrEmpty(kidsClubs);
    nurseries = copyOrEmpty(nurseries);
    parks = copyOrEmpty(parks);
    residents = copyOrEmpty(residents);
    districtBoundaries = copyOrEmpty(districtBoundaries);
    preschools = copyOrEmpty(preschools);
  }

  public List<Facility> allFacilities() {
    return Stream.<List<? extends Facility>>of(kidsClubs, nurseries, preschools)
        .flatMap(List::stream)
        .map(Facility.class::cast)
        .toList();
  }

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
