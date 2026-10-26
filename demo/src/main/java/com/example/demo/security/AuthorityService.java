package com.example.demo.security;

import com.example.demo.repository.PermissionRepository;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthorityService {

    private final UserRepository userRepository;
    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private PermissionCacheStore permissionCacheStore;

    public Set<GrantedAuthority> loadAuthorities(Long userId) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        for (String code : loadPermissionCodes(userId)) {
            authorities.add(new SimpleGrantedAuthority(code));
        }
        return authorities;
    }

    public Set<String> loadPermissionCodes(Long userId) {
        // SA có toàn bộ permission
        if (userRepository.isSystemAdmin(userId)) {
            return new HashSet<>(permissionRepository.findAllCodes());
        }
        // quyền của các role
        Set<String> codes = new HashSet<>(permissionRepository.findCodeByUserId(userId));
        // thêm bớt quyền
        codes.addAll(permissionRepository.findGrantedCodesByUserId(userId));
        permissionRepository.findRevokedCodesByUserId(userId).forEach(codes::remove);
        return codes;
    }

    // quyền user: role lấy từ cache, quyền cấp riêng và thu hồi vẫn đọc DB
    private Set<String> loadPermissionCodesCached(Long userId) {
        PermissionCacheStore.UserRoles userRoles = loadUserRoles(userId);

        // SA có toàn bộ permission
        if (userRoles.systemAdmin()) {
            return new HashSet<>(permissionRepository.findAllCodes());
        }
        // quyền các role
        Set<String> codes = new HashSet<>();
        for (Long roleId : userRoles.roleIds()) {
            codes.addAll(loadRolePermissions(roleId));
        }
        // thêm bớt quyền
        codes.addAll(permissionRepository.findGrantedCodesByUserId(userId));
        permissionRepository.findRevokedCodesByUserId(userId).forEach(codes::remove);
        return codes;
    }

    // role user: ưu tiên cache
    private PermissionCacheStore.UserRoles loadUserRoles(Long userId) {
        return permissionCacheStore.getUserRoles(userId).orElseGet(() -> {
            PermissionCacheStore.UserRoles loaded = userRepository.isSystemAdmin(userId)
                    ? new PermissionCacheStore.UserRoles(true, Set.of())
                    : new PermissionCacheStore.UserRoles(false, new HashSet<>(roleRepository.findIdsByUserId(userId)));
            permissionCacheStore.putUserRoles(userId, loaded);
            return loaded;
        });
    }

    // quyền của role: ưu tiên cache
    private Set<String> loadRolePermissions(Long roleId) {
        return permissionCacheStore.getRolePermissions(roleId).orElseGet(() -> {
            List<String> codes = permissionRepository.findCodesByRoleId(roleId);
            permissionCacheStore.putRolePermissions(roleId, codes);
            return new HashSet<>(codes);
        });
    }
}
