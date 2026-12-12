package dev.safekrakow.summary;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Park;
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

    int preschoolsCount = 0;
    int nurseriesCount = 0;
    int kidsClubsCount = 0;
    int nurseryAndClubPlaces = 0;

    for (UnlocatedItem<Facility> item : report.unlocatedFacilities()) {
      Facility facility = item.item();
      switch (facility) {
        case Preschool _ -> preschoolsCount++;
        case Nursery nursery -> {
          nurseriesCount++;
          nurseryAndClubPlaces += nursery.capacity();
        }
        case KidsClub club -> {
          kidsClubsCount++;
          nurseryAndClubPlaces += club.capacity();
        }
      }
      entries.add(
          new UnlocatedRecordEntry(
              facility.categoryLabel(), facility.name(), item.reason(), item.details()));
    }

    double parksAreaHa = 0.0;
    for (UnlocatedItem<Park> item : report.unlocatedParks()) {
      parksAreaHa += item.item().areaHa();
      entries.add(
          new UnlocatedRecordEntry("Park", item.item().name(), item.reason(), item.details()));
    }

    return new UnlocatedSummary(
        preschoolsCount,
        nurseriesCount,
        kidsClubsCount,
        nurseryAndClubPlaces,
        report.unlocatedParks().size(),
        parksAreaHa,
        unlocatedChildren0To2,
        unlocatedChildren3To6,
        entries);
  }
}
