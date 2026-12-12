package dev.safekrakow.locator;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.locators.Locator;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedFacility;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataLocatorFacade {

  private final Locator<Facility, LocatedFacility<Facility>> facilityLocator;
  private final Locator<Park, LocatedPark> parkLocator;

  public LocatedDataset locateAll(ImportedDataset dataset) {
    if (dataset == null) {
      return new LocatedDataset(List.of(), List.of(), List.of(), List.of(), null);
    }

    log.info("Starting district assignment for imported dataset");

    List<DistrictBoundary> districts = dataset.districtBoundaries();
    LocationReport<LocatedFacility<Facility>, Facility> facilities =
        facilityLocator.locate(dataset.allFacilities(), districts);
    LocationReport<LocatedPark, Park> parks = parkLocator.locate(dataset.parks(), districts);

    DatasetLocationReport report =
        new DatasetLocationReport(facilities.unlocated(), parks.unlocated());

    log.info(
        "Completed district assignment: facilities={}/{}, parks={}/{} (total skipped={})",
        facilities.locatedCount(),
        facilities.totalCount(),
        parks.locatedCount(),
        parks.totalCount(),
        report.totalUnlocatedCount());

    return new LocatedDataset(
        facilities.located(), parks.located(), dataset.residents(), districts, report);
  }
}
