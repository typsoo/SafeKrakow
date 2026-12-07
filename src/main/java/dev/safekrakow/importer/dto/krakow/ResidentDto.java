package dev.safekrakow.importer.dto.krakow;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ResidentDto(
    @JsonProperty("Nr_Dzielnicy") Double districtNumber,
    @JsonProperty("Dzielnica") String districtName,
    @JsonProperty("Płeć") String gender,
    @JsonProperty("Rok_Urodzenia") Integer birthYear,
    @JsonProperty("Liczba_osób") Integer count) {}
