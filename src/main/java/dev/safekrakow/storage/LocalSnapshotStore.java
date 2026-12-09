package dev.safekrakow.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class LocalSnapshotStore implements SnapshotStore {

  private final StorageProperties properties;
  private final JsonMapper jsonMapper;

  @Override
  public Optional<String> read(SnapshotKey key) {
    Path targetPath = resolveSafePath(key);
    if (properties.refresh()) {
      log.debug("Storage refresh enabled, bypassing local snapshot for {}", key.relativePath());
      return Optional.empty();
    }

    if (!Files.isRegularFile(targetPath)) {
      return Optional.empty();
    }

    try {
      String content = Files.readString(targetPath, StandardCharsets.UTF_8);
      if (content.isBlank()) {
        log.warn("Ignoring blank local snapshot at {}", targetPath);
        return Optional.empty();
      }
      log.info("Loaded local snapshot from {}", targetPath);
      return Optional.of(content);
    } catch (IOException ex) {
      throw new StorageException("Failed to read local snapshot from " + targetPath, ex);
    }
  }

  @Override
  public void write(SnapshotKey key, String content) {
    Path targetPath = resolveSafePath(key);
    if (content == null || content.isBlank()) {
      throw new StorageException("Refusing to write blank snapshot for " + key.relativePath());
    }

    Path parent = targetPath.getParent();
    if (parent == null) {
      throw new StorageException("Snapshot path has no parent directory: " + targetPath);
    }

    Path tempFile = null;
    try {
      Files.createDirectories(parent);
      tempFile = parent.resolve(key.fileName() + "." + UUID.randomUUID() + ".tmp");
      Files.writeString(tempFile, content, StandardCharsets.UTF_8);
      moveReplacing(tempFile, targetPath);
      log.info("Saved local snapshot to {}", targetPath);
    } catch (IOException ex) {
      deleteQuietly(tempFile);
      throw new StorageException("Failed to write local snapshot to " + targetPath, ex);
    }
  }

  @Override
  public <T> Optional<T> readJson(SnapshotKey key, Class<T> type) {
    return read(key).map(json -> parseJson(key, json, type));
  }

  @Override
  public <T> Optional<T> readJson(SnapshotKey key, TypeReference<T> typeReference) {
    return read(key).map(json -> parseJson(key, json, typeReference));
  }

  @Override
  public void writeJson(SnapshotKey key, Object value) {
    if (value == null) {
      throw new StorageException("Refusing to write null JSON snapshot for " + key.relativePath());
    }
    try {
      String json = jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(value);
      write(key, json);
    } catch (JacksonException ex) {
      throw new StorageException("Failed to serialize JSON snapshot for " + key.relativePath(), ex);
    }
  }

  private <T> T parseJson(SnapshotKey key, String json, Class<T> type) {
    try {
      return jsonMapper.readValue(json, type);
    } catch (JacksonException ex) {
      throw new StorageException("Failed to parse JSON snapshot for " + key.relativePath(), ex);
    }
  }

  private <T> T parseJson(SnapshotKey key, String json, TypeReference<T> typeReference) {
    try {
      return jsonMapper.readValue(json, typeReference);
    } catch (JacksonException ex) {
      throw new StorageException("Failed to parse JSON snapshot for " + key.relativePath(), ex);
    }
  }

  private Path resolveSafePath(SnapshotKey key) {
    if (key == null) {
      throw new StorageException("SnapshotKey must not be null");
    }
    Path root = properties.directory().toAbsolutePath().normalize();
    Path resolved = root.resolve(key.relativePath()).normalize();
    if (!resolved.startsWith(root)) {
      throw new StorageException("Resolved snapshot path escapes storage directory: " + resolved);
    }
    return resolved;
  }

  private static void moveReplacing(Path source, Path target) throws IOException {
    try {
      Files.move(
          source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException _) {
      Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private static void deleteQuietly(Path path) {
    if (path == null) {
      return;
    }
    try {
      Files.deleteIfExists(path);
    } catch (IOException ex) {
      log.warn("Failed to clean up temporary snapshot file {}: {}", path, ex.getMessage());
    }
  }
}
