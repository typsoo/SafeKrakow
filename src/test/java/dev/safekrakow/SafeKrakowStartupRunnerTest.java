package dev.safekrakow;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.importer.DataImportFacade;
import dev.safekrakow.locator.DataLocatorFacade;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocatedDataset;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.StorageProperties;
import dev.safekrakow.summary.ImportReconciliationChecker;
import dev.safekrakow.summary.ImportSummaryService;
import dev.safekrakow.summary.UnlocatedSummaryBuilder;
import dev.safekrakow.summary.allocation.EqualParkAreaAllocationStrategy;
import dev.safekrakow.summary.formatter.MarkdownSummaryFormatter;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import tools.jackson.databind.json.JsonMapper;

class SafeKrakowStartupRunnerTest {

  @TempDir Path tempDir;

  @Test
  void shouldRunPipelineAndSaveFormattedMarkdownSummary() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    ImportedDataset imported =
        new ImportedDataset(List.of(), List.of(), List.of(), List.of(), List.of(d1), List.of());
    LocatedDataset located =
        new LocatedDataset(
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(d1),
            List.of(),
            new DatasetLocationReport(List.of(), List.of(), List.of(), List.of()));

    DataImportFacade importFacade =
        new DataImportFacade(null, null, null, null, null, null) {
          @Override
          public ImportedDataset importAll() {
            return imported;
          }
        };
    DataLocatorFacade locatorFacade =
        new DataLocatorFacade(null, null, null, null) {
          @Override
          public LocatedDataset locateAll(ImportedDataset dataset) {
            return located;
          }
        };

    ImportSummaryService summaryService =
        new ImportSummaryService(
            new EqualParkAreaAllocationStrategy(),
            new UnlocatedSummaryBuilder(),
            new ImportReconciliationChecker());
    SafeKrakowDataService dataService =
        new SafeKrakowDataService(importFacade, locatorFacade, summaryService);
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), JsonMapper.builder().build());

    SafeKrakowStartupRunner runner =
        new SafeKrakowStartupRunner(dataService, new MarkdownSummaryFormatter(), store);

    runner.run(new DefaultApplicationArguments());

    assertThat(dataService.getCurrentDataset()).contains(located);
    assertThat(dataService.getCurrentSummary()).isPresent();
    assertThat(dataService.allData()).isEqualTo(located);
    assertThat(store.read(new SnapshotKey("summary", "import-summary", "latest", "md")))
        .isPresent()
        .get()
        .asString()
        .contains("Stare Miasto")
        .contains("TAK (OK)");
  }
}
