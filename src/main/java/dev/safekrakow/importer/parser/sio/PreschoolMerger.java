package dev.safekrakow.importer.parser.sio;

import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PreschoolMerger {

  public List<Preschool> merge(List<Preschool> entries) {
    Map<String, Accumulator> byRspo = new LinkedHashMap<>();

    for (Preschool entry : entries) {
      byRspo.computeIfAbsent(entry.rspo(), ignored -> new Accumulator(entry)).merge(entry);
    }

    return byRspo.values().stream()
        .map(Accumulator::toPreschool)
        .sorted(Comparator.comparing(Preschool::rspo))
        .toList();
  }

  private static final class Accumulator {
    private Preschool latest;
    private SchoolYear latestYear;
    private final Map<SchoolYear, PreschoolYearStats> yearlyStats = new EnumMap<>(SchoolYear.class);

    private Accumulator(Preschool initial) {
      this.latest = initial;
      this.latestYear = maxYear(initial);
    }

    private void merge(Preschool entry) {
      SchoolYear entryYear = maxYear(entry);
      if (entryYear != null
          && (this.latestYear == null || entryYear.compareTo(this.latestYear) >= 0)) {
        this.latest = entry;
        this.latestYear = entryYear;
      }
      this.yearlyStats.putAll(entry.yearlyStats());
    }

    private Preschool toPreschool() {
      return new Preschool(
          latest.rspo(),
          latest.name(),
          latest.address(),
          latest.institutionType(),
          latest.specificity(),
          latest.publicity(),
          Map.copyOf(yearlyStats));
    }

    private static SchoolYear maxYear(Preschool preschool) {
      return preschool.yearlyStats().keySet().stream().max(Comparator.naturalOrder()).orElse(null);
    }
  }
}
