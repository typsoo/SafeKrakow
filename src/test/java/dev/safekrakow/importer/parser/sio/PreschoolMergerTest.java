package dev.safekrakow.importer.parser.sio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.importer.dto.sio.SioResourceMetadataDto;
import dev.safekrakow.importer.exception.DataParsingException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PreschoolMergerTest {

  private final PreschoolMerger merger = new PreschoolMerger();
  private final SioMetadataJsonParser metadataParser =
      new SioMetadataJsonParser(JsonMapper.builder().build());

  @Test
  void shouldMergePreschoolsByRspoAndKeepLatestYearMetadata() {
    Address oldAddr = new Address("ul. Stara", StreetPrefix.ULICA, "Stara", "1", null, "31-000");
    Address newAddr = new Address("ul. Nowa", StreetPrefix.ULICA, "Nowa", "2", null, "31-001");

    PreschoolYearStats stats2024 = new PreschoolYearStats(100, 4, 95, Map.of(3, 30, 4, 65));
    PreschoolYearStats stats2025 = new PreschoolYearStats(110, 5, 102, Map.of(3, 35, 4, 67));

    Preschool y2024 =
        new Preschool(
            "200",
            "Stara Nazwa",
            oldAddr,
            "Przedszkole",
            "",
            "publiczna",
            Map.of(SchoolYear.YEAR_2024_2025, stats2024));
    Preschool y2025 =
        new Preschool(
            "200",
            "Nowa Nazwa",
            newAddr,
            "Przedszkole",
            "",
            "publiczna",
            Map.of(SchoolYear.YEAR_2025_2026, stats2025));
    Preschool other =
        new Preschool(
            "100",
            "Inne Przedszkole",
            oldAddr,
            "Przedszkole",
            "",
            "niepubliczna",
            Map.of(SchoolYear.YEAR_2024_2025, stats2024));

    List<Preschool> merged = merger.merge(List.of(y2024, y2025, other));

    assertThat(merged).hasSize(2);
    assertThat(merged.get(0).rspo()).isEqualTo("100");
    assertThat(merged.get(1).rspo()).isEqualTo("200");
    assertThat(merged.get(1).name()).isEqualTo("Nowa Nazwa");
    assertThat(merged.get(1).address()).isEqualTo(newAddr);
    assertThat(merged.get(1).yearlyStats())
        .containsOnlyKeys(SchoolYear.YEAR_2024_2025, SchoolYear.YEAR_2025_2026);
  }

  @Test
  void shouldParseSioMetadataAndResolveUrlsAndSize() {
    String json =
        """
        {
          "data": {
            "id": "65015",
            "attributes": {
              "title": "Test",
              "file_url": " ",
              "download_url": "https://example.org/file.xlsx",
              "file_size": 2048,
              "format": "xlsx",
              "data_date": "2024-09-30"
            }
          }
        }
        """;

    SioResourceMetadataDto dto = metadataParser.parseResponse("przedszkola", json);

    assertThat(dto.resolvedFileUrl()).isEqualTo("https://example.org/file.xlsx");
    assertThat(dto.expectedFileBytes()).isEqualTo(2048L);

    SioResourceMetadataDto empty = new SioResourceMetadataDto(null);
    assertThat(empty.resolvedFileUrl()).isNull();
    assertThat(empty.expectedFileBytes()).isNull();

    assertThatThrownBy(() -> metadataParser.parseResponse("przedszkola", "{bad"))
        .isInstanceOf(DataParsingException.class);
  }
}
