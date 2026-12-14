package dev.safekrakow.importer.parser;

import dev.safekrakow.importer.exception.DataParsingException;

public final class ParsingUtils {

  private ParsingUtils() {}

  public static int toNonNegativeInt(Double value, String fieldName, String recordContext) {
    if (value == null || value < 0) {
      throw new DataParsingException(
          "Invalid %s value '%s' for '%s'".formatted(fieldName, value, recordContext));
    }
    return value.intValue();
  }

  public static double toNonNegativeDouble(Double value, String fieldName, String recordContext) {
    if (value == null || value < 0) {
      throw new DataParsingException(
          "Invalid %s value '%s' for '%s'".formatted(fieldName, value, recordContext));
    }
    return value;
  }

  public static String normalizeWhitespace(String value) {
    return value.trim().replaceAll("\\s+", " ");
  }
}
