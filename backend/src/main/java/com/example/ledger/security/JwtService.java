package com.example.ledger.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${app.security.jwt-secret}") String secret,
            @Value("${app.security.jwt-expiration-minutes}") long expirationMinutes
    ) {
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(UserPrincipal principal) {
        try {
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", principal.getUsername());
            claims.put("uid", principal.getId());
            claims.put("exp", Instant.now().plusSeconds(expirationMinutes * 60).getEpochSecond());

            String headerJson = objectMapper.writeValueAsString(header);
            String claimsJson = objectMapper.writeValueAsString(claims);
            String signingInput = encode(headerJson.getBytes(StandardCharsets.UTF_8))
                    + "."
                    + encode(claimsJson.getBytes(StandardCharsets.UTF_8));
            return signingInput + "." + encode(sign(signingInput));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to create token", ex);
        }
    }

    public String extractUsername(String token) {
        return claims(token).get("sub").toString();
    }

    public boolean isValid(String token, UserPrincipal principal) {
        Map<String, Object> claims = claims(token);
        long expiresAt = ((Number) claims.get("exp")).longValue();
        return principal.getUsername().equals(claims.get("sub")) && Instant.now().getEpochSecond() < expiresAt;
    }

    private Map<String, Object> claims(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new BadCredentialsException("Malformed token");
            }
            String signingInput = parts[0] + "." + parts[1];
            String expectedSignature = encode(sign(signingInput));
            if (!constantTimeEquals(expectedSignature, parts[2])) {
                throw new BadCredentialsException("Invalid token signature");
            }
            byte[] payload = URL_DECODER.decode(parts[1]);
            return objectMapper.readValue(payload, new TypeReference<>() {
            });
        } catch (BadCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadCredentialsException("Invalid token", ex);
        }
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    private String encode(byte[] bytes) {
        return URL_ENCODER.encodeToString(bytes);
    }

    private boolean constantTimeEquals(String first, String second) {
        if (first.length() != second.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < first.length(); i++) {
            result |= first.charAt(i) ^ second.charAt(i);
        }
        return result == 0;
    }
}
