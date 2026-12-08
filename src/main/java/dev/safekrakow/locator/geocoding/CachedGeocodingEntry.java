package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.msip.Point2D;

public record CachedGeocodingEntry(
    boolean found, Double x, Double y, Double accuracy, String details) {

  static CachedGeocodingEntry fromResult(GeocodingResult result) {
    return switch (result) {
      case GeocodingResult.Found(Point2D coordinates, double accuracy) ->
          new CachedGeocodingEntry(true, coordinates.x(), coordinates.y(), accuracy, null);
      case GeocodingResult.NotFound(String details) ->
          new CachedGeocodingEntry(false, null, null, null, details);
      case GeocodingResult.Error _ ->
          throw new IllegalArgumentException("Transient geocoding errors must not be cached");
    };
  }

  GeocodingResult toResult() {
    if (found && x != null && y != null) {
      return new GeocodingResult.Found(new Point2D(x, y), accuracy == null ? 1.0 : accuracy);
    }
    return new GeocodingResult.NotFound(details == null ? "Cached not found" : details);
  }
}
