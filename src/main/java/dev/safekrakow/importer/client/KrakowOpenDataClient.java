package dev.safekrakow.importer.client;

import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.exception.ImportException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class KrakowOpenDataClient {

  private final RestClient restClient;
  private final int pageSize;

  public KrakowOpenDataClient(
      RestClient.Builder restClientBuilder, ImportEndpointsProperties properties) {
    this.restClient = restClientBuilder.build();
    this.pageSize = properties.krakowPageSize();
  }

  public KrakowOpenDataPayload fetch(String sourceName, KrakowTableEndpoint endpoint) {
    URI dataUri =
        URI.create(endpoint.baseUrl() + "/" + endpoint.tablePath() + "?$first=" + pageSize);
    URI metadataUri = URI.create(endpoint.baseUrl() + "/metadata");

    log.info("Fetching '{}' from {} and {}", sourceName, dataUri, metadataUri);

    String dataJson = fetchBody(sourceName, dataUri);
    String metadataJson = fetchBody(sourceName, metadataUri);

    return new KrakowOpenDataPayload(
        sourceName, endpoint.metadataObjectName(), dataJson, metadataJson);
  }

  private String fetchBody(String sourceName, URI uri) {
    try {
      String body = restClient.get().uri(uri).retrieve().body(String.class);
      if (body == null || body.isBlank()) {
        throw new IncompleteDataException(sourceName, null, 0, "Empty response body from " + uri);
      }
      return body;
    } catch (RestClientException ex) {
      throw new ImportException(
          "Failed to fetch data for source '%s' from %s".formatted(sourceName, uri), ex);
    }
  }
}
