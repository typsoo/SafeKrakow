package dev.safekrakow.importer.parser;

public interface DataParser<I, O> {

  O parse(I input);
}
