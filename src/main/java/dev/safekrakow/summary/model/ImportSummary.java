package dev.safekrakow.summary.model;

import java.util.List;

public record ImportSummary(
    int residentsSnapshotYear,
    List<DistrictSummary> districts,
    UnlocatedSummary unlocated,
    int uniqueLocatedParks,
    List<TotalsCheck> reconciliationChecks) {

  public ImportSummary {
    districts = districts == null ? List.of() : List.copyOf(districts);
    reconciliationChecks =
        reconciliationChecks == null ? List.of() : List.copyOf(reconciliationChecks);
  }

  public boolean isReconciled() {
    return reconciliationChecks.stream().allMatch(TotalsCheck::matches);
  }
}
