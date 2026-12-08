package dev.safekrakow.domain.normalizer;

import dev.safekrakow.domain.model.common.Address;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class AddressNormalizer {

  private static final List<String> STREET_PREFIXES =
      List.of(
          "ul. ",
          "ul ",
          "ulica ",
          "al. ",
          "al ",
          "aleja ",
          "os. ",
          "os ",
          "osiedle ",
          "pl. ",
          "pl ",
          "plac ");

  public Address normalize(
      String rawStreet, String houseNumber, String apartmentNumber, String postcode) {

    return new Address(
        clean(rawStreet),
        normalizeStreet(rawStreet),
        normalizeHouseNumber(houseNumber),
        clean(apartmentNumber),
        clean(postcode));
  }

  public String normalizeStreet(String street) {
    String result = clean(street);
    if (result == null) {
      return null;
    }

    boolean removed;
    do {
      removed = false;
      String lower = result.toLowerCase(Locale.ROOT);
      for (String prefix : STREET_PREFIXES) {
        if (lower.startsWith(prefix)) {
          result = result.substring(prefix.length()).trim();
          removed = true;
          break;
        }
      }
    } while (removed);

    return result;
  }

  public String normalizeHouseNumber(String houseNumber) {
    String result = clean(houseNumber);
    if (result == null) {
      return null;
    }
    return result.replace(" ", "").toUpperCase(Locale.ROOT);
  }

  private String clean(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim().replaceAll("\\s+", " ");
    return trimmed.isEmpty() ? null : trimmed;
  }
}
