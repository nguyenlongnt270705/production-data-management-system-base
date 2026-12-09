package com.example.demo.entity;

import com.example.demo.enums.AuditResult;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** 1 dòng = 1 lần gọi hàm có {@code @AuditAction}. Chỉ thêm mới, không sửa / xóa. */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "result", nullable = false, length = 20)
    private AuditResult result;

    /** User code người thao tác (lấy từ JWT), "anonymous" nếu chưa đăng nhập. */
    @Column(name = "actor", nullable = false, length = 100)
    private String actor;

    /** ID bản ghi bị tác động (vd id phiên / yêu cầu); null nếu thao tác tạo mới thất bại. */
    @Column(name = "target_id")
    private Long targetId;

    /** Mã lỗi nghiệp vụ (ErrorMessage) khi FAILED, hoặc tên exception nếu là lỗi hệ thống. */
    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "details", length = 1000)
    private String details;

    @Column(name = "duration_ms", nullable = false)
    private Long durationMs;

    @Column(name = "created_date", nullable = false)
    private Instant createdDate;
}
