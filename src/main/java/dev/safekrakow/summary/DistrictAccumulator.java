package dev.safekrakow.summary;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.summary.model.DistrictSummary;

final class DistrictAccumulator {

  private final DistrictBoundary district;
  private FacilityCounts facilities = FacilityCounts.EMPTY;
  private int parksCount;
  private double parksAreaHa;
  private ChildrenAgeCounts children = ChildrenAgeCounts.EMPTY;

  DistrictAccumulator(DistrictBoundary district) {
    this.district = district;
  }

  void addFacility(Facility facility) {
    facilities = facilities.add(facility);
  }

  void addParkShare(double areaShareHa) {
    parksCount++;
    parksAreaHa += areaShareHa;
  }

  void addChildren(int age, int count) {
    children = children.add(age, count);
  }

  DistrictSummary toSummary() {
    return new DistrictSummary(
        district.id(),
        district.romanNumber(),
        district.name(),
        facilities.preschoolsCount(),
        facilities.nurseriesCount(),
        facilities.kidsClubsCount(),
        facilities.nurseryAndClubPlaces(),
        parksCount,
        parksAreaHa,
        children.age0To2(),
        children.age3To6());
  }
}
