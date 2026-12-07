package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.KidsClub;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.KrakowOpenDataCompletenessValidator;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.parser.KrakowOpenDataParser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class KidsClubLoader implements DataLoader<KidsClub> {

  private static final String SOURCE_NAME = "kluby-dzieciece";
  private static final TypeReference<KrakowApiResponseDto<KidsClubDto>> RESPONSE_TYPE =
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
  public List<KidsClub> load() {
    KrakowOpenDataPayload payload = client.fetch(SOURCE_NAME, properties.kidsClubs());

    KrakowApiResponseDto<KidsClubDto> dataResponse =
        parser.parseDataResponse(SOURCE_NAME, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        parser.parseMetadataResponse(SOURCE_NAME, payload.metadataJson());

    completenessValidator.validate(
        SOURCE_NAME, payload.expectedObjectName(), dataResponse, metadataResponse);

    return dataResponse.value().stream().map(parser::toKidsClub).toList();
  }
}
