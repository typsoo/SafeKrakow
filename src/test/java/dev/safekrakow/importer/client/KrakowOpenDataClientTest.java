package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.StorageProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class KrakowOpenDataClientTest {

  @TempDir Path tempDir;

  @Test
  void shouldFetchFixturesOnceCacheToDiskAndReuseOffline() throws IOException {
    String dataFixture =
        new ClassPathResource("fixtures/kids-clubs.json")
            .getContentAsString(StandardCharsets.UTF_8);
    String metaFixture =
        new ClassPathResource("fixtures/kids-clubs-metadata.json")
            .getContentAsString(StandardCharsets.UTF_8);

    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    ImportHttpClient httpClient = new ImportHttpClient(builder, 1, 0L);

    KrakowTableEndpoint endpoint =
        new KrakowTableEndpoint(
            "https://api.um.krakow.pl/kluby/v1",
            "kluby-dzieciece",
            "Kluby_dzieciece",
            "2025-12-31");
    ImportEndpointsProperties properties =
        new ImportEndpointsProperties(
            100000, endpoint, null, null, null, null, null, null, null, null, null, null, null);

    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), JsonMapper.builder().build());
    KrakowOpenDataClient client = new KrakowOpenDataClient(httpClient, properties, store);

    mockServer
        .expect(requestTo("https://api.um.krakow.pl/kluby/v1/kluby-dzieciece?$first=100000"))
        .andRespond(withSuccess(dataFixture, MediaType.APPLICATION_JSON));
    mockServer
        .expect(requestTo("https://api.um.krakow.pl/kluby/v1/metadata"))
        .andRespond(withSuccess(metaFixture, MediaType.APPLICATION_JSON));

    KrakowOpenDataPayload first = client.fetch("kluby-dzieciece", endpoint);
    KrakowOpenDataPayload second = client.fetch("kluby-dzieciece", endpoint);

    mockServer.verify();
    assertThat(first.dataJson()).isEqualTo(dataFixture);
    assertThat(second).isEqualTo(first);
    assertThat(tempDir.resolve("krakow/kluby-dzieciece_2025-12-31.json")).isRegularFile();
    assertThat(tempDir.resolve("krakow/kluby-dzieciece-metadata_2025-12-31.json")).isRegularFile();
  }
}
