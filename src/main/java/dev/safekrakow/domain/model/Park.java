package dev.safekrakow.domain.model;

public record Park(
    String name, String type, String district, double areaHa, ParkCategory category) {}
