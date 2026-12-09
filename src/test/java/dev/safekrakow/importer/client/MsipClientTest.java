package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.safekrakow.importer.config.ImportEndpointsProperties.MsipDistrictsEndpoint;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.StorageProperties;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class MsipClientTest {

  @TempDir Path tempDir;

  @Test
  void shouldFetchFromHttpOnceAndReuseLocalSnapshotOnNextCall() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    ImportHttpClient httpClient = new ImportHttpClient(builder, 1, 0L);
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), JsonMapper.builder().build());
    MsipClient client = new MsipClient(httpClient, store);

    MsipDistrictsEndpoint endpoint =
        new MsipDistrictsEndpoint("https://msip.um.krakow.pl/districts", 18, "2025-12-31");

    mockServer
        .expect(requestTo("https://msip.um.krakow.pl/districts"))
        .andRespond(withSuccess("{\"features\":[]}", MediaType.APPLICATION_JSON));

    String first = client.fetch("dzielnice", endpoint);
    String second = client.fetch("dzielnice", endpoint);

    mockServer.verify();
    assertThat(first).isEqualTo("{\"features\":[]}");
    assertThat(second).isEqualTo(first);
    assertThat(tempDir.resolve("msip/dzielnice_2025-12-31.json")).isRegularFile();
  }
}
