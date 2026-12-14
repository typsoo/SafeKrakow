package dev.safekrakow.importer.parser.sio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.exception.DataParsingException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SioMetadataJsonParserTest {

  private final SioMetadataJsonParser parser =
      new SioMetadataJsonParser(JsonMapper.builder().build());

  @Test
  void shouldParseFileUrlAndExpectedFileSize() {
    String json =
        """
        {
          "data": {
            "id": "65015",
            "attributes": {
              "file_url": " https://api.dane.gov.pl/media/sio.xlsx ",
              "file_size": 12345
            }
          }
        }
        """;

    SioResourceMetadataDto dto = parser.parseResponse("przedszkola", json);

    assertThat(dto.resolvedFileUrl()).isEqualTo("https://api.dane.gov.pl/media/sio.xlsx");
    assertThat(dto.expectedFileBytes()).isEqualTo(12345L);
  }

  @Test
  void shouldFallBackToDownloadUrlWhenFileUrlIsBlank() {
    String json =
        """
        {
          "data": {
            "id": "65015",
            "attributes": {
              "file_url": " ",
              "download_url": "https://api.dane.gov.pl/download/sio.xlsx",
              "file_size": 0
            }
          }
        }
        """;

    SioResourceMetadataDto dto = parser.parseResponse("przedszkola", json);

    assertThat(dto.resolvedFileUrl()).isEqualTo("https://api.dane.gov.pl/download/sio.xlsx");
    assertThat(dto.expectedFileBytes()).isNull();
  }

  @Test
  void shouldThrowDataParsingExceptionOnMalformedJson() {
    assertThatThrownBy(() -> parser.parseResponse("przedszkola", "{invalid"))
        .isInstanceOf(DataParsingException.class);
  }
}
