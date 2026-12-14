package dev.safekrakow.domain.model.facility;

public enum SchoolYear {
  YEAR_2024_2025("2024/25"),
  YEAR_2025_2026("2025/26");

  private final String label;

  SchoolYear(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
