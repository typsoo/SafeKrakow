package dev.safekrakow.locator.spatial;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DistrictPolygonLocatorTest {

  private final DistrictPolygonLocator locator = new DistrictPolygonLocator();

  private final DistrictBoundary districtA =
      new DistrictBoundary(
          1,
          "I",
          "Stare Miasto",
          List.of(
              List.of(
                  new Point2D(0, 0),
                  new Point2D(10, 0),
                  new Point2D(10, 10),
                  new Point2D(0, 10),
                  new Point2D(0, 0))));

  private final DistrictBoundary districtWithHole =
      new DistrictBoundary(
          2,
          "II",
          "Grzegórzki",
          List.of(
              List.of(
                  new Point2D(20, 0), new Point2D(30, 0), new Point2D(30, 10), new Point2D(20, 10)),
              List.of(
                  new Point2D(23, 3), new Point2D(27, 3), new Point2D(27, 7), new Point2D(23, 7))));

  @Test
  void shouldFindDistrictForPointInsidePolygon() {
    Optional<DistrictBoundary> result =
        locator.findDistrict(new Point2D(5, 5), List.of(districtA, districtWithHole));

    assertThat(result).contains(districtA);
  }

  @Test
  void shouldFindDistrictForPointOnBoundaryEdge() {
    Optional<DistrictBoundary> result =
        locator.findDistrict(new Point2D(10, 5), List.of(districtA));

    assertThat(result).contains(districtA);
  }

  @Test
  void shouldReturnEmptyForPointOutsideAllDistricts() {
    Optional<DistrictBoundary> result =
        locator.findDistrict(new Point2D(15, 5), List.of(districtA, districtWithHole));

    assertThat(result).isEmpty();
  }

  @Test
  void shouldExcludePointInsidePolygonHole() {
    assertThat(locator.findDistrict(new Point2D(21, 5), List.of(districtWithHole)))
        .contains(districtWithHole);
    assertThat(locator.findDistrict(new Point2D(25, 5), List.of(districtWithHole))).isEmpty();
  }

  @Test
  void shouldReturnEmptyForInvalidInputs() {
    assertThat(locator.findDistrict(null, List.of(districtA))).isEmpty();
    assertThat(locator.findDistrict(new Point2D(Double.NaN, 5), List.of(districtA))).isEmpty();
    assertThat(locator.findDistrict(new Point2D(5, 5), null)).isEmpty();
  }
}
