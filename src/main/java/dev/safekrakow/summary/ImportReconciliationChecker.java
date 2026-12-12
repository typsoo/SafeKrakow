package dev.safekrakow.summary;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ImportReconciliationChecker {

  public List<TotalsCheck> check(
      ImportedDataset imported,
      List<DistrictSummary> districts,
      UnlocatedSummary unlocated,
      int uniqueLocatedParks,
      int snapshotYear) {
    int locatedPreschools = districts.stream().mapToInt(DistrictSummary::preschoolsCount).sum();
    int locatedNurseries = districts.stream().mapToInt(DistrictSummary::nurseriesCount).sum();
    int locatedClubs = districts.stream().mapToInt(DistrictSummary::kidsClubsCount).sum();
    int locatedPlaces = districts.stream().mapToInt(DistrictSummary::nurseryAndClubPlaces).sum();
    double locatedParksArea = districts.stream().mapToDouble(DistrictSummary::parksAreaHa).sum();
    int locatedChildren0To2 = districts.stream().mapToInt(DistrictSummary::childrenAge0To2).sum();
    int locatedChildren3To6 = districts.stream().mapToInt(DistrictSummary::childrenAge3To6).sum();

    int importedPlaces =
        imported.nurseries().stream().mapToInt(Nursery::capacity).sum()
            + imported.kidsClubs().stream().mapToInt(KidsClub::capacity).sum();
    double importedParksArea = imported.parks().stream().mapToDouble(Park::areaHa).sum();
    int importedChildren0To2 = countImportedChildren(imported.residents(), snapshotYear, 0, 2);
    int importedChildren3To6 = countImportedChildren(imported.residents(), snapshotYear, 3, 6);

    return List.of(
        new TotalsCheck(
            "Przedszkola",
            locatedPreschools,
            unlocated.preschoolsCount(),
            imported.preschools().size(),
            true),
        new TotalsCheck(
            "Żłobki",
            locatedNurseries,
            unlocated.nurseriesCount(),
            imported.nurseries().size(),
            true),
        new TotalsCheck(
            "Kluby dziecięce",
            locatedClubs,
            unlocated.kidsClubsCount(),
            imported.kidsClubs().size(),
            true),
        new TotalsCheck(
            "Miejsca (żłobki + kluby)",
            locatedPlaces,
            unlocated.nurseryAndClubPlaces(),
            importedPlaces,
            true),
        new TotalsCheck(
            "Parki (unikalne)",
            uniqueLocatedParks,
            unlocated.parksCount(),
            imported.parks().size(),
            true),
        new TotalsCheck(
            "Powierzchnia parków (ha)",
            locatedParksArea,
            unlocated.parksAreaHa(),
            importedParksArea,
            false),
        new TotalsCheck(
            "Dzieci 0-2 (" + snapshotYear + ")",
            locatedChildren0To2,
            unlocated.childrenAge0To2(),
            importedChildren0To2,
            true),
        new TotalsCheck(
            "Dzieci 3-6 (" + snapshotYear + ")",
            locatedChildren3To6,
            unlocated.childrenAge3To6(),
            importedChildren3To6,
            true));
  }

  private static int countImportedChildren(
      List<ResidentRecord> residents, int snapshotYear, int minAge, int maxAge) {
    return residents.stream()
        .filter(r -> r.snapshotYear() == snapshotYear)
        .filter(r -> {
          int age = snapshotYear - r.birthYear();
          return age >= minAge && age <= maxAge;
        })
        .mapToInt(ResidentRecord::count)
        .sum();
  }
}
