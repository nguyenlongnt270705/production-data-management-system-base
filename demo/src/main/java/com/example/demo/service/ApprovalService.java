package com.example.demo.service;

import com.example.demo.annotations.AuditAction;
import com.example.demo.dto.ApprovalRequestDTO;
import com.example.demo.dto.request.CreateProductionSessionReq;
import com.example.demo.dto.request.RejectApprovalRequest;
import com.example.demo.dto.request.SearchApprovalReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.entity.ApprovalRequest;
import com.example.demo.entity.ApprovalRequestHour;
import com.example.demo.entity.ApprovalRequestHourDefect;
import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHour;
import com.example.demo.entity.SessionHourDefect;
import com.example.demo.enums.ApprovalRequestType;
import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.ProductionStage;
import com.example.demo.enums.Status;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.realtime.SessionChangedEvent;
import com.example.demo.repository.ApprovalRequestRepository;
import com.example.demo.repository.ProductionSessionRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.Permissions;
import com.example.demo.util.DefectNames;
import com.example.demo.util.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class ApprovalService {

    private static final String LOCK_PREFIX = "lock:approval:";
    private static final Duration LOCK_TTL = Duration.ofMinutes(2);
    private static final String MAKER_LOCK_PREFIX = "lock:session-maker:";
    private static final String SLOT_LOCK_PREFIX = "lock:session-slot:";
    private static final Duration SUBMIT_LOCK_TTL = Duration.ofSeconds(30);

    private final ApprovalRequestRepository approvalRequestRepository;
    private final ProductionSessionRepository productionSessionRepository;
    private final RedissonClient redissonClient;
    private final SessionStaffService sessionStaffService;
    private final ProductionSessionService productionSessionService;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public SearchResponse<ApprovalRequestDTO> search(SearchRequest<SearchApprovalReq> request) {
        SearchRequest<SearchApprovalReq> safe = request != null ? request : new SearchRequest<>();
        Specification<ApprovalRequest> spec = specification(safe.getFilter()).and(ownerScope());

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

        Page<ApprovalRequest> pageResult = approvalRequestRepository.findAll(spec, pageable);
        List<ApprovalRequestDTO> data = pageResult.getContent().stream()
                .map(ApprovalRequestDTO::fromEntity)
                .toList();
        return new SearchResponse<>(data, pageResult.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ApprovalRequestDTO getById(Long id) {
        ApprovalRequest request = approvalRequestRepository.findWithHoursById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.APPROVAL_REQUEST_NOT_FOUND));
        assertVisible(request);
        ApprovalRequestDTO dto = ApprovalRequestDTO.fromEntityWithHours(request);
        dto.setStaff(sessionStaffService.resolve(SessionStaffService.of(request.getLeaderUserId(),
                request.getMaterialUserId(), request.getTechnicianUserId(), request.getIpqcUserId(),
                request.getForemanUserId())));
        return dto;
    }

    @AuditAction("SESSION_CREATE")
    public ApprovalRequestDTO submitCreate(CreateProductionSessionReq body) {
        validateSheet(body);
        // Người tạo là trưởng chuyền của phiếu; chỉ SA được chọn trưởng chuyền khác.
        assertLeaderAllowed(body.leaderUserId(), SecurityUtils.getCurrentUserId());
        sessionStaffService.validate(SessionStaffService.of(body.leaderUserId(), body.materialUserId(),
                body.technicianUserId(), body.ipqcUserId(), body.foremanUserId()));
        String maker = SecurityUtils.getCurrentUserCode();
        String slotKey = SLOT_LOCK_PREFIX + body.lineCode() + ":" + body.productionDate() + ":" + body.shift();

        RLock makerLock = acquire(MAKER_LOCK_PREFIX + maker, ErrorMessage.PRODUCTION_SESSION_MAKER_LOCKED);
        try {
            RLock slotLock = acquire(slotKey, ErrorMessage.PRODUCTION_SESSION_SLOT_LOCKED);
            try {
                return transactionTemplate.execute(status -> {
                    if (approvalRequestRepository.existsByCreatedByAndStatus(maker, ApprovalStatus.PENDING)) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_MAKER_PENDING_EXISTS);
                    }
                    if (productionSessionRepository.existsByLineCodeAndProductionDateAndShift(
                            body.lineCode(), body.productionDate(), body.shift())) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_DUPLICATE);
                    }
                    if (approvalRequestRepository.existsByLineCodeAndProductionDateAndShiftAndStatus(
                            body.lineCode(), body.productionDate(), body.shift(), ApprovalStatus.PENDING)) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_PENDING_EXISTS);
                    }
                    return ApprovalRequestDTO.fromEntity(approvalRequestRepository.save(toRequest(body)));
                });
            } finally {
                release(slotLock);
            }
        } finally {
            release(makerLock);
        }
    }

    /**
     * Sửa phiếu: gửi yêu cầu loại UPDATE cho phiếu đang ACTIVE (chưa chốt ca).
     * Không được đổi ngày / ca / line; phải có thay đổi so với phiếu hiện tại (checker không phải duyệt bản y nguyên).
     */
    @AuditAction("SESSION_UPDATE")
    public ApprovalRequestDTO submitUpdate(Long sessionId, CreateProductionSessionReq body) {
        validateSheet(body);
        sessionStaffService.validate(SessionStaffService.of(body.leaderUserId(), body.materialUserId(),
                body.technicianUserId(), body.ipqcUserId(), body.foremanUserId()));
        ProductionSession current = productionSessionService.loadVisible(sessionId);
        // Sửa phiếu: không phải SA thì không đổi trưởng chuyền.
        assertLeaderAllowed(body.leaderUserId(), current.getLeaderUserId());
        if (current.getLineCode() != body.lineCode() || current.getShift() != body.shift()
                || !current.getProductionDate().equals(body.productionDate())) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_SLOT_CHANGED);
        }
        String maker = SecurityUtils.getCurrentUserCode();
        String slotKey = SLOT_LOCK_PREFIX + body.lineCode() + ":" + body.productionDate() + ":" + body.shift();

        RLock makerLock = acquire(MAKER_LOCK_PREFIX + maker, ErrorMessage.PRODUCTION_SESSION_MAKER_LOCKED);
        try {
            RLock slotLock = acquire(slotKey, ErrorMessage.PRODUCTION_SESSION_SLOT_LOCKED);
            try {
                return transactionTemplate.execute(status -> {
                    ProductionSession session = productionSessionRepository.findWithHoursById(sessionId)
                            .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
                    if (session.getStatus() != Status.ACTIVE) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_ALREADY_CLOSED);
                    }
                    if (approvalRequestRepository.existsByCreatedByAndStatus(maker, ApprovalStatus.PENDING)) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_MAKER_PENDING_EXISTS);
                    }
                    if (approvalRequestRepository.existsByLineCodeAndProductionDateAndShiftAndStatus(
                            body.lineCode(), body.productionDate(), body.shift(), ApprovalStatus.PENDING)) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_PENDING_EXISTS);
                    }
                    ApprovalRequest request = toRequest(body);
                    if (SheetSnapshot.of(request).equals(SheetSnapshot.of(session))) {
                        throw AppException.error(ErrorMessage.PRODUCTION_SESSION_NO_CHANGE);
                    }
                    request.setRequestType(ApprovalRequestType.UPDATE);
                    request.setSessionId(sessionId);
                    return ApprovalRequestDTO.fromEntity(approvalRequestRepository.save(request));
                });
            } finally {
                release(slotLock);
            }
        } finally {
            release(makerLock);
        }
    }

    /** Lấy lock ngay (không chờ); đang có người giữ thì báo lỗi. */
    private RLock acquire(String key, ErrorMessage busy) {
        RLock lock = redissonClient.getLock(key);
        boolean acquired;
        try {
            acquired = lock.tryLock(0, SUBMIT_LOCK_TTL.toSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw AppException.error(busy);
        }
        if (!acquired) {
            throw AppException.error(busy);
        }
        return lock;
    }

    /** Lock có thể đã hết TTL và thuộc về người khác → không unlock hộ. */
    private static void release(RLock lock) {
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    /** Duyệt: tạo phiên sản xuất ACTIVE từ snapshot phiếu, đánh dấu yêu cầu APPROVED. */
    @AuditAction("APPROVAL_APPROVE")
    public ApprovalRequestDTO approve(Long id) {
        String checker = SecurityUtils.getCurrentUserCode();
        return withRequestLock(id, () -> {
            ApprovalRequest request = loadPending(id);

            ProductionSession session;
            if (request.getRequestType() == ApprovalRequestType.UPDATE) {
                session = applyUpdate(request);
            } else {
                if (productionSessionRepository.existsByLineCodeAndProductionDateAndShift(
                        request.getLineCode(), request.getProductionDate(), request.getShift())) {
                    throw AppException.error(ErrorMessage.PRODUCTION_SESSION_DUPLICATE);
                }
                session = toSession(request);
                productionSessionRepository.save(session);
            }
            // Đẩy realtime sau khi commit (xem SessionUpdatesPublisher).
            eventPublisher.publishEvent(new SessionChangedEvent(session.getId(), session.getLineCode(),
                    session.getProductionDate(), session.getShift()));

            request.setStatus(ApprovalStatus.APPROVED);
            request.setCheckerBy(checker);
            request.setCheckedDate(Instant.now());
            request.setRejectReason(null);
            request.setSessionId(session.getId());
            return ApprovalRequestDTO.fromEntity(approvalRequestRepository.save(request));
        });
    }

    @AuditAction("APPROVAL_REJECT")
    public ApprovalRequestDTO reject(Long id, RejectApprovalRequest body) {
        String checker = SecurityUtils.getCurrentUserCode();
        return withRequestLock(id, () -> {
            ApprovalRequest request = loadPending(id);

            request.setStatus(ApprovalStatus.REJECTED);
            request.setCheckerBy(checker);
            request.setCheckedDate(Instant.now());
            request.setRejectReason(body.reason().trim());
            return ApprovalRequestDTO.fromEntity(approvalRequestRepository.save(request));
        });
    }

    /**
     * Ai lấy được lock của yêu cầu trước thì được xử lý; người đến sau nhận lỗi ngay (không chờ).
     * <p>
     * Lock bao NGOÀI transaction và chỉ nhả sau khi commit xong: nếu nhả trước commit, người sau
     * có thể vẫn đọc thấy PENDING và xử lý trùng. TTL để lock tự hết hạn nếu server chết giữa chừng.
     */
    private <T> T withRequestLock(Long id, Supplier<T> action) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + id);
        boolean acquired;
        try {
            acquired = lock.tryLock(0, LOCK_TTL.toSeconds(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw AppException.error(ErrorMessage.APPROVAL_REQUEST_LOCKED);
        }
        if (!acquired) {
            throw AppException.error(ErrorMessage.APPROVAL_REQUEST_LOCKED);
        }
        try {
            return transactionTemplate.execute(status -> action.get());
        } catch (OptimisticLockingFailureException e) {
            // Người khác đã commit trước (lock hết TTL giữa chừng) → version lệch, transaction đã rollback.
            throw AppException.error(ErrorMessage.APPROVAL_REQUEST_NOT_PENDING);
        } finally {
            // Lock có thể đã hết TTL và thuộc về người khác → không unlock hộ.
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private ApprovalRequest loadPending(Long id) {
        ApprovalRequest request = approvalRequestRepository.findById(id)
                .orElseThrow(() -> AppException.error(ErrorMessage.APPROVAL_REQUEST_NOT_FOUND));
        assertVisible(request);
        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw AppException.error(ErrorMessage.APPROVAL_REQUEST_NOT_PENDING);
        }
        return request;
    }

    /** Duyệt yêu cầu sửa: ghi đè phiếu (còn ACTIVE) bằng snapshot trong yêu cầu. */
    private ProductionSession applyUpdate(ApprovalRequest request) {
        ProductionSession session = productionSessionRepository.findWithHoursById(request.getSessionId())
                .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND));
        if (session.getStatus() != Status.ACTIVE) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_ALREADY_CLOSED);
        }
        copySheet(request, session);
        // Xoá giờ cũ và flush trước khi thêm giờ mới, tránh trùng khoá (session_id, hour_slot).
        session.getHours().clear();
        productionSessionRepository.saveAndFlush(session);
        for (ApprovalRequestHour source : request.getHours()) {
            session.getHours().add(toSessionHour(source, session));
        }
        return productionSessionRepository.save(session);
    }

    private static ProductionSession toSession(ApprovalRequest request) {
        ProductionSession session = new ProductionSession();
        session.setLineCode(request.getLineCode());
        session.setProductionDate(request.getProductionDate());
        session.setShift(request.getShift());
        session.setStatus(Status.ACTIVE);
        session.setMakerBy(request.getCreatedBy());
        copySheet(request, session);
        for (ApprovalRequestHour source : request.getHours()) {
            session.getHours().add(toSessionHour(source, session));
        }
        return session;
    }

    /** Phần nội dung phiếu (không gồm ngày / ca / line / giờ) từ yêu cầu sang phiên. */
    private static void copySheet(ApprovalRequest request, ProductionSession session) {
        session.setLineName(request.getLineName());
        session.setProductName(request.getProductName());
        session.setOrderCode(request.getOrderCode());
        session.setManPower(request.getManPower());
        session.setOrderPlan(request.getOrderPlan());
        session.setStage1(request.getStage1());
        session.setStage2(request.getStage2());
        session.setStage3(request.getStage3());
        session.setDailyPlan1(request.getDailyPlan1());
        session.setDailyPlan2(request.getDailyPlan2());
        session.setDailyPlan3(request.getDailyPlan3());
        session.setLeaderUserId(request.getLeaderUserId());
        session.setMaterialUserId(request.getMaterialUserId());
        session.setTechnicianUserId(request.getTechnicianUserId());
        session.setIpqcUserId(request.getIpqcUserId());
        session.setForemanUserId(request.getForemanUserId());
    }

    /**
     * Nội dung so sánh được của phiếu (yêu cầu sửa vs phiếu hiện tại) để chặn "sửa mà không đổi gì".
     * Giờ sắp theo khung giờ; tên lỗi sắp theo cột + key.
     */
    private record SheetSnapshot(List<Object> head, List<List<Object>> hours) {

        static SheetSnapshot of(ApprovalRequest r) {
            List<List<Object>> hours = r.getHours().stream()
                    .sorted(Comparator.comparing(ApprovalRequestHour::getHourSlot))
                    .map(h -> hour(h.getHourSlot(), h.getPlan1(), h.getPlan2(), h.getPlan3(), h.getSl1(), h.getSl2(),
                            h.getSl3(), h.getDefectQty1(), h.getDefectQty2(), h.getDefectQty3(), h.getIssue(),
                            h.getDowntime(), h.getCause(), h.getCorrectiveAction(), h.getResult(),
                            h.getDefects().stream().map(d -> d.getStageNo() + "|" + d.getDefectName() + "|" + d.getQty())))
                    .toList();
            return new SheetSnapshot(head(r.getLineName(), r.getProductName(), r.getOrderCode(), r.getManPower(), r.getOrderPlan(),
                    r.getStage1(), r.getStage2(), r.getStage3(), r.getDailyPlan1(), r.getDailyPlan2(),
                    r.getDailyPlan3(), r.getLeaderUserId(), r.getMaterialUserId(), r.getTechnicianUserId(),
                    r.getIpqcUserId(), r.getForemanUserId()), hours);
        }

        static SheetSnapshot of(ProductionSession s) {
            List<List<Object>> hours = s.getHours().stream()
                    .sorted(Comparator.comparing(SessionHour::getHourSlot))
                    .map(h -> hour(h.getHourSlot(), h.getPlan1(), h.getPlan2(), h.getPlan3(), h.getSl1(), h.getSl2(),
                            h.getSl3(), h.getDefectQty1(), h.getDefectQty2(), h.getDefectQty3(), h.getIssue(),
                            h.getDowntime(), h.getCause(), h.getCorrectiveAction(), h.getResult(),
                            h.getDefects().stream().map(d -> d.getStageNo() + "|" + d.getDefectName() + "|" + d.getQty())))
                    .toList();
            return new SheetSnapshot(head(s.getLineName(), s.getProductName(), s.getOrderCode(), s.getManPower(), s.getOrderPlan(),
                    s.getStage1(), s.getStage2(), s.getStage3(), s.getDailyPlan1(), s.getDailyPlan2(),
                    s.getDailyPlan3(), s.getLeaderUserId(), s.getMaterialUserId(), s.getTechnicianUserId(),
                    s.getIpqcUserId(), s.getForemanUserId()), hours);
        }

        private static List<Object> head(Object... values) {
            return Arrays.asList(values);
        }

        private static List<Object> hour(Object slot, Object p1, Object p2, Object p3, Object s1, Object s2,
                                         Object s3, Object d1, Object d2, Object d3, Object issue,
                                         Object downtime, Object cause, Object action, Object result,
                                         java.util.stream.Stream<String> defects) {
            return Arrays.asList(slot, p1, p2, p3, s1, s2, s3, d1, d2, d3, issue, downtime, cause, action, result,
                    defects.sorted().toList());
        }
    }

    private static SessionHour toSessionHour(ApprovalRequestHour source, ProductionSession session) {
        SessionHour hour = new SessionHour();
        hour.setSession(session);
        hour.setHourSlot(source.getHourSlot());
        hour.setPlan1(source.getPlan1());
        hour.setPlan2(source.getPlan2());
        hour.setPlan3(source.getPlan3());
        hour.setSl1(source.getSl1());
        hour.setSl2(source.getSl2());
        hour.setSl3(source.getSl3());
        hour.setDefectQty1(source.getDefectQty1());
        hour.setDefectQty2(source.getDefectQty2());
        hour.setDefectQty3(source.getDefectQty3());
        hour.setIssue(source.getIssue());
        hour.setDowntime(source.getDowntime());
        hour.setCause(source.getCause());
        hour.setCorrectiveAction(source.getCorrectiveAction());
        hour.setResult(source.getResult());
        for (ApprovalRequestHourDefect sourceDefect : source.getDefects()) {
            SessionHourDefect defect = new SessionHourDefect();
            defect.setHour(hour);
            defect.setStageNo(sourceDefect.getStageNo());
            defect.setDefectName(sourceDefect.getDefectName());
            defect.setDefectKey(sourceDefect.getDefectKey());
            defect.setQty(sourceDefect.getQty());
            hour.getDefects().add(defect);
        }
        return hour;
    }

    /**
     * Kiểm tra nghiệp vụ của phiếu (phần annotation không diễn tả được):
     * <ul>
     *   <li>khung giờ không trùng, có ít nhất 1 giờ có dữ liệu;</li>
     *   <li>cột SL có số liệu (KH ngày, KH giờ, thực tế, lỗi) thì phải chọn công đoạn;</li>
     *   <li>cột đã chọn công đoạn phải có KH ngày và ít nhất 1 số thực tế;</li>
     *   <li>các công đoạn đã chọn không trùng nhau; trong 1 giờ, 1 cột không trùng tên lỗi;</li>
     *   <li>cột có ghi tên lỗi thì tổng số lượng các tên lỗi không vượt quá số lỗi của giờ.</li>
     * </ul>
     */
    private static void validateSheet(CreateProductionSessionReq body) {
        Set<Integer> slots = new HashSet<>();
        boolean anyEntry = false;
        boolean[] colHasActual = new boolean[3];
        boolean[] colHasOther = new boolean[3];
        for (CreateProductionSessionReq.HourInput hour : body.hours()) {
            if (!slots.add(hour.hourSlot())) {
                throw AppException.error(ErrorMessage.PRODUCTION_SESSION_HOUR_SLOT_INVALID);
            }
            Integer[] actual = {hour.sl1(), hour.sl2(), hour.sl3()};
            Integer[] plan = {hour.plan1(), hour.plan2(), hour.plan3()};
            Integer[] defectQty = {hour.defectQty1(), hour.defectQty2(), hour.defectQty3()};
            for (int i = 0; i < 3; i++) {
                colHasActual[i] |= actual[i] != null;
                colHasOther[i] |= plan[i] != null || defectQty[i] != null;
            }
            Set<String> defectKeys = new HashSet<>();
            int[] namedQty = new int[3];
            boolean[] hasNamed = new boolean[3];
            for (CreateProductionSessionReq.DefectInput defect : defects(hour)) {
                int col = defect.stageNo() - 1;
                colHasOther[col] = true;
                hasNamed[col] = true;
                namedQty[col] += defect.qty();
                if (!defectKeys.add(defect.stageNo() + ":" + DefectNames.key(defect.name()))) {
                    throw AppException.error(ErrorMessage.PRODUCTION_SESSION_DEFECT_DUPLICATE);
                }
            }
            for (int i = 0; i < 3; i++) {
                if (hasNamed[i] && (defectQty[i] == null || namedQty[i] > defectQty[i])) {
                    throw AppException.error(ErrorMessage.PRODUCTION_SESSION_DEFECT_TOTAL_MISMATCH);
                }
            }
            anyEntry |= hasData(hour);
        }
        if (!anyEntry) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_HOURS_EMPTY);
        }

        ProductionStage[] stages = {body.stage1(), body.stage2(), body.stage3()};
        Integer[] dailyPlans = {body.dailyPlan1(), body.dailyPlan2(), body.dailyPlan3()};
        Set<ProductionStage> chosen = new HashSet<>();
        for (int i = 0; i < stages.length; i++) {
            boolean hasData = colHasActual[i] || colHasOther[i] || dailyPlans[i] != null;
            if (stages[i] == null) {
                if (hasData) {
                    throw AppException.error(ErrorMessage.PRODUCTION_SESSION_STAGE_REQUIRED);
                }
                continue;
            }
            if (!colHasActual[i]) {
                throw AppException.error(ErrorMessage.PRODUCTION_SESSION_STAGE_EMPTY);
            }
            if (dailyPlans[i] == null) {
                throw AppException.error(ErrorMessage.PRODUCTION_SESSION_DAILY_PLAN_REQUIRED);
            }
            if (!chosen.add(stages[i])) {
                throw AppException.error(ErrorMessage.PRODUCTION_SESSION_STAGE_DUPLICATE);
            }
        }
    }

    private static List<CreateProductionSessionReq.DefectInput> defects(CreateProductionSessionReq.HourInput hour) {
        return hour.defects() != null ? hour.defects() : List.of();
    }

    /** Giờ có dữ liệu (KH giờ, thực tế, lỗi hoặc ghi chú) → cần lưu. */
    private static boolean hasData(CreateProductionSessionReq.HourInput hour) {
        return hour.plan1() != null || hour.plan2() != null || hour.plan3() != null
                || hour.sl1() != null || hour.sl2() != null || hour.sl3() != null
                || hour.defectQty1() != null || hour.defectQty2() != null || hour.defectQty3() != null
                || !defects(hour).isEmpty()
                || StringUtils.hasText(hour.issue()) || StringUtils.hasText(hour.downtime())
                || StringUtils.hasText(hour.cause()) || StringUtils.hasText(hour.correctiveAction())
                || StringUtils.hasText(hour.result());
    }

    private static ApprovalRequest toRequest(CreateProductionSessionReq body) {
        ApprovalRequest request = ApprovalRequest.builder()
                .lineCode(body.lineCode())
                .productionDate(body.productionDate())
                .shift(body.shift())
                .lineName(body.lineName().trim())
                .productName(body.productName().trim())
                .orderCode(body.orderCode().trim())
                .manPower(body.manPower())
                .orderPlan(body.orderPlan())
                .stage1(body.stage1())
                .stage2(body.stage2())
                .stage3(body.stage3())
                // Cột không chọn công đoạn thì không có KH (validateSheet đã chặn) → giữ nguyên null.
                .dailyPlan1(body.dailyPlan1())
                .dailyPlan2(body.dailyPlan2())
                .dailyPlan3(body.dailyPlan3())
                .leaderUserId(body.leaderUserId())
                .materialUserId(body.materialUserId())
                .technicianUserId(body.technicianUserId())
                .ipqcUserId(body.ipqcUserId())
                .foremanUserId(body.foremanUserId())
                .status(ApprovalStatus.PENDING)
                .build();
        // Chỉ lưu các giờ có dữ liệu; giờ trống không cần dòng nào.
        for (CreateProductionSessionReq.HourInput source : body.hours()) {
            if (hasData(source)) {
                request.getHours().add(toRequestHour(source, request));
            }
        }
        return request;
    }

    private static ApprovalRequestHour toRequestHour(CreateProductionSessionReq.HourInput source,
                                                     ApprovalRequest request) {
        Function<String, String> clean = value -> StringUtils.hasText(value) ? value.trim() : null;
        ApprovalRequestHour hour = new ApprovalRequestHour();
        hour.setRequest(request);
        hour.setHourSlot(source.hourSlot());
        hour.setPlan1(source.plan1());
        hour.setPlan2(source.plan2());
        hour.setPlan3(source.plan3());
        hour.setSl1(source.sl1());
        hour.setSl2(source.sl2());
        hour.setSl3(source.sl3());
        hour.setDefectQty1(source.defectQty1());
        hour.setDefectQty2(source.defectQty2());
        hour.setDefectQty3(source.defectQty3());
        hour.setIssue(clean.apply(source.issue()));
        hour.setDowntime(clean.apply(source.downtime()));
        hour.setCause(clean.apply(source.cause()));
        hour.setCorrectiveAction(clean.apply(source.correctiveAction()));
        hour.setResult(clean.apply(source.result()));
        for (CreateProductionSessionReq.DefectInput input : defects(source)) {
            ApprovalRequestHourDefect defect = new ApprovalRequestHourDefect();
            defect.setHour(hour);
            defect.setStageNo(input.stageNo());
            defect.setDefectName(DefectNames.clean(input.name()));
            defect.setDefectKey(DefectNames.key(input.name()));
            defect.setQty(input.qty());
            hour.getDefects().add(defect);
        }
        return hour;
    }

    /** Không có APPROVAL_VIEW_ALL → chỉ thấy yêu cầu do chính mình gửi. */
    private Specification<ApprovalRequest> ownerScope() {
        if (canViewAll()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String me = SecurityUtils.getCurrentUserCode();
        return (root, query, cb) -> cb.equal(root.get("createdBy"), me);
    }

    /** Yêu cầu của người khác: báo không tìm thấy, không để lộ là có tồn tại. */
    private static void assertVisible(ApprovalRequest request) {
        if (!canViewAll() && !SecurityUtils.getCurrentUserCode().equals(request.getCreatedBy())) {
            throw AppException.error(ErrorMessage.APPROVAL_REQUEST_NOT_FOUND);
        }
    }

    /** Không phải SA thì trưởng chuyền phải đúng {@code allowedLeaderId}. */
    private void assertLeaderAllowed(Long leaderUserId, Long allowedLeaderId) {
        if (!leaderUserId.equals(allowedLeaderId) && !userRepository.isSystemAdmin(SecurityUtils.getCurrentUserId())) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_LEADER_FIXED);
        }
    }

    private static boolean canViewAll() {
        return SecurityUtils.getCurrentPermissions().contains(Permissions.APPROVAL_VIEW_ALL);
    }

    private Specification<ApprovalRequest> specification(SearchApprovalReq filter) {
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
