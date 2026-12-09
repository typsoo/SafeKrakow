package dev.safekrakow.importer.dto.sio;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SioResourceMetadataDto(Data data) {

  public Long expectedFileBytes() {
    if (data == null || data.attributes() == null) {
      return null;
    }
    Long fileSize = data.attributes().fileSize();
    return fileSize != null && fileSize > 0 ? fileSize : null;
  }

  public String resolvedFileUrl() {
    if (data == null || data.attributes() == null) {
      return null;
    }
    Attributes attrs = data.attributes();
    if (isNotBlank(attrs.fileUrl())) {
      return attrs.fileUrl().trim();
    }
    if (isNotBlank(attrs.downloadUrl())) {
      return attrs.downloadUrl().trim();
    }
    return null;
  }

  private static boolean isNotBlank(String value) {
    return value != null && !value.isBlank();
  }

  public record Data(String id, Attributes attributes) {}

  public record Attributes(
      String title,
      @JsonProperty("file_url") String fileUrl,
      @JsonProperty("download_url") String downloadUrl,
      @JsonProperty("file_size") Long fileSize,
      String format,
      @JsonProperty("data_date") String dataDate) {}
}
