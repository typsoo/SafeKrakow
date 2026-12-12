package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.KrakowCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.krakow.KrakowJsonParser;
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
  private final KrakowJsonParser jsonParser;
  private final DataParser<KidsClubDto, KidsClub> kidsClubParser;
  private final CompletenessValidator<KrakowCompletenessCheck> completenessValidator;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<KidsClub> load() {
    KrakowOpenDataPayload payload = client.fetch(SOURCE_NAME, properties.kidsClubs());

    KrakowApiResponseDto<KidsClubDto> dataResponse =
        jsonParser.parseDataResponse(SOURCE_NAME, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        jsonParser.parseMetadataResponse(SOURCE_NAME, payload.metadataJson());

    completenessValidator.validate(
        new KrakowCompletenessCheck(
            SOURCE_NAME, payload.expectedObjectName(), dataResponse, metadataResponse));

    return dataResponse.value().stream().map(kidsClubParser::parse).toList();
  }
}
