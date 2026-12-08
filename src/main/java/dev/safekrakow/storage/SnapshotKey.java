package dev.safekrakow.storage;

import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

public record SnapshotKey(String category, String sourceName, String period, String extension) {

  private static final Pattern UNSAFE_SEGMENT_CHARS = Pattern.compile("[^a-zA-Z0-9._-]+");
  private static final Pattern MULTIPLE_DASHES = Pattern.compile("-{2,}");

  public SnapshotKey {
    category = sanitizeSegment(category, "category");
    sourceName = sanitizeSegment(sourceName, "sourceName");
    period = sanitizeSegment(period, "period");
    extension = sanitizeExtension(extension);
  }

  public String fileName() {
    return sourceName + "_" + period + "." + extension;
  }

  public Path relativePath() {
    return Path.of(category, fileName());
  }

  private static String sanitizeSegment(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          "SnapshotKey field '%s' must not be blank".formatted(fieldName));
    }
    String replaced = UNSAFE_SEGMENT_CHARS.matcher(value.trim()).replaceAll("-").replace("..", "-");
    String collapsed = MULTIPLE_DASHES.matcher(replaced).replaceAll("-");
    String trimmed = stripEdgeDashesAndDots(collapsed);
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException(
          "SnapshotKey field '%s' has no valid characters: '%s'".formatted(fieldName, value));
    }
    return trimmed.toLowerCase(Locale.ROOT);
  }

  private static String sanitizeExtension(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("SnapshotKey field 'extension' must not be blank");
    }
    String cleaned = value.trim().toLowerCase(Locale.ROOT);
    if (cleaned.startsWith(".")) {
      cleaned = cleaned.substring(1);
    }
    if (cleaned.isEmpty() || !cleaned.matches("[a-z0-9]+")) {
      throw new IllegalArgumentException("Invalid snapshot file extension: '%s'".formatted(value));
    }
    return cleaned;
  }

  private static String stripEdgeDashesAndDots(String value) {
    int start = 0;
    int end = value.length();
    while (start < end && (value.charAt(start) == '-' || value.charAt(start) == '.')) {
      start++;
    }
    while (end > start && (value.charAt(end - 1) == '-' || value.charAt(end - 1) == '.')) {
      end--;
    }
    return value.substring(start, end);
  }
}
