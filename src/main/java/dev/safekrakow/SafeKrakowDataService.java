package dev.safekrakow;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.importer.DataImportFacade;
import dev.safekrakow.locator.DataLocatorFacade;
import dev.safekrakow.locator.model.LocatedDataset;
import jakarta.annotation.PostConstruct;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SafeKrakowDataService {
  private final DataImportFacade dataImportFacade;
  private final DataLocatorFacade dataLocatorFacade;
  private final AtomicReference<LocatedDataset> currentDataset = new AtomicReference<>();

  @PostConstruct
  public LocatedDataset allData() {
    log.info("Hi! Starting to work on all data");
    ImportedDataset imported = dataImportFacade.importAll();
    LocatedDataset located = dataLocatorFacade.locateAll(imported);
    currentDataset.set(located);
    return located;
  }

  public Optional<LocatedDataset> getCurrentDataset() {
    return Optional.ofNullable(currentDataset.get());
  }
}
