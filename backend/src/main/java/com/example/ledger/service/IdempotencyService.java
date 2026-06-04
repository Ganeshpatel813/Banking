package com.example.ledger.service;

import com.example.ledger.exception.BadRequestException;
import com.example.ledger.exception.IdempotencyConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class IdempotencyService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public IdempotencyService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${app.idempotency.ttl-hours:24}") long ttlHours
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofHours(ttlHours);
    }

    public String requestHash(String username, String operation, Object payload) {
        try {
            String canonicalPayload = objectMapper.writeValueAsString(payload);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((username + ":" + operation + ":" + canonicalPayload).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash idempotent request", ex);
        }
    }

    public <T> T execute(
            String username,
            String idempotencyKey,
            String requestHash,
            Class<T> responseType,
            Supplier<T> supplier
    ) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BadRequestException("Idempotency-Key header is required for money movement requests");
        }

        String redisKey = "idempotency:" + username + ":" + idempotencyKey.trim();
        StoredIdempotency processing = new StoredIdempotency("PROCESSING", requestHash, null, responseType.getName());
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(redisKey, serialize(processing), ttl);
        if (!Boolean.TRUE.equals(acquired)) {
            return replay(redisKey, requestHash, responseType);
        }

        try {
            T response = supplier.get();
            StoredIdempotency completed = new StoredIdempotency(
                    "COMPLETED",
                    requestHash,
                    objectMapper.writeValueAsString(response),
                    responseType.getName()
            );
            redisTemplate.opsForValue().set(redisKey, serialize(completed), ttl);
            return response;
        } catch (RuntimeException ex) {
            redisTemplate.delete(redisKey);
            throw ex;
        } catch (Exception ex) {
            redisTemplate.delete(redisKey);
            throw new IllegalStateException("Unable to store idempotent response", ex);
        }
    }

    private <T> T replay(String redisKey, String requestHash, Class<T> responseType) {
        String existingValue = redisTemplate.opsForValue().get(redisKey);
        if (existingValue == null) {
            throw new IdempotencyConflictException("Idempotency key is currently being processed; retry shortly");
        }
        StoredIdempotency existing = deserialize(existingValue);
        if (!existing.requestHash().equals(requestHash)) {
            throw new IdempotencyConflictException("Idempotency key was already used with a different request payload");
        }
        if (!"COMPLETED".equals(existing.status())) {
            throw new IdempotencyConflictException("Idempotency key is currently being processed; retry shortly");
        }
        try {
            return objectMapper.readValue(existing.responseJson(), responseType);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to replay idempotent response", ex);
        }
    }

    private String serialize(StoredIdempotency value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to serialize idempotency record", ex);
        }
    }

    private StoredIdempotency deserialize(String value) {
        try {
            return objectMapper.readValue(value, StoredIdempotency.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to deserialize idempotency record", ex);
        }
    }

    private record StoredIdempotency(String status, String requestHash, String responseJson, String responseType) {
    }
}
