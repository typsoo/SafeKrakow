package dev.safekrakow.summary.allocation;

import dev.safekrakow.locator.model.LocatedPark;
import java.util.Map;

public interface ParkAreaAllocationStrategy {

  Map<Integer, Double> allocate(LocatedPark park);
}
