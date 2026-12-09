package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.sio.PreschoolYearStats;
import dev.safekrakow.domain.model.sio.SchoolYear;
import java.util.Map;

public record LocatedPreschool(
    String rspo,
    String name,
    DistrictBoundary district,
    String institutionType,
    String specificity,
    String publicity,
    Map<SchoolYear, PreschoolYearStats> yearlyStats) {

  public LocatedPreschool {
    yearlyStats = yearlyStats == null ? Map.of() : Map.copyOf(yearlyStats);
  }
}
