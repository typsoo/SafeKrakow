package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.msip.Point2D;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class GugikAddressGeocoder implements AddressGeocoder {

  private final RestClient restClient;
  private final JsonMapper jsonMapper;
  private final GeocodingProperties properties;

  public GugikAddressGeocoder(
      RestClient.Builder restClientBuilder, JsonMapper jsonMapper, GeocodingProperties properties) {
    this.restClient = restClientBuilder.build();
    this.jsonMapper = jsonMapper;
    this.properties = properties;
  }

  @Override
  public GeocodingResult geocode(Address address) {
    if (address == null) {
      return new GeocodingResult.NotFound("Address is null");
    }

    String query = buildQuery(address);
    if (query == null) {
      return new GeocodingResult.NotFound("Address is missing street or house number");
    }

    URI uri =
        UriComponentsBuilder.fromUriString(properties.gugikBaseUrl())
            .queryParam("request", "GetAddress")
            .queryParam("address", query)
            .build()
            .encode(StandardCharsets.UTF_8)
            .toUri();

    String body;
    try {
      body = restClient.get().uri(uri).retrieve().body(String.class);
    } catch (RestClientException ex) {
      log.warn("GUGiK UUG request failed for '{}': {}", query, ex.getMessage());
      return new GeocodingResult.Error(
          "GUGiK HTTP error for '%s': %s".formatted(query, ex.getMessage()));
    }

    if (body == null || body.isBlank()) {
      return new GeocodingResult.Error("Empty response from GUGiK for '%s'".formatted(query));
    }

    GugikUugResponseDto response;
    try {
      response = jsonMapper.readValue(body, GugikUugResponseDto.class);
    } catch (JacksonException ex) {
      log.warn("Failed to parse GUGiK UUG JSON for '{}': {}", query, ex.getMessage());
      return new GeocodingResult.Error(
          "Failed to parse GUGiK response for '%s': %s".formatted(query, ex.getMessage()), true);
    }

    return extractResult(query, response);
  }

  private GeocodingResult extractResult(String query, GugikUugResponseDto response) {
    if (response == null || response.results() == null || response.results().isEmpty()) {
      return new GeocodingResult.NotFound("No GUGiK match for '%s'".formatted(query));
    }

    GugikUugResultDto best = firstResult(response.results());
    if (best == null) {
      return new GeocodingResult.NotFound("Empty GUGiK result entry for '%s'".formatted(query));
    }

    if (properties.city() != null
        && !properties.city().isBlank()
        && (best.city() == null || !properties.city().equalsIgnoreCase(best.city().trim()))) {
      return new GeocodingResult.NotFound(
          "GUGiK matched different city '%s' for '%s'".formatted(best.city(), query));
    }

    Double accuracy = parseDouble(best.accuracy());
    if (accuracy == null || accuracy < properties.minAccuracy()) {
      return new GeocodingResult.NotFound(
          "GUGiK accuracy %.3f below threshold %.3f for '%s'"
              .formatted(accuracy == null ? 0.0 : accuracy, properties.minAccuracy(), query));
    }

    double streetAccuracy = maxOptionalDouble(best.streetAccuracy(), best.streetPartAccuracy());
    if (streetAccuracy < properties.minStreetAccuracy()) {
      return new GeocodingResult.NotFound(
          "GUGiK street accuracy %.3f below threshold %.3f for '%s' (matched '%s')"
              .formatted(streetAccuracy, properties.minStreetAccuracy(), query, best.street()));
    }

    Double x = parseDouble(best.x());
    Double y = parseDouble(best.y());
    if (x == null || y == null || !Double.isFinite(x) || !Double.isFinite(y)) {
      return new GeocodingResult.Error(
          "Invalid GUGiK coordinates [%s, %s] for '%s'".formatted(best.x(), best.y(), query), true);
    }

    return new GeocodingResult.Found(new Point2D(x, y), accuracy);
  }

  private String buildQuery(Address address) {
    String street = resolveStreet(address);
    String houseNumber = address.houseNumber();
    if (street == null || street.isBlank() || houseNumber == null || houseNumber.isBlank()) {
      return null;
    }

    String cityPrefix =
        properties.city() == null || properties.city().isBlank()
            ? ""
            : properties.city().trim() + ", ";
    return cityPrefix + street + " " + houseNumber.trim();
  }

  private static String resolveStreet(Address address) {
    String normalized = address.normalizedStreet();
    String raw = address.rawStreet();
    String base = (normalized != null && !normalized.isBlank()) ? normalized.trim() : null;
    if (base == null) {
      return (raw != null && !raw.isBlank()) ? raw.trim() : null;
    }

    if (raw != null) {
      String lowerRaw = raw.trim().toLowerCase(Locale.ROOT);
      if (lowerRaw.startsWith("os.")
          || lowerRaw.startsWith("os ")
          || lowerRaw.startsWith("osiedle ")) {
        return "Osiedle " + base;
      }
    }
    return base;
  }

  private static GugikUugResultDto firstResult(Map<String, GugikUugResultDto> results) {
    GugikUugResultDto first = results.get("1");
    if (first != null) {
      return first;
    }
    return results.values().stream().findFirst().orElse(null);
  }

  private static Double parseDouble(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return Double.parseDouble(raw.trim().replace(',', '.'));
    } catch (NumberFormatException _) {
      return null;
    }
  }

  private static double maxOptionalDouble(String first, String second) {
    Double a = parseDouble(first);
    Double b = parseDouble(second);
    if (a == null && b == null) {
      return 0.0;
    }
    if (a == null) {
      return b;
    }
    if (b == null) {
      return a;
    }
    return Math.max(a, b);
  }
}
