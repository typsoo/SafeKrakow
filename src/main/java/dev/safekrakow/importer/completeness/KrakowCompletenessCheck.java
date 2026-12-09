package dev.safekrakow.importer.completeness;

import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;

public record KrakowCompletenessCheck(
    String sourceName,
    String expectedObjectName,
    KrakowApiResponseDto<?> dataResponse,
    KrakowApiResponseDto<MetadataEntryDto> metadataResponse) {}
