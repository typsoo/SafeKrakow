package dev.safekrakow.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class LocalSnapshotStoreTest {

  @TempDir Path tempDir;

  private final JsonMapper jsonMapper = JsonMapper.builder().build();

  record SampleDto(String name, int count) {}

  @Test
  void shouldWriteAndReadSnapshotContent() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SnapshotKey key = new SnapshotKey("krakow", "kluby-dzieciece", "2025-12-31", "json");

    assertThat(store.read(key)).isEmpty();

    store.write(key, "{\"value\":[{\"Nazwa\":\"Klub 1\"}]}");

    assertThat(store.read(key)).contains("{\"value\":[{\"Nazwa\":\"Klub 1\"}]}");
    assertThat(tempDir.resolve("krakow/kluby-dzieciece_2025-12-31.json")).isRegularFile();
  }

  @Test
  void shouldWriteAndReadJsonByClassAndTypeReference() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SnapshotKey dtoKey = new SnapshotKey("sio", "przedszkola", "2024/25", "json");
    SnapshotKey mapKey = new SnapshotKey("geocoding", "gugik-addresses", "cache", "json");

    store.writeJson(dtoKey, new SampleDto("Przedszkole 1", 42));
    store.writeJson(mapKey, Map.of("k1", new SampleDto("A", 1)));

    assertThat(store.readJson(dtoKey, SampleDto.class))
        .contains(new SampleDto("Przedszkole 1", 42));
    assertThat(store.readJson(mapKey, new TypeReference<Map<String, SampleDto>>() {}))
        .contains(Map.of("k1", new SampleDto("A", 1)));
  }

  @Test
  void shouldThrowStorageExceptionOnCorruptJsonOrNullJsonWrite() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SnapshotKey key = new SnapshotKey("sio", "przedszkola", "2024/25", "json");
    store.write(key, "{not-valid-json");

    TypeReference<Map<String, String>> mapType = new TypeReference<>() {};
    assertThatThrownBy(() -> store.readJson(key, SampleDto.class))
        .isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> store.readJson(key, mapType)).isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> store.writeJson(key, null)).isInstanceOf(StorageException.class);
  }

  @Test
  void shouldBypassCacheWhenRefreshIsEnabledAndOverwriteOnWrite() {
    SnapshotKey key = new SnapshotKey("msip", "dzielnice", "2025-12-31", "json");
    LocalSnapshotStore initialStore =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    initialStore.write(key, "{\"version\":1}");

    LocalSnapshotStore refreshingStore =
        new LocalSnapshotStore(new StorageProperties(tempDir, true), jsonMapper);
    assertThat(refreshingStore.read(key)).isEmpty();

    refreshingStore.write(key, "{\"version\":2}");
    assertThat(initialStore.read(key)).contains("{\"version\":2}");
  }

  @Test
  void shouldIgnoreBlankExistingFile() throws IOException {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SnapshotKey key = new SnapshotKey("sio", "przedszkola", "2024/25", "json");
    Path path = tempDir.resolve(key.relativePath());
    Files.createDirectories(path.getParent());
    Files.writeString(path, "   \n  ", StandardCharsets.UTF_8);

    assertThat(store.read(key)).isEmpty();
  }

  @Test
  void shouldRejectBlankContentOrNullKey() {
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);
    SnapshotKey key = new SnapshotKey("krakow", "parki", "2025-12-31", "json");

    assertThatThrownBy(() -> store.write(key, "   ")).isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> store.write(key, null)).isInstanceOf(StorageException.class);
    assertThatThrownBy(() -> store.read(null)).isInstanceOf(StorageException.class);
  }

  @Test
  void shouldUseDefaultDirectoryWhenPropertyDirectoryIsNull() {
    StorageProperties props = new StorageProperties(null, false);
    assertThat(props.directory()).isEqualTo(Path.of("data"));
  }
}
