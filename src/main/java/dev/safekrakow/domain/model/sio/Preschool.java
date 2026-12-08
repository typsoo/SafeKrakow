package dev.safekrakow.domain.model.sio;

import dev.safekrakow.domain.model.common.Address;
import java.util.Map;

public record Preschool(
    String rspo,
    String name,
    Address address,
    String institutionType,
    String specificity,
    String publicity,
    Map<SchoolYear, PreschoolYearStats> yearlyStats) {

  public Preschool {
    yearlyStats = yearlyStats == null ? Map.of() : Map.copyOf(yearlyStats);
  }
}
