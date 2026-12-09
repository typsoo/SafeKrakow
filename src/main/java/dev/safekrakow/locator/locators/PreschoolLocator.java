package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.domain.model.sio.Preschool;
import dev.safekrakow.locator.model.LocatedPreschool;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PreschoolLocator implements Locator<Preschool, LocatedPreschool> {

  private final AddressDistrictResolver resolver;

  @Override
  public Optional<LocatedPreschool> locate(Preschool preschool, List<DistrictBoundary> districts) {
    if (preschool == null) {
      return Optional.empty();
    }
    return locate(List.of(preschool), districts).located().stream().findFirst();
  }

  @Override
  public LocationReport<LocatedPreschool, Preschool> locate(
      List<Preschool> preschools, List<DistrictBoundary> districts) {
    return resolver.locateAll(
        "preschools",
        preschools,
        districts,
        Preschool::name,
        Preschool::address,
        (preschool, district) ->
            new LocatedPreschool(
                preschool.rspo(),
                preschool.name(),
                district,
                preschool.institutionType(),
                preschool.specificity(),
                preschool.publicity(),
                preschool.yearlyStats()));
  }
}
