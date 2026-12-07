package dev.safekrakow.domain.model.krakow;

import dev.safekrakow.domain.model.common.Address;

public record Nursery(String name, Address address, int capacity, NurseryType type) {}
