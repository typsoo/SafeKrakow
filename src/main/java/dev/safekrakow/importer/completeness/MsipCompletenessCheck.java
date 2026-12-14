package dev.safekrakow.importer.completeness;

import dev.safekrakow.importer.dto.msip.MsipDistrictsResponseDto;

public record MsipCompletenessCheck(
    String sourceName, int expectedCount, MsipDistrictsResponseDto response) {}
