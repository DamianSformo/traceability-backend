package com.tatu.traceability.auth;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

public final class JwtKeyFactory {
    private JwtKeyFactory() {
    }

    public static SecretKey fromBase64(String encodedSecret) {
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(encodedSecret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("app.auth.jwt.secret must be Base64 encoded", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.auth.jwt.secret must contain at least 256 bits");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }
}
