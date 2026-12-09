package dev.safekrakow.summary;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedKidsClub;
import dev.safekrakow.locator.model.LocatedNursery;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocatedPreschool;
import dev.safekrakow.summary.allocation.ParkAreaAllocationStrategy;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.ImportSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ImportSummaryService {

  private final ParkAreaAllocationStrategy parkAreaAllocationStrategy;
  private final UnlocatedSummaryBuilder unlocatedSummaryBuilder;
  private final ImportReconciliationChecker reconciliationChecker;

  public ImportSummary summarize(ImportedDataset imported, LocatedDataset located) {
    Map<Integer, DistrictAccumulator> byDistrict = initAccumulators(located.districtBoundaries());

    accumulateFacilities(located, byDistrict);

    int snapshotYear = resolveLatestResidentYear(located.residents());
    int[] unlocatedChildren = accumulateResidents(located.residents(), snapshotYear, byDistrict);

    List<DistrictSummary> districts =
        byDistrict.values().stream().map(DistrictAccumulator::toSummary).toList();
    UnlocatedSummary unlocated =
        unlocatedSummaryBuilder.build(located.report(), unlocatedChildren[0], unlocatedChildren[1]);

    int uniqueLocatedParks = located.parks().size();
    List<TotalsCheck> checks =
        reconciliationChecker.check(
            imported, districts, unlocated, uniqueLocatedParks, snapshotYear);

    return new ImportSummary(snapshotYear, districts, unlocated, uniqueLocatedParks, checks);
  }

  private Map<Integer, DistrictAccumulator> initAccumulators(List<DistrictBoundary> boundaries) {
    Map<Integer, DistrictAccumulator> byDistrict = new LinkedHashMap<>();
    boundaries.stream()
        .sorted(Comparator.comparingInt(DistrictBoundary::id))
        .forEach(d -> byDistrict.put(d.id(), new DistrictAccumulator(d)));
    return byDistrict;
  }

  private void accumulateFacilities(
      LocatedDataset located, Map<Integer, DistrictAccumulator> byDistrict) {
    accumulatePreschools(located.preschools(), byDistrict);
    accumulateNurseries(located.nurseries(), byDistrict);
    accumulateKidsClubs(located.kidsClubs(), byDistrict);
    accumulateParks(located.parks(), byDistrict);
  }

  private static void accumulatePreschools(
      List<LocatedPreschool> preschools, Map<Integer, DistrictAccumulator> byDistrict) {
    for (LocatedPreschool preschool : preschools) {
      DistrictAccumulator acc = byDistrict.get(preschool.district().id());
      if (acc != null) {
        acc.preschoolsCount++;
      }
    }
  }

  private static void accumulateNurseries(
      List<LocatedNursery> nurseries, Map<Integer, DistrictAccumulator> byDistrict) {
    for (LocatedNursery nursery : nurseries) {
      DistrictAccumulator acc = byDistrict.get(nursery.district().id());
      if (acc != null) {
        acc.nurseriesCount++;
        acc.nurseryAndClubPlaces += nursery.capacity();
      }
    }
  }

  private static void accumulateKidsClubs(
      List<LocatedKidsClub> clubs, Map<Integer, DistrictAccumulator> byDistrict) {
    for (LocatedKidsClub club : clubs) {
      DistrictAccumulator acc = byDistrict.get(club.district().id());
      if (acc != null) {
        acc.kidsClubsCount++;
        acc.nurseryAndClubPlaces += club.capacity();
      }
    }
  }

  private void accumulateParks(
      List<LocatedPark> parks, Map<Integer, DistrictAccumulator> byDistrict) {
    for (LocatedPark park : parks) {
      Map<Integer, Double> allocatedAreas = parkAreaAllocationStrategy.allocate(park);
      allocatedAreas.forEach((districtId, areaShare) -> {
        DistrictAccumulator acc = byDistrict.get(districtId);
        if (acc != null) {
          acc.parksCount++;
          acc.parksAreaHa += areaShare;
        }
      });
    }
  }

  private int[] accumulateResidents(
      List<ResidentRecord> residents,
      int snapshotYear,
      Map<Integer, DistrictAccumulator> byDistrict) {
    int[] unlocated = new int[2];
    for (ResidentRecord resident : residents) {
      if (resident.snapshotYear() == snapshotYear) {
        classifyResident(resident, snapshotYear, byDistrict, unlocated);
      }
    }
    return unlocated;
  }

  private static void classifyResident(
      ResidentRecord resident,
      int snapshotYear,
      Map<Integer, DistrictAccumulator> byDistrict,
      int[] unlocated) {
    int age = snapshotYear - resident.birthYear();
    DistrictAccumulator acc = byDistrict.get(resident.districtNumber());
    if (age >= 0 && age <= 2) {
      addChildCount(acc, true, resident.count(), unlocated);
    } else if (age >= 3 && age <= 6) {
      addChildCount(acc, false, resident.count(), unlocated);
    }
  }

  private static void addChildCount(
      DistrictAccumulator acc, boolean underThree, int count, int[] unlocated) {
    if (acc == null) {
      unlocated[underThree ? 0 : 1] += count;
    } else if (underThree) {
      acc.childrenAge0To2 += count;
    } else {
      acc.childrenAge3To6 += count;
    }
  }

  private static int resolveLatestResidentYear(List<ResidentRecord> residents) {
    return residents.stream().mapToInt(ResidentRecord::snapshotYear).max().orElse(0);
  }

  private static final class DistrictAccumulator {
    private final DistrictBoundary district;
    private int preschoolsCount;
    private int nurseriesCount;
    private int kidsClubsCount;
    private int nurseryAndClubPlaces;
    private int parksCount;
    private double parksAreaHa;
    private int childrenAge0To2;
    private int childrenAge3To6;

    private DistrictAccumulator(DistrictBoundary district) {
      this.district = district;
    }

    private DistrictSummary toSummary() {
      return new DistrictSummary(
          district.id(),
          district.romanNumber(),
          district.name(),
          preschoolsCount,
          nurseriesCount,
          kidsClubsCount,
          nurseryAndClubPlaces,
          parksCount,
          parksAreaHa,
          childrenAge0To2,
          childrenAge3To6);
    }
  }
}
