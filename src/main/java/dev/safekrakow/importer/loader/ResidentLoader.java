package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.ResidentRecord;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.KrakowOpenDataCompletenessValidator;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.ResidentDto;
import dev.safekrakow.importer.parser.KrakowOpenDataParser;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class ResidentLoader implements DataLoader<ResidentRecord> {

  private static final String SOURCE_NAME = "mieszkancy";
  private static final TypeReference<KrakowApiResponseDto<ResidentDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowOpenDataClient client;
  private final KrakowOpenDataParser parser;
  private final KrakowOpenDataCompletenessValidator completenessValidator;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<ResidentRecord> load() {
    return Stream.of(
            loadSnapshot("mieszkancy-2023", properties.residents2023(), 2023),
            loadSnapshot("mieszkancy-2024", properties.residents2024(), 2024),
            loadSnapshot("mieszkancy-2025", properties.residents2025(), 2025))
        .flatMap(List::stream)
        .toList();
  }

  private List<ResidentRecord> loadSnapshot(
      String tableSourceName, KrakowTableEndpoint endpoint, int snapshotYear) {
    KrakowOpenDataPayload payload = client.fetch(tableSourceName, endpoint);

    KrakowApiResponseDto<ResidentDto> dataResponse =
        parser.parseDataResponse(tableSourceName, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        parser.parseMetadataResponse(tableSourceName, payload.metadataJson());

    completenessValidator.validate(
        tableSourceName, payload.expectedObjectName(), dataResponse, metadataResponse);

    return dataResponse.value().stream()
        .map(dto -> parser.toResidentRecord(dto, snapshotYear))
        .toList();
  }
}
