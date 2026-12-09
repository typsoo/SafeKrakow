package dev.safekrakow.summary.model;

public record DistrictSummary(
    int districtId,
    String romanNumber,
    String districtName,
    int preschoolsCount,
    int nurseriesCount,
    int kidsClubsCount,
    int nurseryAndClubPlaces,
    int parksCount,
    double parksAreaHa,
    int childrenAge0To2,
    int childrenAge3To6) {}
