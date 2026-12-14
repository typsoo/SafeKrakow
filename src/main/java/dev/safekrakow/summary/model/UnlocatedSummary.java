package dev.safekrakow.summary.model;

import dev.safekrakow.locator.model.LocationFailureReason;
import java.util.List;

public record UnlocatedSummary(
    int preschoolsCount,
    int nurseriesCount,
    int kidsClubsCount,
    int nurseryAndClubPlaces,
    int parksCount,
    double parksAreaHa,
    int childrenAge0To2,
    int childrenAge3To6,
    List<UnlocatedRecordEntry> entries) {

  public UnlocatedSummary {
    entries = entries == null ? List.of() : List.copyOf(entries);
  }

  public int totalFacilityRecords() {
    return preschoolsCount + nurseriesCount + kidsClubsCount + parksCount;
  }

  public record UnlocatedRecordEntry(
      String category, String name, LocationFailureReason reason, String details) {}
}
