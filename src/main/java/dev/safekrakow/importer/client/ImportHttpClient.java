package dev.safekrakow.importer.client;

import dev.safekrakow.importer.exception.ImportException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.net.URI;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class ImportHttpClient {

  private static final int DEFAULT_MAX_ATTEMPTS = 999;
  private static final long DEFAULT_INITIAL_BACKOFF_MS = 1_000L;

  private final RestClient restClient;
  private final int maxAttempts;
  private final long initialBackoffMillis;

  @Autowired
  public ImportHttpClient(RestClient.Builder restClientBuilder) {
    this(restClientBuilder, DEFAULT_MAX_ATTEMPTS, DEFAULT_INITIAL_BACKOFF_MS);
  }

  ImportHttpClient(
      RestClient.Builder restClientBuilder, int maxAttempts, long initialBackoffMillis) {
    this.restClient = restClientBuilder.build();
    this.maxAttempts = Math.max(1, maxAttempts);
    this.initialBackoffMillis = Math.max(0L, initialBackoffMillis);
  }

  public String fetchText(String sourceName, URI uri) {
    log.info("Fetching '{}' from {}", sourceName, uri);

    String body =
        executeWithRetry(
            sourceName,
            uri,
            "Failed to fetch data for source '%s' from %s",
            () -> restClient.get().uri(uri).retrieve().body(String.class));
    if (body == null || body.isBlank()) {
      throw new IncompleteDataException(sourceName, null, 0, "Empty response body from " + uri);
    }
    return body;
  }

  public byte[] fetchBytes(String sourceName, URI uri) {
    log.info("Fetching binary '{}' from {}", sourceName, uri);

    byte[] body =
        executeWithRetry(
            sourceName,
            uri,
            "Failed to fetch binary data for source '%s' from %s",
            () -> restClient.get().uri(uri).retrieve().body(byte[].class));
    if (body == null || body.length == 0) {
      throw new IncompleteDataException(sourceName, null, 0, "Empty response body from " + uri);
    }
    return body;
  }

  private <T> T executeWithRetry(
      String sourceName, URI uri, String errorTemplate, Supplier<T> action) {
    RestClientException lastException = null;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        return action.get();
      } catch (RestClientException ex) {
        lastException = ex;
        if (!isRetryable(ex) || attempt == maxAttempts) {
          throw new ImportException(errorTemplate.formatted(sourceName, uri), ex);
        }
        long delayMs = initialBackoffMillis * (1L << (attempt - 1));
        log.warn(
            "Transient failure fetching '{}' from {} (attempt {}/{}): {}. Retrying in {} ms",
            sourceName,
            uri,
            attempt,
            maxAttempts,
            ex.getMessage(),
            delayMs);
        sleepQuietly(delayMs, sourceName, uri, ex);
      }
    }
    throw new ImportException(errorTemplate.formatted(sourceName, uri), lastException);
  }

  private static boolean isRetryable(RestClientException ex) {
    return ex instanceof ResourceAccessException || ex instanceof HttpServerErrorException;
  }

  private static void sleepQuietly(
      long delayMs, String sourceName, URI uri, RestClientException cause) {
    if (delayMs <= 0) {
      return;
    }
    try {
      Thread.sleep(delayMs);
    } catch (InterruptedException _) {
      Thread.currentThread().interrupt();
      throw new ImportException(
          "Interrupted while retrying fetch for source '%s' from %s".formatted(sourceName, uri),
          cause);
    }
  }
}
