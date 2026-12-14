package dev.safekrakow.locator.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.msip.Point2D;
import dev.safekrakow.locator.geocoding.CachedGeocodingEntry.Status;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import dev.safekrakow.storage.StorageException;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.type.TypeReference;

@ExtendWith(MockitoExtension.class)
class CachingAddressGeocoderTest {

  private static final SnapshotKey CACHE_KEY =
      new SnapshotKey("geocoding", "gugik-addresses", "cache", "json");

  @Mock private AddressGeocoder delegate;
  @Mock private SnapshotStore snapshotStore;

  @Captor private ArgumentCaptor<Map<String, CachedGeocodingEntry>> cacheCaptor;

  @Test
  @SuppressWarnings("unchecked")
  void shouldCacheFoundResultInMemoryAndPersistOnFlush() {
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenReturn(Optional.empty());
    Address address =
        new Address("ul. Żaglowa", StreetPrefix.ULICA, "Żaglowa", "13B", null, "31-979");
    GeocodingResult found = new GeocodingResult.Found(new Point2D(575653.67, 244497.43), 1.0);
    when(delegate.geocode(address)).thenReturn(found);

    CachingAddressGeocoder geocoder = new CachingAddressGeocoder(delegate, snapshotStore);

    GeocodingResult first = geocoder.geocode(address);
    GeocodingResult second = geocoder.geocode(address);

    assertThat(first).isEqualTo(found);
    assertThat(second).isEqualTo(found);
    verify(delegate, times(1)).geocode(address);
    verify(snapshotStore, never()).writeJson(any(), any());

    geocoder.flush();
    geocoder.flush();

    verify(snapshotStore, times(1)).writeJson(eq(CACHE_KEY), cacheCaptor.capture());
    assertThat(cacheCaptor.getValue())
        .containsEntry(
            "żaglowa|13b", new CachedGeocodingEntry(Status.FOUND, 575653.67, 244497.43, 1.0, null));
  }

  @Test
  @SuppressWarnings("unchecked")
  void shouldAutoFlushWhenPendingWritesReachBatchInterval() {
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenReturn(Optional.empty());
    Address firstAddress =
        new Address("ul. Floriańska", StreetPrefix.ULICA, "Floriańska", "1", null, "31-019");
    Address secondAddress =
        new Address("ul. Grodzka", StreetPrefix.ULICA, "Grodzka", "2", null, "31-006");
    when(delegate.geocode(firstAddress))
        .thenReturn(new GeocodingResult.Found(new Point2D(10.0, 20.0), 1.0));
    when(delegate.geocode(secondAddress))
        .thenReturn(new GeocodingResult.Found(new Point2D(30.0, 40.0), 0.9));

    CachingAddressGeocoder geocoder = new CachingAddressGeocoder(delegate, snapshotStore, 2);

    geocoder.geocode(firstAddress);
    verify(snapshotStore, never()).writeJson(any(), any());

    geocoder.geocode(secondAddress);
    verify(snapshotStore, times(1)).writeJson(eq(CACHE_KEY), cacheCaptor.capture());
    assertThat(cacheCaptor.getValue()).containsKeys("floriańska|1", "grodzka|2");
  }

  @Test
  @SuppressWarnings("unchecked")
  void shouldReusePreloadedCacheWithoutCallingDelegate() {
    Map<String, CachedGeocodingEntry> preloaded =
        Map.of(
            "żaglowa|13b", new CachedGeocodingEntry(Status.FOUND, 575653.67, 244497.43, 1.0, null));
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenReturn(Optional.of(preloaded));

    CachingAddressGeocoder geocoder = new CachingAddressGeocoder(delegate, snapshotStore);
    Address address =
        new Address("ul. Żaglowa", StreetPrefix.ULICA, "Żaglowa", "13B", null, "31-979");

    GeocodingResult result = geocoder.geocode(address);

    assertThat(result).isEqualTo(new GeocodingResult.Found(new Point2D(575653.67, 244497.43), 1.0));
    verifyNoInteractions(delegate);
  }

  @Test
  @SuppressWarnings("unchecked")
  void shouldCacheNotFoundAndCacheableErrorButNotTransientError() {
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenReturn(Optional.empty());

    Address notFoundAddr =
        new Address("ul. Nieznana", StreetPrefix.ULICA, "Nieznana", "1", null, null);
    Address parseErrorAddr =
        new Address("ul. Krzywa", StreetPrefix.ULICA, "Krzywa", "2", null, null);
    Address transientErrorAddr =
        new Address("ul. Awaria", StreetPrefix.ULICA, "Awaria", "5", null, null);

    when(delegate.geocode(notFoundAddr)).thenReturn(new GeocodingResult.NotFound("No match"));
    when(delegate.geocode(parseErrorAddr))
        .thenReturn(new GeocodingResult.Error("Failed to parse GUGiK response", true));
    when(delegate.geocode(transientErrorAddr))
        .thenReturn(new GeocodingResult.Error("GUGiK HTTP error: 503", false));

    CachingAddressGeocoder geocoder = new CachingAddressGeocoder(delegate, snapshotStore);

    assertThat(geocoder.geocode(notFoundAddr)).isInstanceOf(GeocodingResult.NotFound.class);
    assertThat(geocoder.geocode(notFoundAddr)).isInstanceOf(GeocodingResult.NotFound.class);
    verify(delegate, times(1)).geocode(notFoundAddr);

    assertThat(geocoder.geocode(parseErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(geocoder.geocode(parseErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    verify(delegate, times(1)).geocode(parseErrorAddr);

    assertThat(geocoder.geocode(transientErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    assertThat(geocoder.geocode(transientErrorAddr)).isInstanceOf(GeocodingResult.Error.class);
    verify(delegate, times(2)).geocode(transientErrorAddr);
  }

  @Test
  @SuppressWarnings("unchecked")
  void shouldRecoverFromCorruptCacheAndIgnoreLegacyEntriesWithoutStatus() {
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenThrow(new StorageException("Corrupt cache", new IllegalStateException()));
    Address osiedle =
        new Address("os. Słoneczne", StreetPrefix.OSIEDLE, "Słoneczne", "1", null, null);
    GeocodingResult found = new GeocodingResult.Found(new Point2D(10.0, 20.0), 0.95);
    when(delegate.geocode(osiedle)).thenReturn(found);

    CachingAddressGeocoder recoveringGeocoder = new CachingAddressGeocoder(delegate, snapshotStore);

    assertThat(recoveringGeocoder.geocode(osiedle)).isEqualTo(found);
    verify(delegate, times(1)).geocode(osiedle);

    Map<String, CachedGeocodingEntry> legacyCache =
        Map.of("osiedle słoneczne|1", new CachedGeocodingEntry(null, 10.0, 20.0, 0.95, null));
    when(snapshotStore.readJson(eq(CACHE_KEY), any(TypeReference.class)))
        .thenReturn(Optional.of(legacyCache));

    CachingAddressGeocoder legacyGeocoder = new CachingAddressGeocoder(delegate, snapshotStore);
    assertThat(legacyGeocoder.geocode(osiedle)).isEqualTo(found);
    verify(delegate, times(2)).geocode(osiedle);
  }

  @Test
  void shouldBuildCanonicalKeysForStreetPrefixesAndConvertCachedEntries() {
    Address osiedle =
        new Address("os. Słoneczne", StreetPrefix.OSIEDLE, "Słoneczne", "1", null, null);
    Address street = new Address("ul. Słoneczne", StreetPrefix.ULICA, "Słoneczne", "1", null, null);
    Address bareStreet = new Address("Słoneczne", StreetPrefix.NONE, "Słoneczne", "1", null, null);
    Address aleja = new Address("al. Pokoju", StreetPrefix.ALEJA, "Pokoju", "10", null, null);
    Address plac =
        new Address(
            "pl. Wszystkich Świętych", StreetPrefix.PLAC, "Wszystkich Świętych", "1", null, null);

    assertThat(CachingAddressGeocoder.buildCacheKey(osiedle))
        .isEqualTo("osiedle słoneczne|1")
        .isNotEqualTo(CachingAddressGeocoder.buildCacheKey(street));
    assertThat(CachingAddressGeocoder.buildCacheKey(street))
        .isEqualTo("słoneczne|1")
        .isEqualTo(CachingAddressGeocoder.buildCacheKey(bareStreet));
    assertThat(CachingAddressGeocoder.buildCacheKey(aleja)).isEqualTo("aleja pokoju|10");
    assertThat(CachingAddressGeocoder.buildCacheKey(plac)).isEqualTo("plac wszystkich świętych|1");
    assertThat(CachingAddressGeocoder.buildCacheKey(null)).isNull();

    assertThat(new CachedGeocodingEntry(Status.FOUND, null, null, null, null).toResult())
        .isInstanceOf(GeocodingResult.Error.class);
    assertThat(new CachedGeocodingEntry(Status.ERROR, null, null, null, "bad json").toResult())
        .isEqualTo(new GeocodingResult.Error("bad json", true));
    assertThat(new CachedGeocodingEntry(Status.NOT_FOUND, null, null, null, "missing").toResult())
        .isEqualTo(new GeocodingResult.NotFound("missing"));
  }
}
