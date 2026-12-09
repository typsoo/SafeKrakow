package dev.safekrakow.locator.model;

import dev.safekrakow.domain.model.msip.Point2D;

public record UnlocatedItem<T>(
    T item, Point2D coordinates, LocationFailureReason reason, String details) {}
