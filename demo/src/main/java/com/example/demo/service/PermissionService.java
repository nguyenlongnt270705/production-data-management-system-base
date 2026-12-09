package com.example.demo.service;

import com.example.demo.annotations.AuditAction;
import com.example.demo.dto.PermissionDTO;
import com.example.demo.dto.request.PermissionRequest;
import com.example.demo.dto.request.SearchPermissionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.entity.Permission;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.repository.ApiRuleRepository;
import com.example.demo.repository.PermissionRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionRepository permissionRepository;
    private final ApiRuleRepository apiRuleRepository;

    public SearchResponse<PermissionDTO> search(SearchRequest<SearchPermissionReq> request) {
        SearchRequest<SearchPermissionReq> safeRequest = request != null ? request : new SearchRequest<>();
        Specification<Permission> spec = specification(safeRequest.getFilter());

        int page = safeRequest.getPagination() != null && safeRequest.getPagination().getPage() != null
                ? Math.max(safeRequest.getPagination().getPage(), 1) - 1
                : 0;
        int size = safeRequest.getPagination() != null && safeRequest.getPagination().getSize() != null
                ? Math.min(Math.max(safeRequest.getPagination().getSize(), 1), 100)
                : 10;

        Pageable pageable;
        SearchRequest.Sort sort = safeRequest.getSort();

        if (sort != null && StringUtils.hasText(sort.getField()) && StringUtils.hasText(sort.getOrder())) {
            Sort.Direction direction = "DESC".equalsIgnoreCase(sort.getOrder()) ? Sort.Direction.DESC : Sort.Direction.ASC;
            pageable = PageRequest.of(page, size, Sort.by(direction, sort.getField()));
        } else {
            pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "modifiedDate"));
        }
        Page<Permission> pageResult = permissionRepository.findAll(spec, pageable);
        List<PermissionDTO> data = pageResult.getContent()
                .stream()
                .map(PermissionDTO::fromEntity)
                .toList();
        return new SearchResponse<>(data, pageResult.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PermissionDTO getById(Long id) {
        return PermissionDTO.fromEntity(findPermission(id));
    }

    @Transactional
    @AuditAction("PERMISSION_CREATE")
    public PermissionDTO create(PermissionRequest request) {
        String code = normalizeCode(request.code());
        if (permissionRepository.existsByCode(code)) {
            throw AppException.error(ErrorMessage.PERMISSION_CODE_EXISTS);
        }

        try {
            Permission permission = Permission.builder()
                    .code(code)
                    .name(request.name().trim())
                    .description(trimToNull(request.description()))
                    .build();
            return PermissionDTO.fromEntity(permissionRepository.saveAndFlush(permission));
        } catch (DataIntegrityViolationException e) {
            throw AppException.error(ErrorMessage.PERMISSION_CODE_EXISTS);
        }
    }

    @Transactional
    @AuditAction("PERMISSION_UPDATE")
    public PermissionDTO update(Long id, PermissionRequest request) {
        Permission permission = findPermission(id);
        permission.setName(request.name().trim());
        permission.setDescription(trimToNull(request.description()));
        return PermissionDTO.fromEntity(permissionRepository.saveAndFlush(permission));
    }

    @Transactional
    @AuditAction("PERMISSION_DELETE")
    public void delete(Long id) {
        Permission permission = findPermission(id);
        assertNotInUse(permission.getId());

        try {
            permissionRepository.delete(permission);
            permissionRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw AppException.error(ErrorMessage.PERMISSION_IN_USE,
                    "Quyền vừa được gắn vào vai trò hoặc cấu hình API, vui lòng thử lại");
        }
    }

    private void assertNotInUse(Long permissionId) {
        long roleCount = permissionRepository.countRolesByPermissionId(permissionId);
        long ruleCount = apiRuleRepository.countByPermissionId(permissionId);
        long grantedCount = permissionRepository.countUsersGrantedByPermissionId(permissionId);
        long revokedCount = permissionRepository.countUsersRevokedByPermissionId(permissionId);

        if (roleCount == 0 && ruleCount == 0 && grantedCount == 0 && revokedCount == 0) {
            return;
        }

        List<String> parts = new ArrayList<>();
        if (roleCount > 0) {
            parts.add(roleCount + " vai trò");
        }
        if (ruleCount > 0) {
            parts.add(ruleCount + " cấu hình API");
        }
        if (grantedCount > 0 || revokedCount > 0) {
            parts.add((grantedCount + revokedCount) + " người dùng (gán/thu hồi riêng)");
        }
        throw AppException.error(ErrorMessage.PERMISSION_IN_USE,
                "Quyền đang được dùng bởi " + String.join(", ", parts) + ".");
    }

    private Permission findPermission(Long id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.PERMISSION_NOT_FOUND));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private Specification<Permission> specification(SearchPermissionReq request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!ObjectUtils.isEmpty(request)) {
                if (StringUtils.hasText(request.code())) {
                    predicates.add(cb.like(
                            cb.lower(root.get("code")),
                            "%" + request.code().trim().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(request.name())) {
                    predicates.add(cb.like(
                            cb.lower(root.get("name")),
                            "%" + request.name().trim().toLowerCase() + "%"));
                }
            }

            if (predicates.isEmpty()) {
                return cb.conjunction();
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
