package dev.casebase.knowledge.infra.github;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;

/** The short JWT with which a GitHub App identifies itself. */
final class AppToken {

    private static final String PKCS1 = "RSA PRIVATE KEY";
    /** Version 0 and the identifier of RSA, which PKCS#8 puts before the same key. */
    private static final byte[] PKCS8_HEADER = {2, 1, 0, 0x30, 0x0d, 6, 9, 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7,
        0x0d, 1, 1, 1, 5, 0};
    private static final long CLOCK_DRIFT = 60;
    private static final long LIFETIME = 540;

    private AppToken() {
    }

    static String create(long appId, String pem, Instant now) {
        String content = encode("{\"alg\":\"RS256\",\"typ\":\"JWT\"}") + "." + encode("{\"iat\":%d,\"exp\":%d,\"iss\":\"%d\"}"
            .formatted(now.getEpochSecond() - CLOCK_DRIFT, now.getEpochSecond() + LIFETIME, appId));
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(parse(pem));
            signature.update(content.getBytes(StandardCharsets.US_ASCII));
            return content + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The private key of the GitHub App is not valid.", e);
        }
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /** GitHub sends PKCS#1, and Java only reads PKCS#8. */
    private static PrivateKey parse(String pem) throws GeneralSecurityException {
        byte[] der = Base64.getMimeDecoder().decode(pem.replaceAll("-----[A-Z ]+-----", ""));
        if (pem.contains(PKCS1)) {
            byte[] octets = tagged(0x04, der);
            byte[] body = new byte[PKCS8_HEADER.length + octets.length];
            System.arraycopy(PKCS8_HEADER, 0, body, 0, PKCS8_HEADER.length);
            System.arraycopy(octets, 0, body, PKCS8_HEADER.length, octets.length);
            der = tagged(0x30, body);
        }
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    private static byte[] tagged(int tag, byte[] content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        out.write(0x82);
        out.write(content.length >> 8);
        out.write(content.length);
        out.writeBytes(content);
        return out.toByteArray();
    }
}
