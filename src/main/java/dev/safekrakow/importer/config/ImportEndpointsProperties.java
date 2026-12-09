package dev.safekrakow.importer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "safekrakow.import")
public record ImportEndpointsProperties(
    int krakowPageSize,
    KrakowTableEndpoint kidsClubs,
    KrakowTableEndpoint municipalNurseries,
    KrakowTableEndpoint privateNurseries,
    KrakowTableEndpoint commissionedNurseries,
    KrakowTableEndpoint cityParks,
    KrakowTableEndpoint pocketParks,
    KrakowTableEndpoint residents2023,
    KrakowTableEndpoint residents2024,
    KrakowTableEndpoint residents2025,
    MsipDistrictsEndpoint msipDistricts,
    SioResourceEndpoint sioPreschools2024,
    SioResourceEndpoint sioPreschools2025) {

  public record KrakowTableEndpoint(
      String baseUrl, String tablePath, String metadataObjectName, String dataDate) {}

  public record MsipDistrictsEndpoint(String url, int expectedCount, String dataDate) {}

  public record SioResourceEndpoint(String metadataUrl) {}
}
