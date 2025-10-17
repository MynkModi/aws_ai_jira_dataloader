package utils;

import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * Utility class for handling SSL certificate validation.
 * This class provides a method to bypass standard SSL certificate and hostname verification,
 * which can be useful in development or testing environments with self-signed certificates.
 * <strong>Warning:</strong> Using these methods in a production environment is highly discouraged
 * as it exposes the application to man-in-the-middle attacks.
 */
public class CertUtil {
	/**
	 * Disables SSL certificate and hostname verification for HTTPS connections.
	 * This method installs a trust manager that does not validate certificate chains
	 * and a hostname verifier that accepts any hostname. This is intended for
	 * development or testing purposes only.
	 *
	 * @throws Exception if an error occurs while initializing the SSL context.
	 */
	@SuppressWarnings("restriction")
	public static void doTrustToCertificates() throws Exception {
       // Security.addProvider(new com.sun.net.ssl.internal.ssl.Provider());
        TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() {
                        return null;
                    }

                    public void checkServerTrusted(X509Certificate[] certs, String authType) throws CertificateException {
                        return;
                    }

                    public void checkClientTrusted(X509Certificate[] certs, String authType) throws CertificateException {
                        return;
                    }
                }
        };

        SSLContext sc = SSLContext.getInstance("SSL");
        sc.init(null, trustAllCerts, new SecureRandom());
        HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
        HostnameVerifier hv = new HostnameVerifier() {
            public boolean verify(String urlHostName, SSLSession session) {
                if (!urlHostName.equalsIgnoreCase(session.getPeerHost())) {
                    System.out.println("Warning: URL host '" + urlHostName + "' is different to SSLSession host '" + session.getPeerHost() + "'.");
                }
                return true;
            }
        };
        HttpsURLConnection.setDefaultHostnameVerifier(hv);
    } //end of method
}
