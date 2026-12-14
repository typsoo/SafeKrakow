package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.msip.DistrictBoundary;

public record LocatedFacility<T extends Facility>(T facility, DistrictBoundary district) {}
