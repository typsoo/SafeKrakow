package dev.safekrakow.domain.model.msip;

import java.util.List;

public record DistrictBoundary(
    int id, String romanNumber, String name, List<List<Point2D>> rings) {}
