package dev.safekrakow.summary;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImportReconciliationCheckerTest {

  private final ImportReconciliationChecker checker = new ImportReconciliationChecker();

  @Test
  void shouldPassAllReconciliationChecksWhenLocatedAndUnlocatedMatchImported() {
    Address addr = new Address("ul. Testowa", StreetPrefix.ULICA, "Testowa", "1", null, "31-000");
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());

    ImportedDataset imported =
        new ImportedDataset(
            List.of(new KidsClub("Klub 1", addr, 20)),
            List.of(
                new Nursery("Żłobek 1", addr, 50, NurseryType.MUNICIPAL),
                new Nursery("Żłobek 2", addr, 30, NurseryType.PRIVATE)),
            List.of(
                new Park("Planty", "Park", "I", 21.0, ParkCategory.CITY),
                new Park("Widmo", "Park", "?", 4.0, ParkCategory.POCKET)),
            List.of(
                new ResidentRecord(2024, 1, "Stare Miasto", Gender.FEMALE, 2024, 999),
                new ResidentRecord(2025, 1, "Stare Miasto", Gender.FEMALE, 2024, 10),
                new ResidentRecord(2025, 1, "Stare Miasto", Gender.MALE, 2020, 15),
                new ResidentRecord(2025, 99, "Nieznana", Gender.MALE, 2021, 3)),
            List.of(d1),
            List.of(new Preschool("100", "P1", addr, "Przedszkole", "", "publiczna", Map.of())));

    List<DistrictSummary> districts =
        List.of(new DistrictSummary(1, "I", "Stare Miasto", 1, 1, 1, 70, 1, 21.0, 10, 15));
    UnlocatedSummary unlocated = new UnlocatedSummary(0, 1, 0, 30, 1, 4.0, 0, 3, List.of());

    List<TotalsCheck> checks = checker.check(imported, districts, unlocated, 1, 2025);

    assertThat(checks).hasSize(8);
    assertThat(checks).allMatch(TotalsCheck::matches);
  }

  @Test
  void shouldFlagMismatchWhenImportedRecordIsMissingFromLocatedAndUnlocated() {
    Address addr = new Address("ul. Testowa", StreetPrefix.ULICA, "Testowa", "1", null, "31-000");
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());

    ImportedDataset imported =
        new ImportedDataset(
            List.of(new KidsClub("Klub 1", addr, 20)),
            List.of(),
            List.of(),
            List.of(),
            List.of(d1),
            List.of());
    List<DistrictSummary> districts =
        List.of(new DistrictSummary(1, "I", "Stare Miasto", 0, 0, 0, 0, 0, 0.0, 0, 0));
    UnlocatedSummary unlocated = new UnlocatedSummary(0, 0, 0, 0, 0, 0.0, 0, 0, List.of());

    List<TotalsCheck> checks = checker.check(imported, districts, unlocated, 0, 2025);

    assertThat(checks).anyMatch(check -> !check.matches());
  }
}
