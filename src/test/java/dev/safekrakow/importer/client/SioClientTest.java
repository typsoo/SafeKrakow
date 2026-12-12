package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioFileFetchResult;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.sio.SioMetadataJsonParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser;
import dev.safekrakow.importer.parser.sio.xlsx.TestXlsxBuilder;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.StorageProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class SioClientTest {

  @TempDir Path tempDir;

  @Test
  void shouldSaveSanitizedJsonWithoutContactDataAndReuseOnNextRun() throws IOException {
    byte[] xlsxBytes =
        TestXlsxBuilder.build(
            List.of(
                List.of(
                    "Powiat",
                    "idPodmiot",
                    "Nazwa placówki",
                    "Ulica",
                    "Numer domu",
                    "Liczba miejsc",
                    "lba_oddz",
                    "lba_ucz",
                    "Telefon",
                    "Adres e-mail",
                    "Organ prowadzący"),
                List.of(
                    "m. Kraków",
                    "1001",
                    "Przedszkole Testowe",
                    "ul. Długa",
                    "5",
                    80,
                    3,
                    75,
                    "12-666-77-88",
                    "prywatny@kontakt.pl",
                    "Tajny Organ Prowadzący")));

    String metadataJson =
        """
        {
          "data": {
            "id": "65015",
            "attributes": {
              "file_url": "https://api.dane.gov.pl/media/sio-2024.xlsx",
              "file_size": %d
            }
          }
        }
        """
            .formatted(xlsxBytes.length);

    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    JsonMapper jsonMapper = JsonMapper.builder().build();
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SioClient client =
        new SioClient(
            new ImportHttpClient(builder, 1, 0L),
            new SioMetadataJsonParser(jsonMapper),
            new SioXlsxStreamParser(new AddressNormalizer()),
            store);

    SioResourceEndpoint endpoint =
        new SioResourceEndpoint("https://api.dane.gov.pl/1.4/resources/65015");

    mockServer
        .expect(requestTo("https://api.dane.gov.pl/1.4/resources/65015"))
        .andRespond(withSuccess(metadataJson, MediaType.APPLICATION_JSON));
    mockServer
        .expect(requestTo("https://api.dane.gov.pl/media/sio-2024.xlsx"))
        .andRespond(withSuccess(xlsxBytes, MediaType.APPLICATION_OCTET_STREAM));

    SioFileFetchResult first =
        client.fetch("przedszkola-2024-25", SchoolYear.YEAR_2024_2025, endpoint);
    SioFileFetchResult second =
        client.fetch("przedszkola-2024-25", SchoolYear.YEAR_2024_2025, endpoint);

    mockServer.verify();
    assertThat(first.krakowPreschools()).hasSize(1);
    assertThat(second.krakowPreschools()).isEqualTo(first.krakowPreschools());

    Path savedFile = tempDir.resolve("sio/przedszkola_2024-25.json");
    assertThat(savedFile).isRegularFile();
    String savedContent = Files.readString(savedFile, StandardCharsets.UTF_8);
    assertThat(savedContent)
        .contains("Przedszkole Testowe")
        .doesNotContain("12-666-77-88")
        .doesNotContain("prywatny@kontakt.pl")
        .doesNotContain("Tajny Organ Prowadzący");
  }

  @Test
  void shouldThrowIncompleteDataExceptionWhenMetadataHasNoFileUrl() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    JsonMapper jsonMapper = JsonMapper.builder().build();
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SioClient client =
        new SioClient(
            new ImportHttpClient(builder, 1, 0L),
            new SioMetadataJsonParser(jsonMapper),
            new SioXlsxStreamParser(new AddressNormalizer()),
            store);

    SioResourceEndpoint endpoint =
        new SioResourceEndpoint("https://api.dane.gov.pl/1.4/resources/missing");
    mockServer
        .expect(requestTo("https://api.dane.gov.pl/1.4/resources/missing"))
        .andRespond(withSuccess("{\"data\":{\"attributes\":{}}}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> client.fetch("przedszkola", SchoolYear.YEAR_2025_2026, endpoint))
        .isInstanceOf(IncompleteDataException.class);
  }
}
