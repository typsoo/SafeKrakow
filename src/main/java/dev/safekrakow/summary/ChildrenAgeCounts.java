package dev.safekrakow.summary;

record ChildrenAgeCounts(int age0To2, int age3To6) {

  static final ChildrenAgeCounts EMPTY = new ChildrenAgeCounts(0, 0);

  ChildrenAgeCounts add(int age, int count) {
    if (age >= 0 && age <= 2) {
      return new ChildrenAgeCounts(age0To2 + count, age3To6);
    }
    if (age >= 3 && age <= 6) {
      return new ChildrenAgeCounts(age0To2, age3To6 + count);
    }
    return this;
  }
}
