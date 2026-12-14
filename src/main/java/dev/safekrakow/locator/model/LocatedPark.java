package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import java.util.List;

public record LocatedPark(
    String name,
    String type,
    List<DistrictBoundary> districts,
    double areaHa,
    ParkCategory category) {

  public LocatedPark {
    districts = districts == null ? List.of() : List.copyOf(districts);
  }
}
