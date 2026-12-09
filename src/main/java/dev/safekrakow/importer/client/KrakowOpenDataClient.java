package dev.safekrakow.importer.client;

import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.net.URI;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KrakowOpenDataClient {

  private static final String STORAGE_CATEGORY = "krakow";

  private final ImportHttpClient httpClient;
  private final ImportEndpointsProperties properties;
  private final SnapshotStore snapshotStore;

  public KrakowOpenDataPayload fetch(String sourceName, KrakowTableEndpoint endpoint) {
    SnapshotKey dataKey =
        new SnapshotKey(STORAGE_CATEGORY, sourceName, endpoint.dataDate(), "json");
    SnapshotKey metadataKey =
        new SnapshotKey(STORAGE_CATEGORY, sourceName + "-metadata", endpoint.dataDate(), "json");

    Optional<String> cachedData = snapshotStore.read(dataKey);
    Optional<String> cachedMetadata = snapshotStore.read(metadataKey);
    if (cachedData.isPresent() && cachedMetadata.isPresent()) {
      return new KrakowOpenDataPayload(
          sourceName, endpoint.metadataObjectName(), cachedData.get(), cachedMetadata.get());
    }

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

    snapshotStore.write(dataKey, dataJson);
    snapshotStore.write(metadataKey, metadataJson);

    return new KrakowOpenDataPayload(
        sourceName, endpoint.metadataObjectName(), dataJson, metadataJson);
  }
}
