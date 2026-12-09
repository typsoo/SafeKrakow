package dev.safekrakow.summary.formatter;

import dev.safekrakow.summary.model.ImportSummary;

public interface SummaryFormatter {

  String format(ImportSummary summary);
}
