package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.krakow.KidsClub;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedKidsClub;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KidsClubLocator implements Locator<KidsClub, LocatedKidsClub> {

  private final AddressDistrictResolver resolver;

  @Override
  public Optional<LocatedKidsClub> locate(KidsClub kidsClub, List<DistrictBoundary> districts) {
    if (kidsClub == null) {
      return Optional.empty();
    }
    return locate(List.of(kidsClub), districts).located().stream().findFirst();
  }

  @Override
  public LocationReport<LocatedKidsClub, KidsClub> locate(
      List<KidsClub> kidsClubs, List<DistrictBoundary> districts) {
    return resolver.locateAll(
        "kids clubs",
        kidsClubs,
        districts,
        KidsClub::name,
        KidsClub::address,
        (club, district) -> new LocatedKidsClub(club.name(), district, club.capacity()));
  }
}
