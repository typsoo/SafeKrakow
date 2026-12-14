package dev.safekrakow.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.summary.allocation.ParkAreaAllocationStrategy;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.ImportSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ImportSummaryServiceTest {

  @Mock private ParkAreaAllocationStrategy parkAreaAllocationStrategy;
  @Mock private UnlocatedSummaryBuilder unlocatedSummaryBuilder;
  @Mock private ImportReconciliationChecker reconciliationChecker;

  @InjectMocks private ImportSummaryService service;

  @Test
  void shouldAggregatePerDistrictAndDelegateUnlocatedAndReconciliation() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    DistrictBoundary d2 = new DistrictBoundary(2, "II", "Grzegórzki", List.of());
    Address addr = new Address("ul. Testowa", StreetPrefix.ULICA, "Testowa", "1", null, "31-000");

    Preschool preschool =
        new Preschool("100", "Przedszkole 1", addr, "Przedszkole", "", "publiczna", Map.of());
    Nursery nursery = new Nursery("Żłobek 1", addr, 50, NurseryType.MUNICIPAL);
    KidsClub kidsClub = new KidsClub("Klub 1", addr, 20);
    LocatedPark planty = new LocatedPark("Planty", "Park", List.of(d1), 21.0, ParkCategory.CITY);
    LocatedPark bulwary =
        new LocatedPark("Bulwary", "Park", List.of(d1, d2), 10.0, ParkCategory.CITY);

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

    DatasetLocationReport locationReport = new DatasetLocationReport(List.of(), List.of());
    ImportedDataset imported =
        new ImportedDataset(
            List.of(kidsClub),
            List.of(nursery),
            List.of(),
            residents,
            List.of(d2, d1),
            List.of(preschool));
    LocatedDataset located =
        new LocatedDataset(
            List.of(
                new LocatedFacility<>(kidsClub, d1),
                new LocatedFacility<>(nursery, d1),
                new LocatedFacility<>(preschool, d1)),
            List.of(planty, bulwary),
            residents,
            List.of(d2, d1),
            locationReport);

    UnlocatedSummary expectedUnlocated = new UnlocatedSummary(0, 0, 0, 0, 0, 0.0, 0, 3, List.of());
    List<TotalsCheck> expectedChecks = List.of(new TotalsCheck("Przedszkola", 1, 0, 1, true));

    when(parkAreaAllocationStrategy.allocate(planty)).thenReturn(Map.of(1, 21.0));
    when(parkAreaAllocationStrategy.allocate(bulwary)).thenReturn(Map.of(1, 5.0, 2, 5.0));
    when(unlocatedSummaryBuilder.build(locationReport, new ChildrenAgeCounts(0, 3)))
        .thenReturn(expectedUnlocated);
    when(reconciliationChecker.check(
            eq(imported), anyList(), eq(expectedUnlocated), eq(2), eq(2025)))
        .thenReturn(expectedChecks);

    ImportSummary summary = service.summarize(imported, located);

    assertThat(summary.residentsSnapshotYear()).isEqualTo(2025);
    assertThat(summary.uniqueLocatedParks()).isEqualTo(2);
    assertThat(summary.unlocated()).isEqualTo(expectedUnlocated);
    assertThat(summary.reconciliationChecks()).isEqualTo(expectedChecks);
    assertThat(summary.isReconciled()).isTrue();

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

    verify(unlocatedSummaryBuilder).build(locationReport, new ChildrenAgeCounts(0, 3));
    verify(reconciliationChecker).check(imported, summary.districts(), expectedUnlocated, 2, 2025);
  }
}
