package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.krakow.ResidentRecord;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.ResidentDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.krakow.ResidentParser;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class ResidentLoader implements DataLoader<ResidentRecord> {

  private static final TypeReference<KrakowApiResponseDto<ResidentDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowTableLoader tableLoader;
  private final DataParser<ResidentParser.Input, ResidentRecord> residentParser;
  private final ImportEndpointsProperties properties;

  @Override
  public List<ResidentRecord> load() {
    return Stream.of(
            loadSnapshot("mieszkancy-2023", properties.residents2023(), 2023),
            loadSnapshot("mieszkancy-2024", properties.residents2024(), 2024),
            loadSnapshot("mieszkancy-2025", properties.residents2025(), 2025))
        .flatMap(List::stream)
        .toList();
  }

  private List<ResidentRecord> loadSnapshot(
      String tableSourceName, KrakowTableEndpoint endpoint, int snapshotYear) {
    return tableLoader.loadTable(
        tableSourceName,
        endpoint,
        RESPONSE_TYPE,
        dto -> residentParser.parse(new ResidentParser.Input(dto, snapshotYear)));
  }
}
