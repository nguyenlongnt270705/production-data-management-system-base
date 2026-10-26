package com.example.demo.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class PermissionCacheStore {
    private static final String USER_ROLES_PREFIX = "auth:user-roles:";
    private static final String ROLE_PERMISSIONS_PREFIX = "auth:role-permissions:";
    private static final String SYSTEM_ADMIN_MARK = "SA";

    public record UserRoles(boolean systemAdmin, Set<Long> roleIds) {
    }

    private final RedissonClient redissonClient;

    @Value("${app.cache.permission-ttl-ms}")
    private long ttlMs;

    // get role user, rỗng nếu chưa cache / redis lỗi
    public Optional<UserRoles> getUserRoles(Long userId) {
        try {
            String value = bucket(USER_ROLES_PREFIX + userId).get();
            if (value == null) {
                return Optional.empty();
            }
            if (SYSTEM_ADMIN_MARK.equals(value)) {
                return Optional.of(new UserRoles(true, Set.of()));
            }
            return Optional.of(new UserRoles(false, parseIds(value)));
        } catch (RuntimeException e) {
            log.warn("Không đọc được cache user-roles của user {}, chuyển sang đọc DB", userId, e);
            return Optional.empty();
        }
    }

    // ghi role user kèm ttl
    public void putUserRoles(Long userId, UserRoles roles) {
        try {
            String value = roles.systemAdmin()
                    ? SYSTEM_ADMIN_MARK
                    : roles.roleIds().stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
            bucket(USER_ROLES_PREFIX + userId).set(value, Duration.ofMillis(ttlMs));
        } catch (RuntimeException e) {
            log.warn("Không ghi được cache user-roles của user {}", userId, e);
        }
    }

    // get role permission, rỗng nếu chưa cache / redis lỗi
    public Optional<Set<String>> getRolePermissions(Long roleId) {
        try {
            String value = bucket(ROLE_PERMISSIONS_PREFIX + roleId).get();
            if (value == null) {
                return Optional.empty();
            }
            if (value.isEmpty()) {
                return Optional.of(Set.of());
            }
            return Optional.of(Set.of(value.split(",")));
        } catch (RuntimeException e) {
            log.warn("Không đọc được cache role-permissions của role {}, chuyển sang đọc DB", roleId, e);
            return Optional.empty();
        }
    }

    // ghi role permission kèm ttl
    public void putRolePermissions(Long roleId, Collection<String> codes) {
        try {
            bucket(ROLE_PERMISSIONS_PREFIX + roleId)
                    .set(String.join(",", codes), Duration.ofMillis(ttlMs));
        } catch (RuntimeException e) {
            log.warn("Không ghi được cache role-permissions của role {}", roleId, e);
        }
    }

    // xoá cache role của user khi role của user thay đổi
    public void evictUserRoles(Long userId) {
        evict(USER_ROLES_PREFIX + userId);
    }

    // xoá cache quyền của role khi thay đổi hoặc xoá
    public void evictRolePermissions(Long roleId) {
        evict(ROLE_PERMISSIONS_PREFIX + roleId);
    }

    private void evict(String key) {
        try {
            bucket(key).delete();
        } catch (RuntimeException e) {
            // xoá lỗi -> cache giữ dữ liệu cũ -> ttl
            log.error("Không xoá được cache {}, dữ liệu cũ tồn tại tối đa {} ms", key, ttlMs, e);
        }
    }

    private Set<Long> parseIds(String value) {
        if (value.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(value.split(",")).map(Long::valueOf).collect(Collectors.toSet());
    }

    private RBucket<String> bucket(String key) {
        return redissonClient.getBucket(key, StringCodec.INSTANCE);
    }
}
