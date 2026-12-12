package dev.safekrakow.summary;

import dev.safekrakow.domain.model.facility.Facility;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.Preschool;
import java.util.Collection;

record FacilityCounts(
    int preschoolsCount, int nurseriesCount, int kidsClubsCount, int nurseryAndClubPlaces) {

  static final FacilityCounts EMPTY = new FacilityCounts(0, 0, 0, 0);

  static FacilityCounts from(Collection<? extends Facility> facilities) {
    return facilities.stream().map(FacilityCounts::of).reduce(EMPTY, FacilityCounts::merge);
  }

  static FacilityCounts of(Facility facility) {
    return switch (facility) {
      case Preschool _ -> new FacilityCounts(1, 0, 0, 0);
      case Nursery nursery -> new FacilityCounts(0, 1, 0, nursery.capacity());
      case KidsClub club -> new FacilityCounts(0, 0, 1, club.capacity());
    };
  }

  FacilityCounts add(Facility facility) {
    return merge(of(facility));
  }

  FacilityCounts merge(FacilityCounts other) {
    return new FacilityCounts(
        preschoolsCount + other.preschoolsCount,
        nurseriesCount + other.nurseriesCount,
        kidsClubsCount + other.kidsClubsCount,
        nurseryAndClubPlaces + other.nurseryAndClubPlaces);
  }
}
