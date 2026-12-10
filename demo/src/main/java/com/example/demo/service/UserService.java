package com.example.demo.service;

import com.example.demo.annotations.AuditAction;
import com.example.demo.dto.PermissionDTO;
import com.example.demo.dto.UserDTO;
import com.example.demo.dto.UserDetailDTO;
import com.example.demo.dto.request.*;
import com.example.demo.dto.response.ExportResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.entity.Permission;
import com.example.demo.entity.Role;
import com.example.demo.entity.User;
import com.example.demo.enums.Status;
import com.example.demo.excel.ExcelUtils;
import com.example.demo.excel.ImportExcelResult;
import com.example.demo.excel.ImportUserDTO;
import com.example.demo.excel.RowData;
import com.example.demo.excel.RowHeader;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.repository.PermissionRepository;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.*;
import com.example.demo.util.DateTimeUtils;
import com.example.demo.util.SecurityUtils;
import com.example.demo.util.TransactionUtils;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AuthorityService authorityService;
    private final PermissionRepository permissionRepository;
    private final PrivilegeGuard privilegeGuard;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final AuthSessionStore authSessionStore;
    private final PermissionCacheStore permissionCacheStore;
    private final UserProfileCacheStore userProfileCacheStore;
    private final MinioService minioService;
    private final Validator validator;

    @Transactional
    public SearchResponse<UserDTO> search(SearchRequest<SearchUserReq> request) {
        SearchRequest<SearchUserReq> safeRequest = request != null ? request : new SearchRequest<>();
        Specification<User> spec = specification(safeRequest.getFilter());

        int page = safeRequest.getPagination() != null && safeRequest.getPagination().getPage() != null
                ? Math.max(safeRequest.getPagination().getPage(), 1) - 1
                : 0;
        int size = safeRequest.getPagination() != null && safeRequest.getPagination().getSize() != null
                ? Math.min(Math.max(safeRequest.getPagination().getSize(), 1), 100)
                : 10;

        Pageable pageable;
        SearchRequest.Sort orderBy = safeRequest.getSort();
        if (orderBy != null && StringUtils.hasText(orderBy.getField()) && StringUtils.hasText(orderBy.getOrder())) {
            Sort.Direction direction = "DESC".equalsIgnoreCase(orderBy.getOrder()) ? Sort.Direction.DESC : Sort.Direction.ASC;
            pageable = PageRequest.of(page, size, Sort.by(direction, orderBy.getField()));
        } else {
            pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "modifiedDate"));
        }

        Page<User> pageResult = userRepository.findAll(spec, pageable);
        List<UserDTO> data = pageResult.getContent().stream().map(UserDTO::fromEntity).toList();
        return new SearchResponse<>(data, pageResult.getTotalElements());
    }

    @Transactional(readOnly = true)
    public UserDetailDTO getById(Long id) {
        return toDetail(findDetail(id));
    }

    @Transactional
    @AuditAction("USER_CREATE")
    public UserDetailDTO create(CreateUserRequest request) {
        privilegeGuard.assertHasAssignPermission();

        String userCode = normalizeUserCode(request.userCode());
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phoneNumber());

        if (userRepository.existsByUserCode(userCode)) {
            throw AppException.error(ErrorMessage.USER_CODE_EXISTS);
        }
        if (userRepository.existsByEmail(email)) {
            throw AppException.error(ErrorMessage.EMAIL_EXISTS);
        }
        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw AppException.error(ErrorMessage.PHONE_EXISTS);
        }

        User user = User.builder()
                .userCode(userCode)
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .phoneNumber(phone)
                .address(request.address())
                .dateOfBirth(request.dateOfBirth())
                .build();

        applyRolePermission(user, request.roleIds(), request.permissionIds());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw AppException.error(ErrorMessage.USER_CODE_EXISTS,
                    "Mã người dùng, email hoặc số điện thoại đã tồn tại");
        }
        return toDetail(user);
    }

    @Transactional
    @AuditAction("USER_UPDATE")
    public UserDetailDTO update(Long id, UpdateUserRequest request) {
        return update(id, request, null);
    }

    @Transactional
    @AuditAction("USER_UPDATE")
    public UserDetailDTO update(Long id, UpdateUserRequest request, MultipartFile avatarFile) {
        User user = findDetail(id);
        privilegeGuard.assertCanManageUser(user);

        String phone = normalizePhone(request.phoneNumber());
        if (phone != null && userRepository.findByPhoneNumber(phone)
                .filter(other -> !other.getId().equals(id)).isPresent()) {
            throw AppException.error(ErrorMessage.PHONE_EXISTS);
        }

        user.setFullName(request.fullName().trim());
        user.setPhoneNumber(phone);
        user.setAddress(request.address());
        user.setDateOfBirth(request.dateOfBirth());

        if (avatarFile != null && !avatarFile.isEmpty()) {
            String previousKey = user.getAvatarObjectKey();
            MinioService.UploadedObject uploaded = minioService.uploadUserAvatar(id, avatarFile);
            user.setAvatarObjectKey(uploaded.objectKey());
            userRepository.saveAndFlush(user);
            if (StringUtils.hasText(previousKey) && !previousKey.equals(uploaded.objectKey())) {
                minioService.deleteByObjectKey(previousKey);
            }
        } else {
            userRepository.saveAndFlush(user);
        }

        TransactionUtils.runAfterCommit(() -> userProfileCacheStore.evict(id));
        return toDetail(user);
    }

    @Transactional
    @AuditAction("USER_CHANGE_STATUS")
    public UserDTO changeStatus(Long id, ChangeUserStatusRequest request) {
        User user = findDetail(id);
        privilegeGuard.assertCanManageUser(user);
        privilegeGuard.assertCanChangeUserStatus(user, request.status());

        user.setStatus(request.status());
        userRepository.saveAndFlush(user);

        if (request.status() == Status.INACTIVE) {
            authSessionStore.deleteSession(user.getId());
        }

        TransactionUtils.runAfterCommit(() -> userProfileCacheStore.evict(id));
        return UserDTO.fromEntity(user);
    }

    @Transactional
    @AuditAction("USER_ASSIGN_ROLE")
    public UserDetailDTO assignRolePermission(Long id, AssignUserRolePermissionRequest request) {
        privilegeGuard.assertHasAssignPermission();

        User user = findDetail(id);
        privilegeGuard.assertNotSystemAdminUser(user);
        privilegeGuard.assertCanManageUser(user);

        applyRolePermission(user, request.roleIds(), request.permissionIds());
        userRepository.saveAndFlush(user);
        // xoá cache nếu role đổi
        TransactionUtils.runAfterCommit(() -> {
            permissionCacheStore.evictUserRoles(id);
            userProfileCacheStore.evict(id);
        });
        return toDetail(user);
    }

    @Transactional
    @AuditAction("USER_RESET_PASSWORD")
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = findDetail(id);
        privilegeGuard.assertCanManageUser(user);

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        authSessionStore.deleteSession(user.getId());
    }

    @Transactional
    @AuditAction("USER_UPLOAD_AVATAR")
    public UserDetailDTO uploadAvatar(Long id, MultipartFile file) {
        User user = findDetail(id);
        privilegeGuard.assertCanManageUser(user);

        String previousKey = user.getAvatarObjectKey();
        MinioService.UploadedObject uploaded = minioService.uploadUserAvatar(id, file);
        user.setAvatarObjectKey(uploaded.objectKey());
        userRepository.saveAndFlush(user);

        if (StringUtils.hasText(previousKey) && !previousKey.equals(uploaded.objectKey())) {
            minioService.deleteByObjectKey(previousKey);
        }

        TransactionUtils.runAfterCommit(() -> userProfileCacheStore.evict(id));
        return toDetail(user);
    }

    @Transactional(readOnly = true)
    public UserDetailDTO getProfile() {
        Long userId = SecurityUtils.getCurrentUserId();
        // SA luôn build lại: cache Redis có thể thiếu permission mới (API_RULE_*, …)
        if (userRepository.isSystemAdmin(userId)) {
            UserDetailDTO profile = toDetail(findDetail(userId));
            userProfileCacheStore.put(userId, profile);
            return profile;
        }
        return userProfileCacheStore.get(userId).orElseGet(() -> {
            UserDetailDTO profile = toDetail(findDetail(userId));
            userProfileCacheStore.put(userId, profile);
            return profile;
        });
    }

    @Transactional
    @AuditAction("USER_DELETE")
    public void delete(Long id) {
        User user = findDetail(id);
        if (user.getId().equals(SecurityUtils.getCurrentUserId())) {
            throw AppException.error(ErrorMessage.CANNOT_DELETE_SELF);
        }
        if (userRepository.isSystemAdmin(user.getId())) {
            throw AppException.error(ErrorMessage.SYSTEM_ADMIN_DELETE_PROTECTED);
        }
        privilegeGuard.assertCanManageUser(user);
        // Phiếu cần giữ nguyên nhân sự để truy vết → không xoá, chỉ ngừng hoạt động.
        if (userRepository.isSessionStaff(id) || userRepository.isApprovalStaff(id)) {
            throw AppException.error(ErrorMessage.USER_IN_USE);
        }

        String avatarKey = user.getAvatarObjectKey();
        user.getRoles().clear();
        user.getGrantedPermissions().clear();
        user.getRevokedPermissions().clear();
        userRepository.delete(user);
        userRepository.flush();

        authSessionStore.deleteSession(id);
        TransactionUtils.runAfterCommit(() -> {
            permissionCacheStore.evictUserRoles(id);
            userProfileCacheStore.evict(id);
            if (StringUtils.hasText(avatarKey)) {
                minioService.deleteByObjectKey(avatarKey);
            }
        });
    }

    @Transactional
    @AuditAction("USER_CHANGE_MY_PASSWORD")
    public void changeMyPassword(ChangePasswordRequest request) {
        User user = userRepository.findById(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> AppException.error(ErrorMessage.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw AppException.error(ErrorMessage.CURRENT_PASSWORD_INCORRECT);
        }

        if (request.currentPassword().equals(request.newPassword())) {
            throw AppException.error(ErrorMessage.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Hủy phiên + refresh token → access/refresh cũ không dùng được, bắt login lại
        Long userId = user.getId();
        authSessionStore.deleteSession(userId);
        if (StringUtils.hasText(request.refreshToken())) {
            authSessionStore.deleteRefreshToken(request.refreshToken());
        }
        TransactionUtils.runAfterCommit(() -> userProfileCacheStore.evict(userId));
    }

    @Transactional(readOnly = true)
    @AuditAction("USER_EXPORT")
    public ExportResponse export(ExportUserReq request) {
        List<RowHeader> headers = List.of(
                new RowHeader("Mã người dùng", "userCode", 1),
                new RowHeader("Họ và tên", "fullName", 2),
                new RowHeader("Email", "email", 3),
                new RowHeader("Số điện thoại", "phoneNumber", 4),
                new RowHeader("Địa chỉ", "address", 5),
                new RowHeader("Ngày sinh", "dateOfBirth", 6),
                new RowHeader("Trạng thái", "status", 7),
                new RowHeader("Vai trò", "roles", 8),
                new RowHeader("Quyền", "permissions", 9));

        List<User> entities;
        if (request != null && request.userIds() != null && !request.userIds().isEmpty()) {
            entities = userRepository.findAllById(request.userIds());
        } else {
            entities = userRepository.findAll(this.specificationForExport(request));
        }
        List<Map<String, String>> data = entities.stream()
                .map(entity -> {
                    Map<String, String> row = new HashMap<>();
                    row.put("userCode", entity.getUserCode());
                    row.put("fullName", entity.getFullName());
                    row.put("email", entity.getEmail());
                    row.put("phoneNumber", entity.getPhoneNumber());
                    row.put("address", entity.getAddress());
                    row.put("dateOfBirth", DateTimeUtils.formatDate(entity.getDateOfBirth()));
                    row.put("status", entity.getStatus() != null ? entity.getStatus().name() : "");
                    row.put("roles", entity.getRoles().stream()
                            .map(Role::getName)
                            .collect(Collectors.joining(", ")));
                    row.put("permissions", authorityService.loadPermissionCodes(entity.getId()).stream()
                            .sorted()
                            .collect(Collectors.joining(", ")));
                    return row;
                })
                .toList();
        String fileName = "export_user_account_" + DateTimeUtils.formatDateTime(Instant.now()) + ".xlsx";
        String base64Content = Base64.getEncoder().encodeToString(ExcelUtils.buildExcelFile("User Accounts",
                headers, data));
        return ExportResponse.builder()
                .fileName(fileName)
                .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .content(base64Content)
                .build();
    }

    /** Template Excel import (có cột mật khẩu). Không đụng export. */
    @Transactional(readOnly = true)
    public ExportResponse downloadImportTemplate() {
        List<RowHeader> headers = importUserHeaders();
        String fileName = "import_user_template.xlsx";
        String base64Content = Base64.getEncoder().encodeToString(
                ExcelUtils.buildExcelFile("User Accounts", headers, List.of()));
        return ExportResponse.builder()
                .fileName(fileName)
                .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .content(base64Content)
                .build();
    }

    @Transactional
    @AuditAction("USER_IMPORT")
    public ImportExcelResult<ImportUserDTO> importUser(MultipartFile file) {
        privilegeGuard.assertHasAssignPermission();

        List<RowHeader> rowHeaders = importUserHeaders();

        ImportExcelResult<ImportUserDTO> result = new ImportExcelResult<>();
        result.getHeaders().addAll(rowHeaders);

        List<ImportUserDTO> fileData = ExcelUtils.readFileExcel(file, rowHeaders).stream()
                .map(ImportUserDTO::fromExcelData)
                .toList();

        Set<String> seenCodes = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        Set<String> seenPhones = new HashSet<>();

        IntStream.range(0, fileData.size()).forEach(i -> {
            ImportUserDTO dto = fileData.get(i);
            RowData<ImportUserDTO> rowError = new RowData<>(dto);

            for (ConstraintViolation<ImportUserDTO> v : validator.validate(dto)) {
                rowError.addFieldError(v.getPropertyPath().toString(), v.getMessage());
            }

            String userCode = StringUtils.hasText(dto.getUserCode()) ? normalizeUserCode(dto.getUserCode()) : "";
            String email = StringUtils.hasText(dto.getEmail()) ? normalizeEmail(dto.getEmail()) : "";
            String phone = StringUtils.hasText(dto.getPhoneNumber()) ? dto.getPhoneNumber().trim() : "";

            if (StringUtils.hasText(userCode) && !seenCodes.add(userCode)) {
                rowError.addFieldError("userCode", "Trùng mã người dùng trong file");
            }
            if (StringUtils.hasText(email) && !seenEmails.add(email)) {
                rowError.addFieldError("email", "Trùng email trong file");
            }
            if (StringUtils.hasText(phone) && !seenPhones.add(phone)) {
                rowError.addFieldError("phoneNumber", "Trùng số điện thoại trong file");
            }

            if (StringUtils.hasText(dto.getDateOfBirth()) && !rowError.getFieldErrors().containsKey("dateOfBirth")) {
                try {
                    LocalDate dob = DateTimeUtils.parseDate(dto.getDateOfBirth());
                    if (dob == null || !dob.isBefore(LocalDate.now())) {
                        rowError.addFieldError("dateOfBirth", "Ngày sinh phải ở quá khứ");
                    }
                } catch (IllegalArgumentException e) {
                    rowError.addFieldError("dateOfBirth", e.getMessage());
                }
            }

            if (StringUtils.hasText(dto.getStatus()) && parseImportStatus(dto.getStatus()) == null) {
                rowError.addFieldError("status", "Trạng thái phải là ACTIVE hoặc INACTIVE");
            }

            List<String> roleNames = splitCsv(dto.getRoles());
            if (StringUtils.hasText(dto.getRoles()) && roleNames.isEmpty()) {
                rowError.addFieldError("roles", "Vai trò không hợp lệ");
            }
            for (String name : roleNames) {
                if (roleRepository.findByName(name).isEmpty()) {
                    rowError.addFieldError("roles", "Vai trò không tồn tại: " + name);
                    break;
                }
            }

            List<String> permissionCodes = splitCsv(dto.getPermissions());
            if (StringUtils.hasText(dto.getPermissions()) && permissionCodes.isEmpty()) {
                rowError.addFieldError("permissions", "Quyền không hợp lệ");
            } else if (!permissionCodes.isEmpty()) {
                Set<String> found = permissionRepository.findByCodeIn(permissionCodes).stream()
                        .map(Permission::getCode)
                        .collect(Collectors.toSet());
                for (String code : permissionCodes) {
                    if (!found.contains(code)) {
                        rowError.addFieldError("permissions", "Quyền không tồn tại: " + code);
                        break;
                    }
                }
            }

            if (rowError.hasErrors()) {
                result.getRows().add(rowError);
            }
        });

        if (result.isHasErrors()) {
            return result;
        }

        List<User> toSave = new ArrayList<>();
        int skipped = 0;
        for (ImportUserDTO dto : fileData) {
            String userCode = normalizeUserCode(dto.getUserCode());
            String email = normalizeEmail(dto.getEmail());
            String phone = dto.getPhoneNumber().trim();
            if (userRepository.existsByUserCode(userCode)
                    || userRepository.existsByEmail(email)
                    || userRepository.existsByPhoneNumber(phone)) {
                skipped++;
                continue;
            }

            List<String> roleNames = splitCsv(dto.getRoles());
            List<Long> roleIds = roleNames.stream()
                    .map(name -> roleRepository.findByName(name).orElseThrow().getId())
                    .toList();
            List<Long> permissionIds = permissionRepository.findByCodeIn(splitCsv(dto.getPermissions())).stream()
                    .map(Permission::getId)
                    .toList();

            User user = User.builder()
                    .userCode(userCode)
                    .email(email)
                    .password(passwordEncoder.encode(dto.getPassword()))
                    .fullName(dto.getFullName().trim())
                    .phoneNumber(phone)
                    .address(StringUtils.hasText(dto.getAddress()) ? dto.getAddress().trim() : null)
                    .dateOfBirth(DateTimeUtils.parseDate(dto.getDateOfBirth()))
                    .status(parseImportStatus(dto.getStatus()))
                    .build();
            applyRolePermission(user, roleIds, permissionIds);
            toSave.add(user);
        }

        if (!toSave.isEmpty()) {
            userRepository.saveAll(toSave);
        }
        result.setSuccess(toSave.size());
        result.setSkipped(skipped);
        return result;
    }

    private static List<RowHeader> importUserHeaders() {
        return List.of(
                new RowHeader("Mã người dùng", "userCode", 1),
                new RowHeader("Họ và tên", "fullName", 2),
                new RowHeader("Email", "email", 3),
                new RowHeader("Số điện thoại", "phoneNumber", 4),
                new RowHeader("Địa chỉ", "address", 5),
                new RowHeader("Ngày sinh", "dateOfBirth", 6),
                new RowHeader("Trạng thái", "status", 7),
                new RowHeader("Vai trò", "roles", 8),
                new RowHeader("Quyền", "permissions", 9),
                new RowHeader("Mật khẩu", "password", 10));
    }

    private static List<String> splitCsv(String raw) {
        if (!StringUtils.hasText(raw)) {
            return List.of();
        }
        return Arrays.stream(raw.split("[,;]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private static Status parseImportStatus(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String value = raw.trim();
        if ("ACTIVE".equalsIgnoreCase(value) || "Hoạt động".equalsIgnoreCase(value)) {
            return Status.ACTIVE;
        }
        if ("INACTIVE".equalsIgnoreCase(value) || "Ngừng hoạt động".equalsIgnoreCase(value)) {
            return Status.INACTIVE;
        }
        try {
            return Status.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return null;
        }
    }

    private Specification<User> specificationForExport(ExportUserReq request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (request != null) {
                if (StringUtils.hasText(request.userCode())) {
                    predicates.add(cb.equal(root.get("userCode"), normalizeUserCode(request.userCode())));
                }
                if (StringUtils.hasText(request.fullName())) {
                    predicates.add(cb.like(
                            cb.lower(root.get("fullName")),
                            "%" + request.fullName().trim().toLowerCase() + "%"));
                }
                if (request.status() != null) {
                    predicates.add(cb.equal(root.get("status"), request.status()));
                }
                if (request.roleId() != null) {
                    predicates.add(cb.equal(root.join("roles").get("id"), request.roleId()));
                }
                if (StringUtils.hasText(request.email())) {
                    predicates.add(cb.equal(root.get("email"), normalizeEmail(request.email())));
                }
            }
            if (predicates.isEmpty()) {
                return cb.conjunction();
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void applyRolePermission(User user, List<Long> roleIds, List<Long> permissionIds) {
        Set<Long> roleIdSet = new HashSet<>(roleIds);
        List<Role> roles = roleRepository.findAllById(roleIdSet);

        if (roles.size() != roleIdSet.size()) {
            throw AppException.error(ErrorMessage.BAD_REQUEST, "Role không tồn tại");
        }

        privilegeGuard.assertNoSystemAdminRole(roles);

        Set<Long> permissionIdSet = new HashSet<>(permissionIds);
        List<Permission> permissions = permissionRepository.findAllById(permissionIdSet);
        if (permissions.size() != permissionIdSet.size()) {
            throw AppException.error(ErrorMessage.BAD_REQUEST, "Permission không tồn tại");
        }

        privilegeGuard.assertCanGrantPermissions(permissions.stream().map(Permission::getCode).toList());

        // permission của role đã chọn
        Map<Long, Permission> rolePermissions = new HashMap<>();
        for (Role role : roles) {
            for (Permission permission : role.getPermissions()) {
                rolePermissions.put(permission.getId(), permission);
            }
        }

        // thêm
        Set<Permission> granted = new HashSet<>();
        for (Permission permission : permissions) {
            if (!rolePermissions.containsKey(permission.getId())) {
                granted.add(permission);
            }
        }

        // bớt
        Set<Permission> revoked = new HashSet<>();
        for (Permission permission : rolePermissions.values()) {
            if (!permissionIdSet.contains(permission.getId())) {
                revoked.add(permission);
            }
        }

        user.getRoles().clear();
        user.getRoles().addAll(roles);
        user.getGrantedPermissions().clear();
        user.getGrantedPermissions().addAll(granted);
        user.getRevokedPermissions().clear();
        user.getRevokedPermissions().addAll(revoked);
    }

    private UserDetailDTO toDetail(User user) {
        Set<String> codes = authorityService.loadPermissionCodes(user.getId());
        List<PermissionDTO> permissions = codes.isEmpty()
                ? List.of()
                : permissionRepository.findByCodeIn(codes).stream()
                .sorted(Comparator.comparing(Permission::getCode))
                .map(PermissionDTO::fromEntity)
                .toList();
        String avatarUrl = minioService.buildPublicUrl(user.getAvatarObjectKey());
        return UserDetailDTO.of(user, permissions, avatarUrl);
    }

    private User findDetail(Long id) {
        return userRepository.findDetailById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.USER_NOT_FOUND));
    }

    private String normalizeUserCode(String userCode) {
        return userCode.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        return StringUtils.hasText(phone) ? phone.trim() : null;
    }

    private Specification<User> specification(SearchUserReq filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (StringUtils.hasText(filter.userCode())) {
                    predicates.add(cb.equal(root.get("userCode"), normalizeUserCode(filter.userCode())));
                }
                if (StringUtils.hasText(filter.fullName())) {
                    predicates.add(cb.like(
                            cb.lower(root.get("fullName")),
                            "%" + filter.fullName().trim().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(filter.email())) {
                    predicates.add(cb.equal(root.get("email"), normalizeEmail(filter.email())));
                }
                if (filter.status() != null) {
                    predicates.add(cb.equal(root.get("status"), filter.status()));
                }
                if (filter.roleId() != null) {
                    predicates.add(cb.equal(root.join("roles").get("id"), filter.roleId()));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
