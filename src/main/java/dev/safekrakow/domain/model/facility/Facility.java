package dev.safekrakow.domain.model.facility;

import dev.safekrakow.domain.model.common.Address;

public sealed interface Facility permits KidsClub, Nursery, Preschool {

  String name();

  Address address();

  String categoryLabel();
}
