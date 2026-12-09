package dev.safekrakow.summary.model;

public record TotalsCheck(
    String metric,
    double locatedSum,
    double unlocatedSum,
    double importedTotal,
    boolean integerMetric) {

  private static final double EPSILON = 1e-4;

  public double combinedSum() {
    return locatedSum + unlocatedSum;
  }

  public boolean matches() {
    return Math.abs(combinedSum() - importedTotal) <= EPSILON;
  }
}
