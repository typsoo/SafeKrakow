package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.msip.DistrictBoundary;

public record LocatedKidsClub(String name, DistrictBoundary district, int capacity) {}
