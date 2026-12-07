package dev.safekrakow.importer.client;

import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KrakowOpenDataClient {

  private final ImportHttpClient httpClient;
  private final ImportEndpointsProperties properties;

  public KrakowOpenDataPayload fetch(String sourceName, KrakowTableEndpoint endpoint) {
    URI dataUri =
        URI.create(
            endpoint.baseUrl()
                + "/"
                + endpoint.tablePath()
                + "?$first="
                + properties.krakowPageSize());
    URI metadataUri = URI.create(endpoint.baseUrl() + "/metadata");

    String dataJson = httpClient.fetchText(sourceName, dataUri);
    String metadataJson = httpClient.fetchText(sourceName, metadataUri);

    return new KrakowOpenDataPayload(
        sourceName, endpoint.metadataObjectName(), dataJson, metadataJson);
  }
}
