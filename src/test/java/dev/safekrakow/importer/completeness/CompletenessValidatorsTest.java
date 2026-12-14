package dev.safekrakow.importer.completeness;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.safekrakow.importer.dto.krakow.KrakowApiResponseDto;
import dev.safekrakow.importer.dto.krakow.MetadataEntryDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictAttributesDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictFeatureDto;
import dev.safekrakow.importer.dto.msip.MsipDistrictsResponseDto;
import dev.safekrakow.importer.dto.msip.MsipErrorDto;
import dev.safekrakow.importer.dto.msip.MsipGeometryDto;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompletenessValidatorsTest {

  private final KrakowOpenDataCompletenessValidator krakowValidator =
      new KrakowOpenDataCompletenessValidator();
  private final MsipCompletenessValidator msipValidator = new MsipCompletenessValidator();
  private final SioCompletenessValidator sioValidator = new SioCompletenessValidator();

  @Test
  void shouldValidateKrakowOpenDataCompleteness() {
    KrakowApiResponseDto<String> data = new KrakowApiResponseDto<>(List.of("a", "b"));
    KrakowApiResponseDto<MetadataEntryDto> meta =
        new KrakowApiResponseDto<>(List.of(new MetadataEntryDto("Kluby_dzieciece", 2L)));

    KrakowCompletenessCheck validCheck =
        new KrakowCompletenessCheck("kluby", "kluby_dzieciece", data, meta);
    assertThatCode(() -> krakowValidator.validate(validCheck)).doesNotThrowAnyException();

    KrakowCompletenessCheck nullDataCheck =
        new KrakowCompletenessCheck("kluby", "Kluby_dzieciece", null, meta);
    assertThatThrownBy(() -> krakowValidator.validate(nullDataCheck))
        .isInstanceOf(IncompleteDataException.class);

    KrakowApiResponseDto<MetadataEntryDto> wrongCountMeta =
        new KrakowApiResponseDto<>(List.of(new MetadataEntryDto("Kluby_dzieciece", 5L)));
    KrakowCompletenessCheck wrongCountCheck =
        new KrakowCompletenessCheck("kluby", "Kluby_dzieciece", data, wrongCountMeta);
    assertThatThrownBy(() -> krakowValidator.validate(wrongCountCheck))
        .isInstanceOf(IncompleteDataException.class);

    KrakowApiResponseDto<MetadataEntryDto> missingObjectMeta =
        new KrakowApiResponseDto<>(List.of(new MetadataEntryDto("Other", 2L)));
    KrakowCompletenessCheck missingObjectCheck =
        new KrakowCompletenessCheck("kluby", "Kluby_dzieciece", data, missingObjectMeta);
    assertThatThrownBy(() -> krakowValidator.validate(missingObjectCheck))
        .isInstanceOf(IncompleteDataException.class);
  }

  @Test
  void shouldValidateMsipCompleteness() {
    MsipDistrictFeatureDto feature =
        new MsipDistrictFeatureDto(
            new MsipDistrictAttributesDto(1, "I", "Stare Miasto"), new MsipGeometryDto(List.of()));

    MsipDistrictsResponseDto ok = new MsipDistrictsResponseDto(List.of(feature), false, null);
    MsipCompletenessCheck validCheck = new MsipCompletenessCheck("dzielnice", 1, ok);
    assertThatCode(() -> msipValidator.validate(validCheck)).doesNotThrowAnyException();

    MsipCompletenessCheck nullCheck = new MsipCompletenessCheck("dzielnice", 1, null);
    assertThatThrownBy(() -> msipValidator.validate(nullCheck))
        .isInstanceOf(IncompleteDataException.class);

    MsipDistrictsResponseDto withError =
        new MsipDistrictsResponseDto(List.of(), false, new MsipErrorDto(500, "Server error"));
    MsipCompletenessCheck errorCheck = new MsipCompletenessCheck("dzielnice", 1, withError);
    assertThatThrownBy(() -> msipValidator.validate(errorCheck))
        .isInstanceOf(IncompleteDataException.class);

    MsipDistrictsResponseDto truncated = new MsipDistrictsResponseDto(List.of(feature), true, null);
    MsipCompletenessCheck truncatedCheck = new MsipCompletenessCheck("dzielnice", 1, truncated);
    assertThatThrownBy(() -> msipValidator.validate(truncatedCheck))
        .isInstanceOf(IncompleteDataException.class);

    MsipDistrictsResponseDto missingFeatures = new MsipDistrictsResponseDto(null, false, null);
    MsipCompletenessCheck missingFeaturesCheck =
        new MsipCompletenessCheck("dzielnice", 1, missingFeatures);
    assertThatThrownBy(() -> msipValidator.validate(missingFeaturesCheck))
        .isInstanceOf(IncompleteDataException.class);

    MsipCompletenessCheck wrongCountCheck = new MsipCompletenessCheck("dzielnice", 18, ok);
    assertThatThrownBy(() -> msipValidator.validate(wrongCountCheck))
        .isInstanceOf(IncompleteDataException.class);
  }

  @Test
  void shouldValidateSioCompleteness() {
    SioCompletenessCheck validWithSize =
        new SioCompletenessCheck("przedszkola", 1000L, 1000L, 500, 10);
    SioCompletenessCheck validWithoutSize =
        new SioCompletenessCheck("przedszkola", 1000L, null, 500, 10);
    assertThatCode(() -> sioValidator.validate(validWithSize)).doesNotThrowAnyException();
    assertThatCode(() -> sioValidator.validate(validWithoutSize)).doesNotThrowAnyException();

    SioCompletenessCheck emptyBytes = new SioCompletenessCheck("przedszkola", 0L, 1000L, 10, 1);
    assertThatThrownBy(() -> sioValidator.validate(emptyBytes))
        .isInstanceOf(IncompleteDataException.class);

    SioCompletenessCheck sizeMismatch = new SioCompletenessCheck("przedszkola", 500L, 1000L, 10, 1);
    assertThatThrownBy(() -> sioValidator.validate(sizeMismatch))
        .isInstanceOf(IncompleteDataException.class);

    SioCompletenessCheck noRows = new SioCompletenessCheck("przedszkola", 1000L, 1000L, 0, 1);
    assertThatThrownBy(() -> sioValidator.validate(noRows))
        .isInstanceOf(IncompleteDataException.class);

    SioCompletenessCheck noKrakowRows =
        new SioCompletenessCheck("przedszkola", 1000L, 1000L, 100, 0);
    assertThatThrownBy(() -> sioValidator.validate(noKrakowRows))
        .isInstanceOf(IncompleteDataException.class);
  }
}
