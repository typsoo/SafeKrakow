package dev.safekrakow.locator;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.NurseryType;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.locator.locators.Locator;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedKidsClub;
import dev.safekrakow.locator.model.LocatedNursery;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocatedPreschool;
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
    Address address = new Address("ul. Floriańska", "Floriańska", "10", null, "31-021");
    KidsClub club = new KidsClub("Klub 1", address, 20);
    Nursery nursery = new Nursery("Żłobek 1", address, 50, NurseryType.MUNICIPAL);
    Park park = new Park("Planty", "Park", "I", 21.0, ParkCategory.CITY);
    Preschool preschool =
        new Preschool("100", "Przedszkole 1", address, "Przedszkole", "", "publiczna", Map.of());
    ResidentRecord resident = new ResidentRecord(2025, 1, "Stare Miasto", Gender.FEMALE, 2022, 120);

    LocatedKidsClub locatedClub = new LocatedKidsClub("Klub 1", stareMiasto, 20);
    LocatedNursery locatedNursery =
        new LocatedNursery("Żłobek 1", stareMiasto, 50, NurseryType.MUNICIPAL);
    LocatedPark locatedPark =
        new LocatedPark("Planty", "Park", List.of(stareMiasto), 21.0, ParkCategory.CITY);
    UnlocatedItem<Preschool> skippedPreschool =
        new UnlocatedItem<>(preschool, null, LocationFailureReason.GEOCODING_NOT_FOUND, "No match");

    Locator<KidsClub, LocatedKidsClub> clubLocator =
        stubLocator(new LocationReport<>(List.of(locatedClub), List.of()));
    Locator<Nursery, LocatedNursery> nurseryLocator =
        stubLocator(new LocationReport<>(List.of(locatedNursery), List.of()));
    Locator<Park, LocatedPark> parkLocator =
        stubLocator(new LocationReport<>(List.of(locatedPark), List.of()));
    Locator<Preschool, LocatedPreschool> preschoolLocator =
        stubLocator(new LocationReport<>(List.of(), List.of(skippedPreschool)));

    DataLocatorFacade facade =
        new DataLocatorFacade(clubLocator, nurseryLocator, parkLocator, preschoolLocator);

    ImportedDataset imported =
        new ImportedDataset(
            List.of(club),
            List.of(nursery),
            List.of(park),
            List.of(resident),
            List.of(stareMiasto),
            List.of(preschool));

    LocatedDataset result = facade.locateAll(imported);

    assertThat(result.kidsClubs()).containsExactly(locatedClub);
    assertThat(result.nurseries()).containsExactly(locatedNursery);
    assertThat(result.parks()).containsExactly(locatedPark);
    assertThat(result.residents()).containsExactly(resident);
    assertThat(result.districtBoundaries()).containsExactly(stareMiasto);
    assertThat(result.preschools()).isEmpty();
    assertThat(result.report().totalUnlocatedCount()).isEqualTo(1);
    assertThat(result.report().unlocatedPreschools()).containsExactly(skippedPreschool);
  }

  @Test
  void shouldReturnEmptyDatasetWhenInputIsNull() {
    DataLocatorFacade facade =
        new DataLocatorFacade(
            stubLocator(new LocationReport<>(List.of(), List.of())),
            stubLocator(new LocationReport<>(List.of(), List.of())),
            stubLocator(new LocationReport<>(List.of(), List.of())),
            stubLocator(new LocationReport<>(List.of(), List.of())));

    LocatedDataset result = facade.locateAll(null);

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
