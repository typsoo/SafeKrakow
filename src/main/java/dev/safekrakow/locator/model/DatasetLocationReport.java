package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.sio.Preschool;
import java.util.List;

public record DatasetLocationReport(
    List<UnlocatedItem<KidsClub>> unlocatedKidsClubs,
    List<UnlocatedItem<Nursery>> unlocatedNurseries,
    List<UnlocatedItem<Park>> unlocatedParks,
    List<UnlocatedItem<Preschool>> unlocatedPreschools) {

  public DatasetLocationReport {
    unlocatedKidsClubs = copyOrEmpty(unlocatedKidsClubs);
    unlocatedNurseries = copyOrEmpty(unlocatedNurseries);
    unlocatedParks = copyOrEmpty(unlocatedParks);
    unlocatedPreschools = copyOrEmpty(unlocatedPreschools);
  }

  public int totalUnlocatedCount() {
    return unlocatedKidsClubs.size()
        + unlocatedNurseries.size()
        + unlocatedParks.size()
        + unlocatedPreschools.size();
  }

  private static <T> List<T> copyOrEmpty(List<T> list) {
    return list == null ? List.of() : List.copyOf(list);
  }
}
