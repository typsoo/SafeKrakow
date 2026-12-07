package dev.safekrakow.importer.completeness;

public interface CompletenessValidator<T> {

  void validate(T input);
}
