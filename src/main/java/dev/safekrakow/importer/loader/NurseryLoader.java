package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.KrakowCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.krakow.KrakowJsonParser;
import dev.safekrakow.importer.parser.krakow.NurseryParser;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class NurseryLoader implements DataLoader<Nursery> {

  private static final String SOURCE_NAME = "zlobki";
  private static final TypeReference<KrakowApiResponseDto<NurseryDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowOpenDataClient client;
  private final KrakowJsonParser jsonParser;
  private final DataParser<NurseryParser.Input, Nursery> nurseryParser;
  private final CompletenessValidator<KrakowCompletenessCheck> completenessValidator;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<Nursery> load() {
    return Stream.of(
            loadTable("zlobki-samorzadowe", properties.municipalNurseries(), NurseryType.MUNICIPAL),
            loadTable("zlobki-prywatne", properties.privateNurseries(), NurseryType.PRIVATE),
            loadTable(
                "zlobki-zlecenie-gmk",
                properties.commissionedNurseries(),
                NurseryType.COMMISSIONED))
        .flatMap(List::stream)
        .toList();
  }

  private List<Nursery> loadTable(
      String tableSourceName, KrakowTableEndpoint endpoint, NurseryType type) {
    KrakowOpenDataPayload payload = client.fetch(tableSourceName, endpoint);

    KrakowApiResponseDto<NurseryDto> dataResponse =
        jsonParser.parseDataResponse(tableSourceName, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        jsonParser.parseMetadataResponse(tableSourceName, payload.metadataJson());

    completenessValidator.validate(
        new KrakowCompletenessCheck(
            tableSourceName, payload.expectedObjectName(), dataResponse, metadataResponse));

    return dataResponse.value().stream()
        .map(dto -> nurseryParser.parse(new NurseryParser.Input(dto, type)))
        .toList();
  }
}
