package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.krakow.Park;
import dev.safekrakow.domain.model.krakow.ParkCategory;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.ParkDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.krakow.ParkParser;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class ParkLoader implements DataLoader<Park> {

  private static final TypeReference<KrakowApiResponseDto<ParkDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowTableLoader tableLoader;
  private final DataParser<ParkParser.Input, Park> parkParser;
  private final ImportEndpointsProperties properties;

  @Override
  public List<Park> load() {
    return Stream.of(
            loadByCategory("parki-miejskie", properties.cityParks(), ParkCategory.CITY),
            loadByCategory("parki-kieszonkowe", properties.pocketParks(), ParkCategory.POCKET))
        .flatMap(List::stream)
        .toList();
  }

  private List<Park> loadByCategory(
      String tableSourceName, KrakowTableEndpoint endpoint, ParkCategory category) {
    return tableLoader.loadTable(
        tableSourceName,
        endpoint,
        RESPONSE_TYPE,
        dto -> parkParser.parse(new ParkParser.Input(dto, category)));
  }
}
