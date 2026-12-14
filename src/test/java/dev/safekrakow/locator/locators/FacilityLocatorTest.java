package dev.safekrakow.locator.locators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.AddressGeocoder;
import dev.safekrakow.locator.geocoding.GeocodingResult;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.spatial.DistrictPolygonLocator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FacilityLocatorTest {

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
  void shouldLocateAllFacilityTypesAndReportSkippedOnes() {
    // given
    Address validAddress =
        new Address("ul. Floriańska", StreetPrefix.ULICA, "Floriańska", "10", null, "31-021");
    Address outsideAddress =
        new Address("ul. Daleka", StreetPrefix.ULICA, "Daleka", "1", null, "31-000");
    Address notFoundAddress =
        new Address("ul. Widmo", StreetPrefix.ULICA, "Widmo", "5", null, "31-000");
    Address errorAddress =
        new Address("ul. Awaria", StreetPrefix.ULICA, "Awaria", "2", null, "31-000");
    Address incompleteAddress =
        new Address("ul. BezNumeru", StreetPrefix.ULICA, "BezNumeru", null, null, "31-000");

    Map<Address, GeocodingResult> responses =
        Map.of(
            validAddress, new GeocodingResult.Found(new Point2D(565000, 245000), 1.0),
            outsideAddress, new GeocodingResult.Found(new Point2D(999999, 999999), 1.0),
            notFoundAddress, new GeocodingResult.NotFound("No match"),
            errorAddress, new GeocodingResult.Error("Timeout"));

    AddressGeocoder stubGeocoder =
        address -> responses.getOrDefault(address, new GeocodingResult.NotFound("Unexpected"));
    FacilityLocator locator = new FacilityLocator(stubGeocoder, new DistrictPolygonLocator());

    Map<SchoolYear, PreschoolYearStats> stats =
        Map.of(SchoolYear.YEAR_2024_2025, new PreschoolYearStats(100, 4, 92, Map.of(3, 25, 4, 30)));

    KidsClub validClub = new KidsClub("Klub Centrum", validAddress, 25);
    Nursery validNursery = new Nursery("Żłobek nr 1", validAddress, 60, NurseryType.MUNICIPAL);
    Preschool validPreschool =
        new Preschool(
            "12345",
            "Przedszkole Samorządowe nr 10",
            validAddress,
            "Przedszkole",
            "ogólnodostępna",
            "publiczna",
            stats);

    KidsClub outsideClub = new KidsClub("Klub Poza", outsideAddress, 15);
    Nursery notFoundNursery = new Nursery("Żłobek Widmo", notFoundAddress, 40, NurseryType.PRIVATE);
    Preschool errorPreschool =
        new Preschool(
            "67890",
            "Przedszkole Awaria",
            errorAddress,
            "Przedszkole",
            "ogólnodostępna",
            "niepubliczna",
            Map.of());
    KidsClub incompleteClub = new KidsClub("Klub Bez Numeru", incompleteAddress, 12);

    List<Facility> facilities =
        List.of(
            validClub,
            validNursery,
            validPreschool,
            outsideClub,
            notFoundNursery,
            errorPreschool,
            incompleteClub);

    // when
    LocationReport<LocatedFacility<Facility>, Facility> report =
        locator.locate(facilities, List.of(stareMiasto));

    // then
    assertThat(report.totalCount()).isEqualTo(7);
    assertThat(report.locatedCount()).isEqualTo(3);
    assertThat(report.unlocatedCount()).isEqualTo(4);

    assertThat(report.located())
        .containsExactly(
            new LocatedFacility<>(validClub, stareMiasto),
            new LocatedFacility<>(validNursery, stareMiasto),
            new LocatedFacility<>(validPreschool, stareMiasto));

    Preschool locatedPreschool = (Preschool) report.located().get(2).facility();
    assertThat(locatedPreschool.yearlyStats()).isEqualTo(stats);

    assertThat(report.unlocated())
        .extracting(u -> u.item().name(), u -> u.reason())
        .containsExactly(
            tuple("Klub Poza", LocationFailureReason.DISTRICT_NOT_FOUND),
            tuple("Żłobek Widmo", LocationFailureReason.GEOCODING_NOT_FOUND),
            tuple("Przedszkole Awaria", LocationFailureReason.GEOCODING_ERROR),
            tuple("Klub Bez Numeru", LocationFailureReason.INCOMPLETE_ADDRESS));

    assertThat(report.unlocated().getFirst().coordinates()).isEqualTo(new Point2D(999999, 999999));
  }

  @Test
  void shouldLocateSingleFacilityAndHandleEmptyOrNullInputs() {
    // given
    Address address =
        new Address("ul. Floriańska", StreetPrefix.ULICA, "Floriańska", "10", null, "31-021");
    AddressGeocoder stubGeocoder =
        ignored -> new GeocodingResult.Found(new Point2D(565000, 245000), 1.0);
    FacilityLocator locator = new FacilityLocator(stubGeocoder, new DistrictPolygonLocator());
    KidsClub club = new KidsClub("Klub Centrum", address, 25);

    // when
    Optional<LocatedFacility<Facility>> singleResult = locator.locate(club, List.of(stareMiasto));
    Optional<LocatedFacility<Facility>> nullResult =
        locator.locate((Facility) null, List.of(stareMiasto));
    LocationReport<LocatedFacility<Facility>, Facility> emptyReport =
        locator.locate(List.of(), List.of(stareMiasto));
    LocationReport<LocatedFacility<Facility>, Facility> nullListReport =
        locator.locate((List<Facility>) null, null);

    // then
    assertThat(singleResult).contains(new LocatedFacility<>(club, stareMiasto));
    assertThat(nullResult).isEmpty();
    assertThat(emptyReport.totalCount()).isZero();
    assertThat(nullListReport.totalCount()).isZero();
  }
}
