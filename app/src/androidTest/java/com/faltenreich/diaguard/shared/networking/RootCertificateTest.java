package com.faltenreich.diaguard.shared.networking;

import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.X509Certificate;

import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

@RunWith(AndroidJUnit4.class)
public class RootCertificateTest {

    /** Signs the certificates of Open Food Facts, but Android only knows it since version 7.1.1. */
    private static final String LETS_ENCRYPT = "CN=ISRG Root X1";

    @Test
    public void certificatesOfTheFoodDatabase_shouldBeTrustedOnEveryVersionOfAndroid() throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        boolean isTrusted = false;
        for (TrustManager manager : factory.getTrustManagers()) {
            for (X509Certificate certificate : ((X509TrustManager) manager).getAcceptedIssuers()) {
                isTrusted |= certificate.getSubjectX500Principal().getName().contains(LETS_ENCRYPT);
            }
        }
        assertTrue(isTrusted);
    }
}
