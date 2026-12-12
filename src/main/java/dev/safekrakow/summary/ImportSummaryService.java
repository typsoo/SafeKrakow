package dev.safekrakow.summary;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocatedPark;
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

    accumulateFacilities(located.facilities(), byDistrict);
    accumulateParks(located.parks(), byDistrict);

    int snapshotYear = resolveLatestResidentYear(located.residents());
    ChildrenAgeCounts unlocatedChildren =
        accumulateResidents(located.residents(), snapshotYear, byDistrict);

    List<DistrictSummary> districts =
        byDistrict.values().stream().map(DistrictAccumulator::toSummary).toList();
    UnlocatedSummary unlocated = unlocatedSummaryBuilder.build(located.report(), unlocatedChildren);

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

  private static void accumulateFacilities(
      List<LocatedFacility<Facility>> facilities, Map<Integer, DistrictAccumulator> byDistrict) {
    for (LocatedFacility<Facility> located : facilities) {
      DistrictAccumulator acc = byDistrict.get(located.district().id());
      if (acc != null) {
        acc.addFacility(located.facility());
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
          acc.addParkShare(areaShare);
        }
      });
    }
  }

  private ChildrenAgeCounts accumulateResidents(
      List<ResidentRecord> residents,
      int snapshotYear,
      Map<Integer, DistrictAccumulator> byDistrict) {
    ChildrenAgeCounts unlocated = ChildrenAgeCounts.EMPTY;
    for (ResidentRecord resident : residents) {
      if (resident.snapshotYear() == snapshotYear) {
        int age = snapshotYear - resident.birthYear();
        DistrictAccumulator acc = byDistrict.get(resident.districtNumber());
        if (acc != null) {
          acc.addChildren(age, resident.count());
        } else {
          unlocated = unlocated.add(age, resident.count());
        }
      }
    }
    return unlocated;
  }

  private static int resolveLatestResidentYear(List<ResidentRecord> residents) {
    return residents.stream().mapToInt(ResidentRecord::snapshotYear).max().orElse(0);
  }
}
