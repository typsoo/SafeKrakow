package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.common.Address;

public interface AddressGeocoder {

  GeocodingResult geocode(Address address);

  default void flush() {}
}
