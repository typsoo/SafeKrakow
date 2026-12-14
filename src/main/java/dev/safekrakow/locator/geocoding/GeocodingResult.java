package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.msip.Point2D;

public sealed interface GeocodingResult
    permits GeocodingResult.Found, GeocodingResult.NotFound, GeocodingResult.Error {

  record Found(Point2D coordinates, double accuracy) implements GeocodingResult {}

  record NotFound(String details) implements GeocodingResult {}

  record Error(String details, boolean cacheable) implements GeocodingResult {

    public Error(String details) {
      this(details, false);
    }
  }
}
