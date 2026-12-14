package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import java.util.Optional;

public interface Locator<S, L> {

  Optional<L> locate(S item, List<DistrictBoundary> districts);

  LocationReport<L, S> locate(List<S> items, List<DistrictBoundary> districts);
}
