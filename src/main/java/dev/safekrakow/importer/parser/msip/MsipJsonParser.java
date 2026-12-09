package dev.safekrakow.importer.parser.msip;

import dev.safekrakow.importer.dto.msip.MsipDistrictsResponseDto;
import dev.safekrakow.importer.exception.DataParsingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class MsipJsonParser {

  private final JsonMapper jsonMapper;

  public MsipDistrictsResponseDto parseResponse(String sourceName, String json) {
    try {
      return jsonMapper.readValue(json, MsipDistrictsResponseDto.class);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse MSIP JSON for source '%s'".formatted(sourceName), ex);
    }
  }
}
