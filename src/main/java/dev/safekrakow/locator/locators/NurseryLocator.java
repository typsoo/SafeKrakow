package dev.safekrakow.locator.locators;

import dev.safekrakow.domain.model.krakow.Nursery;
import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedNursery;
import dev.safekrakow.locator.model.LocationReport;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NurseryLocator implements Locator<Nursery, LocatedNursery> {

  private final AddressDistrictResolver resolver;

  @Override
  public Optional<LocatedNursery> locate(Nursery nursery, List<DistrictBoundary> districts) {
    if (nursery == null) {
      return Optional.empty();
    }
    return locate(List.of(nursery), districts).located().stream().findFirst();
  }

  @Override
  public LocationReport<LocatedNursery, Nursery> locate(
      List<Nursery> nurseries, List<DistrictBoundary> districts) {
    return resolver.locateAll(
        "nurseries",
        nurseries,
        districts,
        Nursery::name,
        Nursery::address,
        (nursery, district) ->
            new LocatedNursery(nursery.name(), district, nursery.capacity(), nursery.type()));
  }
}
