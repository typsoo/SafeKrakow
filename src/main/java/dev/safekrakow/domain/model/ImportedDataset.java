package dev.safekrakow.domain.model;

import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.sio.Preschool;
import java.util.List;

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

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
