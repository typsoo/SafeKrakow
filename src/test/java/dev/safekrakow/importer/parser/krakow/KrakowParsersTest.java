package dev.safekrakow.importer.parser.krakow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.domain.model.krakow.Gender;
import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.dto.krakow.ParkDto;
import dev.safekrakow.importer.dto.krakow.ResidentDto;
import dev.safekrakow.importer.exception.DataParsingException;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class KrakowParsersTest {

  private final AddressNormalizer normalizer = new AddressNormalizer();
  private final KidsClubParser kidsClubParser = new KidsClubParser(normalizer);
  private final NurseryParser nurseryParser = new NurseryParser(normalizer);
  private final ParkParser parkParser = new ParkParser();
  private final ResidentParser residentParser = new ResidentParser();
  private final KrakowJsonParser jsonParser = new KrakowJsonParser(JsonMapper.builder().build());

  @Test
  void shouldParseKidsClubAndRejectInvalidInput() {
    KidsClub club =
        kidsClubParser.parse(
            new KidsClubDto("  Klub 1 ", "ul. Żaglowa", "13 b", "2", "31-979", 20.0));

    assertThat(club.name()).isEqualTo("Klub 1");
    assertThat(club.address().normalizedStreet()).isEqualTo("Żaglowa");
    assertThat(club.address().houseNumber()).isEqualTo("13B");
    assertThat(club.capacity()).isEqualTo(20);

    KidsClubDto blankName = new KidsClubDto(" ", "ul. A", "1", null, null, 10.0);
    KidsClubDto negativeCapacity = new KidsClubDto("Klub", "ul. A", "1", null, null, -5.0);

    assertThatThrownBy(() -> kidsClubParser.parse(null)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> kidsClubParser.parse(blankName))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> kidsClubParser.parse(negativeCapacity))
        .isInstanceOf(DataParsingException.class);
  }

  @Test
  void shouldParseNurseryAndRejectInvalidInput() {
    Nursery nursery =
        nurseryParser.parse(
            new NurseryParser.Input(
                new NurseryDto(" Żłobek 1 ", "al. Pokoju", "10", null, "31-564", 65.0),
                NurseryType.MUNICIPAL));

    assertThat(nursery.name()).isEqualTo("Żłobek 1");
    assertThat(nursery.capacity()).isEqualTo(65);
    assertThat(nursery.type()).isEqualTo(NurseryType.MUNICIPAL);

    NurseryParser.Input nullCapacity =
        new NurseryParser.Input(
            new NurseryDto("Żłobek", "al. Pokoju", "10", null, null, null), NurseryType.PRIVATE);

    assertThatThrownBy(() -> nurseryParser.parse(null)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> nurseryParser.parse(nullCapacity))
        .isInstanceOf(DataParsingException.class);
  }

  @Test
  void shouldParseParkAndRejectInvalidInput() {
    Park park =
        parkParser.parse(
            new ParkParser.Input(
                new ParkDto("  Planty  ", " Park  miejski ", " I,  II ", 21.5), ParkCategory.CITY));

    assertThat(park.name()).isEqualTo("Planty");
    assertThat(park.type()).isEqualTo("Park miejski");
    assertThat(park.district()).isEqualTo("I, II");
    assertThat(park.areaHa()).isEqualTo(21.5);
    assertThat(park.category()).isEqualTo(ParkCategory.CITY);

    ParkParser.Input blankDistrict =
        new ParkParser.Input(new ParkDto("Planty", null, "  ", 10.0), ParkCategory.POCKET);
    ParkParser.Input negativeArea =
        new ParkParser.Input(new ParkDto("Planty", null, "I", -1.0), ParkCategory.POCKET);

    assertThatThrownBy(() -> parkParser.parse(null)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parkParser.parse(blankDistrict))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> parkParser.parse(negativeArea))
        .isInstanceOf(DataParsingException.class);
  }

  @Test
  void shouldParseResidentAndRejectInvalidFields() {
    ResidentRecord female =
        residentParser.parse(
            new ResidentParser.Input(
                new ResidentDto(1.0, " Stare  Miasto ", "k", 2023, 120), 2025));
    ResidentRecord male =
        residentParser.parse(
            new ResidentParser.Input(new ResidentDto(2.0, "Grzegórzki", "M", 2020, 80), 2025));

    assertThat(female.districtNumber()).isEqualTo(1);
    assertThat(female.districtName()).isEqualTo("Stare Miasto");
    assertThat(female.gender()).isEqualTo(Gender.FEMALE);
    assertThat(male.gender()).isEqualTo(Gender.MALE);

    ResidentParser.Input invalidDistrictNum =
        new ResidentParser.Input(new ResidentDto(0.0, "A", "K", 2020, 10), 2025);
    ResidentParser.Input blankDistrictName =
        new ResidentParser.Input(new ResidentDto(1.0, " ", "K", 2020, 10), 2025);
    ResidentParser.Input futureBirthYear =
        new ResidentParser.Input(new ResidentDto(1.0, "A", "K", 2026, 10), 2025);
    ResidentParser.Input negativeCount =
        new ResidentParser.Input(new ResidentDto(1.0, "A", "K", 2020, -1), 2025);
    ResidentParser.Input unknownGender =
        new ResidentParser.Input(new ResidentDto(1.0, "A", "X", 2020, 10), 2025);
    ResidentParser.Input blankGender =
        new ResidentParser.Input(new ResidentDto(1.0, "A", " ", 2020, 10), 2025);

    assertThatThrownBy(() -> residentParser.parse(null)).isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(invalidDistrictNum))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(blankDistrictName))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(futureBirthYear))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(negativeCount))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(unknownGender))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> residentParser.parse(blankGender))
        .isInstanceOf(DataParsingException.class);
  }

  @Test
  void shouldWrapInvalidJsonInDataParsingException() {
    TypeReference<KrakowApiResponseDto<KidsClubDto>> type = new TypeReference<>() {};
    assertThatThrownBy(() -> jsonParser.parseDataResponse("kluby", "{bad", type))
        .isInstanceOf(DataParsingException.class);
    assertThatThrownBy(() -> jsonParser.parseMetadataResponse("kluby", "{bad"))
        .isInstanceOf(DataParsingException.class);
  }
}
