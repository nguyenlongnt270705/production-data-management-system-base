package com.example.demo.service;

import com.example.demo.entity.AuditLog;
import com.example.demo.enums.AuditResult;
import com.example.demo.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private static final int DETAILS_MAX = 1000;
    private static final int ERROR_CODE_MAX = 100;

    private final AuditLogRepository auditLogRepository;

    /**
     * REQUIRES_NEW: luôn ghi trong transaction riêng, độc lập với nghiệp vụ —
     * nghiệp vụ rollback thì dòng log FAILED vẫn được lưu.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String action, AuditResult result, String actor, Long targetId,
                    String errorCode, String details, long durationMs) {
        AuditLog entry = new AuditLog();
        entry.setAction(action);
        entry.setResult(result);
        entry.setActor(actor);
        entry.setTargetId(targetId);
        entry.setErrorCode(truncate(errorCode, ERROR_CODE_MAX));
        entry.setDetails(truncate(details, DETAILS_MAX));
        entry.setDurationMs(durationMs);
        entry.setCreatedDate(Instant.now());
        auditLogRepository.save(entry);
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
