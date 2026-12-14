package dev.safekrakow.importer.completeness;

public record SioCompletenessCheck(
    String sourceName, long bytesRead, Long expectedMetadataBytes, int totalRows, int krakowRows) {}
