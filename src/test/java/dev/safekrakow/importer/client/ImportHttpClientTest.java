package dev.safekrakow.importer.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import dev.safekrakow.importer.exception.ImportException;
import dev.safekrakow.importer.exception.IncompleteDataException;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ImportHttpClientTest {

  private static final URI TEST_URI = URI.create("https://api.dane.gov.pl/test");

  private MockRestServiceServer mockServer;
  private ImportHttpClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    mockServer = MockRestServiceServer.bindTo(builder).build();
    client = new ImportHttpClient(builder, 3, 0L);
  }

  @Test
  void shouldRetryOnTimeoutAndSucceed() {
    mockServer
        .expect(requestTo(TEST_URI))
        .andRespond(request -> {
          throw new SocketTimeoutException("Read timed out");
        });
    mockServer
        .expect(requestTo(TEST_URI))
        .andRespond(withSuccess("{\"ok\":true}", MediaType.APPLICATION_JSON));

    String body = client.fetchText("przedszkola", TEST_URI);

    mockServer.verify();
    assertThat(body).isEqualTo("{\"ok\":true}");
  }

  @Test
  void shouldRetryOnServer504AndSucceed() {
    mockServer.expect(requestTo(TEST_URI)).andRespond(withStatus(HttpStatus.GATEWAY_TIMEOUT));
    mockServer
        .expect(requestTo(TEST_URI))
        .andRespond(withSuccess(new byte[] {1, 2, 3}, MediaType.APPLICATION_OCTET_STREAM));

    byte[] body = client.fetchBytes("przedszkola", TEST_URI);

    mockServer.verify();
    assertThat(body).containsExactly(1, 2, 3);
  }

  @Test
  void shouldNotRetryOnClient404Error() {
    mockServer.expect(requestTo(TEST_URI)).andRespond(withResourceNotFound());

    assertThatThrownBy(() -> client.fetchText("przedszkola", TEST_URI))
        .isInstanceOf(ImportException.class);
    mockServer.verify();
  }

  @Test
  void shouldThrowImportExceptionAfterExhaustingRetries() {
    for (int i = 0; i < 3; i++) {
      mockServer
          .expect(requestTo(TEST_URI))
          .andRespond(request -> {
            throw new IOException("Connection reset");
          });
    }

    assertThatThrownBy(() -> client.fetchText("przedszkola", TEST_URI))
        .isInstanceOf(ImportException.class);
    mockServer.verify();
  }

  @Test
  void shouldThrowIncompleteDataExceptionOnEmptyBody() {
    mockServer.expect(requestTo(TEST_URI)).andRespond(withSuccess("   ", MediaType.TEXT_PLAIN));

    assertThatThrownBy(() -> client.fetchText("przedszkola", TEST_URI))
        .isInstanceOf(IncompleteDataException.class);
  }
}
