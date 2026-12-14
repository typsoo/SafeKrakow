package dev.safekrakow.importer.dto.krakow;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ParkDto(
    @JsonProperty("Nazwa") @JsonAlias("NAZWA") String name,
    @JsonProperty("Typ") @JsonAlias("TYP") String type,
    @JsonProperty("Dzielnica") @JsonAlias("DZIELNICA") String district,
    @JsonProperty("Powierzchnia_ha") @JsonAlias("POW_HA") Double areaHa) {}
