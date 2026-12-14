package dev.safekrakow.domain.model.facility;

import dev.safekrakow.domain.model.common.Address;

public record Nursery(String name, Address address, int capacity, NurseryType type)
    implements Facility {

  @Override
  public String categoryLabel() {
    return "Żłobek";
  }
}
