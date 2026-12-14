package dev.safekrakow.importer.loader;

import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.KrakowCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.parser.krakow.KrakowJsonParser;
import java.util.List;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class KrakowTableLoader {

  private final KrakowOpenDataClient client;
  private final KrakowJsonParser jsonParser;
  private final CompletenessValidator<KrakowCompletenessCheck> completenessValidator;

  public <D, T> List<T> loadTable(
      String tableSourceName,
      KrakowTableEndpoint endpoint,
      TypeReference<KrakowApiResponseDto<D>> responseType,
      Function<D, T> mapper) {
    KrakowOpenDataPayload payload = client.fetch(tableSourceName, endpoint);

    KrakowApiResponseDto<D> dataResponse =
        jsonParser.parseDataResponse(tableSourceName, payload.dataJson(), responseType);
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        jsonParser.parseMetadataResponse(tableSourceName, payload.metadataJson());

    completenessValidator.validate(
        new KrakowCompletenessCheck(
            tableSourceName, payload.expectedObjectName(), dataResponse, metadataResponse));

    return dataResponse.value().stream().map(mapper).toList();
  }
}
