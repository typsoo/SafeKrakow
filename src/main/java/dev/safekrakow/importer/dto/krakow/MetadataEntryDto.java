package dev.safekrakow.importer.dto.krakow;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MetadataEntryDto(
    @JsonProperty("object_name") String objectName,
    @JsonProperty("number_of_rows") Long numberOfRows) {}
