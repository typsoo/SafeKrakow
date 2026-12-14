package dev.safekrakow.importer.completeness;

import dev.safekrakow.importer.exception.IncompleteDataException;
import org.springframework.stereotype.Component;

@Component
public class SioCompletenessValidator implements CompletenessValidator<SioCompletenessCheck> {

  @Override
  public void validate(SioCompletenessCheck input) {
    String sourceName = input.sourceName();
    long bytesRead = input.bytesRead();

    if (bytesRead <= 0) {
      throw new IncompleteDataException(
          sourceName, input.expectedMetadataBytes(), 0, "Empty SIO file stream");
    }
    if (input.expectedMetadataBytes() != null
        && input.expectedMetadataBytes() > 0
        && bytesRead != input.expectedMetadataBytes()) {
      throw new IncompleteDataException(
          sourceName,
          input.expectedMetadataBytes(),
          bytesRead,
          "SIO file size mismatch with dane.gov.pl metadata");
    }
    if (input.totalRows() <= 0) {
      throw new IncompleteDataException(sourceName, null, 0, "SIO file contains no data rows");
    }
    if (input.krakowRows() <= 0) {
      throw new IncompleteDataException(
          sourceName, null, 0, "No rows found for powiat 'm. Kraków'");
    }
  }
}
