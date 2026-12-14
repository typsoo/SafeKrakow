package dev.safekrakow.locator.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.safekrakow.domain.model.common.Address;
import dev.safekrakow.domain.model.common.StreetPrefix;
import dev.safekrakow.domain.model.msip.Point2D;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class GugikAddressGeocoderTest {

  private MockRestServiceServer mockServer;
  private GugikAddressGeocoder geocoder;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    mockServer = MockRestServiceServer.bindTo(builder).build();
    GeocodingProperties properties =
        new GeocodingProperties("https://services.gugik.gov.pl/uug/", "Kraków", 0.7, 0.7);
    geocoder = new GugikAddressGeocoder(builder, JsonMapper.builder().build(), properties);
  }

  @Test
  void shouldGeocodeRegularStreetAddress() {
    mockServer
        .expect(
            requestTo(
                "https://services.gugik.gov.pl/uug/?request=GetAddress&address=Krak%C3%B3w,%20%C5%BBaglowa%2013B"))
        .andRespond(
            withSuccess(
                """
                {
                  "results": {
                    "1": {
                      "city": "Kraków",
                      "street": "Żaglowa",
                      "number": "13B",
                      "x": "575653.67",
                      "y": "244497.43",
                      "accuracy": "1",
                      "street_accuracy": "1",
                      "street_part_accuracy": "1"
                    }
                  }
                }
                """,
                MediaType.APPLICATION_JSON));

    Address address =
        new Address("ul. Żaglowa", StreetPrefix.ULICA, "Żaglowa", "13B", null, "31-979");

    GeocodingResult result = geocoder.geocode(address);

    mockServer.verify();
    assertThat(result).isEqualTo(new GeocodingResult.Found(new Point2D(575653.67, 244497.43), 1.0));
  }

  @Test
  void shouldExpandOsiedlePrefixForGugikQuery() {
    mockServer
        .expect(
            requestTo(
                "https://services.gugik.gov.pl/uug/?request=GetAddress&address=Krak%C3%B3w,%20Osiedle%20S%C5%82oneczne%201"))
        .andRespond(
            withSuccess(
                """
                {
                  "results": {
                    "1": {
                      "city": "Kraków",
                      "street": "Osiedle Słoneczne",
                      "number": "1",
                      "x": "574375.1",
                      "y": "246016.75",
                      "accuracy": "1",
                      "street_accuracy": "1",
                      "street_part_accuracy": "1"
                    }
                  }
                }
                """,
                MediaType.APPLICATION_JSON));

    Address address =
        new Address("os. Słoneczne", StreetPrefix.OSIEDLE, "Słoneczne", "1", null, "31-956");

    GeocodingResult result = geocoder.geocode(address);

    mockServer.verify();
    assertThat(result).isEqualTo(new GeocodingResult.Found(new Point2D(574375.1, 246016.75), 1.0));
  }

  @Test
  void shouldReturnNotFoundWhenGugikReturnsNullResults() {
    mockServer
        .expect(
            requestTo(
                "https://services.gugik.gov.pl/uug/?request=GetAddress&address=Krak%C3%B3w,%20Nieistniejaca%20999"))
        .andRespond(withSuccess("{\"results\": null}", MediaType.APPLICATION_JSON));

    Address address =
        new Address("ul. Nieistniejaca", StreetPrefix.ULICA, "Nieistniejaca", "999", null, null);

    GeocodingResult result = geocoder.geocode(address);

    assertThat(result).isInstanceOf(GeocodingResult.NotFound.class);
  }

  @Test
  void shouldRejectLowStreetAccuracyMatch() {
    mockServer
        .expect(
            requestTo(
                "https://services.gugik.gov.pl/uug/?request=GetAddress&address=Krak%C3%B3w,%20Armii%20Krajowej%201"))
        .andRespond(
            withSuccess(
                """
                {
                  "results": {
                    "1": {
                      "city": "Kraków",
                      "street": "Armii \\"Kraków\\"",
                      "number": "1",
                      "x": "566364.11",
                      "y": "238162.81",
                      "accuracy": "0.714286",
                      "street_accuracy": "0.473684",
                      "street_part_accuracy": "0.473684"
                    }
                  }
                }
                """,
                MediaType.APPLICATION_JSON));

    Address address =
        new Address("ul. Armii Krajowej", StreetPrefix.ULICA, "Armii Krajowej", "1", null, null);

    GeocodingResult result = geocoder.geocode(address);

    assertThat(result).isInstanceOf(GeocodingResult.NotFound.class);
  }

  @Test
  void shouldReturnErrorOnHttpFailure() {
    mockServer
        .expect(
            requestTo(
                "https://services.gugik.gov.pl/uug/?request=GetAddress&address=Krak%C3%B3w,%20Aleja%20Pokoju%2010"))
        .andRespond(withServerError());

    Address address = new Address("al. Pokoju", StreetPrefix.ALEJA, "Pokoju", "10", null, null);

    GeocodingResult result = geocoder.geocode(address);

    assertThat(result).isInstanceOf(GeocodingResult.Error.class);
  }
}
