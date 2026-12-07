package dev.safekrakow.importer.parser;

import dev.safekrakow.domain.model.Address;
import dev.safekrakow.domain.model.Gender;
import dev.safekrakow.domain.model.KidsClub;
import dev.safekrakow.domain.model.Nursery;
import dev.safekrakow.domain.model.NurseryType;
import dev.safekrakow.domain.model.Park;
import dev.safekrakow.domain.model.ParkCategory;
import dev.safekrakow.domain.model.ResidentRecord;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.dto.krakow.ParkDto;
import dev.safekrakow.importer.dto.krakow.ResidentDto;
import dev.safekrakow.importer.exception.DataParsingException;
import java.util.Locale;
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

  public Park toPark(ParkDto dto, ParkCategory category) {
    if (dto == null || dto.name() == null || dto.name().isBlank()) {
      throw new DataParsingException("Park record is missing required 'Nazwa' field");
    }
    if (dto.district() == null || dto.district().isBlank()) {
      throw new DataParsingException(
          "Park record '%s' is missing required 'Dzielnica' field".formatted(dto.name()));
    }

    String name = normalizeWhitespace(dto.name());
    String type = dto.type() == null ? "" : normalizeWhitespace(dto.type());
    String district = normalizeWhitespace(dto.district());
    double areaHa = toNonNegativeDouble(dto.areaHa(), name);

    return new Park(name, type, district, areaHa, category);
  }

  public ResidentRecord toResidentRecord(ResidentDto dto, int snapshotYear) {
    if (dto == null) {
      throw new DataParsingException("Resident record cannot be null");
    }
    if (dto.districtNumber() == null
        || !Double.isFinite(dto.districtNumber())
        || dto.districtNumber() <= 0) {
      throw new DataParsingException(
          "Invalid 'Nr_Dzielnicy' value '%s' in residents %d"
              .formatted(dto.districtNumber(), snapshotYear));
    }
    if (dto.districtName() == null || dto.districtName().isBlank()) {
      throw new DataParsingException(
          "Resident record is missing required 'Dzielnica' field in %d".formatted(snapshotYear));
    }
    if (dto.birthYear() == null || dto.birthYear() < 1850 || dto.birthYear() > snapshotYear) {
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
        normalizeWhitespace(dto.districtName()),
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

  private static int toNonNegativeInt(Double value, String recordName) {
    if (value == null || value < 0) {
      throw new DataParsingException(
          "Invalid capacity value '%s' for '%s'".formatted(value, recordName));
    }
    return value.intValue();
  }

  private static double toNonNegativeDouble(Double value, String recordName) {
    if (value == null || !Double.isFinite(value) || value < 0) {
      throw new DataParsingException(
          "Invalid area value '%s' for '%s'".formatted(value, recordName));
    }
    return value;
  }

  private static String normalizeWhitespace(String value) {
    return value.trim().replaceAll("\\s+", " ");
  }
}
