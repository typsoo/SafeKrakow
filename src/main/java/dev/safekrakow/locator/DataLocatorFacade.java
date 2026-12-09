package dev.safekrakow.locator;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.locator.locators.Locator;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.locator.model.LocatedKidsClub;
import dev.safekrakow.locator.model.LocatedNursery;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocatedPreschool;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataLocatorFacade {

  private final Locator<KidsClub, LocatedKidsClub> kidsClubLocator;
  private final Locator<Nursery, LocatedNursery> nurseryLocator;
  private final Locator<Park, LocatedPark> parkLocator;
  private final Locator<Preschool, LocatedPreschool> preschoolLocator;

  public LocatedDataset locateAll(ImportedDataset dataset) {
    if (dataset == null) {
      return new LocatedDataset(
          List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null);
    }

    log.info("Starting district assignment for imported dataset");

    List<DistrictBoundary> districts = dataset.districtBoundaries();
    LocationReport<LocatedKidsClub, KidsClub> kidsClubs =
        kidsClubLocator.locate(dataset.kidsClubs(), districts);
    LocationReport<LocatedNursery, Nursery> nurseries =
        nurseryLocator.locate(dataset.nurseries(), districts);
    LocationReport<LocatedPark, Park> parks = parkLocator.locate(dataset.parks(), districts);
    LocationReport<LocatedPreschool, Preschool> preschools =
        preschoolLocator.locate(dataset.preschools(), districts);

    DatasetLocationReport report =
        new DatasetLocationReport(
            kidsClubs.unlocated(),
            nurseries.unlocated(),
            parks.unlocated(),
            preschools.unlocated());

    log.info(
        "Completed district assignment: kidsClubs={}/{}, nurseries={}/{}, parks={}/{}, "
            + "preschools={}/{} (total skipped={})",
        kidsClubs.locatedCount(),
        kidsClubs.totalCount(),
        nurseries.locatedCount(),
        nurseries.totalCount(),
        parks.locatedCount(),
        parks.totalCount(),
        preschools.locatedCount(),
        preschools.totalCount(),
        report.totalUnlocatedCount());

    return new LocatedDataset(
        kidsClubs.located(),
        nurseries.located(),
        parks.located(),
        dataset.residents(),
        districts,
        preschools.located(),
        report);
  }
}
