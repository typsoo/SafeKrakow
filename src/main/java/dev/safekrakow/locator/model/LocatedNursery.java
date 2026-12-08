package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.krakow.NurseryType;
import dev.safekrakow.domain.model.msip.DistrictBoundary;

public record LocatedNursery(
    String name, DistrictBoundary district, int capacity, NurseryType type) {}
