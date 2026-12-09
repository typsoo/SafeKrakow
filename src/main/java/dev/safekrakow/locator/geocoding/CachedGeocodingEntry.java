package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.msip.Point2D;

public record CachedGeocodingEntry(
    boolean found, Boolean error, Double x, Double y, Double accuracy, String details) {

  static CachedGeocodingEntry fromResult(GeocodingResult result) {
    return switch (result) {
      case GeocodingResult.Found(Point2D coordinates, double accuracy) ->
          new CachedGeocodingEntry(true, false, coordinates.x(), coordinates.y(), accuracy, null);
      case GeocodingResult.NotFound(String details) ->
          new CachedGeocodingEntry(false, false, null, null, null, details);
      case GeocodingResult.Error(String details) ->
          new CachedGeocodingEntry(false, true, null, null, null, details);
    };
  }

  GeocodingResult toResult() {
    if (found && x != null && y != null) {
      return new GeocodingResult.Found(new Point2D(x, y), accuracy == null ? 1.0 : accuracy);
    }
    if (Boolean.TRUE.equals(error)) {
      return new GeocodingResult.Error(details == null ? "Cached geocoding error" : details);
    }
    return new GeocodingResult.NotFound(details == null ? "Cached not found" : details);
  }
}
