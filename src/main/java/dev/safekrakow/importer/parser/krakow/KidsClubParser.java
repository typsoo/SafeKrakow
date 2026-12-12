package dev.safekrakow.importer.parser.krakow;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.ParsingUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KidsClubParser implements DataParser<KidsClubDto, KidsClub> {

  private final AddressNormalizer addressNormalizer;

  @Override
  public KidsClub parse(KidsClubDto dto) {
    if (dto == null || dto.name() == null || dto.name().isBlank()) {
      throw new DataParsingException("Kids club record is missing required 'Nazwa' field");
    }

    Address address =
        addressNormalizer.normalize(
            dto.street(), dto.houseNumber(), dto.apartmentNumber(), dto.postcode());
    int capacity = ParsingUtils.toNonNegativeInt(dto.capacity(), "capacity", dto.name());

    return new KidsClub(dto.name().trim(), address, capacity);
  }
}
