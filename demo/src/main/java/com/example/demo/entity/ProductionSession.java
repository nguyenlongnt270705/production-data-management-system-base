package com.example.demo.entity;

import java.time.Instant;
import com.example.demo.enums.Status;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Phiên sản xuất = phiếu theo dõi của 1 line trong 1 ngày + 1 ca (1 lệnh có thể chạy nhiều ngày / ca).
 * <p>
 * Sau khi checker duyệt mới persist bản ACTIVE; quan hệ 1–N với {@link SessionHour}.
 */
@Entity
@Table(name = "production_session",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_production_session_line_date_shift",
                columnNames = {"line_code", "production_date", "shift"}))
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class ProductionSession extends AbstractAuditingEntity {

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

    /** ACTIVE = chưa chốt ca (tạo / sửa được duyệt vẫn ACTIVE); INACTIVE = đã chốt ca. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private Status status;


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

    /** Trưởng chuyền tạo phiếu (maker). Khác createdBy = checker duyệt sinh ra bản ghi. */
    @Column(name = "maker_by", nullable = false, length = 100)
    private String makerBy;

    /** Chốt ca (TC xác nhận): userCode + họ tên + email chụp lại lúc bấm; null = chưa chốt. */
    @Column(name = "tc_confirmed_by", length = 100)
    private String tcConfirmedBy;

    @Column(name = "tc_confirmed_name", length = 150)
    private String tcConfirmedName;

    @Column(name = "tc_confirmed_email", length = 50)
    private String tcConfirmedEmail;

    @Column(name = "tc_confirmed_date")
    private Instant tcConfirmedDate;

    /** ĐC xác nhận (đốc công được gán, sau chốt ca): chụp lại như TC; null = chưa xác nhận. */
    @Column(name = "dc_confirmed_by", length = 100)
    private String dcConfirmedBy;

    @Column(name = "dc_confirmed_name", length = 150)
    private String dcConfirmedName;

    @Column(name = "dc_confirmed_email", length = 50)
    private String dcConfirmedEmail;

    @Column(name = "dc_confirmed_date")
    private Instant dcConfirmedDate;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("hourSlot ASC")
    @lombok.Builder.Default
    private List<SessionHour> hours = new ArrayList<>();
}
