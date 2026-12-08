package dev.safekrakow.importer.client;

import dev.safekrakow.importer.exception.ImportException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class ImportHttpClient {

  private final RestClient restClient;

  public ImportHttpClient(RestClient.Builder restClientBuilder) {
    this.restClient = restClientBuilder.build();
  }

  public String fetchText(String sourceName, URI uri) {
    log.info("Fetching '{}' from {}", sourceName, uri);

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

  public byte[] fetchBytes(String sourceName, URI uri) {
    log.info("Fetching binary '{}' from {}", sourceName, uri);

    try {
      byte[] body = restClient.get().uri(uri).retrieve().body(byte[].class);
      if (body == null || body.length == 0) {
        throw new IncompleteDataException(sourceName, null, 0, "Empty response body from " + uri);
      }
      return body;
    } catch (RestClientException ex) {
      throw new ImportException(
          "Failed to fetch binary data for source '%s' from %s".formatted(sourceName, uri), ex);
    }
  }
}
