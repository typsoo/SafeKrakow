package dev.safekrakow.importer.dto.sio;

import dev.safekrakow.domain.model.facility.Preschool;
import java.util.List;

public record SioFileFetchResult(
    List<Preschool> krakowPreschools, int totalRows, long bytesRead, Long expectedMetadataBytes) {}
