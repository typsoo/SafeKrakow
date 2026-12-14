package dev.safekrakow.summary.formatter;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.ImportSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import dev.safekrakow.summary.model.UnlocatedSummary.UnlocatedRecordEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkdownSummaryFormatterTest {

  private final MarkdownSummaryFormatter formatter = new MarkdownSummaryFormatter();

  @Test
  void shouldFormatMarkdownReportWithDistrictsReconciliationAndUnlocatedEntries() {
    DistrictSummary d1 =
        new DistrictSummary(1, "I", "Stare Miasto", 10, 5, 2, 320, 4, 25.5, 410, 620);
    UnlocatedSummary unlocated =
        new UnlocatedSummary(
            1,
            0,
            0,
            0,
            0,
            0.0,
            0,
            0,
            List.of(
                new UnlocatedRecordEntry(
                    "Przedszkole",
                    "Przedszkole | Test",
                    LocationFailureReason.GEOCODING_NOT_FOUND,
                    "Line 1\nLine 2")));
    List<TotalsCheck> checks =
        List.of(
            new TotalsCheck("Przedszkola", 10, 1, 11, true),
            new TotalsCheck("Powierzchnia parków (ha)", 25.5, 0.0, 25.5, false));

    ImportSummary summary = new ImportSummary(2025, List.of(d1), unlocated, 4, checks);

    String markdown = formatter.format(summary);

    assertThat(markdown)
        .contains("# Podsumowanie importu danych - SafeKrakow")
        .contains("TAK (OK)")
        .contains("| I | Stare Miasto | 10 | 5 | 2 | 320 | 4 | 25.50 | 410 | 620 |")
        .contains("| - | **Nieprzypisane** | 1 | 0 | 0 | 0 | 0 | 0.00 | 0 | 0 |")
        .contains("| Przedszkola | 10 | 1 | 11 | 11 | OK |")
        .contains("| Powierzchnia parków (ha) | 25.50 | 0.00 | 25.50 | 25.50 | OK |")
        .contains("Przedszkole \\| Test")
        .contains("Line 1 Line 2");
  }

  @Test
  void shouldRenderEmptyUnlocatedMessageWhenAllRecordsLocated() {
    UnlocatedSummary emptyUnlocated = new UnlocatedSummary(0, 0, 0, 0, 0, 0.0, 0, 0, List.of());
    ImportSummary summary = new ImportSummary(2025, List.of(), emptyUnlocated, 0, List.of());

    String markdown = formatter.format(summary);

    assertThat(markdown).contains("Brak nieprzypisanych rekordów.");
  }
}
