package dev.safekrakow.importer.dto.krakow;

import java.util.List;

public record KrakowApiResponseDto<T>(List<T> value) {}
