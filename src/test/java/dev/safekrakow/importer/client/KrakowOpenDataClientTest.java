package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.net.URI;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KrakowOpenDataClientTest {

  private static final KrakowTableEndpoint ENDPOINT =
      new KrakowTableEndpoint(
          "https://api.um.krakow.pl/kluby/v1", "kluby-dzieciece", "Kluby_dzieciece", "2025-12-31");
  private static final SnapshotKey DATA_KEY =
      new SnapshotKey("krakow", "kluby-dzieciece", "2025-12-31", "json");
  private static final SnapshotKey META_KEY =
      new SnapshotKey("krakow", "kluby-dzieciece-metadata", "2025-12-31", "json");

  @Mock private ImportHttpClient httpClient;
  @Mock private SnapshotStore snapshotStore;

  private KrakowOpenDataClient client;

  @BeforeEach
  void setUp() {
    ImportEndpointsProperties properties =
        new ImportEndpointsProperties(
            100000, ENDPOINT, null, null, null, null, null, null, null, null, null, null, null);
    client = new KrakowOpenDataClient(httpClient, properties, snapshotStore);
  }

  @Test
  void shouldFetchFromHttpAndWriteSnapshotsOnCacheMiss() {
    when(snapshotStore.read(DATA_KEY)).thenReturn(Optional.empty());
    when(snapshotStore.read(META_KEY)).thenReturn(Optional.empty());
    when(httpClient.fetchText(
            "kluby-dzieciece",
            URI.create("https://api.um.krakow.pl/kluby/v1/kluby-dzieciece?$first=100000")))
        .thenReturn("{\"value\":[{\"id\":1}]}");
    when(httpClient.fetchText(
            "kluby-dzieciece", URI.create("https://api.um.krakow.pl/kluby/v1/metadata")))
        .thenReturn("{\"value\":[{\"obiekt\":\"Kluby_dzieciece\",\"rekordy\":1}]}");

    KrakowOpenDataPayload payload = client.fetch("kluby-dzieciece", ENDPOINT);

    assertThat(payload.sourceName()).isEqualTo("kluby-dzieciece");
    assertThat(payload.expectedObjectName()).isEqualTo("Kluby_dzieciece");
    assertThat(payload.dataJson()).isEqualTo("{\"value\":[{\"id\":1}]}");
    assertThat(payload.metadataJson())
        .isEqualTo("{\"value\":[{\"obiekt\":\"Kluby_dzieciece\",\"rekordy\":1}]}");

    verify(snapshotStore).write(DATA_KEY, payload.dataJson());
    verify(snapshotStore).write(META_KEY, payload.metadataJson());
  }

  @Test
  void shouldReturnCachedPayloadWithoutCallingHttpClientOnCacheHit() {
    when(snapshotStore.read(DATA_KEY)).thenReturn(Optional.of("{\"value\":[]}"));
    when(snapshotStore.read(META_KEY)).thenReturn(Optional.of("{\"value\":[{\"rekordy\":0}]}"));

    KrakowOpenDataPayload payload = client.fetch("kluby-dzieciece", ENDPOINT);

    assertThat(payload.dataJson()).isEqualTo("{\"value\":[]}");
    assertThat(payload.metadataJson()).isEqualTo("{\"value\":[{\"rekordy\":0}]}");
    verifyNoInteractions(httpClient);
    verify(snapshotStore, never()).write(any(), any());
  }
}
