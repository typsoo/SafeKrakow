package dev.safekrakow.summary;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.summary.model.UnlocatedSummary;
import dev.safekrakow.summary.model.UnlocatedSummary.UnlocatedRecordEntry;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class UnlocatedSummaryBuilder {

  UnlocatedSummary build(DatasetLocationReport report, ChildrenAgeCounts unlocatedChildren) {
    FacilityCounts facilities =
        FacilityCounts.from(
            report.unlocatedFacilities().stream().map(UnlocatedItem::item).toList());

    double parksAreaHa =
        report.unlocatedParks().stream().mapToDouble(item -> item.item().areaHa()).sum();

    List<UnlocatedRecordEntry> entries =
        Stream.concat(
                report.unlocatedFacilities().stream().map(UnlocatedSummaryBuilder::toFacilityEntry),
                report.unlocatedParks().stream().map(UnlocatedSummaryBuilder::toParkEntry))
            .toList();

    return new UnlocatedSummary(
        facilities.preschoolsCount(),
        facilities.nurseriesCount(),
        facilities.kidsClubsCount(),
        facilities.nurseryAndClubPlaces(),
        report.unlocatedParks().size(),
        parksAreaHa,
        unlocatedChildren.age0To2(),
        unlocatedChildren.age3To6(),
        entries);
  }

  private static UnlocatedRecordEntry toFacilityEntry(UnlocatedItem<Facility> item) {
    Facility facility = item.item();
    return new UnlocatedRecordEntry(
        facility.categoryLabel(), facility.name(), item.reason(), item.details());
  }

  private static UnlocatedRecordEntry toParkEntry(UnlocatedItem<Park> item) {
    return new UnlocatedRecordEntry("Park", item.item().name(), item.reason(), item.details());
  }
}
