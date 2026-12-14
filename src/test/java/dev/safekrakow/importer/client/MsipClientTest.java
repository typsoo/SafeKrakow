package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.safekrakow.importer.config.ImportEndpointsProperties.MsipDistrictsEndpoint;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.net.URI;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MsipClientTest {

  private static final MsipDistrictsEndpoint ENDPOINT =
      new MsipDistrictsEndpoint("https://msip.um.krakow.pl/districts", 18, "2025-12-31");
  private static final SnapshotKey KEY = new SnapshotKey("msip", "dzielnice", "2025-12-31", "json");

  @Mock private ImportHttpClient httpClient;
  @Mock private SnapshotStore snapshotStore;

  @InjectMocks private MsipClient client;

  @Test
  void shouldFetchFromHttpAndSaveSnapshotOnCacheMiss() {
    when(snapshotStore.read(KEY)).thenReturn(Optional.empty());
    when(httpClient.fetchText("dzielnice", URI.create("https://msip.um.krakow.pl/districts")))
        .thenReturn("{\"features\":[]}");

    String result = client.fetch("dzielnice", ENDPOINT);

    assertThat(result).isEqualTo("{\"features\":[]}");
    verify(snapshotStore).write(KEY, "{\"features\":[]}");
  }

  @Test
  void shouldReturnCachedSnapshotWithoutCallingHttpOnCacheHit() {
    when(snapshotStore.read(KEY)).thenReturn(Optional.of("{\"features\":[1]}"));

    String result = client.fetch("dzielnice", ENDPOINT);

    assertThat(result).isEqualTo("{\"features\":[1]}");
    verifyNoInteractions(httpClient);
    verify(snapshotStore, never()).write(any(), any());
  }
}
