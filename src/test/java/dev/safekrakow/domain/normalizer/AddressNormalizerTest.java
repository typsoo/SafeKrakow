package dev.safekrakow.domain.normalizer;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AddressNormalizerTest {

  private final AddressNormalizer normalizer = new AddressNormalizer();

  @ParameterizedTest
  @CsvSource({
    "'ul. Armii Krajowej', 'Armii Krajowej', ULICA",
    "'UL. Stefana Banacha', 'Stefana Banacha', ULICA",
    "'ulica  Gdańska ', 'Gdańska', ULICA",
    "'al. Pokoju', 'Pokoju', ALEJA",
    "'Aleja 29 Listopada ', '29 Listopada', ALEJA",
    "'os. Słoneczne', 'Słoneczne', OSIEDLE",
    "'Osiedle 2 Pułku Lotniczego', '2 Pułku Lotniczego', OSIEDLE",
    "'pl. Wszystkich Świętych', 'Wszystkich Świętych', PLAC",
    "'pl. Plac gen. Władysława Sikorskiego', 'gen. Władysława Sikorskiego', PLAC",
    "'Wiedeńska', 'Wiedeńska', NONE",
    "'św. Marka', 'św. Marka', NONE",
    "'ks. Józefa Meiera', 'ks. Józefa Meiera', NONE",
    "'gen. Józefa Bema', 'gen. Józefa Bema', NONE",
    "'dr. Jana Piltza', 'dr. Jana Piltza', NONE",
    "'prof. Michała Życzkowskiego', 'prof. Michała Życzkowskiego', NONE"
  })
  void shouldRemoveRoadTypePrefixesExtractCanonicalPrefixAndKeepTitles(
      String rawStreet, String expectedStreet, StreetPrefix expectedPrefix) {
    assertThat(normalizer.normalizeStreet(rawStreet)).isEqualTo(expectedStreet);
    assertThat(normalizer.extractPrefix(rawStreet)).isEqualTo(expectedPrefix);
  }

  @ParameterizedTest
  @CsvSource({"'13 B', '13B'", "'13b', '13B'", "' 7i ', '7I'", "'108', '108'"})
  void shouldNormalizeHouseNumber(String rawHouseNumber, String expectedHouseNumber) {
    String result = normalizer.normalizeHouseNumber(rawHouseNumber);

    assertThat(result).isEqualTo(expectedHouseNumber);
  }

  @Test
  void shouldNormalizeFullAddressAndConvertBlankFieldsToNull() {
    Address result = normalizer.normalize(" ul.  Żaglowa ", " 13 b ", "   ", " 31-979 ");

    assertThat(result.rawStreet()).isEqualTo("ul. Żaglowa");
    assertThat(result.prefix()).isEqualTo(StreetPrefix.ULICA);
    assertThat(result.normalizedStreet()).isEqualTo("Żaglowa");
    assertThat(result.houseNumber()).isEqualTo("13B");
    assertThat(result.apartmentNumber()).isNull();
    assertThat(result.postcode()).isEqualTo("31-979");
    assertThat(result.toGeocodingStreet()).isEqualTo("Żaglowa");
  }

  @Test
  void shouldReturnNullFieldsAndNonePrefixWhenInputsAreNullOrBlank() {
    Address result = normalizer.normalize(null, "   ", "", null);

    assertThat(result.rawStreet()).isNull();
    assertThat(result.prefix()).isEqualTo(StreetPrefix.NONE);
    assertThat(result.normalizedStreet()).isNull();
    assertThat(result.houseNumber()).isNull();
    assertThat(result.apartmentNumber()).isNull();
    assertThat(result.postcode()).isNull();
    assertThat(result.toGeocodingStreet()).isNull();
  }

  @ParameterizedTest
  @CsvSource({
    "'ULICA', ULICA",
    "'ul. ', ULICA",
    "'ulica', ULICA",
    "'al.', ALEJA",
    "'Aleja', ALEJA",
    "'os. ', OSIEDLE",
    "'osiedle', OSIEDLE",
    "'pl. ', PLAC",
    "'plac', PLAC",
    "'', NONE",
    "'unknown', NONE"
  })
  void shouldParseLegacyAndEnumStreetPrefixValues(String raw, StreetPrefix expected) {
    assertThat(StreetPrefix.fromValue(raw)).isEqualTo(expected);
  }

  @Test
  void shouldDefaultNullPrefixToNoneInAddressRecord() {
    Address address = new Address("os. Słoneczne", null, "Słoneczne", "1", null, null);

    assertThat(address.prefix()).isEqualTo(StreetPrefix.NONE);
    assertThat(StreetPrefix.fromValue(null)).isEqualTo(StreetPrefix.NONE);
    assertThat(StreetPrefix.ULICA.abbreviation()).isEqualTo("ul.");
  }
}
