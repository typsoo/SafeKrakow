package dev.safekrakow.locator.geocoding;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GugikUugResultDto(
    String city,
    String street,
    String number,
    String teryt,
    String x,
    String y,
    String accuracy,
    @JsonProperty("street_accuracy") String streetAccuracy,
    @JsonProperty("street_part_accuracy") String streetPartAccuracy) {}
