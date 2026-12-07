package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.Park;
import dev.safekrakow.domain.model.ParkCategory;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.KrakowOpenDataCompletenessValidator;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.ParkDto;
import dev.safekrakow.importer.parser.KrakowOpenDataParser;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class ParkLoader implements DataLoader<Park> {

  private static final String SOURCE_NAME = "parki";
  private static final TypeReference<KrakowApiResponseDto<ParkDto>> RESPONSE_TYPE =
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
  public List<Park> load() {
    List<Park> parks = new ArrayList<>();
    parks.addAll(loadTable("parki-miejskie", properties.cityParks(), ParkCategory.CITY));
    parks.addAll(loadTable("parki-kieszonkowe", properties.pocketParks(), ParkCategory.POCKET));
    return List.copyOf(parks);
  }

  private List<Park> loadTable(
      String tableSourceName, KrakowTableEndpoint endpoint, ParkCategory category) {
    KrakowOpenDataPayload payload = client.fetch(tableSourceName, endpoint);

    KrakowApiResponseDto<ParkDto> dataResponse =
        parser.parseDataResponse(tableSourceName, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        parser.parseMetadataResponse(tableSourceName, payload.metadataJson());

    completenessValidator.validate(
        tableSourceName, payload.expectedObjectName(), dataResponse, metadataResponse);

    return dataResponse.value().stream().map(dto -> parser.toPark(dto, category)).toList();
  }
}
