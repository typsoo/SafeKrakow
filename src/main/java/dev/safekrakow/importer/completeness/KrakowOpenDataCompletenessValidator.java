package dev.safekrakow.importer.completeness;

import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class KrakowOpenDataCompletenessValidator
    implements CompletenessValidator<KrakowCompletenessCheck> {

  @Override
  public void validate(KrakowCompletenessCheck input) {
    String sourceName = input.sourceName();
    KrakowApiResponseDto<?> dataResponse = input.dataResponse();
    if (dataResponse == null || dataResponse.value() == null) {
      throw new IncompleteDataException(sourceName, null, 0, "Missing 'value' in data response");
    }

    int actualRows = dataResponse.value().size();
    long expectedRows =
        findExpectedRows(
            sourceName, input.expectedObjectName(), input.metadataResponse(), actualRows);

    if (actualRows != expectedRows) {
      throw new IncompleteDataException(
          sourceName, expectedRows, actualRows, "Row count mismatch with metadata");
    }
  }

  private long findExpectedRows(
      String sourceName,
      String expectedObjectName,
      KrakowApiResponseDto<MetadataEntryDto> metadataResponse,
      int actualRows) {
    List<MetadataEntryDto> entries =
        metadataResponse != null && metadataResponse.value() != null
            ? metadataResponse.value()
            : List.of();

    return entries.stream()
        .filter(
            e -> expectedObjectName.equalsIgnoreCase(e.objectName()) && e.numberOfRows() != null)
        .map(MetadataEntryDto::numberOfRows)
        .findFirst()
        .orElseThrow(() ->
            new IncompleteDataException(
                sourceName,
                null,
                actualRows,
                "Missing row count in metadata for '%s'".formatted(expectedObjectName)));
  }
}
