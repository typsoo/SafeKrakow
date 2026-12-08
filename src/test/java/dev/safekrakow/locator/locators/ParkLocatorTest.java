package dev.safekrakow.locator.locators;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedPark;
import dev.safekrakow.locator.model.LocationFailureReason;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import org.junit.jupiter.api.Test;

class ParkLocatorTest {

  private final DistrictBoundary stareMiasto =
      new DistrictBoundary(1, "I", "Stare Miasto", List.of());
  private final DistrictBoundary grzegorzki =
      new DistrictBoundary(2, "II", "Grzegórzki", List.of());
  private final DistrictBoundary lagiewniki =
      new DistrictBoundary(9, "IX", "Łagiewniki-Borek Fałęcki", List.of());
  private final DistrictBoundary podgorzeDuchackie =
      new DistrictBoundary(11, "XI", "Podgórze Duchackie", List.of());
  private final DistrictBoundary podgorze = new DistrictBoundary(13, "XIII", "Podgórze", List.of());

  private final List<DistrictBoundary> districts =
      List.of(stareMiasto, grzegorzki, lagiewniki, podgorzeDuchackie, podgorze);

  private final ParkLocator locator = new ParkLocator();

  @Test
  void shouldLocateParksAcrossSingleAndMultipleDistricts() {
    Park singleRoman = new Park("Planty", "Park", "I", 21.0, ParkCategory.CITY);
    Park multiComma = new Park("Bulwary Wiślane", "Park", "I, II, XIII", 45.5, ParkCategory.CITY);
    Park multiPolishAnd = new Park("Park Rzeczny", "Park", "I i II", 12.0, ParkCategory.CITY);
    Park multiHyphenNumerals =
        new Park("Park Graniczny", "Park", "I - II", 5.0, ParkCategory.POCKET);
    Park hyphenatedName =
        new Park(
            "Park Solvay",
            "Park",
            "Dzielnica IX Łagiewniki - Borek Fałęcki",
            8.2,
            ParkCategory.CITY);
    Park multiNamesWithoutDiacritics =
        new Park("Park Południe", "Park", "Podgorze / Podgorze Duchackie", 9.0, ParkCategory.CITY);
    Park arabicId = new Park("Park Kieszonkowy", "Ogród", "Dzielnica 13", 0.4, ParkCategory.POCKET);

    LocationReport<LocatedPark, Park> report =
        locator.locate(
            List.of(
                singleRoman,
                multiComma,
                multiPolishAnd,
                multiHyphenNumerals,
                hyphenatedName,
                multiNamesWithoutDiacritics,
                arabicId),
            districts);

    assertThat(report.unlocated()).isEmpty();
    assertThat(report.located()).hasSize(7);
    assertThat(report.located().get(0).districts()).containsExactly(stareMiasto);
    assertThat(report.located().get(1).districts())
        .containsExactly(stareMiasto, grzegorzki, podgorze);
    assertThat(report.located().get(2).districts()).containsExactly(stareMiasto, grzegorzki);
    assertThat(report.located().get(3).districts()).containsExactly(stareMiasto, grzegorzki);
    assertThat(report.located().get(4).districts()).containsExactly(lagiewniki);
    assertThat(report.located().get(5).districts()).containsExactly(podgorze, podgorzeDuchackie);
    assertThat(report.located().get(6).districts()).containsExactly(podgorze);
  }

  @Test
  void shouldSkipAndReportParksWithUnknownOrBlankDistrict() {
    Park unknown = new Park("Park Widmo", "Park", "I, Nieznana", 3.0, ParkCategory.CITY);
    Park blank = new Park("Park Pusty", "Park", "   ", 1.0, ParkCategory.POCKET);

    LocationReport<LocatedPark, Park> report = locator.locate(List.of(unknown, blank), districts);

    assertThat(report.located()).isEmpty();
    assertThat(report.unlocated()).hasSize(2);
    assertThat(report.unlocated().get(0).reason())
        .isEqualTo(LocationFailureReason.DISTRICT_NOT_FOUND);
    assertThat(report.unlocated().get(1).reason())
        .isEqualTo(LocationFailureReason.INCOMPLETE_ADDRESS);
  }
}
