package dev.safekrakow.domain.model.common;

public record Address(
    String rawStreet,
    String normalizedStreet,
    String houseNumber,
    String apartmentNumber,
    String postcode) {}
