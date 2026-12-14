package dev.safekrakow.locator;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.locators.Locator;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DataLocatorFacadeTest {

  private final DistrictBoundary stareMiasto =
      new DistrictBoundary(1, "I", "Stare Miasto", List.of());

  @Test
  void shouldLocateAllDatasetsAndAggregateUnlocatedReport() {
    Address address =
        new Address("ul. Floriańska", StreetPrefix.ULICA, "Floriańska", "10", null, "31-021");
    KidsClub club = new KidsClub("Klub 1", address, 20);
    Nursery nursery = new Nursery("Żłobek 1", address, 50, NurseryType.MUNICIPAL);
    Park park = new Park("Planty", "Park", "I", 21.0, ParkCategory.CITY);
    Preschool preschool =
        new Preschool("100", "Przedszkole 1", address, "Przedszkole", "", "publiczna", Map.of());
    ResidentRecord resident = new ResidentRecord(2025, 1, "Stare Miasto", Gender.FEMALE, 2022, 120);

    LocatedFacility<Facility> locatedClub = new LocatedFacility<>(club, stareMiasto);
    LocatedFacility<Facility> locatedNursery = new LocatedFacility<>(nursery, stareMiasto);
    LocatedPark locatedPark =
        new LocatedPark("Planty", "Park", List.of(stareMiasto), 21.0, ParkCategory.CITY);
    UnlocatedItem<Facility> skippedPreschool =
        new UnlocatedItem<>(preschool, null, LocationFailureReason.GEOCODING_NOT_FOUND, "No match");

    Locator<Facility, LocatedFacility<Facility>> facilityLocator =
        stubLocator(
            new LocationReport<>(List.of(locatedClub, locatedNursery), List.of(skippedPreschool)));
    Locator<Park, LocatedPark> parkLocator =
        stubLocator(new LocationReport<>(List.of(locatedPark), List.of()));

    DataLocatorFacade facade = new DataLocatorFacade(facilityLocator, parkLocator);

    ImportedDataset imported =
        new ImportedDataset(
            List.of(club),
            List.of(nursery),
            List.of(park),
            List.of(resident),
            List.of(stareMiasto),
            List.of(preschool));

    LocatedDataset result = facade.locateAll(imported);

    assertThat(result.facilities()).containsExactly(locatedClub, locatedNursery);
    assertThat(result.kidsClubs()).containsExactly(new LocatedFacility<>(club, stareMiasto));
    assertThat(result.nurseries()).containsExactly(new LocatedFacility<>(nursery, stareMiasto));
    assertThat(result.parks()).containsExactly(locatedPark);
    assertThat(result.residents()).containsExactly(resident);
    assertThat(result.districtBoundaries()).containsExactly(stareMiasto);
    assertThat(result.preschools()).isEmpty();
    assertThat(result.report().totalUnlocatedCount()).isEqualTo(1);
    assertThat(result.report().unlocatedFacilities()).containsExactly(skippedPreschool);
  }

  @Test
  void shouldReturnEmptyDatasetWhenInputIsNull() {
    DataLocatorFacade facade =
        new DataLocatorFacade(
            stubLocator(new LocationReport<>(List.of(), List.of())),
            stubLocator(new LocationReport<>(List.of(), List.of())));

    LocatedDataset result = facade.locateAll(null);

    assertThat(result.facilities()).isEmpty();
    assertThat(result.kidsClubs()).isEmpty();
    assertThat(result.report().totalUnlocatedCount()).isZero();
  }

  private static <S, L> Locator<S, L> stubLocator(LocationReport<L, S> report) {
    return new Locator<>() {
      @Override
      public Optional<L> locate(S item, List<DistrictBoundary> districts) {
        return report.located().stream().findFirst();
      }

      @Override
      public LocationReport<L, S> locate(List<S> items, List<DistrictBoundary> districts) {
        return report;
      }
    };
  }
}
