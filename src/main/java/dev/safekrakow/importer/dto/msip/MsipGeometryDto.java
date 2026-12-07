package dev.safekrakow.importer.dto.msip;

import java.util.List;

public record MsipGeometryDto(List<List<List<Double>>> rings) {}
