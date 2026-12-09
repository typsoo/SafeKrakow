package dev.safekrakow.importer.parser.sio;

import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.exception.DataParsingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class SioMetadataJsonParser {

  private final JsonMapper jsonMapper;

  public SioResourceMetadataDto parseResponse(String sourceName, String json) {
    try {
      return jsonMapper.readValue(json, SioResourceMetadataDto.class);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse SIO metadata JSON for source '%s'".formatted(sourceName), ex);
    }
  }
}
