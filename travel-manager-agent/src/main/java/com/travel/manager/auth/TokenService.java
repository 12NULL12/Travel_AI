package com.travel.manager.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Service
public class TokenService {
    private final byte[] secret;
    private final Duration validity;

    public TokenService(@Value("${travel.auth.secret}") String secret,
                        @Value("${travel.auth.token-validity:12h}") Duration validity) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("travel.auth.secret 至少需要32字节");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.validity = validity;
    }

    public String create(Long userId) {
        String payload = userId + "." + Instant.now().plus(validity).getEpochSecond();
        return encode(payload.getBytes(StandardCharsets.UTF_8)) + "." + encode(sign(payload));
    }

    public Optional<Long> verify(String token) {
        try {
            String[] parts = token.split("\\.", 2);
            if (parts.length != 2) return Optional.empty();
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            if (!java.security.MessageDigest.isEqual(sign(payload), Base64.getUrlDecoder().decode(parts[1]))) {
                return Optional.empty();
            }
            String[] claims = payload.split("\\.", 2);
            if (claims.length != 2 || Instant.now().getEpochSecond() >= Long.parseLong(claims[1])) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(claims[0]));
        } catch (RuntimeException ignored) {
            return Optional.empty();
        }
    }

    public Duration validity() {
        return validity;
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("无法签名认证令牌", e);
        }
    }

    private static String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }
}
