package dev.safekrakow.importer.client;

import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioCachedSnapshotDto;
import dev.safekrakow.importer.dto.sio.SioFileFetchResult;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.sio.SioMetadataJsonParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser.ParsedXlsxStream;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SioClient {

  private static final String STORAGE_CATEGORY = "sio";
  private static final String STORAGE_SOURCE = "przedszkola";

  private final ImportHttpClient httpClient;
  private final SioMetadataJsonParser metadataJsonParser;
  private final SioXlsxStreamParser xlsxStreamParser;
  private final SnapshotStore snapshotStore;

  public SioFileFetchResult fetch(
      String sourceName, SchoolYear schoolYear, SioResourceEndpoint endpoint) {
    SnapshotKey key = new SnapshotKey(STORAGE_CATEGORY, STORAGE_SOURCE, schoolYear.label(), "json");
    Optional<SioCachedSnapshotDto> cached = snapshotStore.readJson(key, SioCachedSnapshotDto.class);
    if (cached.isPresent()) {
      SioCachedSnapshotDto snapshot = cached.get();
      return new SioFileFetchResult(
          snapshot.krakowPreschools(),
          snapshot.totalRows(),
          snapshot.bytesRead(),
          snapshot.expectedMetadataBytes());
    }

    String metadataJson = httpClient.fetchText(sourceName, URI.create(endpoint.metadataUrl()));
    SioResourceMetadataDto metadata = metadataJsonParser.parseResponse(sourceName, metadataJson);

    String fileUrl = metadata.resolvedFileUrl();
    if (fileUrl == null) {
      throw new IncompleteDataException(
          sourceName, null, 0, "Missing file_url in dane.gov.pl resource metadata");
    }

    byte[] fileBytes = httpClient.fetchBytes(sourceName, URI.create(fileUrl));
    ParsedXlsxStream parsed =
        xlsxStreamParser.parse(sourceName, schoolYear, new ByteArrayInputStream(fileBytes));

    SioFileFetchResult result =
        new SioFileFetchResult(
            parsed.krakowPreschools(),
            parsed.totalRows(),
            fileBytes.length,
            metadata.expectedFileBytes());

    if (isCacheable(result)) {
      SioCachedSnapshotDto sanitizedSnapshot =
          new SioCachedSnapshotDto(
              sourceName,
              schoolYear.label(),
              result.totalRows(),
              result.bytesRead(),
              result.expectedMetadataBytes(),
              result.krakowPreschools());
      snapshotStore.writeJson(key, sanitizedSnapshot);
    }

    return result;
  }

  private static boolean isCacheable(SioFileFetchResult result) {
    boolean sizeMatches =
        result.expectedMetadataBytes() == null
            || result.expectedMetadataBytes() <= 0
            || result.bytesRead() == result.expectedMetadataBytes();
    return sizeMatches && result.totalRows() > 0 && !result.krakowPreschools().isEmpty();
  }
}
