package dev.safekrakow;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.importer.DataImportFacade;
import dev.safekrakow.locator.DataLocatorFacade;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.summary.ImportSummaryService;
import dev.safekrakow.summary.model.ImportSummary;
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
  private final ImportSummaryService importSummaryService;
  private final AtomicReference<LocatedDataset> currentDataset = new AtomicReference<>();
  private final AtomicReference<ImportSummary> currentSummary = new AtomicReference<>();

  public record PipelineResult(
      ImportedDataset imported, LocatedDataset located, ImportSummary summary) {}

  public LocatedDataset allData() {
    return runImportAndSummarize().located();
  }

  public PipelineResult runImportAndSummarize() {
    log.info("Starting data import, district location, and summary pipeline");
    ImportedDataset imported = dataImportFacade.importAll();
    LocatedDataset located = dataLocatorFacade.locateAll(imported);
    ImportSummary summary = importSummaryService.summarize(imported, located);
    currentDataset.set(located);
    currentSummary.set(summary);
    return new PipelineResult(imported, located, summary);
  }

  public Optional<LocatedDataset> getCurrentDataset() {
    return Optional.ofNullable(currentDataset.get());
  }

  public Optional<ImportSummary> getCurrentSummary() {
    return Optional.ofNullable(currentSummary.get());
  }
}
