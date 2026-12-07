package dev.safekrakow.importer.parser.krakow;

import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.importer.dto.krakow.ResidentDto;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.ParsingUtils;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ResidentParser implements DataParser<ResidentParser.Input, ResidentRecord> {

  public record Input(ResidentDto dto, int snapshotYear) {}

  @Override
  public ResidentRecord parse(Input input) {
    if (input == null || input.dto() == null) {
      throw new DataParsingException("Resident record cannot be null");
    }

    ResidentDto dto = input.dto();
    int snapshotYear = input.snapshotYear();
    if (dto.districtNumber() == null || dto.districtNumber() <= 0) {
      throw new DataParsingException(
          "Invalid 'Nr_Dzielnicy' value '%s' in residents %d"
              .formatted(dto.districtNumber(), snapshotYear));
    }
    if (dto.districtName() == null || dto.districtName().isBlank()) {
      throw new DataParsingException(
          "Resident record is missing required 'Dzielnica' field in %d".formatted(snapshotYear));
    }
    if (dto.birthYear() == null || dto.birthYear() > snapshotYear) {
      throw new DataParsingException(
          "Invalid 'Rok_Urodzenia' value '%s' in residents %d"
              .formatted(dto.birthYear(), snapshotYear));
    }
    if (dto.count() == null || dto.count() < 0) {
      throw new DataParsingException(
          "Invalid 'Liczba_osób' value '%s' in residents %d".formatted(dto.count(), snapshotYear));
    }

    return new ResidentRecord(
        snapshotYear,
        dto.districtNumber().intValue(),
        ParsingUtils.normalizeWhitespace(dto.districtName()),
        parseGender(dto.gender(), snapshotYear),
        dto.birthYear(),
        dto.count());
  }

  private static Gender parseGender(String rawGender, int snapshotYear) {
    if (rawGender == null || rawGender.isBlank()) {
      throw new DataParsingException(
          "Resident record is missing required 'Płeć' field in %d".formatted(snapshotYear));
    }
    return switch (rawGender.trim().toUpperCase(Locale.ROOT)) {
      case "K" -> Gender.FEMALE;
      case "M" -> Gender.MALE;
      default ->
          throw new DataParsingException(
              "Unknown 'Płeć' value '%s' in residents %d".formatted(rawGender, snapshotYear));
    };
  }
}
