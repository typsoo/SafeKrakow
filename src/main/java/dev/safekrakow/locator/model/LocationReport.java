package dev.safekrakow.locator.model;

import java.util.List;

public record LocationReport<L, S>(List<L> located, List<UnlocatedItem<S>> unlocated) {

  public LocationReport {
    located = located == null ? List.of() : List.copyOf(located);
    unlocated = unlocated == null ? List.of() : List.copyOf(unlocated);
  }

  public int totalCount() {
    return located.size() + unlocated.size();
  }

  public int locatedCount() {
    return located.size();
  }

  public int unlocatedCount() {
    return unlocated.size();
  }
}
