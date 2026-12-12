package dev.safekrakow.importer.parser.krakow;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.ParsingUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NurseryParser implements DataParser<NurseryParser.Input, Nursery> {

  private final AddressNormalizer addressNormalizer;

  public record Input(NurseryDto dto, NurseryType type) {}

  @Override
  public Nursery parse(Input input) {
    if (input == null
        || input.dto() == null
        || input.dto().name() == null
        || input.dto().name().isBlank()) {
      throw new DataParsingException("Nursery record is missing required 'Nazwa' field");
    }

    NurseryDto dto = input.dto();
    Address address =
        addressNormalizer.normalize(
            dto.street(), dto.houseNumber(), dto.apartmentNumber(), dto.postcode());
    int capacity = ParsingUtils.toNonNegativeInt(dto.capacity(), "capacity", dto.name());

    return new Nursery(dto.name().trim(), address, capacity, input.type());
  }
}
