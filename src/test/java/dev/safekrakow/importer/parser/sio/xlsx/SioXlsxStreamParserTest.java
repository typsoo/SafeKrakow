package dev.safekrakow.importer.parser.sio.xlsx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.exception.DataParsingException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser.ParsedXlsxStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class SioXlsxStreamParserTest {

  private final SioXlsxStreamParser parser = new SioXlsxStreamParser(new AddressNormalizer());

  @Test
  void shouldFilterKrakowRowsNormalizeAddressesAndIgnoreContactColumns() throws IOException {
    byte[] xlsx =
        TestXlsxBuilder.build(
            List.of(
                List.of(
                    "Powiat",
                    "idPodmiot",
                    "Nazwa placówki",
                    "Ulica",
                    "Numer domu",
                    "Numer lokalu",
                    "Kod pocztowy",
                    "Typ podmiotu",
                    "Specyfika szkoły",
                    "Publiczność",
                    "Liczba miejsc",
                    "lba_oddz",
                    "lba_ucz",
                    "u_wiek_3",
                    "u_wiek_4",
                    "Telefon",
                    "Adres e-mail",
                    "Organ prowadzący"),
                Arrays.asList(
                    "m. Kraków",
                    12345,
                    "Przedszkole  Samorządowe nr 1",
                    "ul. Floriańska",
                    "10 b",
                    null,
                    "31-021",
                    "Przedszkole",
                    "ogólnodostępne",
                    "publiczna",
                    100,
                    4,
                    92,
                    30,
                    "62",
                    "12-111-22-33",
                    "secret@example.pl",
                    "Gmina Miejska Kraków"),
                Arrays.asList(
                    "wielicki",
                    99999,
                    "Przedszkole w Wieliczce",
                    "ul. Krakowska",
                    "1",
                    null,
                    "32-020",
                    "Przedszkole",
                    "",
                    "publiczna",
                    50,
                    2,
                    45,
                    20,
                    25,
                    "12-999-88-77",
                    "wieliczka@example.pl",
                    "Gmina Wieliczka")));

    ParsedXlsxStream parsed =
        parser.parse(
            "przedszkola-2024-25", SchoolYear.YEAR_2024_2025, new ByteArrayInputStream(xlsx));

    assertThat(parsed.totalRows()).isEqualTo(2);
    assertThat(parsed.krakowPreschools()).hasSize(1);

    Preschool p = parsed.krakowPreschools().getFirst();
    assertThat(p.rspo()).isEqualTo("12345");
    assertThat(p.name()).isEqualTo("Przedszkole Samorządowe nr 1");
    assertThat(p.address().normalizedStreet()).isEqualTo("Floriańska");
    assertThat(p.address().houseNumber()).isEqualTo("10B");
    assertThat(p.institutionType()).isEqualTo("Przedszkole");
    assertThat(p.specificity()).isEqualTo("ogólnodostępne");
    assertThat(p.publicity()).isEqualTo("publiczna");

    PreschoolYearStats stats = p.yearlyStats().get(SchoolYear.YEAR_2024_2025);
    assertThat(stats.capacity()).isEqualTo(100);
    assertThat(stats.groupsCount()).isEqualTo(4);
    assertThat(stats.totalChildren()).isEqualTo(92);
    assertThat(stats.childrenByAge()).containsEntry(3, 30).containsEntry(4, 62);
  }

  @Test
  void shouldRejectCorruptStreamMissingColumnsAndNegativeNumbers() throws IOException {
    ByteArrayInputStream corruptStream =
        new ByteArrayInputStream("not-an-xlsx".getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> parser.parse("sio", SchoolYear.YEAR_2024_2025, corruptStream))
        .isInstanceOf(IncompleteDataException.class);

    byte[] missingColumnXlsx = TestXlsxBuilder.build(List.of(List.of("Powiat", "Nazwa")));
    ByteArrayInputStream missingColumnStream = new ByteArrayInputStream(missingColumnXlsx);
    assertThatThrownBy(() -> parser.parse("sio", SchoolYear.YEAR_2024_2025, missingColumnStream))
        .isInstanceOf(DataParsingException.class);

    byte[] negativeValueXlsx =
        TestXlsxBuilder.build(
            List.of(
                List.of(
                    "Powiat",
                    "idPodmiot",
                    "Nazwa placówki",
                    "Liczba miejsc",
                    "lba_oddz",
                    "lba_ucz"),
                List.of("m. Kraków", "100", "Przedszkole", -5, 2, 10)));
    ByteArrayInputStream negativeStream = new ByteArrayInputStream(negativeValueXlsx);
    assertThatThrownBy(() -> parser.parse("sio", SchoolYear.YEAR_2024_2025, negativeStream))
        .isInstanceOf(DataParsingException.class);

    byte[] invalidTextNumberXlsx =
        TestXlsxBuilder.build(
            List.of(
                List.of(
                    "Powiat",
                    "idPodmiot",
                    "Nazwa placówki",
                    "Liczba miejsc",
                    "lba_oddz",
                    "lba_ucz"),
                List.of("m. Kraków", "100", "Przedszkole", "abc", 2, 10)));
    ByteArrayInputStream invalidTextStream = new ByteArrayInputStream(invalidTextNumberXlsx);
    assertThatThrownBy(() -> parser.parse("sio", SchoolYear.YEAR_2024_2025, invalidTextStream))
        .isInstanceOf(DataParsingException.class);
  }
}
