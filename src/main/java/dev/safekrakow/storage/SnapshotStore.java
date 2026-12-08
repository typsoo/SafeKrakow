package dev.safekrakow.storage;

import java.util.Optional;
import tools.jackson.core.type.TypeReference;

public interface SnapshotStore {

  Optional<String> read(SnapshotKey key);

  void write(SnapshotKey key, String content);

  <T> Optional<T> readJson(SnapshotKey key, Class<T> type);

  <T> Optional<T> readJson(SnapshotKey key, TypeReference<T> typeReference);

  void writeJson(SnapshotKey key, Object value);
}
