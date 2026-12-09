package dev.safekrakow.importer.completeness;

import dev.safekrakow.importer.dto.msip.MsipDistrictsResponseDto;
import dev.safekrakow.importer.exception.IncompleteDataException;
import org.springframework.stereotype.Component;

@Component
public class MsipCompletenessValidator implements CompletenessValidator<MsipCompletenessCheck> {

  @Override
  public void validate(MsipCompletenessCheck input) {
    String sourceName = input.sourceName();
    int expectedCount = input.expectedCount();
    MsipDistrictsResponseDto response = input.response();
    if (response == null) {
      throw new IncompleteDataException(sourceName, (long) expectedCount, 0, "Null MSIP response");
    }
    if (response.error() != null) {
      throw new IncompleteDataException(
          sourceName,
          (long) expectedCount,
          0,
          "MSIP returned error %s: %s"
              .formatted(response.error().code(), response.error().message()));
    }
    if (Boolean.TRUE.equals(response.exceededTransferLimit())) {
      int actual = response.features() == null ? 0 : response.features().size();
      throw new IncompleteDataException(
          sourceName,
          (long) expectedCount,
          actual,
          "MSIP response truncated (exceededTransferLimit=true)");
    }
    if (response.features() == null) {
      throw new IncompleteDataException(
          sourceName, (long) expectedCount, 0, "Missing 'features' in MSIP response");
    }

    int actualCount = response.features().size();
    if (actualCount != expectedCount) {
      throw new IncompleteDataException(
          sourceName,
          (long) expectedCount,
          actualCount,
          "District feature count mismatch in MSIP response");
    }
  }
}
