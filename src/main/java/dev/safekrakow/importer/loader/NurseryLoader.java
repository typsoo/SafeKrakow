package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.Nursery;
import dev.safekrakow.domain.model.NurseryType;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.KrakowOpenDataCompletenessValidator;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.parser.KrakowOpenDataParser;
import java.util.ArrayList;
import java.util.List;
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
  private final KrakowOpenDataParser parser;
  private final KrakowOpenDataCompletenessValidator completenessValidator;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<Nursery> load() {
    List<Nursery> nurseries = new ArrayList<>();
    nurseries.addAll(
        loadTable("zlobki-samorzadowe", properties.municipalNurseries(), NurseryType.MUNICIPAL));
    nurseries.addAll(
        loadTable("zlobki-prywatne", properties.privateNurseries(), NurseryType.PRIVATE));
    nurseries.addAll(
        loadTable(
            "zlobki-zlecenie-gmk", properties.commissionedNurseries(), NurseryType.COMMISSIONED));
    return List.copyOf(nurseries);
  }

  private List<Nursery> loadTable(
      String tableSourceName, KrakowTableEndpoint endpoint, NurseryType type) {
    KrakowOpenDataPayload payload = client.fetch(tableSourceName, endpoint);

    KrakowApiResponseDto<NurseryDto> dataResponse =
        parser.parseDataResponse(tableSourceName, payload.dataJson(), RESPONSE_TYPE);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        parser.parseMetadataResponse(tableSourceName, payload.metadataJson());

    completenessValidator.validate(
        tableSourceName, payload.expectedObjectName(), dataResponse, metadataResponse);

    return dataResponse.value().stream().map(dto -> parser.toNursery(dto, type)).toList();
  }
}
