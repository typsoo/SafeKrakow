package dev.safekrakow.domain.model.common;

public record Address(
    String rawStreet,
    StreetPrefix prefix,
    String normalizedStreet,
    String houseNumber,
    String apartmentNumber,
    String postcode) {

  public Address {
    prefix = prefix == null ? StreetPrefix.NONE : prefix;
  }

  public String toGeocodingStreet() {
    String base =
        normalizedStreet != null && !normalizedStreet.isBlank()
            ? normalizedStreet.trim()
            : (rawStreet != null && !rawStreet.isBlank() ? rawStreet.trim() : null);
    if (base == null) {
      return null;
    }
    return prefix.geocodingPrefix() + base;
  }
}
