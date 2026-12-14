package dev.safekrakow.importer.loader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.KrakowOpenDataPayload;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.KrakowCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.parser.krakow.KrakowJsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.type.TypeReference;

@ExtendWith(MockitoExtension.class)
class KrakowTableLoaderTest {

  private static final TypeReference<KrakowApiResponseDto<String>> RESPONSE_TYPE =
      new TypeReference<>() {};

  @Mock private KrakowOpenDataClient client;
  @Mock private KrakowJsonParser jsonParser;
  @Mock private CompletenessValidator<KrakowCompletenessCheck> completenessValidator;

  @InjectMocks private KrakowTableLoader tableLoader;

  @Test
  void shouldFetchParseValidateAndMapKrakowTable() {
    KrakowTableEndpoint endpoint =
        new KrakowTableEndpoint(
            "https://api.um.krakow.pl/test/v1", "items", "Items_Table", "2025-12-31");
    KrakowOpenDataPayload payload =
        new KrakowOpenDataPayload("items", "Items_Table", "{\"value\":[\"a\",\"b\"]}", "{}");
    KrakowApiResponseDto<String> dataResponse = new KrakowApiResponseDto<>(List.of("a", "b"));
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse =
        new KrakowApiResponseDto<>(List.of(new MetadataEntryDto("Items_Table", 2L)));

    when(client.fetch("items", endpoint)).thenReturn(payload);
    when(jsonParser.parseDataResponse("items", payload.dataJson(), RESPONSE_TYPE))
        .thenReturn(dataResponse);
    when(jsonParser.parseMetadataResponse("items", payload.metadataJson()))
        .thenReturn(metadataResponse);

    List<String> result =
        tableLoader.loadTable("items", endpoint, RESPONSE_TYPE, String::toUpperCase);

    assertThat(result).containsExactly("A", "B");
    verify(completenessValidator)
        .validate(
            new KrakowCompletenessCheck("items", "Items_Table", dataResponse, metadataResponse));
  }
}
