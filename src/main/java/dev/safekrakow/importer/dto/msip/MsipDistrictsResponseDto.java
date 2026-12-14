package dev.safekrakow.importer.dto.msip;

import java.util.List;

public record MsipDistrictsResponseDto(
    List<MsipDistrictFeatureDto> features, Boolean exceededTransferLimit, MsipErrorDto error) {}
