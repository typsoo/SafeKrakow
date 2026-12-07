package dev.safekrakow.importer.parser;

import dev.safekrakow.domain.model.Address;
import dev.safekrakow.domain.model.KidsClub;
import dev.safekrakow.domain.model.Nursery;
import dev.safekrakow.domain.model.NurseryType;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.exception.DataParsingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class KrakowOpenDataParser {

  private static final TypeReference<KrakowApiResponseDto<MetadataEntryDto>> METADATA_TYPE =
      new TypeReference<>() {};

  private final JsonMapper jsonMapper;
  private final AddressNormalizer addressNormalizer;

  public <T> KrakowApiResponseDto<T> parseDataResponse(
      String sourceName, String json, TypeReference<KrakowApiResponseDto<T>> typeReference) {
    try {
      return jsonMapper.readValue(json, typeReference);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse data JSON for source '%s'".formatted(sourceName), ex);
    }
  }

  public KrakowApiResponseDto<MetadataEntryDto> parseMetadataResponse(
      String sourceName, String json) {
    try {
      return jsonMapper.readValue(json, METADATA_TYPE);
    } catch (JacksonException ex) {
      throw new DataParsingException(
          "Failed to parse metadata JSON for source '%s'".formatted(sourceName), ex);
    }
  }

  public KidsClub toKidsClub(KidsClubDto dto) {
    if (dto == null || dto.name() == null || dto.name().isBlank()) {
      throw new DataParsingException("Kids club record is missing required 'Nazwa' field");
    }

    Address address =
        addressNormalizer.normalize(
            dto.street(), dto.houseNumber(), dto.apartmentNumber(), dto.postcode());
    int capacity = toNonNegativeInt(dto.capacity(), dto.name());

    return new KidsClub(dto.name().trim(), address, capacity);
  }

  public Nursery toNursery(NurseryDto dto, NurseryType type) {
    if (dto == null || dto.name() == null || dto.name().isBlank()) {
      throw new DataParsingException("Nursery record is missing required 'Nazwa' field");
    }

    Address address =
        addressNormalizer.normalize(
            dto.street(), dto.houseNumber(), dto.apartmentNumber(), dto.postcode());
    int capacity = toNonNegativeInt(dto.capacity(), dto.name());

    return new Nursery(dto.name().trim(), address, capacity, type);
  }

  private static int toNonNegativeInt(Double value, String recordName) {
    if (value == null || value < 0) {
      throw new DataParsingException(
          "Invalid capacity value '%s' for '%s'".formatted(value, recordName));
    }
    return value.intValue();
  }
}
