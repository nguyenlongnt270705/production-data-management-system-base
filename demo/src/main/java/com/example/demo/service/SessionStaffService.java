package com.example.demo.service;

import com.example.demo.dto.StaffMemberDTO;
import com.example.demo.dto.StaffOptionDTO;
import com.example.demo.entity.User;
import com.example.demo.enums.StaffRole;
import com.example.demo.enums.Status;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Nhân sự của phiên sản xuất (trưởng chuyền, vật tư, kỹ thuật, IPQC, đốc công):
 * danh sách user để chọn, kiểm tra khi gửi phiếu, và dựng thông tin hiển thị (tên, SĐT, ảnh).
 */
@Service
@RequiredArgsConstructor
public class SessionStaffService {

    private final UserRepository userRepository;
    private final MinioService minioService;

    /** User đang hoạt động, sắp theo mã nhân viên — FE lọc tại chỗ theo mã / họ tên. */
    @Transactional(readOnly = true)
    public List<StaffOptionDTO> options() {
        return userRepository.findAllByStatusOrderByUserCodeAsc(Status.ACTIVE).stream()
                .map(user -> new StaffOptionDTO(user.getId(), user.getUserCode(), user.getFullName()))
                .toList();
    }

    /** Cả 5 vị trí đều phải chọn, và là user đang hoạt động. */
    public void validate(Map<StaffRole, Long> staff) {
        if (staff.size() != StaffRole.values().length || staff.values().stream().anyMatch(Objects::isNull)) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_STAFF_INVALID);
        }
        Map<Long, User> users = load(staff);
        for (Long id : staff.values()) {
            User user = users.get(id);
            if (user == null || user.getStatus() != Status.ACTIVE) {
                throw AppException.error(ErrorMessage.PRODUCTION_SESSION_STAFF_INVALID);
            }
        }
    }

    /** Theo thứ tự vị trí; vị trí chưa có (phiếu cũ) hoặc user đã bị xoá thì bỏ qua. */
    @Transactional(readOnly = true)
    public List<StaffMemberDTO> resolve(Map<StaffRole, Long> staff) {
        Map<Long, User> users = load(staff);
        List<StaffMemberDTO> result = new ArrayList<>();
        for (StaffRole role : StaffRole.values()) {
            User user = users.get(staff.get(role));
            if (user != null) {
                result.add(new StaffMemberDTO(role, role.getLabel(), user.getId(), user.getUserCode(),
                        user.getFullName(), user.getPhoneNumber(),
                        minioService.buildPublicUrl(user.getAvatarObjectKey())));
            }
        }
        return result;
    }

    /** Gom 5 id theo vị trí (bỏ id null). */
    public static Map<StaffRole, Long> of(Long leader, Long material, Long technician, Long ipqc, Long foreman) {
        Map<StaffRole, Long> map = new EnumMap<>(StaffRole.class);
        putIfPresent(map, StaffRole.LEADER, leader);
        putIfPresent(map, StaffRole.MATERIAL, material);
        putIfPresent(map, StaffRole.TECHNICIAN, technician);
        putIfPresent(map, StaffRole.IPQC, ipqc);
        putIfPresent(map, StaffRole.FOREMAN, foreman);
        return map;
    }

    private static void putIfPresent(Map<StaffRole, Long> map, StaffRole role, Long id) {
        if (id != null) {
            map.put(role, id);
        }
    }

    private Map<Long, User> load(Map<StaffRole, Long> staff) {
        if (staff.isEmpty()) {
            return Map.of();
        }
        return userRepository.findAllById(staff.values().stream().distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }
}
