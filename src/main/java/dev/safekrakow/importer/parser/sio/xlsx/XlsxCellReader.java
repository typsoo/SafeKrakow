package dev.safekrakow.importer.parser.sio.xlsx;

import dev.safekrakow.importer.exception.DataParsingException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import org.dhatim.fastexcel.reader.Cell;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.Row;

final class XlsxCellReader {

  private XlsxCellReader() {}

  static String readText(Row row, Integer index) {
    if (index == null) {
      return null;
    }
    Optional<Cell> optionalCell = row.getOptionalCell(index);
    if (optionalCell.isEmpty()) {
      return null;
    }
    Cell cell = optionalCell.get();
    if (cell.getType() == CellType.EMPTY) {
      return null;
    }
    if (cell.getType() == CellType.NUMBER) {
      BigDecimal number = cell.asNumber();
      return number == null ? null : number.stripTrailingZeros().toPlainString();
    }
    String text = cell.getText();
    return text == null || text.isBlank() ? null : text;
  }

  static int readOptionalInt(String sourceName, Row row, Integer index) {
    if (index == null) {
      return 0;
    }
    Optional<Cell> optionalCell = row.getOptionalCell(index);
    if (optionalCell.isEmpty()) {
      return 0;
    }
    Cell cell = optionalCell.get();
    if (cell.getType() == CellType.EMPTY) {
      return 0;
    }
    if (cell.getType() == CellType.NUMBER) {
      BigDecimal number = cell.asNumber();
      if (number == null) {
        return 0;
      }
      if (number.signum() < 0) {
        throw new DataParsingException(
            "Invalid negative numeric value '%s' in '%s'".formatted(number, sourceName));
      }
      return number.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
    return parseOptionalInt(sourceName, cell.getText());
  }

  private static int parseOptionalInt(String sourceName, String rawValue) {
    if (rawValue == null || rawValue.isBlank()) {
      return 0;
    }
    String cleaned = rawValue.trim().replace(",", ".");
    try {
      double parsed = Double.parseDouble(cleaned);
      if (!Double.isFinite(parsed) || parsed < 0) {
        throw new DataParsingException(
            "Invalid negative numeric value '%s' in '%s'".formatted(rawValue, sourceName));
      }
      return (int) Math.round(parsed);
    } catch (NumberFormatException ex) {
      throw new DataParsingException(
          "Invalid integer value '%s' in '%s'".formatted(rawValue, sourceName), ex);
    }
  }
}
