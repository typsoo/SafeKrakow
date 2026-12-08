package dev.safekrakow.importer.client;

import dev.safekrakow.domain.model.sio.SchoolYear;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioFileFetchResult;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.sio.SioMetadataJsonParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser.ParsedXlsxStream;
import java.io.ByteArrayInputStream;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SioClient {

  private final ImportHttpClient httpClient;
  private final SioMetadataJsonParser metadataJsonParser;
  private final SioXlsxStreamParser xlsxStreamParser;

  public SioFileFetchResult fetch(
      String sourceName, SchoolYear schoolYear, SioResourceEndpoint endpoint) {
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

    return new SioFileFetchResult(
        parsed.krakowPreschools(),
        parsed.totalRows(),
        fileBytes.length,
        metadata.expectedFileBytes());
  }
}
