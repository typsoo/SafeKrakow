package dev.safekrakow.domain.model.facility;

import dev.safekrakow.domain.model.common.Address;

public record KidsClub(String name, Address address, int capacity) implements Facility {

  @Override
  public String categoryLabel() {
    return "Klub dziecięcy";
  }
}
