package dev.safekrakow.importer.loader;

import java.util.List;

public interface DataLoader<T> {

  String sourceName();

  List<T> load();
}
