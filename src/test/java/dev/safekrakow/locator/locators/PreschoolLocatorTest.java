package dev.safekrakow.locator.locators;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.domain.model.sio.PreschoolYearStats;
import dev.safekrakow.domain.model.sio.SchoolYear;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocatedPreschool;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PreschoolLocatorTest {

  private final DistrictBoundary nowaHuta =
      new DistrictBoundary(
          18,
          "XVIII",
          "Nowa Huta",
          List.of(
              List.of(
                  new Point2D(570000, 240000),
                  new Point2D(580000, 240000),
                  new Point2D(580000, 250000),
                  new Point2D(570000, 250000))));

  @Test
  void shouldLocatePreschoolsAndPreserveYearlyStats() {
    Address okAddress = new Address("os. Słoneczne", "Słoneczne", "1", null, "31-956");
    Address outsideAddress = new Address("ul. Poza", "Poza", "2", null, "31-000");

    Map<Address, GeocodingResult> responses =
        Map.of(
            okAddress, new GeocodingResult.Found(new Point2D(574375.1, 246016.75), 1.0),
            outsideAddress, new GeocodingResult.Found(new Point2D(100000, 100000), 1.0));

    AddressGeocoder geocoder =
        addr -> responses.getOrDefault(addr, new GeocodingResult.NotFound("Unexpected"));
    PreschoolLocator locator =
        new PreschoolLocator(new AddressDistrictResolver(geocoder, new DistrictPolygonLocator()));

    Map<SchoolYear, PreschoolYearStats> stats =
        Map.of(SchoolYear.YEAR_2024_2025, new PreschoolYearStats(100, 4, 92, Map.of(3, 25, 4, 30)));

    Preschool okPreschool =
        new Preschool(
            "12345",
            "Przedszkole Samorządowe nr 10",
            okAddress,
            "Przedszkole",
            "ogólnodostępna",
            "publiczna",
            stats);
    Preschool outsidePreschool =
        new Preschool(
            "67890",
            "Przedszkole Poza",
            outsideAddress,
            "Przedszkole",
            "ogólnodostępna",
            "niepubliczna",
            Map.of());

    LocationReport<LocatedPreschool, Preschool> report =
        locator.locate(List.of(okPreschool, outsidePreschool), List.of(nowaHuta));

    assertThat(report.located())
        .containsExactly(
            new LocatedPreschool(
                "12345",
                "Przedszkole Samorządowe nr 10",
                nowaHuta,
                "Przedszkole",
                "ogólnodostępna",
                "publiczna",
                stats));
    assertThat(report.unlocated()).hasSize(1);
    assertThat(report.unlocated().getFirst().item()).isEqualTo(outsidePreschool);
    assertThat(report.unlocated().getFirst().reason())
        .isEqualTo(LocationFailureReason.DISTRICT_NOT_FOUND);
  }
}
