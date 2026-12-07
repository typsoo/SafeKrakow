package dev.safekrakow.domain.normalizer;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.common.Address;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AddressNormalizerTest {

  private final AddressNormalizer normalizer = new AddressNormalizer();

  @ParameterizedTest
  @CsvSource({
    "'ul. Armii Krajowej', 'Armii Krajowej'",
    "'UL. Stefana Banacha', 'Stefana Banacha'",
    "'ulica  Gdańska ', 'Gdańska'",
    "'al. Pokoju', 'Pokoju'",
    "'Aleja 29 Listopada ', '29 Listopada'",
    "'os. Słoneczne', 'Słoneczne'",
    "'Osiedle 2 Pułku Lotniczego', '2 Pułku Lotniczego'",
    "'pl. Wszystkich Świętych', 'Wszystkich Świętych'",
    "'pl. Plac gen. Władysława Sikorskiego', 'gen. Władysława Sikorskiego'",
    "'Wiedeńska', 'Wiedeńska'"
  })
  void shouldRemoveRoadTypePrefixesAndNormalizeWhitespace(String rawStreet, String expectedStreet) {
    // given

    // when
    String result = normalizer.normalizeStreet(rawStreet);

    // then
    assertThat(result).isEqualTo(expectedStreet);
  }

  @ParameterizedTest
  @CsvSource({
    "'św. Marka', 'św. Marka'",
    "'ks. Józefa Meiera', 'ks. Józefa Meiera'",
    "'gen. Józefa Bema', 'gen. Józefa Bema'",
    "'dr. Jana Piltza', 'dr. Jana Piltza'",
    "'prof. Michała Życzkowskiego', 'prof. Michała Życzkowskiego'"
  })
  void shouldKeepTitlePrefixesThatArePartOfStreetName(String rawStreet, String expectedStreet) {
    // given

    // when
    String result = normalizer.normalizeStreet(rawStreet);

    // then
    assertThat(result).isEqualTo(expectedStreet);
  }

  @ParameterizedTest
  @CsvSource({"'13 B', '13B'", "'13b', '13B'", "' 7i ', '7I'", "'108', '108'"})
  void shouldNormalizeHouseNumber(String rawHouseNumber, String expectedHouseNumber) {
    // given - rawHouseNumber from @CsvSource

    // when
    String result = normalizer.normalizeHouseNumber(rawHouseNumber);

    // then
    assertThat(result).isEqualTo(expectedHouseNumber);
  }

  @Test
  void shouldNormalizeFullAddressAndConvertBlankFieldsToNull() {
    // given
    String rawStreet = " ul.  Żaglowa ";
    String houseNumber = " 13 b ";
    String apartmentNumber = "   ";
    String postcode = " 31-979 ";

    // when
    Address result = normalizer.normalize(rawStreet, houseNumber, apartmentNumber, postcode);

    // then
    assertThat(result.rawStreet()).isEqualTo("ul. Żaglowa");
    assertThat(result.normalizedStreet()).isEqualTo("Żaglowa");
    assertThat(result.houseNumber()).isEqualTo("13B");
    assertThat(result.apartmentNumber()).isNull();
    assertThat(result.postcode()).isEqualTo("31-979");
  }

  @Test
  void shouldReturnNullFieldsWhenInputsAreNullOrBlank() {
    // given
    String rawStreet = null;
    String houseNumber = "   ";
    String apartmentNumber = "";
    String postcode = null;

    // when
    Address result = normalizer.normalize(rawStreet, houseNumber, apartmentNumber, postcode);

    // then
    assertThat(result.rawStreet()).isNull();
    assertThat(result.normalizedStreet()).isNull();
    assertThat(result.houseNumber()).isNull();
    assertThat(result.apartmentNumber()).isNull();
    assertThat(result.postcode()).isNull();
  }
}
