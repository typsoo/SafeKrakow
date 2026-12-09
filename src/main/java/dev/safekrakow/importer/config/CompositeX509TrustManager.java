package dev.safekrakow.importer.config;

import java.net.Socket;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.X509ExtendedTrustManager;

final class CompositeX509TrustManager extends X509ExtendedTrustManager {

  private final List<X509ExtendedTrustManager> delegates;
  private final X509Certificate[] acceptedIssuers;

  CompositeX509TrustManager(List<X509ExtendedTrustManager> delegates) {
    if (delegates == null || delegates.isEmpty()) {
      throw new IllegalArgumentException(
          "At least one X509ExtendedTrustManager delegate is required");
    }
    this.delegates = List.copyOf(delegates);
    this.acceptedIssuers =
        this.delegates.stream()
            .flatMap(tm -> Arrays.stream(tm.getAcceptedIssuers()))
            .toArray(X509Certificate[]::new);
  }

  @Override
  public void checkClientTrusted(X509Certificate[] chain, String authType)
      throws CertificateException {
    checkAll(tm -> tm.checkClientTrusted(chain, authType));
  }

  @Override
  public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
      throws CertificateException {
    checkAll(tm -> tm.checkClientTrusted(chain, authType, socket));
  }

  @Override
  public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
      throws CertificateException {
    checkAll(tm -> tm.checkClientTrusted(chain, authType, engine));
  }

  @Override
  public void checkServerTrusted(X509Certificate[] chain, String authType)
      throws CertificateException {
    checkAll(tm -> tm.checkServerTrusted(chain, authType));
  }

  @Override
  public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
      throws CertificateException {
    checkAll(tm -> tm.checkServerTrusted(chain, authType, socket));
  }

  @Override
  public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
      throws CertificateException {
    checkAll(tm -> tm.checkServerTrusted(chain, authType, engine));
  }

  @Override
  public X509Certificate[] getAcceptedIssuers() {
    return acceptedIssuers.clone();
  }

  private void checkAll(TrustCheck check) throws CertificateException {
    CertificateException lastException = null;
    for (X509ExtendedTrustManager delegate : delegates) {
      try {
        check.verify(delegate);
        return;
      } catch (CertificateException ex) {
        lastException = ex;
      }
    }
    throw lastException != null
        ? lastException
        : new CertificateException("Certificate chain rejected by all trust managers");
  }

  @FunctionalInterface
  private interface TrustCheck {
    void verify(X509ExtendedTrustManager trustManager) throws CertificateException;
  }
}
