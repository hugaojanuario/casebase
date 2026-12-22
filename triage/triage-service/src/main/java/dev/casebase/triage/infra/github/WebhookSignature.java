package dev.casebase.triage.infra.github;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

@Component
public class WebhookSignature {

    private static final String ALGORITHM = "HmacSHA256";

    private final String secret;

    public WebhookSignature(GithubProperties properties) {
        this.secret = properties.webhookSecret();
    }

    /** Without a secret every request is refused: the webhook is off until someone configures it. */
    public boolean matches(byte[] body, String signature) {
        return !secret.isBlank() && signature != null
            && MessageDigest.isEqual(sign(body).getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }

    String sign(byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
