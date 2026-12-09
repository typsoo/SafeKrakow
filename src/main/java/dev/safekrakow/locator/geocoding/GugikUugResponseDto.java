package dev.safekrakow.locator.geocoding;

import java.util.Map;

public record GugikUugResponseDto(Map<String, GugikUugResultDto> results) {}
