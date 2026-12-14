package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.krakow.Park;
import java.util.List;

public record DatasetLocationReport(
    List<UnlocatedItem<Facility>> unlocatedFacilities, List<UnlocatedItem<Park>> unlocatedParks) {

  public DatasetLocationReport {
    unlocatedFacilities = copyOrEmpty(unlocatedFacilities);
    unlocatedParks = copyOrEmpty(unlocatedParks);
  }

  public int totalUnlocatedCount() {
    return unlocatedFacilities.size() + unlocatedParks.size();
  }

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
