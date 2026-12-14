package dev.safekrakow.importer.loader;

import dev.safekrakow.domain.model.facility.KidsClub;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.dto.krakow.KidsClubDto;
import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.parser.DataParser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
public class KidsClubLoader implements DataLoader<KidsClub> {

  private static final TypeReference<KrakowApiResponseDto<KidsClubDto>> RESPONSE_TYPE =
      new TypeReference<>() {};

  private final KrakowTableLoader tableLoader;
  private final DataParser<KidsClubDto, KidsClub> kidsClubParser;
  private final ImportEndpointsProperties properties;

  @Override
  public List<KidsClub> load() {
    return tableLoader.loadTable(
        "kluby-dzieciece", properties.kidsClubs(), RESPONSE_TYPE, kidsClubParser::parse);
  }
}
