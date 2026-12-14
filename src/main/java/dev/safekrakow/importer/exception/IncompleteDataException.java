package dev.safekrakow.importer.exception;

import lombok.Getter;

@Getter
public class IncompleteDataException extends ImportException {

  private final String sourceName;
  private final Long expectedCount;
  private final long actualCount;

  public IncompleteDataException(
      String sourceName, Long expectedCount, long actualCount, String reason) {
    super(buildMessage(sourceName, expectedCount, actualCount, reason));
    this.sourceName = sourceName;
    this.expectedCount = expectedCount;
    this.actualCount = actualCount;
  }

  private static String buildMessage(
      String sourceName, Long expectedCount, long actualCount, String reason) {
    return "Incomplete data for source '%s' (expected=%s, actual=%d): %s"
        .formatted(sourceName, expectedCount, actualCount, reason);
  }
}
