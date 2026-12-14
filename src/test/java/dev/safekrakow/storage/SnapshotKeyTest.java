package dev.safekrakow.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SnapshotKeyTest {

  @Test
  void shouldFormatRelativePathAndSanitizeSchoolYear() {
    SnapshotKey key = new SnapshotKey("SIO", "Przedszkola", "2024/25", ".JSON");

    assertThat(key.category()).isEqualTo("sio");
    assertThat(key.sourceName()).isEqualTo("przedszkola");
    assertThat(key.period()).isEqualTo("2024-25");
    assertThat(key.extension()).isEqualTo("json");
    assertThat(key.fileName()).isEqualTo("przedszkola_2024-25.json");
    assertThat(key.relativePath()).isEqualTo(Path.of("sio", "przedszkola_2024-25.json"));
  }

  @Test
  void shouldSanitizePathTraversalCharacters() {
    SnapshotKey key = new SnapshotKey("../krakow", "../../kluby dzieciece", "2025-12-31", "json");

    assertThat(key.category()).isEqualTo("krakow");
    assertThat(key.sourceName()).isEqualTo("kluby-dzieciece");
    assertThat(key.relativePath()).isEqualTo(Path.of("krakow", "kluby-dzieciece_2025-12-31.json"));
  }

  @Test
  void shouldRejectBlankFieldsAndInvalidExtension() {
    assertThatThrownBy(() -> new SnapshotKey(" ", "source", "2025-12-31", "json"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new SnapshotKey("krakow", "source", "...", "json"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new SnapshotKey("krakow", "source", "2025-12-31", "json/bad"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
