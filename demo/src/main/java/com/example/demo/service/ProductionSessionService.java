package com.example.demo.service;

import com.example.demo.dto.StaffOptionDTO;
import com.example.demo.repository.UserRepository;
import com.example.demo.entity.User;
import com.example.demo.enums.Status;
import java.time.Instant;
import com.example.demo.annotations.AuditAction;
import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.SearchProductionSessionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.entity.ProductionSession;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.realtime.SessionChangedEvent;
import com.example.demo.repository.ProductionSessionRepository;
import com.example.demo.security.Permissions;
import com.example.demo.util.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductionSessionService {

    private static final int MAX_DEFECT_SUGGESTIONS = 100;

    private final ProductionSessionRepository productionSessionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final UserRepository userRepository;
    private final SessionStaffService sessionStaffService;

    @Transactional(readOnly = true)
    public SearchResponse<ProductionSessionDTO> search(SearchRequest<SearchProductionSessionReq> request) {
        SearchRequest<SearchProductionSessionReq> safe = request != null ? request : new SearchRequest<>();
        Specification<ProductionSession> spec = specification(safe.getFilter()).and(ownerScope());

        int page = safe.getPagination() != null && safe.getPagination().getPage() != null
                ? Math.max(safe.getPagination().getPage(), 1) - 1
                : 0;
        int size = safe.getPagination() != null && safe.getPagination().getSize() != null
                ? Math.min(Math.max(safe.getPagination().getSize(), 1), 100)
                : 10;

        Pageable pageable;
        SearchRequest.Sort sort = safe.getSort();
        if (sort != null && StringUtils.hasText(sort.getField()) && StringUtils.hasText(sort.getOrder())) {
            Sort.Direction direction = "DESC".equalsIgnoreCase(sort.getOrder())
                    ? Sort.Direction.DESC
                    : Sort.Direction.ASC;
            pageable = PageRequest.of(page, size, Sort.by(direction, sort.getField()));
        } else {
            pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "modifiedDate"));
        }

        Page<ProductionSession> pageResult = productionSessionRepository.findAll(spec, pageable);
        List<ProductionSessionDTO> data = pageResult.getContent().stream()
                .map(ProductionSessionDTO::fromEntity)
                .toList();
        return new SearchResponse<>(data, pageResult.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ProductionSessionDTO getById(Long id) {
        ProductionSession session = productionSessionRepository.findWithHoursById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
        // Phiên không được xem: báo không tìm thấy, không để lộ là phiên có tồn tại.
        if (!isVisible(session)) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND);
        }
        return withStaff(session);
    }

    @Transactional
    @AuditAction("SESSION_CLOSE")
    public ProductionSessionDTO close(Long id) {
        ProductionSession session = loadVisible(id);
        if (session.getStatus() != Status.ACTIVE) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_ALREADY_CLOSED);
        }
        String userCode = SecurityUtils.getCurrentUserCode();
        User user = userRepository.findByUserCode(userCode)
                .orElseThrow(() -> AppException.error(ErrorMessage.USER_NOT_FOUND));
        if (productionSessionRepository.confirmTc(id, userCode, user.getFullName(), user.getEmail(), Instant.now()) == 0) {
            // Người khác vừa chốt giữa lúc đọc và ghi.
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_ALREADY_CLOSED);
        }
        ProductionSession closed = productionSessionRepository.findWithHoursById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
        eventPublisher.publishEvent(new SessionChangedEvent(closed.getId(), closed.getLineCode(),
                closed.getProductionDate(), closed.getShift()));
        return withStaff(closed);
    }

    /**
     * ĐC xác nhận: chỉ đốc công được gán, sau khi TC đã chốt ca, 1 lần.
     * Đọc trước để báo lỗi rõ; ghi bằng update có điều kiện để 2 lần bấm cùng lúc chỉ 1 lần thành công.
     */
    @Transactional
    @AuditAction("SESSION_FOREMAN_CONFIRM")
    public ProductionSessionDTO foremanConfirm(Long id) {
        ProductionSession session = loadVisible(id);
        Long myId = SecurityUtils.getCurrentUserId();
        if (!myId.equals(session.getForemanUserId())) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOREMAN);
        }
        if (session.getStatus() != Status.INACTIVE) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_CLOSED);
        }
        if (session.getDcConfirmedBy() != null) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_FOREMAN_CONFIRMED);
        }
        String userCode = SecurityUtils.getCurrentUserCode();
        User user = userRepository.findByUserCode(userCode)
                .orElseThrow(() -> AppException.error(ErrorMessage.USER_NOT_FOUND));
        if (productionSessionRepository.confirmDc(id, myId, userCode, user.getFullName(), user.getEmail(),
                Instant.now()) == 0) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_FOREMAN_CONFIRMED);
        }
        ProductionSession confirmed = productionSessionRepository.findWithHoursById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
        eventPublisher.publishEvent(new SessionChangedEvent(confirmed.getId(), confirmed.getLineCode(),
                confirmed.getProductionDate(), confirmed.getShift()));
        return withStaff(confirmed);
    }

    @Transactional(readOnly = true)
    public ProductionSessionDTO dashboard(ProductionLine lineCode, LocalDate productionDate, Shift shift) {
        return productionSessionRepository
                .findWithHoursByLineCodeAndProductionDateAndShift(lineCode, productionDate, shift)
                .map(this::withStaff)
                .orElse(null);
    }

    /**
     * Gợi ý tên lỗi line đã từng nhập: mỗi lỗi (theo defectKey) lấy cách viết hay dùng nhất,
     * lỗi gặp nhiều xếp trước.
     */
    @Transactional(readOnly = true)
    public List<String> defectNames(ProductionLine lineCode) {
        Map<String, Long> totalByKey = new HashMap<>();
        Map<String, String> nameByKey = new HashMap<>();
        // Query đã sắp theo số lần giảm dần → cách viết đầu tiên gặp của mỗi key là cách viết hay dùng nhất.
        for (Object[] row : productionSessionRepository.findDefectNameUsage(lineCode)) {
            String key = (String) row[0];
            totalByKey.merge(key, (Long) row[2], Long::sum);
            nameByKey.putIfAbsent(key, (String) row[1]);
        }
        return totalByKey.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(MAX_DEFECT_SUGGESTIONS)
                .map(entry -> nameByKey.get(entry.getKey()))
                .toList();
    }

    /** Danh sách user để chọn nhân sự khi tạo phiên. */
    public List<StaffOptionDTO> staffOptions() {
        return sessionStaffService.options();
    }

    /** Chi tiết / chart: kèm giờ + nhân sự (tên, SĐT, ảnh). */
    private ProductionSessionDTO withStaff(ProductionSession session) {
        ProductionSessionDTO dto = ProductionSessionDTO.fromEntityWithHours(session);
        dto.setStaff(sessionStaffService.resolve(SessionStaffService.of(session.getLeaderUserId(),
                session.getMaterialUserId(), session.getTechnicianUserId(), session.getIpqcUserId(),
                session.getForemanUserId())));
        return dto;
    }

    /** Phiên người dùng hiện tại được xem (không thì báo không tìm thấy). */
    public ProductionSession loadVisible(Long id) {
        ProductionSession session = productionSessionRepository.findById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
        if (!isVisible(session)) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND);
        }
        return session;
    }

    /** Xem được: có SESSION_VIEW_ALL, hoặc mình tạo, hoặc mình là đốc công được gán. */
    private static boolean isVisible(ProductionSession session) {
        return canViewAll()
                || SecurityUtils.getCurrentUserCode().equals(session.getMakerBy())
                || SecurityUtils.getCurrentUserId().equals(session.getForemanUserId());
    }

    private Specification<ProductionSession> ownerScope() {
        if (canViewAll()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String me = SecurityUtils.getCurrentUserCode();
        Long myId = SecurityUtils.getCurrentUserId();
        return (root, query, cb) -> cb.or(
                cb.equal(root.get("makerBy"), me),
                cb.equal(root.get("foremanUserId"), myId));
    }

    private static boolean canViewAll() {
        return SecurityUtils.getCurrentPermissions().contains(Permissions.SESSION_VIEW_ALL);
    }

    private Specification<ProductionSession> specification(SearchProductionSessionReq filter) {
        return (root, query, cb) -> {
            if (filter == null) {
                return cb.conjunction();
            }
            List<Predicate> predicates = new ArrayList<>();
            if (filter.lineCode() != null) {
                predicates.add(cb.equal(root.get("lineCode"), filter.lineCode()));
            }
            if (StringUtils.hasText(filter.productName())) {
                predicates.add(cb.like(
                        cb.lower(root.get("productName")),
                        "%" + filter.productName().trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (filter.shift() != null) {
                predicates.add(cb.equal(root.get("shift"), filter.shift()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.productionDate() != null) {
                predicates.add(cb.equal(root.get("productionDate"), filter.productionDate()));
            }
            if (filter.fromDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("productionDate"), filter.fromDate()));
            }
            if (filter.toDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("productionDate"), filter.toDate()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
