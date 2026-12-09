package dev.safekrakow.summary.formatter;

import dev.safekrakow.summary.model.DistrictSummary;
import dev.safekrakow.summary.model.ImportSummary;
import dev.safekrakow.summary.model.TotalsCheck;
import dev.safekrakow.summary.model.UnlocatedSummary;
import dev.safekrakow.summary.model.UnlocatedSummary.UnlocatedRecordEntry;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class MarkdownSummaryFormatter implements SummaryFormatter {

  @Override
  public String format(ImportSummary summary) {
    StringBuilder sb = new StringBuilder();
    appendHeader(sb, summary);
    appendDistrictsTable(sb, summary);
    appendReconciliationTable(sb, summary);
    appendUnlocatedReport(sb, summary.unlocated());
    return sb.toString();
  }

  private static void appendHeader(StringBuilder sb, ImportSummary summary) {
    sb.append("# Podsumowanie importu danych - SafeKrakow\n\n");
    sb.append("- Rok stanu mieszkańców (dzieci 0-2 i 3-6): **")
        .append(summary.residentsSnapshotYear())
        .append("**\n");
    sb.append(
        "- Podział powierzchni parków wielodzielnicowych: **równy podział (`powierzchnia / liczba dzielnic`)**\n");
    sb.append("- Zgodność sum kontrolnych: **")
        .append(summary.isReconciled() ? "TAK (OK)" : "NIE (ROZBIEŻNOŚĆ)")
        .append("**\n\n");
  }

  private static void appendDistrictsTable(StringBuilder sb, ImportSummary summary) {
    sb.append("## Zestawienie według dzielnic\n\n");
    sb.append(
        "| Nr | Dzielnica | Przedszkola | Żłobki | Kluby | Miejsca (żł.+kl.) | Parki* | Pow. parków (ha) | Dzieci 0-2 | Dzieci 3-6 |\n");
    sb.append("|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|\n");

    for (DistrictSummary d : summary.districts()) {
      sb.append(
          String.format(
              Locale.ROOT,
              "| %s | %s | %d | %d | %d | %d | %d | %.2f | %d | %d |%n",
              d.romanNumber(),
              d.districtName(),
              d.preschoolsCount(),
              d.nurseriesCount(),
              d.kidsClubsCount(),
              d.nurseryAndClubPlaces(),
              d.parksCount(),
              d.parksAreaHa(),
              d.childrenAge0To2(),
              d.childrenAge3To6()));
    }

    UnlocatedSummary u = summary.unlocated();
    sb.append(
        String.format(
            Locale.ROOT,
            "| - | **Nieprzypisane** | %d | %d | %d | %d | %d | %.2f | %d | %d |%n",
            u.preschoolsCount(),
            u.nurseriesCount(),
            u.kidsClubsCount(),
            u.nurseryAndClubPlaces(),
            u.parksCount(),
            u.parksAreaHa(),
            u.childrenAge0To2(),
            u.childrenAge3To6()));

    sb.append(
            "\n_\\* Liczba parków w wierszu dzielnicy obejmuje parki wielodzielnicowe (np. Bulwary Wisły) w każdej z ich dzielnic. Unikalnych przypisanych parków: **")
        .append(summary.uniqueLocatedParks())
        .append("**._\n\n");
  }

  private static void appendReconciliationTable(StringBuilder sb, ImportSummary summary) {
    sb.append("## Kontrola spójności sum\n\n");
    sb.append("| Metryka | Przypisane | Nieprzypisane | Suma | Zaimportowane | Status |\n");
    sb.append("|---|---:|---:|---:|---:|---|\n");

    for (TotalsCheck check : summary.reconciliationChecks()) {
      sb.append(
          String.format(
              Locale.ROOT,
              "| %s | %s | %s | %s | %s | %s |%n",
              check.metric(),
              formatValue(check.locatedSum(), check.integerMetric()),
              formatValue(check.unlocatedSum(), check.integerMetric()),
              formatValue(check.combinedSum(), check.integerMetric()),
              formatValue(check.importedTotal(), check.integerMetric()),
              check.matches() ? "OK" : "BŁĄD"));
    }
    sb.append('\n');
  }

  private static void appendUnlocatedReport(StringBuilder sb, UnlocatedSummary unlocated) {
    sb.append("## Raport rekordów nieprzypisanych (razem: ")
        .append(unlocated.totalFacilityRecords())
        .append(")\n\n");

    if (unlocated.entries().isEmpty()) {
      sb.append("Brak nieprzypisanych rekordów.\n");
      return;
    }

    sb.append("| Kategoria | Nazwa | Przyczyna | Szczegóły |\n");
    sb.append("|---|---|---|---|\n");
    for (UnlocatedRecordEntry entry : unlocated.entries()) {
      sb.append(
          String.format(
              Locale.ROOT,
              "| %s | %s | %s | %s |%n",
              sanitizeCell(entry.category()),
              sanitizeCell(entry.name()),
              entry.reason(),
              sanitizeCell(entry.details())));
    }
  }

  private static String formatValue(double value, boolean integerMetric) {
    if (integerMetric) {
      return String.format(Locale.ROOT, "%d", Math.round(value));
    }
    return String.format(Locale.ROOT, "%.2f", value);
  }

  private static String sanitizeCell(String value) {
    if (value == null) {
      return "";
    }
    return value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').replace("|", "\\|");
  }
}
