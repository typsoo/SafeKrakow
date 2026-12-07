package dev.safekrakow.domain.model;

public record ResidentRecord(
    int snapshotYear,
    int districtNumber,
    String districtName,
    Gender gender,
    int birthYear,
    int count) {}
