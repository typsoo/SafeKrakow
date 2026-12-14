package dev.safekrakow.importer.dto.sio;

import dev.safekrakow.domain.model.facility.Preschool;
import java.util.List;

public record SioCachedSnapshotDto(
    String sourceName,
    String schoolYear,
    int totalRows,
    long bytesRead,
    Long expectedMetadataBytes,
    List<Preschool> krakowPreschools) {

  public SioCachedSnapshotDto {
    krakowPreschools = krakowPreschools == null ? List.of() : List.copyOf(krakowPreschools);
  }
}
