package dev.safekrakow.importer.parser.krakow;

import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.importer.dto.krakow.ParkDto;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.ParsingUtils;
import org.springframework.stereotype.Component;

@Component
public class ParkParser implements DataParser<ParkParser.Input, Park> {

  public record Input(ParkDto dto, ParkCategory category) {}

  @Override
  public Park parse(Input input) {
    if (input == null
        || input.dto() == null
        || input.dto().name() == null
        || input.dto().name().isBlank()) {
      throw new DataParsingException("Park record is missing required 'Nazwa' field");
    }

    ParkDto dto = input.dto();
    if (dto.district() == null || dto.district().isBlank()) {
      throw new DataParsingException(
          "Park record '%s' is missing required 'Dzielnica' field".formatted(dto.name()));
    }

    String name = ParsingUtils.normalizeWhitespace(dto.name());
    String type = dto.type() == null ? "" : ParsingUtils.normalizeWhitespace(dto.type());
    String district = ParsingUtils.normalizeWhitespace(dto.district());
    double areaHa = ParsingUtils.toNonNegativeDouble(dto.areaHa(), "area", name);

    return new Park(name, type, district, areaHa, input.category());
  }
}
