package dev.safekrakow.locator.locators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocatedKidsClub;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class KidsClubLocatorTest {

  private final DistrictBoundary stareMiasto =
      new DistrictBoundary(
          1,
          "I",
          "Stare Miasto",
          List.of(
              List.of(
                  new Point2D(560000, 240000),
                  new Point2D(570000, 240000),
                  new Point2D(570000, 250000),
                  new Point2D(560000, 250000))));

  @Test
  void shouldLocateMatchingClubsAndReportSkippedOnes() {
    Address validAddress = new Address("ul. Floriańska", "Floriańska", "10", null, "31-021");
    Address outsideAddress = new Address("ul. Daleka", "Daleka", "1", null, "31-000");
    Address notFoundAddress = new Address("ul. Widmo", "Widmo", "5", null, "31-000");
    Address errorAddress = new Address("ul. Awaria", "Awaria", "2", null, "31-000");
    Address incompleteAddress = new Address("ul. BezNumeru", "BezNumeru", null, null, "31-000");

    Map<Address, GeocodingResult> responses =
        Map.of(
            validAddress, new GeocodingResult.Found(new Point2D(565000, 245000), 1.0),
            outsideAddress, new GeocodingResult.Found(new Point2D(999999, 999999), 1.0),
            notFoundAddress, new GeocodingResult.NotFound("No match"),
            errorAddress, new GeocodingResult.Error("Timeout"));

    AddressGeocoder stubGeocoder =
        address -> responses.getOrDefault(address, new GeocodingResult.NotFound("Unexpected"));
    KidsClubLocator locator =
        new KidsClubLocator(
            new AddressDistrictResolver(stubGeocoder, new DistrictPolygonLocator()));

    KidsClub validClub = new KidsClub("Klub Centrum", validAddress, 25);
    KidsClub outsideClub = new KidsClub("Klub Poza", outsideAddress, 15);
    KidsClub notFoundClub = new KidsClub("Klub Widmo", notFoundAddress, 20);
    KidsClub errorClub = new KidsClub("Klub Awaria", errorAddress, 18);
    KidsClub incompleteClub = new KidsClub("Klub Bez Numeru", incompleteAddress, 12);

    LocationReport<LocatedKidsClub, KidsClub> report =
        locator.locate(
            List.of(validClub, outsideClub, notFoundClub, errorClub, incompleteClub),
            List.of(stareMiasto));

    assertThat(report.totalCount()).isEqualTo(5);
    assertThat(report.locatedCount()).isEqualTo(1);
    assertThat(report.unlocatedCount()).isEqualTo(4);

    assertThat(report.located())
        .containsExactly(new LocatedKidsClub("Klub Centrum", stareMiasto, 25));

    assertThat(report.unlocated())
        .extracting(u -> u.item().name(), u -> u.reason())
        .containsExactly(
            tuple("Klub Poza", LocationFailureReason.DISTRICT_NOT_FOUND),
            tuple("Klub Widmo", LocationFailureReason.GEOCODING_NOT_FOUND),
            tuple("Klub Awaria", LocationFailureReason.GEOCODING_ERROR),
            tuple("Klub Bez Numeru", LocationFailureReason.INCOMPLETE_ADDRESS));

    assertThat(report.unlocated().getFirst().coordinates()).isEqualTo(new Point2D(999999, 999999));
  }

  @Test
  void shouldLocateSingleClub() {
    Address address = new Address("ul. Floriańska", "Floriańska", "10", null, "31-021");
    AddressGeocoder stubGeocoder =
        ignored -> new GeocodingResult.Found(new Point2D(565000, 245000), 1.0);
    KidsClubLocator locator =
        new KidsClubLocator(
            new AddressDistrictResolver(stubGeocoder, new DistrictPolygonLocator()));

    Optional<LocatedKidsClub> result =
        locator.locate(new KidsClub("Klub Centrum", address, 25), List.of(stareMiasto));

    assertThat(result).contains(new LocatedKidsClub("Klub Centrum", stareMiasto, 25));
  }
}
