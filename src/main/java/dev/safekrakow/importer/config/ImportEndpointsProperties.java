package dev.safekrakow.importer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "safekrakow.import")
public record ImportEndpointsProperties(int krakowPageSize, KrakowTableEndpoint kidsClubs) {

  public record KrakowTableEndpoint(String baseUrl, String tablePath, String metadataObjectName) {}
}
