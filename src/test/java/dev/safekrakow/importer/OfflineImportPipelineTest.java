package dev.safekrakow.importer;

import static org.assertj.core.api.Assertions.assertThat;

import dev.safekrakow.domain.model.ImportedDataset;
import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.facility.Preschool;
import dev.safekrakow.domain.model.facility.PreschoolYearStats;
import dev.safekrakow.domain.model.facility.SchoolYear;
import dev.safekrakow.domain.normalizer.AddressNormalizer;
import dev.safekrakow.importer.client.ImportHttpClient;
import dev.safekrakow.importer.client.KrakowOpenDataClient;
import dev.safekrakow.importer.client.MsipClient;
import dev.safekrakow.importer.client.SioClient;
import dev.safekrakow.importer.completeness.KrakowOpenDataCompletenessValidator;
import dev.safekrakow.importer.completeness.MsipCompletenessValidator;
import dev.safekrakow.importer.completeness.SioCompletenessValidator;
import dev.safekrakow.importer.config.ImportEndpointsProperties;
import dev.safekrakow.importer.config.ImportEndpointsProperties.KrakowTableEndpoint;
import dev.safekrakow.importer.config.ImportEndpointsProperties.MsipDistrictsEndpoint;
import dev.safekrakow.importer.config.ImportEndpointsProperties.SioResourceEndpoint;
import dev.safekrakow.importer.dto.sio.SioCachedSnapshotDto;
import dev.safekrakow.importer.loader.DistrictBoundaryLoader;
import dev.safekrakow.importer.loader.KidsClubLoader;
import dev.safekrakow.importer.loader.NurseryLoader;
import dev.safekrakow.importer.loader.ParkLoader;
import dev.safekrakow.importer.loader.PreschoolLoader;
import dev.safekrakow.importer.loader.ResidentLoader;
import dev.safekrakow.importer.parser.krakow.KidsClubParser;
import dev.safekrakow.importer.parser.krakow.KrakowJsonParser;
import dev.safekrakow.importer.parser.krakow.NurseryParser;
import dev.safekrakow.importer.parser.krakow.ParkParser;
import dev.safekrakow.importer.parser.krakow.ResidentParser;
import dev.safekrakow.importer.parser.msip.DistrictBoundaryParser;
import dev.safekrakow.importer.parser.msip.MsipJsonParser;
import dev.safekrakow.importer.parser.sio.PreschoolMerger;
import dev.safekrakow.importer.parser.sio.SioMetadataJsonParser;
import dev.safekrakow.importer.parser.sio.xlsx.SioXlsxStreamParser;
import dev.safekrakow.storage.LocalSnapshotStore;
import dev.safekrakow.storage.SnapshotKey;
import dev.safekrakow.storage.StorageProperties;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class OfflineImportPipelineTest {

  @TempDir Path tempDir;

  @Test
  void shouldImportAllDatasetsCompletelyOfflineFromSavedFixtures() throws IOException {
    JsonMapper jsonMapper = JsonMapper.builder().build();
    LocalSnapshotStore store =
        new LocalSnapshotStore(new StorageProperties(tempDir, false), jsonMapper);

    seedSavedSnapshots(store);

    ImportHttpClient forbiddenNetworkClient =
        new ImportHttpClient(RestClient.builder()) {
          @Override
          public String fetchText(String sourceName, URI uri) {
            throw new AssertionError("Network call must not happen during offline test: " + uri);
          }

          @Override
          public byte[] fetchBytes(String sourceName, URI uri) {
            throw new AssertionError("Network call must not happen during offline test: " + uri);
          }
        };

    ImportEndpointsProperties properties = buildProperties();
    AddressNormalizer normalizer = new AddressNormalizer();
    KrakowOpenDataClient krakowClient =
        new KrakowOpenDataClient(forbiddenNetworkClient, properties, store);
    MsipClient msipClient = new MsipClient(forbiddenNetworkClient, store);
    SioClient sioClient =
        new SioClient(
            forbiddenNetworkClient,
            new SioMetadataJsonParser(jsonMapper),
            new SioXlsxStreamParser(normalizer),
            store);

    KrakowJsonParser krakowJsonParser = new KrakowJsonParser(jsonMapper);
    KrakowOpenDataCompletenessValidator krakowValidator = new KrakowOpenDataCompletenessValidator();

    KidsClubLoader kidsClubLoader =
        new KidsClubLoader(
            krakowClient,
            krakowJsonParser,
            new KidsClubParser(normalizer),
            krakowValidator,
            properties);
    NurseryLoader nurseryLoader =
        new NurseryLoader(
            krakowClient,
            krakowJsonParser,
            new NurseryParser(normalizer),
            krakowValidator,
            properties);
    ParkLoader parkLoader =
        new ParkLoader(
            krakowClient, krakowJsonParser, new ParkParser(), krakowValidator, properties);
    ResidentLoader residentLoader =
        new ResidentLoader(
            krakowClient, krakowJsonParser, new ResidentParser(), krakowValidator, properties);
    DistrictBoundaryLoader districtBoundaryLoader =
        new DistrictBoundaryLoader(
            msipClient,
            new MsipJsonParser(jsonMapper),
            new DistrictBoundaryParser(),
            new MsipCompletenessValidator(),
            properties);
    PreschoolLoader preschoolLoader =
        new PreschoolLoader(
            sioClient, new SioCompletenessValidator(), new PreschoolMerger(), properties);

    DataImportFacade facade =
        new DataImportFacade(
            kidsClubLoader,
            nurseryLoader,
            parkLoader,
            residentLoader,
            districtBoundaryLoader,
            preschoolLoader);

    ImportedDataset dataset = facade.importAll();

    assertThat(kidsClubLoader.sourceName()).isEqualTo("kluby-dzieciece");
    assertThat(nurseryLoader.sourceName()).isEqualTo("zlobki");
    assertThat(parkLoader.sourceName()).isEqualTo("parki");
    assertThat(residentLoader.sourceName()).isEqualTo("mieszkancy");
    assertThat(districtBoundaryLoader.sourceName()).isEqualTo("dzielnice");
    assertThat(preschoolLoader.sourceName()).isEqualTo("przedszkola");

    assertThat(dataset.kidsClubs()).hasSize(2);
    assertThat(dataset.nurseries()).hasSize(3);
    assertThat(dataset.parks()).hasSize(4);
    assertThat(dataset.residents()).hasSize(6);
    assertThat(dataset.districtBoundaries()).hasSize(2);
    assertThat(dataset.districtBoundaries().getFirst().id()).isEqualTo(1);
    assertThat(dataset.preschools()).hasSize(1);
    assertThat(dataset.preschools().getFirst().yearlyStats())
        .containsOnlyKeys(SchoolYear.YEAR_2024_2025, SchoolYear.YEAR_2025_2026);
  }

  private static void seedSavedSnapshots(LocalSnapshotStore store) throws IOException {
    saveFixture(store, "krakow", "kluby-dzieciece", "2025-12-31", "fixtures/kids-clubs.json");
    saveFixture(
        store,
        "krakow",
        "kluby-dzieciece-metadata",
        "2025-12-31",
        "fixtures/kids-clubs-metadata.json");

    for (String nurseryTable :
        List.of("zlobki-samorzadowe", "zlobki-prywatne", "zlobki-zlecenie-gmk")) {
      saveFixture(store, "krakow", nurseryTable, "2025-12-31", "fixtures/nurseries.json");
      saveFixture(
          store,
          "krakow",
          nurseryTable + "-metadata",
          "2025-12-31",
          "fixtures/nurseries-metadata.json");
    }

    for (String parkTable : List.of("parki-miejskie", "parki-kieszonkowe")) {
      saveFixture(store, "krakow", parkTable, "2025-12-31", "fixtures/parks.json");
      saveFixture(
          store, "krakow", parkTable + "-metadata", "2025-12-31", "fixtures/parks-metadata.json");
    }

    saveFixture(store, "krakow", "mieszkancy-2023", "2023-12-31", "fixtures/residents.json");
    saveFixture(
        store,
        "krakow",
        "mieszkancy-2023-metadata",
        "2023-12-31",
        "fixtures/residents-metadata.json");
    saveFixture(store, "krakow", "mieszkancy-2024", "2024-12-31", "fixtures/residents.json");
    saveFixture(
        store,
        "krakow",
        "mieszkancy-2024-metadata",
        "2024-12-31",
        "fixtures/residents-metadata.json");
    saveFixture(store, "krakow", "mieszkancy-2025", "2025-12-31", "fixtures/residents.json");
    saveFixture(
        store,
        "krakow",
        "mieszkancy-2025-metadata",
        "2025-12-31",
        "fixtures/residents-metadata.json");

    saveFixture(store, "msip", "dzielnice", "2025-12-31", "fixtures/msip-districts.json");

    Address addr = new Address("ul. Floriańska", "Floriańska", "10", null, "31-021");
    Preschool p2024 =
        new Preschool(
            "100",
            "Przedszkole 1",
            addr,
            "Przedszkole",
            "",
            "publiczna",
            Map.of(SchoolYear.YEAR_2024_2025, new PreschoolYearStats(100, 4, 90, Map.of(3, 90))));
    Preschool p2025 =
        new Preschool(
            "100",
            "Przedszkole 1",
            addr,
            "Przedszkole",
            "",
            "publiczna",
            Map.of(SchoolYear.YEAR_2025_2026, new PreschoolYearStats(105, 4, 95, Map.of(3, 95))));

    store.writeJson(
        new SnapshotKey("sio", "przedszkola", SchoolYear.YEAR_2024_2025.label(), "json"),
        new SioCachedSnapshotDto("przedszkola-2024-25", "2024/25", 10, 500L, 500L, List.of(p2024)));
    store.writeJson(
        new SnapshotKey("sio", "przedszkola", SchoolYear.YEAR_2025_2026.label(), "json"),
        new SioCachedSnapshotDto("przedszkola-2025-26", "2025/26", 10, 500L, 500L, List.of(p2025)));
  }

  private static void saveFixture(
      LocalSnapshotStore store,
      String category,
      String source,
      String period,
      String classpathResource)
      throws IOException {
    String content =
        new ClassPathResource(classpathResource).getContentAsString(StandardCharsets.UTF_8);
    store.write(new SnapshotKey(category, source, period, "json"), content);
  }

  private static ImportEndpointsProperties buildProperties() {
    return new ImportEndpointsProperties(
        100000,
        new KrakowTableEndpoint("https://offline", "kluby", "Kluby_dzieciece", "2025-12-31"),
        new KrakowTableEndpoint("https://offline", "zlobki1", "Zlobki_samorzadowe", "2025-12-31"),
        new KrakowTableEndpoint("https://offline", "zlobki2", "Zlobki_prywatne", "2025-12-31"),
        new KrakowTableEndpoint("https://offline", "zlobki3", "Zlobki_zlecenie_GMK", "2025-12-31"),
        new KrakowTableEndpoint(
            "https://offline", "parki1", "Parki_miejskie_powierzchnia", "2025-12-31"),
        new KrakowTableEndpoint(
            "https://offline", "parki2", "Parki_kieszonkowe_powierzchnia", "2025-12-31"),
        new KrakowTableEndpoint(
            "https://offline", "res23", "Zameldowani_na_pobyt_staly_31_12_2023", "2023-12-31"),
        new KrakowTableEndpoint(
            "https://offline", "res24", "Zameldowani_na_pobyt_staly_31_12_2024", "2024-12-31"),
        new KrakowTableEndpoint(
            "https://offline", "res25", "Zameldowani_na_pobyt_staly_31_12_2025", "2025-12-31"),
        new MsipDistrictsEndpoint("https://offline/msip", 2, "2025-12-31"),
        new SioResourceEndpoint("https://offline/sio24"),
        new SioResourceEndpoint("https://offline/sio25"));
  }
}
