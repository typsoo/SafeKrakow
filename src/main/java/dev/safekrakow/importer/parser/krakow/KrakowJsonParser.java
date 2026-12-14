package dev.safekrakow.importer.parser.krakow;

import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.exception.DataParsingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class KrakowJsonParser {

  private static final TypeReference<KrakowApiResponseDto<MetadataEntryDto>> METADATA_TYPE =
      new TypeReference<>() {};

  private final JsonMapper jsonMapper;

  public <T> KrakowApiResponseDto<T> parseDataResponse(
      String sourceName, String json, TypeReference<KrakowApiResponseDto<T>> typeReference) {
    try {
      return jsonMapper.readValue(json, typeReference);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse data JSON for source '%s'".formatted(sourceName), ex);
    }
  }

  public KrakowApiResponseDto<MetadataEntryDto> parseMetadataResponse(
      String sourceName, String json) {
    try {
      return jsonMapper.readValue(json, METADATA_TYPE);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse metadata JSON for source '%s'".formatted(sourceName), ex);
    }
  }
}
