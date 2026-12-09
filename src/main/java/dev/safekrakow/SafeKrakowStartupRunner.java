package dev.safekrakow;

import dev.safekrakow.SafeKrakowDataService.PipelineResult;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import dev.safekrakow.summary.formatter.SummaryFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "safekrakow.startup.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class SafeKrakowStartupRunner implements ApplicationRunner {

  private static final SnapshotKey SUMMARY_KEY =
      new SnapshotKey("summary", "import-summary", "latest", "md");

  private final SafeKrakowDataService dataService;
  private final SummaryFormatter summaryFormatter;
  private final SnapshotStore snapshotStore;

  @Override
  public void run(ApplicationArguments args) {
    PipelineResult result = dataService.runImportAndSummarize();
    String markdown = summaryFormatter.format(result.summary());
    snapshotStore.write(SUMMARY_KEY, markdown);
    log.info("Import summary generated:\n{}", markdown);
  }
}
