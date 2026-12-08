package dev.safekrakow.importer.dto.sio;

import dev.safekrakow.domain.model.sio.Preschool;
import java.util.List;

public record SioFileFetchResult(
    List<Preschool> krakowPreschools, int totalRows, long bytesRead, Long expectedMetadataBytes) {}
