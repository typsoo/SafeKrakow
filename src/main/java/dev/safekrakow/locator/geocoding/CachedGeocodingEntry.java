package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.msip.Point2D;

public record CachedGeocodingEntry(
    Status status, Double x, Double y, Double accuracy, String details) {

  public enum Status {
    FOUND,
    NOT_FOUND,
    ERROR
  }

  static CachedGeocodingEntry fromResult(GeocodingResult result) {
    return switch (result) {
      case GeocodingResult.Found(Point2D coordinates, double accuracy) ->
          new CachedGeocodingEntry(Status.FOUND, coordinates.x(), coordinates.y(), accuracy, null);
      case GeocodingResult.NotFound(String details) ->
          new CachedGeocodingEntry(Status.NOT_FOUND, null, null, null, details);
      case GeocodingResult.Error(String details, _) ->
          new CachedGeocodingEntry(Status.ERROR, null, null, null, details);
    };
  }

  GeocodingResult toResult() {
    if (status == null) {
      return new GeocodingResult.NotFound(details == null ? "Cached not found" : details);
    }
    return switch (status) {
      case FOUND -> {
        if (x == null || y == null) {
          yield new GeocodingResult.Error(
              details == null ? "Corrupted cached coordinates" : details);
        }
        yield new GeocodingResult.Found(new Point2D(x, y), accuracy == null ? 1.0 : accuracy);
      }
      case ERROR ->
          new GeocodingResult.Error(details == null ? "Cached geocoding error" : details, true);
      case NOT_FOUND ->
          new GeocodingResult.NotFound(details == null ? "Cached not found" : details);
    };
  }
}
