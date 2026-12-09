package dev.safekrakow.locator.geocoding;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.StorageProperties;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class CachingAddressGeocoderTest {

  @TempDir Path tempDir;

  private final JsonMapper jsonMapper = JsonMapper.builder().build();

  @Test
  void shouldCacheFoundResultAndReuseAcrossRestartsWithoutCallingDelegate() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    AtomicInteger calls = new AtomicInteger();
    AddressGeocoder delegate =
        address -> {
          calls.incrementAndGet();
          return new GeocodingResult.Found(new Point2D(575653.67, 244497.43), 1.0);
        };

    CachingAddressGeocoder firstRun = new CachingAddressGeocoder(delegate, store);
    Address address = new Address("ul. Żaglowa", "Żaglowa", "13B", null, "31-979");

    GeocodingResult first = firstRun.geocode(address);
    GeocodingResult second = firstRun.geocode(address);

    assertThat(first).isEqualTo(new GeocodingResult.Found(new Point2D(575653.67, 244497.43), 1.0));
    assertThat(second).isEqualTo(first);
    assertThat(calls.get()).isEqualTo(1);

    CachingAddressGeocoder secondRun =
        new CachingAddressGeocoder(
            ignored -> {
              throw new AssertionError("Delegate must not be called on cached restart");
            },
            store);

    GeocodingResult reloaded = secondRun.geocode(address);
    assertThat(reloaded).isEqualTo(first);
  }

  @Test
  void shouldCacheNotFoundButNotCacheTransientErrors() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    AtomicInteger notFoundCalls = new AtomicInteger();
    AtomicInteger parseErrorCalls = new AtomicInteger();
    AtomicInteger errorCalls = new AtomicInteger();

    AddressGeocoder delegate =
        address -> {
          if ("Nieznana".equals(address.normalizedStreet())) {
            notFoundCalls.incrementAndGet();
            return new GeocodingResult.NotFound("No match");
          }
          if ("Krzywa".equals(address.normalizedStreet())) {
            parseErrorCalls.incrementAndGet();
            return new GeocodingResult.Error("Failed to parse GUGiK response for 'Krzywa'");
          }
          errorCalls.incrementAndGet();
          return new GeocodingResult.Error("GUGiK HTTP error: 503");
        };

    CachingAddressGeocoder geocoder = new CachingAddressGeocoder(delegate, store);
    Address notFoundAddr = new Address("ul. Nieznana", "Nieznana", "1", null, null);
    Address parseErrorAddr = new Address("ul. Krzywa", "Krzywa", "2", null, null);
    Address errorAddr = new Address("ul. Awaria", "Awaria", "5", null, null);

    assertThat(geocoder.geocode(notFoundAddr)).isInstanceOf(GeocodingResult.NotFound.class);
    assertThat(geocoder.geocode(notFoundAddr)).isInstanceOf(GeocodingResult.NotFound.class);
    assertThat(notFoundCalls.get()).isEqualTo(1);

    assertThat(geocoder.geocode(parseErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(geocoder.geocode(parseErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(parseErrorCalls.get()).isEqualTo(1);

    assertThat(geocoder.geocode(errorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(geocoder.geocode(errorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(errorCalls.get()).isEqualTo(2);
  }

  @Test
  void shouldDistinguishOsiedleKeyAndRecoverFromCorruptCacheFile() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    store.write(new SnapshotKey("geocoding", "gugik-addresses", "cache", "json"), "{corrupt-json");

    Address osiedle = new Address("os. Słoneczne", "Słoneczne", "1", null, null);
    Address street = new Address("ul. Słoneczne", "Słoneczne", "1", null, null);
    assertThat(CachingAddressGeocoder.buildCacheKey(osiedle))
        .isNotEqualTo(CachingAddressGeocoder.buildCacheKey(street));
    assertThat(CachingAddressGeocoder.buildCacheKey(null)).isNull();

    CachingAddressGeocoder geocoder =
        new CachingAddressGeocoder(
            addr -> new GeocodingResult.Found(new Point2D(10.0, 20.0), 0.95), store);

    GeocodingResult result = geocoder.geocode(osiedle);
    assertThat(result).isEqualTo(new GeocodingResult.Found(new Point2D(10.0, 20.0), 0.95));
  }
}
