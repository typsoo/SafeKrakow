package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.importer.client.SioClient;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.SioCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioFileFetchResult;
import dev.safekrakow.importer.parser.sio.PreschoolMerger;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PreschoolLoader implements DataLoader<Preschool> {

  private static final String SOURCE_NAME = "przedszkola";

  private final SioClient client;
  private final CompletenessValidator<SioCompletenessCheck> completenessValidator;
  private final PreschoolMerger preschoolMerger;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<Preschool> load() {
    List<Preschool> allEntries =
        Stream.of(
                loadYear(
                    "przedszkola-2024-25",
                    SchoolYear.YEAR_2024_2025,
                    properties.sioPreschools2024()),
                loadYear(
                    "przedszkola-2025-26",
                    SchoolYear.YEAR_2025_2026,
                    properties.sioPreschools2025()))
            .flatMap(List::stream)
            .toList();

    return preschoolMerger.merge(allEntries);
  }

  private List<Preschool> loadYear(
      String yearSourceName, SchoolYear schoolYear, SioResourceEndpoint endpoint) {
    SioFileFetchResult result = client.fetch(yearSourceName, schoolYear, endpoint);

    completenessValidator.validate(
        new SioCompletenessCheck(
            yearSourceName,
            result.bytesRead(),
            result.expectedMetadataBytes(),
            result.totalRows(),
            result.krakowPreschools().size()));

    return result.krakowPreschools();
  }
}
