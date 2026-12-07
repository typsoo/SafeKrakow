package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.msip.DistrictBoundary;
import dev.safekrakow.importer.client.ImportHttpClient;
import dev.safekrakow.importer.completeness.CompletenessValidator;
import dev.safekrakow.importer.completeness.MsipCompletenessCheck;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.MsipDistrictsEndpoint;
import dev.safekrakow.importer.dto.msip.MsipDistrictFeatureDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictsResponseDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.msip.MsipJsonParser;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DistrictBoundaryLoader implements DataLoader<DistrictBoundary> {

  private static final String SOURCE_NAME = "dzielnice";

  private final ImportHttpClient httpClient;
  private final MsipJsonParser jsonParser;
  private final DataParser<MsipDistrictFeatureDto, DistrictBoundary> districtBoundaryParser;
  private final CompletenessValidator<MsipCompletenessCheck> completenessValidator;
  private final ImportEndpointsProperties properties;

  @Override
  public String sourceName() {
    return SOURCE_NAME;
  }

  @Override
  public List<DistrictBoundary> load() {
    MsipDistrictsEndpoint endpoint = properties.msipDistricts();
    String json = httpClient.fetchText(SOURCE_NAME, URI.create(endpoint.url()));

    MsipDistrictsResponseDto response = jsonParser.parseResponse(SOURCE_NAME, json);
    completenessValidator.validate(
        new MsipCompletenessCheck(SOURCE_NAME, endpoint.expectedCount(), response));

    return response.features().stream()
        .map(districtBoundaryParser::parse)
        .sorted(Comparator.comparingInt(DistrictBoundary::id))
        .toList();
  }
}
