package dev.safekrakow.importer.parser.msip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.importer.dto.msip.MsipDistrictAttributesDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictFeatureDto;
import dev.safekrakow.importer.dto.msip.MsipGeometryDto;
import dev.safekrakow.importer.exception.DataParsingException;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class DistrictBoundaryParserTest {

  private final DistrictBoundaryParser parser = new DistrictBoundaryParser();
  private final MsipJsonParser jsonParser = new MsipJsonParser(JsonMapper.builder().build());

  @Test
  void shouldParseValidDistrictFeature() {
    MsipDistrictFeatureDto feature =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, " I ", " Stare Miasto "),
            new MsipGeometryDto(List.of(List.of(List.of(10.0, 20.0), List.of(30.0, 40.0)))));

    DistrictBoundary district = parser.parse(feature);

    assertThat(district.id()).isEqualTo(1);
    assertThat(district.romanNumber()).isEqualTo("I");
    assertThat(district.name()).isEqualTo("Stare Miasto");
    assertThat(district.rings())
        .containsExactly(List.of(new Point2D(10.0, 20.0), new Point2D(30.0, 40.0)));
  }

  @Test
  void shouldRejectInvalidDistrictFeaturesAndCorruptJson() {
    MsipGeometryDto validGeometry = new MsipGeometryDto(List.of(List.of(List.of(1.0, 2.0))));

    MsipDistrictFeatureDto nullGeometry =
        new MsipDistrictFeatureDto(new MsipDistrictAttributesDto(1, "I", "Stare Miasto"), null);
    MsipDistrictFeatureDto invalidId =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(0, "I", "Stare Miasto"), validGeometry);
    MsipDistrictFeatureDto blankRoman =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, " ", "Stare Miasto"), validGeometry);
    MsipDistrictFeatureDto blankName =
        new MsipDistrictFeatureDto(new MsipDistrictAttributesDto(1, "I", " "), validGeometry);
    MsipDistrictFeatureDto emptyRing =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, "I", "Stare Miasto"),
            new MsipGeometryDto(List.of(List.of())));
    MsipDistrictFeatureDto shortCoord =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, "I", "Stare Miasto"),
            new MsipGeometryDto(List.of(List.of(List.of(1.0)))));
    MsipDistrictFeatureDto nanCoord =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, "I", "Stare Miasto"),
            new MsipGeometryDto(List.of(List.of(List.of(Double.NaN, 2.0)))));

    assertThatThrownBy(() -> parser.parse(null)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(nullGeometry)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(invalidId)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(blankRoman)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(blankName)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(emptyRing)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(shortCoord)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parser.parse(nanCoord)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> jsonParser.parseResponse("dzielnice", "{bad-json"))
        .isInstanceOf(DataParsingException.class);
  }
}
