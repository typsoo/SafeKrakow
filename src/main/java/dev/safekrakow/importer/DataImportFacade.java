package dev.safekrakow.importer;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.importer.loader.DataLoader;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataImportFacade {

  private final DataLoader<KidsClub> kidsClubLoader;
  private final DataLoader<Nursery> nurseryLoader;
  private final DataLoader<Park> parkLoader;
  private final DataLoader<ResidentRecord> residentLoader;
  private final DataLoader<DistrictBoundary> districtBoundaryLoader;
  private final DataLoader<Preschool> preschoolLoader;

  public ImportedDataset importAll() {
    log.info("Starting full import of all datasets");

    List<KidsClub> kidsClubs = kidsClubLoader.load();
    List<Nursery> nurseries = nurseryLoader.load();
    List<Park> parks = parkLoader.load();
    List<ResidentRecord> residents = residentLoader.load();
    List<DistrictBoundary> districtBoundaries = districtBoundaryLoader.load();
    List<Preschool> preschools = preschoolLoader.load();

    log.info(
        "Completed full import: kidsClubs={}, nurseries={}, parks={}, residents={}, "
            + "districtBoundaries={}, preschools={}",
        kidsClubs.size(),
        nurseries.size(),
        parks.size(),
        residents.size(),
        districtBoundaries.size(),
        preschools.size());

    return new ImportedDataset(
        kidsClubs, nurseries, parks, residents, districtBoundaries, preschools);
  }
}
