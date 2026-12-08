package dev.safekrakow.locator.locators;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.NurseryType;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocatedNursery;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NurseryLocatorTest {

  private final DistrictBoundary krowodrza =
      new DistrictBoundary(
          5,
          "V",
          "Krowodrza",
          List.of(
              List.of(
                  new Point2D(560000, 240000),
                  new Point2D(570000, 240000),
                  new Point2D(570000, 250000),
                  new Point2D(560000, 250000))));

  @Test
  void shouldLocateNurseriesAndReportUnlocated() {
    Address okAddress = new Address("ul. Mazowiecka", "Mazowiecka", "20", null, "30-019");
    Address missingAddress = new Address("ul. Nieznana", "Nieznana", "1", null, "30-000");

    Map<Address, GeocodingResult> responses =
        Map.of(
            okAddress, new GeocodingResult.Found(new Point2D(565000, 245000), 1.0),
            missingAddress, new GeocodingResult.NotFound("Not found"));

    AddressGeocoder geocoder =
        addr -> responses.getOrDefault(addr, new GeocodingResult.NotFound("Unexpected"));
    NurseryLocator locator =
        new NurseryLocator(new AddressDistrictResolver(geocoder, new DistrictPolygonLocator()));

    Nursery okNursery = new Nursery("Żłobek nr 1", okAddress, 80, NurseryType.MUNICIPAL);
    Nursery skippedNursery = new Nursery("Żłobek Widmo", missingAddress, 30, NurseryType.PRIVATE);

    LocationReport<LocatedNursery, Nursery> report =
        locator.locate(List.of(okNursery, skippedNursery), List.of(krowodrza));

    assertThat(report.located())
        .containsExactly(new LocatedNursery("Żłobek nr 1", krowodrza, 80, NurseryType.MUNICIPAL));
    assertThat(report.unlocated()).hasSize(1);
    assertThat(report.unlocated().getFirst().item()).isEqualTo(skippedNursery);
    assertThat(report.unlocated().getFirst().reason())
        .isEqualTo(LocationFailureReason.GEOCODING_NOT_FOUND);
  }
}
