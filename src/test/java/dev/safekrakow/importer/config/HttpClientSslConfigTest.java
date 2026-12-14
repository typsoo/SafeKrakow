package dev.safekrakow.importer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.Socket;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.X509ExtendedTrustManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;

class HttpClientSslConfigTest {

  @Test
  void shouldBuildCompositeSslContextWithCertumRootCa() {
    HttpClientSslConfig config = new HttpClientSslConfig();

    SSLContext sslContext = config.createCompositeSslContext();
    var customizer = config.certumTrustStoreCustomizer();
    var builder = customizer.customize(ClientHttpRequestFactoryBuilder.httpComponents());

    assertThat(sslContext).isNotNull();
    assertThat(builder).isNotNull();
  }

  @Test
  void shouldFallbackToSecondTrustManagerAndRejectWhenAllFail() throws Exception {
    X509ExtendedTrustManager rejecting = stubTrustManager(false);
    X509ExtendedTrustManager accepting = stubTrustManager(true);

    CompositeX509TrustManager mixed = new CompositeX509TrustManager(List.of(rejecting, accepting));
    mixed.checkServerTrusted(new X509Certificate[0], "RSA");
    mixed.checkServerTrusted(new X509Certificate[0], "RSA", (Socket) null);
    mixed.checkServerTrusted(new X509Certificate[0], "RSA", (SSLEngine) null);

    CompositeX509TrustManager allRejecting = new CompositeX509TrustManager(List.of(rejecting));
    assertThatThrownBy(() -> allRejecting.checkServerTrusted(new X509Certificate[0], "RSA"))
        .isInstanceOf(CertificateException.class);
  }

  private static X509ExtendedTrustManager stubTrustManager(boolean accept) {
    return new X509ExtendedTrustManager() {
      private void check() throws CertificateException {
        if (!accept) {
          throw new CertificateException("Rejected");
        }
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
          throws CertificateException {
        check();
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
          throws CertificateException {
        check();
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
          throws CertificateException {
        check();
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
          throws CertificateException {
        check();
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String authType)
          throws CertificateException {
        check();
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String authType)
          throws CertificateException {
        check();
      }

      @Override
      public X509Certificate[] getAcceptedIssuers() {
        return new X509Certificate[0];
      }
    };
  }
}
