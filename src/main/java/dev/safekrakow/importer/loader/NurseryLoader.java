package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.facility.Nursery;
import dev.safekrakow.domain.model.facility.NurseryType;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.NurseryDto;
import dev.safekrakow.importer.parser.DataParser;
import dev.safekrakow.importer.parser.krakow.NurseryParser;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class NurseryLoader implements DataLoader<Nursery> {

  private static final TypeReference<KrakowApiResponseDto<NurseryDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowTableLoader tableLoader;
  private final DataParser<NurseryParser.Input, Nursery> nurseryParser;
  private final ImportEndpointsProperties properties;

  @Override
  public List<Nursery> load() {
    return Stream.of(
            loadByType(
                "zlobki-samorzadowe", properties.municipalNurseries(), NurseryType.MUNICIPAL),
            loadByType("zlobki-prywatne", properties.privateNurseries(), NurseryType.PRIVATE),
            loadByType(
                "zlobki-zlecenie-gmk",
                properties.commissionedNurseries(),
                NurseryType.COMMISSIONED))
        .flatMap(List::stream)
        .toList();
  }

  private List<Nursery> loadByType(
      String tableSourceName, KrakowTableEndpoint endpoint, NurseryType type) {
    return tableLoader.loadTable(
        tableSourceName,
        endpoint,
        RESPONSE_TYPE,
        dto -> nurseryParser.parse(new NurseryParser.Input(dto, type)));
  }
}
