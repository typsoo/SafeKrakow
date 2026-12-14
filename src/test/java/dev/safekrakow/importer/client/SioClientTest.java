package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioCachedSnapshotDto;
import dev.safekrakow.importer.dto.sio.SioFileFetchResult;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto.Attributes;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto.Data;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.sio.SioMetadataJsonParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser.ParsedXlsxStream;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SioClientTest {

  private static final SioResourceEndpoint ENDPOINT =
      new SioResourceEndpoint("https://api.dane.gov.pl/1.4/resources/65015");
  private static final SnapshotKey KEY_2024 =
      new SnapshotKey("sio", "przedszkola", "2024-25", "json");

  @Mock private ImportHttpClient httpClient;
  @Mock private SioMetadataJsonParser metadataJsonParser;
  @Mock private SioXlsxStreamParser xlsxStreamParser;
  @Mock private SnapshotStore snapshotStore;

  @InjectMocks private SioClient client;

  @Test
  void shouldFetchParseAndCacheSanitizedSnapshotOnCacheMiss() {
    byte[] xlsxBytes = new byte[] {1, 2, 3, 4};
    Preschool preschool = samplePreschool();
    SioResourceMetadataDto metadata =
        new SioResourceMetadataDto(
            new Data(
                "65015",
                new Attributes(
                    "Przedszkola",
                    "https://api.dane.gov.pl/media/sio-2024.xlsx",
                    null,
                    4L,
                    "xlsx",
                    "2024-12-31")));

    when(snapshotStore.readJson(KEY_2024, SioCachedSnapshotDto.class)).thenReturn(Optional.empty());
    when(httpClient.fetchText(
            "przedszkola-2024-25", URI.create("https://api.dane.gov.pl/1.4/resources/65015")))
        .thenReturn("{\"metadata\":true}");
    when(metadataJsonParser.parseResponse("przedszkola-2024-25", "{\"metadata\":true}"))
        .thenReturn(metadata);
    when(httpClient.fetchBytes(
            "przedszkola-2024-25", URI.create("https://api.dane.gov.pl/media/sio-2024.xlsx")))
        .thenReturn(xlsxBytes);
    when(xlsxStreamParser.parse(
            eq("przedszkola-2024-25"), eq(SchoolYear.YEAR_2024_2025), any(InputStream.class)))
        .thenReturn(new ParsedXlsxStream(List.of(preschool), 10));

    SioFileFetchResult result =
        client.fetch("przedszkola-2024-25", SchoolYear.YEAR_2024_2025, ENDPOINT);

    assertThat(result.krakowPreschools()).containsExactly(preschool);
    assertThat(result.totalRows()).isEqualTo(10);
    assertThat(result.bytesRead()).isEqualTo(4L);
    assertThat(result.expectedMetadataBytes()).isEqualTo(4L);

    SioCachedSnapshotDto expectedSnapshot =
        new SioCachedSnapshotDto(
            "przedszkola-2024-25",
            SchoolYear.YEAR_2024_2025.label(),
            10,
            4L,
            4L,
            List.of(preschool));
    verify(snapshotStore).writeJson(KEY_2024, expectedSnapshot);
  }

  @Test
  void shouldReturnCachedSnapshotWithoutCallingHttpOrParsersOnCacheHit() {
    Preschool preschool = samplePreschool();
    SioCachedSnapshotDto cached =
        new SioCachedSnapshotDto(
            "przedszkola-2024-25",
            SchoolYear.YEAR_2024_2025.label(),
            10,
            4L,
            4L,
            List.of(preschool));
    when(snapshotStore.readJson(KEY_2024, SioCachedSnapshotDto.class))
        .thenReturn(Optional.of(cached));

    SioFileFetchResult result =
        client.fetch("przedszkola-2024-25", SchoolYear.YEAR_2024_2025, ENDPOINT);

    assertThat(result.krakowPreschools()).containsExactly(preschool);
    assertThat(result.totalRows()).isEqualTo(10);
    verifyNoInteractions(httpClient, metadataJsonParser, xlsxStreamParser);
    verify(snapshotStore, never()).writeJson(any(), any());
  }

  @Test
  void shouldNotCacheWhenDownloadedSizeDoesNotMatchMetadata() {
    Preschool preschool = samplePreschool();
    SioResourceMetadataDto metadata =
        new SioResourceMetadataDto(
            new Data(
                "65015",
                new Attributes(
                    "Przedszkola",
                    "https://api.dane.gov.pl/media/sio-2024.xlsx",
                    null,
                    999L,
                    "xlsx",
                    "2024-12-31")));

    when(snapshotStore.readJson(KEY_2024, SioCachedSnapshotDto.class)).thenReturn(Optional.empty());
    when(httpClient.fetchText(
            "przedszkola-2024-25", URI.create("https://api.dane.gov.pl/1.4/resources/65015")))
        .thenReturn("{}");
    when(metadataJsonParser.parseResponse("przedszkola-2024-25", "{}")).thenReturn(metadata);
    when(httpClient.fetchBytes(
            "przedszkola-2024-25", URI.create("https://api.dane.gov.pl/media/sio-2024.xlsx")))
        .thenReturn(new byte[] {1, 2, 3, 4});
    when(xlsxStreamParser.parse(
            eq("przedszkola-2024-25"), eq(SchoolYear.YEAR_2024_2025), any(InputStream.class)))
        .thenReturn(new ParsedXlsxStream(List.of(preschool), 10));

    client.fetch("przedszkola-2024-25", SchoolYear.YEAR_2024_2025, ENDPOINT);

    verify(snapshotStore, never()).writeJson(any(), any());
  }

  @Test
  void shouldThrowIncompleteDataExceptionWhenMetadataHasNoFileUrl() {
    SnapshotKey key2025 = new SnapshotKey("sio", "przedszkola", "2025-26", "json");
    when(snapshotStore.readJson(key2025, SioCachedSnapshotDto.class)).thenReturn(Optional.empty());
    when(httpClient.fetchText(
            "przedszkola", URI.create("https://api.dane.gov.pl/1.4/resources/65015")))
        .thenReturn("{}");
    when(metadataJsonParser.parseResponse("przedszkola", "{}"))
        .thenReturn(
            new SioResourceMetadataDto(
                new Data("65015", new Attributes(null, null, null, null, null, null))));

    assertThatThrownBy(() -> client.fetch("przedszkola", SchoolYear.YEAR_2025_2026, ENDPOINT))
        .isInstanceOf(IncompleteDataException.class);
    verify(snapshotStore, never()).writeJson(any(), any());
  }

  private static Preschool samplePreschool() {
    return new Preschool(
        "1001",
        "Przedszkole Testowe",
        new Address("ul. Długa", StreetPrefix.ULICA, "Długa", "5", null, "31-147"),
        "Przedszkole",
        "ogólnodostępna",
        "publiczna",
        Map.of());
  }
}
