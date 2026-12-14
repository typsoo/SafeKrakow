package dev.safekrakow.importer.dto.msip;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MsipDistrictAttributesDto(
    @JsonProperty("id_dzielni") Integer id,
    @JsonProperty("nr_dzielni") String romanNumber,
    @JsonProperty("nazwa") String name) {}
