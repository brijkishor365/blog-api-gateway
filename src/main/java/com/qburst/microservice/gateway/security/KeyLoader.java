package com.qburst.microservice.gateway.security;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Slf4j
public final class KeyLoader {

    private KeyLoader() {
    }

    public static PublicKey loadPublicKey(String filename) throws IOException, GeneralSecurityException {
        String key = readKey(filename)
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");

        byte[] decoded = Base64.getDecoder().decode(key);

        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
    }

    private static String readKey(String filename) throws IOException {
        try (InputStream is = KeyLoader.class.getClassLoader().getResourceAsStream("keys/" + filename)) {

            if (is == null) {
                throw new IllegalStateException("Key not found: " + filename);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
