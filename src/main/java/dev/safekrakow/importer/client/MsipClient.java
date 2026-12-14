package dev.safekrakow.importer.client;

import dev.safekrakow.importer.config.ImportEndpointsProperties.MsipDistrictsEndpoint;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.net.URI;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MsipClient {

  private static final String STORAGE_CATEGORY = "msip";

  private final ImportHttpClient httpClient;
  private final SnapshotStore snapshotStore;

  public String fetch(String sourceName, MsipDistrictsEndpoint endpoint) {
    SnapshotKey key = new SnapshotKey(STORAGE_CATEGORY, sourceName, endpoint.dataDate(), "json");
    Optional<String> cachedJson = snapshotStore.read(key);
    if (cachedJson.isPresent()) {
      return cachedJson.get();
    }

    String json = httpClient.fetchText(sourceName, URI.create(endpoint.url()));
    snapshotStore.write(key, json);
    return json;
  }
}
