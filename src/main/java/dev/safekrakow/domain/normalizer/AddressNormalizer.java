package dev.safekrakow.domain.normalizer;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class AddressNormalizer {

  public Address normalize(
      String rawStreet, String houseNumber, String apartmentNumber, String postcode) {
    return new Address(
        clean(rawStreet),
        extractPrefix(rawStreet),
        normalizeStreet(rawStreet),
        normalizeHouseNumber(houseNumber),
        clean(apartmentNumber),
        clean(postcode));
  }

  public StreetPrefix extractPrefix(String rawStreet) {
    String cleaned = clean(rawStreet);
    if (cleaned == null) {
      return StreetPrefix.NONE;
    }

    String lower = cleaned.toLowerCase(Locale.ROOT);
    for (StreetPrefix candidate : StreetPrefix.values()) {
      for (String rawPrefix : candidate.rawPrefixes()) {
        if (lower.startsWith(rawPrefix)) {
          return candidate;
        }
      }
    }
    return StreetPrefix.NONE;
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
      for (StreetPrefix candidate : StreetPrefix.values()) {
        for (String rawPrefix : candidate.rawPrefixes()) {
          if (lower.startsWith(rawPrefix)) {
            result = result.substring(rawPrefix.length()).trim();
            removed = true;
            break;
          }
        }
        if (removed) {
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
