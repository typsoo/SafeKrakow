package dev.safekrakow.locator.geocoding;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "safekrakow.geocoding")
public record GeocodingProperties(
    String gugikBaseUrl, String city, double minAccuracy, double minStreetAccuracy) {}
