package dev.safekrakow.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.summary.allocation.EqualParkAreaAllocationStrategy;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.ImportSummary;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImportSummaryServiceTest {

  private final ImportSummaryService service =
      new ImportSummaryService(
          new EqualParkAreaAllocationStrategy(),
          new UnlocatedSummaryBuilder(),
          new ImportReconciliationChecker());

  @Test
  void shouldSummarizeDistrictsAndSplitMultiDistrictParks() {
    ImportSummary summary = buildSampleSummary();

    assertThat(summary.residentsSnapshotYear()).isEqualTo(2025);
    assertThat(summary.isReconciled()).isTrue();
    assertThat(summary.uniqueLocatedParks()).isEqualTo(2);
    assertThat(summary.districts()).hasSize(2);

    DistrictSummary s1 = summary.districts().get(0);
    assertThat(s1.districtId()).isEqualTo(1);
    assertThat(s1.preschoolsCount()).isEqualTo(1);
    assertThat(s1.nurseriesCount()).isEqualTo(1);
    assertThat(s1.kidsClubsCount()).isEqualTo(1);
    assertThat(s1.nurseryAndClubPlaces()).isEqualTo(70);
    assertThat(s1.parksCount()).isEqualTo(2);
    assertThat(s1.parksAreaHa()).isCloseTo(26.0, within(1e-6));
    assertThat(s1.childrenAge0To2()).isEqualTo(25);
    assertThat(s1.childrenAge3To6()).isEqualTo(45);

    DistrictSummary s2 = summary.districts().get(1);
    assertThat(s2.districtId()).isEqualTo(2);
    assertThat(s2.preschoolsCount()).isZero();
    assertThat(s2.parksCount()).isEqualTo(1);
    assertThat(s2.parksAreaHa()).isCloseTo(5.0, within(1e-6));
    assertThat(s2.childrenAge0To2()).isEqualTo(12);
    assertThat(s2.childrenAge3To6()).isZero();
  }

  @Test
  void shouldAggregateUnlocatedRecordsAndTotals() {
    ImportSummary summary = buildSampleSummary();
    UnlocatedSummary u = summary.unlocated();

    assertThat(summary.isReconciled()).isTrue();
    assertThat(u.preschoolsCount()).isEqualTo(1);
    assertThat(u.nurseriesCount()).isEqualTo(1);
    assertThat(u.kidsClubsCount()).isZero();
    assertThat(u.nurseryAndClubPlaces()).isEqualTo(30);
    assertThat(u.parksCount()).isEqualTo(1);
    assertThat(u.parksAreaHa()).isCloseTo(4.0, within(1e-6));
    assertThat(u.childrenAge0To2()).isZero();
    assertThat(u.childrenAge3To6()).isEqualTo(3);
    assertThat(u.totalFacilityRecords()).isEqualTo(3);
    assertThat(u.entries()).hasSize(3);
  }

  @Test
  void shouldDetectReconciliationMismatchWhenImportedAndLocatedDiffer() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    Address addr = new Address("ul. Testowa", "Testowa", "1", null, "31-000");
    KidsClub club = new KidsClub("Klub 1", addr, 20);

    ImportedDataset imported =
        new ImportedDataset(List.of(club), List.of(), List.of(), List.of(), List.of(d1), List.of());
    LocatedDataset located =
        new LocatedDataset(
            List.of(),
            List.of(),
            List.of(),
            List.of(d1),
            new DatasetLocationReport(List.of(), List.of()));

    ImportSummary summary = service.summarize(imported, located);

    assertThat(summary.isReconciled()).isFalse();
  }

  @Test
  void shouldIncludeUnlocatedKidsClubInUnlocatedSummary() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    Address addr = new Address("ul. Testowa", "Testowa", "1", null, "31-000");
    KidsClub unlocatedClub = new KidsClub("Klub Zgubiony", addr, 15);

    ImportedDataset imported =
        new ImportedDataset(
            List.of(unlocatedClub), List.of(), List.of(), List.of(), List.of(d1), List.of());
    DatasetLocationReport report =
        new DatasetLocationReport(
            List.of(
                new UnlocatedItem<>(
                    unlocatedClub, null, LocationFailureReason.GEOCODING_ERROR, "Timeout")),
            List.of());
    LocatedDataset located =
        new LocatedDataset(List.of(), List.of(), List.of(), List.of(d1), report);

    ImportSummary summary = service.summarize(imported, located);

    assertThat(summary.isReconciled()).isTrue();
    assertThat(summary.unlocated().kidsClubsCount()).isEqualTo(1);
    assertThat(summary.unlocated().nurseryAndClubPlaces()).isEqualTo(15);
    assertThat(summary.unlocated().entries()).hasSize(1);
    assertThat(summary.unlocated().entries().getFirst().category()).isEqualTo("Klub dziecięcy");
  }

  private ImportSummary buildSampleSummary() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    DistrictBoundary d2 = new DistrictBoundary(2, "II", "Grzegórzki", List.of());
    Address addr = new Address("ul. Testowa", "Testowa", "1", null, "31-000");

    Preschool p1 =
        new Preschool("100", "Przedszkole 1", addr, "Przedszkole", "", "publiczna", Map.of());
    Preschool pUnlocated =
        new Preschool(
            "101", "Przedszkole Zgubione", addr, "Przedszkole", "", "publiczna", Map.of());
    Nursery n1 = new Nursery("Żłobek 1", addr, 50, NurseryType.MUNICIPAL);
    Nursery nUnlocated = new Nursery("Żłobek Zgubiony", addr, 30, NurseryType.PRIVATE);
    KidsClub c1 = new KidsClub("Klub 1", addr, 20);
    Park parkSingle = new Park("Planty", "Park", "I", 21.0, ParkCategory.CITY);
    Park parkShared = new Park("Bulwary", "Park", "I, II", 10.0, ParkCategory.CITY);
    Park parkUnlocated = new Park("Park Widmo", "Park", "Nieznana", 4.0, ParkCategory.POCKET);

    List<ResidentRecord> residents =
        List.of(
            new ResidentRecord(2024, 1, "Stare Miasto", Gender.FEMALE, 2024, 999),
            new ResidentRecord(2025, 1, "Stare Miasto", Gender.FEMALE, 2025, 10),
            new ResidentRecord(2025, 1, "Stare Miasto", Gender.MALE, 2023, 15),
            new ResidentRecord(2025, 1, "Stare Miasto", Gender.FEMALE, 2022, 20),
            new ResidentRecord(2025, 1, "Stare Miasto", Gender.MALE, 2019, 25),
            new ResidentRecord(2025, 1, "Stare Miasto", Gender.MALE, 2018, 50),
            new ResidentRecord(2025, 2, "Grzegórzki", Gender.FEMALE, 2024, 12),
            new ResidentRecord(2025, 99, "Nieznana", Gender.MALE, 2021, 3));

    ImportedDataset imported =
        new ImportedDataset(
            List.of(c1),
            List.of(n1, nUnlocated),
            List.of(parkSingle, parkShared, parkUnlocated),
            residents,
            List.of(d2, d1),
            List.of(p1, pUnlocated));

    DatasetLocationReport locationReport =
        new DatasetLocationReport(
            List.of(
                new UnlocatedItem<>(
                    pUnlocated, null, LocationFailureReason.INCOMPLETE_ADDRESS, "Missing street"),
                new UnlocatedItem<>(
                    nUnlocated, null, LocationFailureReason.GEOCODING_NOT_FOUND, "No match")),
            List.of(
                new UnlocatedItem<>(
                    parkUnlocated, null, LocationFailureReason.DISTRICT_NOT_FOUND, "Unknown")));

    LocatedDataset located =
        new LocatedDataset(
            List.of(
                new LocatedFacility<>(c1, d1),
                new LocatedFacility<>(n1, d1),
                new LocatedFacility<>(p1, d1)),
            List.of(
                new LocatedPark("Planty", "Park", List.of(d1), 21.0, ParkCategory.CITY),
                new LocatedPark("Bulwary", "Park", List.of(d1, d2), 10.0, ParkCategory.CITY)),
            residents,
            List.of(d2, d1),
            locationReport);

    return service.summarize(imported, located);
  }
}
