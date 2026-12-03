package com.example.demo.security;

import com.example.demo.dto.UserDetailDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Optional;

@Component
@Slf4j
@RequiredArgsConstructor
public class UserProfileCacheStore {

    private static final String PROFILE_PREFIX = "auth:user-profile:";

    private final RedissonClient redissonClient;
    private final JsonMapper jsonMapper;

    @Value("${app.cache.permission-ttl-ms}")
    private long ttlMs;

    public Optional<UserDetailDTO> get(Long userId) {
        try {
            String value = bucket(userId).get();
            if (value == null) {
                return Optional.empty();
            }
            return Optional.of(jsonMapper.readValue(value, UserDetailDTO.class));
        } catch (RuntimeException e) {
            log.warn("Không đọc được cache profile của user {}, chuyển sang đọc DB", userId, e);
            return Optional.empty();
        }
    }

    public void put(Long userId, UserDetailDTO profile) {
        try {
            bucket(userId).set(jsonMapper.writeValueAsString(profile), Duration.ofMillis(ttlMs));
        } catch (RuntimeException e) {
            log.warn("Không ghi được cache profile của user {}", userId, e);
        }
    }

    public void evict(Long userId) {
        try {
            bucket(userId).delete();
        } catch (RuntimeException e) {
            log.error("Không xoá được cache profile user {}, dữ liệu cũ tồn tại tối đa {} ms", userId, ttlMs, e);
        }
    }

    private RBucket<String> bucket(Long userId) {
        return redissonClient.getBucket(PROFILE_PREFIX + userId, StringCodec.INSTANCE);
    }
}
