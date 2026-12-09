package dev.safekrakow.summary;

import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.summary.model.UnlocatedSummary;
import dev.safekrakow.summary.model.UnlocatedSummary.UnlocatedRecordEntry;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class UnlocatedSummaryBuilder {

  public UnlocatedSummary build(
      DatasetLocationReport report, int unlocatedChildren0To2, int unlocatedChildren3To6) {
    List<UnlocatedRecordEntry> entries = new ArrayList<>();

    int nurseryPlaces = 0;
    for (UnlocatedItem<Nursery> item : report.unlocatedNurseries()) {
      nurseryPlaces += item.item().capacity();
      entries.add(
          new UnlocatedRecordEntry("Żłobek", item.item().name(), item.reason(), item.details()));
    }

    int clubPlaces = 0;
    for (UnlocatedItem<KidsClub> item : report.unlocatedKidsClubs()) {
      clubPlaces += item.item().capacity();
      entries.add(
          new UnlocatedRecordEntry(
              "Klub dziecięcy", item.item().name(), item.reason(), item.details()));
    }

    double parksAreaHa = 0.0;
    for (UnlocatedItem<Park> item : report.unlocatedParks()) {
      parksAreaHa += item.item().areaHa();
      entries.add(
          new UnlocatedRecordEntry("Park", item.item().name(), item.reason(), item.details()));
    }

    for (UnlocatedItem<Preschool> item : report.unlocatedPreschools()) {
      entries.add(
          new UnlocatedRecordEntry(
              "Przedszkole", item.item().name(), item.reason(), item.details()));
    }

    return new UnlocatedSummary(
        report.unlocatedPreschools().size(),
        report.unlocatedNurseries().size(),
        report.unlocatedKidsClubs().size(),
        nurseryPlaces + clubPlaces,
        report.unlocatedParks().size(),
        parksAreaHa,
        unlocatedChildren0To2,
        unlocatedChildren3To6,
        entries);
  }
}
