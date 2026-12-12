package dev.safekrakow.domain.model.facility;

import java.util.Map;

public record PreschoolYearStats(
    int capacity, int groupsCount, int totalChildren, Map<Integer, Integer> childrenByAge) {

  public PreschoolYearStats {
    childrenByAge = childrenByAge == null ? Map.of() : Map.copyOf(childrenByAge);
  }
}
