package dev.safekrakow.summary.allocation;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.locator.model.LocatedPark;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class EqualParkAreaAllocationStrategy implements ParkAreaAllocationStrategy {

  @Override
  public Map<Integer, Double> allocate(LocatedPark park) {
    if (park == null || park.districts().isEmpty()) {
      return Map.of();
    }

    List<DistrictBoundary> districts = park.districts();
    double share = park.areaHa() / districts.size();
    Map<Integer, Double> allocation = new LinkedHashMap<>();
    for (DistrictBoundary district : districts) {
      allocation.merge(district.id(), share, Double::sum);
    }
    return Map.copyOf(allocation);
  }
}
