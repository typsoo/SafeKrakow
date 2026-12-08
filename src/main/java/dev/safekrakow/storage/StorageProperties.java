package dev.safekrakow.storage;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "safekrakow.storage")
public record StorageProperties(Path directory, boolean refresh) {

  private static final Path DEFAULT_DIRECTORY = Path.of("data");

  public StorageProperties {
    directory = directory == null ? DEFAULT_DIRECTORY : directory;
  }
}
