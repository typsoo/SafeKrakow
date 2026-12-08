package dev.safekrakow.importer.config;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Collection;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedTrustManager;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.core5.util.TimeValue;
import org.springframework.boot.http.client.HttpComponentsClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.autoconfigure.ClientHttpRequestFactoryBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

@Configuration
public class HttpClientSslConfig {

  private static final String CERTUM_ROOT_CA_PATH = "certs/certum-trusted-root-ca.pem";
  private static final TimeValue IDLE_VALIDATION_INTERVAL = TimeValue.ofSeconds(2);

  @Bean
  ClientHttpRequestFactoryBuilderCustomizer<HttpComponentsClientHttpRequestFactoryBuilder>
      certumTrustStoreCustomizer() {
    SSLContext sslContext = createCompositeSslContext();
    return builder ->
        builder
            .withTlsSocketStrategyFactory(sslBundle -> new DefaultClientTlsStrategy(sslContext))
            .withConnectionConfigCustomizer(
                config -> config.setValidateAfterInactivity(IDLE_VALIDATION_INTERVAL))
            .withHttpClientCustomizer(client ->
                client.evictExpiredConnections().evictIdleConnections(TimeValue.ofSeconds(15)));
  }

  SSLContext createCompositeSslContext() {
    try {
      X509ExtendedTrustManager defaultTrustManager = createTrustManager(null);
      X509ExtendedTrustManager extraTrustManager =
          createTrustManager(loadPemKeyStore(CERTUM_ROOT_CA_PATH));

      SSLContext sslContext = SSLContext.getInstance("TLS");
      sslContext.init(
          null,
          new TrustManager[] {
            new CompositeX509TrustManager(List.of(defaultTrustManager, extraTrustManager))
          },
          null);
      return sslContext;
    } catch (GeneralSecurityException | IOException ex) {
      throw new IllegalStateException("Failed to initialize HTTP client SSL context", ex);
    }
  }

  private static KeyStore loadPemKeyStore(String classpathLocation)
      throws GeneralSecurityException, IOException {
    KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
    keyStore.load(null, null);

    CertificateFactory certificateFactory = CertificateFactory.getInstance("X.509");
    try (InputStream stream = new ClassPathResource(classpathLocation).getInputStream()) {
      Collection<? extends Certificate> certificates =
          certificateFactory.generateCertificates(stream);
      int index = 0;
      for (Certificate certificate : certificates) {
        keyStore.setCertificateEntry("extra-ca-" + index++, certificate);
      }
    }
    return keyStore;
  }

  private static X509ExtendedTrustManager createTrustManager(KeyStore keyStore)
      throws GeneralSecurityException {
    TrustManagerFactory factory =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    factory.init(keyStore);
    for (TrustManager manager : factory.getTrustManagers()) {
      if (manager instanceof X509ExtendedTrustManager extendedTrustManager) {
        return extendedTrustManager;
      }
    }
    throw new IllegalStateException("No X509ExtendedTrustManager available");
  }
}
