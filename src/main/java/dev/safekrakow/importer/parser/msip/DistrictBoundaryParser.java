package dev.safekrakow.importer.parser.msip;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.importer.dto.msip.MsipDistrictAttributesDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictFeatureDto;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.parser.DataParser;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DistrictBoundaryParser
    implements DataParser<MsipDistrictFeatureDto, DistrictBoundary> {

  @Override
  public DistrictBoundary parse(MsipDistrictFeatureDto feature) {
    if (feature == null || feature.attributes() == null) {
      throw new DataParsingException("District feature is missing 'attributes'");
    }
    if (feature.geometry() == null || feature.geometry().rings() == null) {
      throw new DataParsingException("District feature is missing 'geometry.rings'");
    }

    MsipDistrictAttributesDto attrs = feature.attributes();
    if (attrs.id() == null || attrs.id() <= 0) {
      throw new DataParsingException("Invalid 'id_dzielni' value '%s'".formatted(attrs.id()));
    }
    if (attrs.romanNumber() == null || attrs.romanNumber().isBlank()) {
      throw new DataParsingException(
          "District %d is missing required 'nr_dzielni' field".formatted(attrs.id()));
    }
    if (attrs.name() == null || attrs.name().isBlank()) {
      throw new DataParsingException(
          "District %d is missing required 'nazwa' field".formatted(attrs.id()));
    }

    List<List<Point2D>> rings =
        feature.geometry().rings().stream().map(ring -> parseRing(ring, attrs.id())).toList();

    return new DistrictBoundary(attrs.id(), attrs.romanNumber().trim(), attrs.name().trim(), rings);
  }

  private List<Point2D> parseRing(List<List<Double>> rawRing, int districtId) {
    if (rawRing == null || rawRing.isEmpty()) {
      throw new DataParsingException("Empty polygon ring for district %d".formatted(districtId));
    }
    return rawRing.stream().map(point -> parsePoint(point, districtId)).toList();
  }

  private Point2D parsePoint(List<Double> coords, int districtId) {
    if (coords == null || coords.size() < 2) {
      throw new DataParsingException(
          "Invalid coordinate pair in district %d".formatted(districtId));
    }
    Double x = coords.get(0);
    Double y = coords.get(1);
    if (x == null || y == null || !Double.isFinite(x) || !Double.isFinite(y)) {
      throw new DataParsingException(
          "Non-finite coordinate [%s, %s] in district %d".formatted(x, y, districtId));
    }
    return new Point2D(x, y);
  }
}
