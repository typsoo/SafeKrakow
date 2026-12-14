package dev.safekrakow.locator.geocoding;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.SnapshotStore;
import dev.safekrakow.storage.StorageException;
import jakarta.annotation.PreDestroy;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Slf4j
@Primary
@Component
public class CachingAddressGeocoder implements AddressGeocoder {

  private static final SnapshotKey CACHE_KEY =
      new SnapshotKey("geocoding", "gugik-addresses", "cache", "json");
  private static final TypeReference<Map<String, CachedGeocodingEntry>> CACHE_TYPE =
      new TypeReference<>() {};
  private static final int DEFAULT_FLUSH_INTERVAL = 50;

  private final AddressGeocoder delegate;
  private final SnapshotStore snapshotStore;
  private final int flushInterval;

  private Map<String, CachedGeocodingEntry> cache;
  private int pendingWrites;

  @Autowired
  public CachingAddressGeocoder(GugikAddressGeocoder delegate, SnapshotStore snapshotStore) {
    this((AddressGeocoder) delegate, snapshotStore, DEFAULT_FLUSH_INTERVAL);
  }

  CachingAddressGeocoder(AddressGeocoder delegate, SnapshotStore snapshotStore) {
    this(delegate, snapshotStore, DEFAULT_FLUSH_INTERVAL);
  }

  CachingAddressGeocoder(AddressGeocoder delegate, SnapshotStore snapshotStore, int flushInterval) {
    this.delegate = delegate;
    this.snapshotStore = snapshotStore;
    this.flushInterval = Math.max(1, flushInterval);
  }

  @Override
  public GeocodingResult geocode(Address address) {
    String key = buildCacheKey(address);
    if (key == null) {
      return delegate.geocode(address);
    }

    Map<String, CachedGeocodingEntry> entries = getOrLoadCache();
    CachedGeocodingEntry cached = entries.get(key);
    if (cached != null && cached.status() != null) {
      return cached.toResult();
    }

    GeocodingResult result = delegate.geocode(address);
    if (isCacheable(result)) {
      entries.put(key, CachedGeocodingEntry.fromResult(result));
      pendingWrites++;
      if (pendingWrites >= flushInterval) {
        flush();
      }
    }
    return result;
  }

  @Override
  @PreDestroy
  public void flush() {
    if (cache == null || pendingWrites == 0) {
      return;
    }
    try {
      snapshotStore.writeJson(CACHE_KEY, new TreeMap<>(cache));
      pendingWrites = 0;
    } catch (StorageException ex) {
      log.warn("Failed to persist geocoding cache: {}", ex.getMessage());
    }
  }

  private static boolean isCacheable(GeocodingResult result) {
    return switch (result) {
      case GeocodingResult.Found _, GeocodingResult.NotFound _ -> true;
      case GeocodingResult.Error(_, boolean cacheable) -> cacheable;
    };
  }

  private Map<String, CachedGeocodingEntry> getOrLoadCache() {
    if (cache != null) {
      return cache;
    }
    Map<String, CachedGeocodingEntry> loaded = new HashMap<>();
    try {
      snapshotStore.readJson(CACHE_KEY, CACHE_TYPE).ifPresent(loaded::putAll);
    } catch (StorageException ex) {
      log.warn("Failed to load geocoding cache, starting fresh: {}", ex.getMessage());
    }
    cache = loaded;
    return cache;
  }

  static String buildCacheKey(Address address) {
    if (address == null) {
      return null;
    }
    String street = firstNonBlank(address.normalizedStreet(), address.rawStreet());
    String houseNumber = firstNonBlank(address.houseNumber(), null);
    if (street == null || houseNumber == null) {
      return null;
    }

    String prefix = isOsiedle(address.rawStreet()) ? "osiedle " : "";
    return (prefix + street + "|" + houseNumber).toLowerCase(Locale.ROOT);
  }

  private static String firstNonBlank(String primary, String fallback) {
    if (primary != null && !primary.isBlank()) {
      return primary.trim();
    }
    if (fallback != null && !fallback.isBlank()) {
      return fallback.trim();
    }
    return null;
  }

  private static boolean isOsiedle(String rawStreet) {
    if (rawStreet == null) {
      return false;
    }
    String lower = rawStreet.trim().toLowerCase(Locale.ROOT);
    return lower.startsWith("os.") || lower.startsWith("os ") || lower.startsWith("osiedle ");
  }
}
