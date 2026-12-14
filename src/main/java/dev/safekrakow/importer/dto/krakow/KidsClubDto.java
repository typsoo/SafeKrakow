package dev.safekrakow.importer.dto.krakow;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public record KidsClubDto(
    @JsonProperty("Nazwa") String name,
    @JsonProperty("Ulica") String street,
    @JsonProperty("Numer budynku") String houseNumber,
    @JsonProperty("Numer lokalu") @JsonAlias("Numer lokalu ") String apartmentNumber,
    @JsonProperty("Kod pocztowy") @JsonAlias("Kod pocztowy ") String postcode,
    @JsonProperty("Liczba miejsc") @JsonAlias("Liczba miejsc ") Double capacity) {}
