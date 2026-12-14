package dev.safekrakow.importer.client;

public record KrakowOpenDataPayload(
    String sourceName, String expectedObjectName, String dataJson, String metadataJson) {}
