package com.example.demo.entity;

import com.example.demo.enums.ApprovalRequestType;

import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;
import com.example.demo.enums.ProductionStage;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Yêu cầu phê duyệt = snapshot phiếu sản xuất do maker gửi.
 * <p>
 * Maker = {@code createdBy}. Checker duyệt → sinh {@link ProductionSession}; từ chối → lưu lý do.
 */
@Entity
@Table(name = "approval_request")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class ApprovalRequest extends AbstractAuditingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "line_code", nullable = false, length = 10)
    private ProductionLine lineCode;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "shift", nullable = false, length = 10)
    private Shift shift;

    @Column(name = "line_name", nullable = false, length = 100)
    private String lineName;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "order_code", nullable = false, length = 50)
    private String orderCode;

    /** Số công nhân trên chuyền, nhập đầu ca. */
    @Column(name = "man_power", nullable = false)
    private Integer manPower;

    /** Kế hoạch tổng lệnh: tổng sản lượng của cả lệnh (in ở cột "Kế hoạch tổng lệnh" khi xuất Excel). */
    @Column(name = "order_plan")
    private Integer orderPlan;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "stage_1", length = 10)
    private ProductionStage stage1;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "stage_2", length = 10)
    private ProductionStage stage2;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "stage_3", length = 10)
    private ProductionStage stage3;

    /** Kế hoạch ngày của cột SL 1..3 (theo công đoạn đã chọn). */
    @Column(name = "daily_plan_1")
    private Integer dailyPlan1;

    @Column(name = "daily_plan_2")
    private Integer dailyPlan2;

    @Column(name = "daily_plan_3")
    private Integer dailyPlan3;

    /** Nhân sự của phiếu (users.id): trưởng chuyền, vật tư, kỹ thuật, IPQC, đốc công. */
    @Column(name = "leader_user_id", nullable = false)
    private Long leaderUserId;

    @Column(name = "material_user_id", nullable = false)
    private Long materialUserId;

    @Column(name = "technician_user_id", nullable = false)
    private Long technicianUserId;

    @Column(name = "ipqc_user_id", nullable = false)
    private Long ipqcUserId;

    @Column(name = "foreman_user_id", nullable = false)
    private Long foremanUserId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private ApprovalStatus status;

    /** User code của checker đã duyệt / từ chối. */
    @Column(name = "checker_by", length = 100)
    private String checkerBy;

    @Column(name = "checked_date")
    private Instant checkedDate;

    @Column(name = "reject_reason", length = 500)
    private String rejectReason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "request_type", nullable = false, length = 10)
    @lombok.Builder.Default
    private ApprovalRequestType requestType = ApprovalRequestType.CREATE;

    /** CREATE: phiên sinh ra khi được duyệt. UPDATE: phiên đang được sửa. */
    @Column(name = "session_id")
    private Long sessionId;

    /** Optimistic lock: chốt cuối ở DB nếu Redis lock hết TTL khi đang xử lý. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("hourSlot ASC")
    @lombok.Builder.Default
    private List<ApprovalRequestHour> hours = new ArrayList<>();
}
