package dev.safekrakow.summary.allocation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedPark;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EqualParkAreaAllocationStrategyTest {

  private final EqualParkAreaAllocationStrategy strategy = new EqualParkAreaAllocationStrategy();

  @Test
  void shouldAssignFullAreaWhenParkLiesInSingleDistrict() {
    DistrictBoundary d1 = new DistrictBoundary(1, "I", "Stare Miasto", List.of());
    LocatedPark park = new LocatedPark("Planty", "Park", List.of(d1), 21.0, ParkCategory.CITY);

    Map<Integer, Double> allocated = strategy.allocate(park);

    assertThat(allocated).containsEntry(1, 21.0);
  }

  @Test
  void shouldSplitAreaEquallyAcrossMultipleDistricts() {
    List<DistrictBoundary> fiveDistricts =
        List.of(
            new DistrictBoundary(1, "I", "Stare Miasto", List.of()),
            new DistrictBoundary(2, "II", "Grzegórzki", List.of()),
            new DistrictBoundary(7, "VII", "Zwierzyniec", List.of()),
            new DistrictBoundary(8, "VIII", "Dębniki", List.of()),
            new DistrictBoundary(13, "XIII", "Podgórze", List.of()));
    LocatedPark bulwary =
        new LocatedPark("Bulwary Wisły", "Park", fiveDistricts, 50.0, ParkCategory.CITY);

    Map<Integer, Double> allocated = strategy.allocate(bulwary);

    assertThat(allocated).hasSize(5);
    assertThat(allocated.values()).allSatisfy(v -> assertThat(v).isCloseTo(10.0, within(1e-6)));
    assertThat(allocated.values().stream().mapToDouble(Double::doubleValue).sum())
        .isCloseTo(50.0, within(1e-6));
  }

  @Test
  void shouldReturnEmptyMapForNullOrDistrictlessPark() {
    assertThat(strategy.allocate(null)).isEmpty();
    LocatedPark empty = new LocatedPark("Pusty", "Park", List.of(), 5.0, ParkCategory.POCKET);
    assertThat(strategy.allocate(empty)).isEmpty();
  }
}
