package rs.ac.signidunum.security;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates cryptographically secure nonces for Content-Security-Policy.
 * A new nonce is created for every HTML response.
 */
public final class CspNonce {
    public static final String REQUEST_ATTRIBUTE = "cspNonce";
    public static final String HEADER_NAME = "Content-Security-Policy";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int NONCE_BYTES = 32;

    private CspNonce() {
    }

    public static String generate() {
        byte[] bytes = new byte[NONCE_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String policy(String nonce) {
        return String.join("; ",
                "default-src 'self'",
                "base-uri 'none'",
                "object-src 'none'",
                "frame-ancestors 'none'",
                "form-action 'self'",
                "img-src 'self' data: https:",
                "font-src 'self' data:",
                "style-src 'self' 'nonce-" + nonce + "'",
                "script-src 'self' 'nonce-" + nonce + "'",
                "connect-src 'self'",
                "frame-src https://www.google.com https://maps.google.com",
                "manifest-src 'self'"
        );
    }
}
