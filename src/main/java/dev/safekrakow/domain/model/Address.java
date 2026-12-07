package dev.safekrakow.domain.model;

public record Address(
    String rawStreet,
    String normalizedStreet,
    String houseNumber,
    String apartmentNumber,
    String postcode) {}
