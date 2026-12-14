package dev.safekrakow.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.groups.Tuple.tuple;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.locator.model.DatasetLocationReport;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.UnlocatedItem;
import dev.safekrakow.summary.model.UnlocatedSummary;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UnlocatedSummaryBuilderTest {

  private final UnlocatedSummaryBuilder builder = new UnlocatedSummaryBuilder();

  @Test
  void shouldSummarizeAllUnlocatedFacilityTypesParksAndChildren() {
    Address addr = new Address("ul. Testowa", StreetPrefix.ULICA, "Testowa", "1", null, "31-000");
    Preschool preschool =
        new Preschool(
            "101", "Przedszkole Zgubione", addr, "Przedszkole", "", "publiczna", Map.of());
    Nursery nursery = new Nursery("Żłobek Zgubiony", addr, 30, NurseryType.PRIVATE);
    KidsClub club = new KidsClub("Klub Zgubiony", addr, 15);
    Park park = new Park("Park Widmo", "Park", "Nieznana", 4.5, ParkCategory.POCKET);

    DatasetLocationReport report =
        new DatasetLocationReport(
            List.of(
                new UnlocatedItem<>(
                    preschool, null, LocationFailureReason.INCOMPLETE_ADDRESS, "Missing street"),
                new UnlocatedItem<>(
                    nursery, null, LocationFailureReason.GEOCODING_NOT_FOUND, "No match"),
                new UnlocatedItem<>(club, null, LocationFailureReason.GEOCODING_ERROR, "Timeout")),
            List.of(
                new UnlocatedItem<>(
                    park, null, LocationFailureReason.DISTRICT_NOT_FOUND, "Unknown")));

    UnlocatedSummary summary = builder.build(report, new ChildrenAgeCounts(2, 5));

    assertThat(summary.preschoolsCount()).isEqualTo(1);
    assertThat(summary.nurseriesCount()).isEqualTo(1);
    assertThat(summary.kidsClubsCount()).isEqualTo(1);
    assertThat(summary.nurseryAndClubPlaces()).isEqualTo(45);
    assertThat(summary.parksCount()).isEqualTo(1);
    assertThat(summary.parksAreaHa()).isCloseTo(4.5, within(1e-6));
    assertThat(summary.childrenAge0To2()).isEqualTo(2);
    assertThat(summary.childrenAge3To6()).isEqualTo(5);
    assertThat(summary.totalFacilityRecords()).isEqualTo(4);

    assertThat(summary.entries())
        .extracting(
            UnlocatedSummary.UnlocatedRecordEntry::category,
            UnlocatedSummary.UnlocatedRecordEntry::name,
            UnlocatedSummary.UnlocatedRecordEntry::reason)
        .containsExactly(
            tuple("Przedszkole", "Przedszkole Zgubione", LocationFailureReason.INCOMPLETE_ADDRESS),
            tuple("Żłobek", "Żłobek Zgubiony", LocationFailureReason.GEOCODING_NOT_FOUND),
            tuple("Klub dziecięcy", "Klub Zgubiony", LocationFailureReason.GEOCODING_ERROR),
            tuple("Park", "Park Widmo", LocationFailureReason.DISTRICT_NOT_FOUND));
  }
}
