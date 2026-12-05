package com.example.demo.entity;

import com.example.demo.enums.ProductionType;
import com.example.demo.enums.SessionStatus;
import com.example.demo.enums.Shift;
import com.example.demo.enums.TemplateType;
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
 * Phiên sản xuất = 1 line × 1 ca × 1 ngày × 1 lệnh (+ N công đoạn).
 * <p>
 * Chỉ persist khi Data Entry bấm Save ở bước preview chart.
 * Save → {@link SessionStatus#ACTIVE}, các session ACTIVE trước đó cùng {@code lineCode} → INACTIVE
 * (thay màn chart line đó). Không dùng draft/approve và không dùng optimistic lock.
 * <p>
 * Mùi.xlsx: field số liệu map <b>tab DATA</b>; tab Liên kết = chart show.
 */
@Entity
@Table(name = "production_session")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class ProductionSession extends AbstractAuditingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Loại SX: SMT / PCBA / ASM — header phiếu & tab DATA Mùi. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "production_type", nullable = false, length = 20)
    private ProductionType productionType;

    /** Mã line (SMT1…) — khi Save ACTIVE, inactive các session ACTIVE khác cùng line. */
    @Column(name = "line_code", nullable = false, length = 20)
    private String lineCode;

    /** Ngày sản xuất — phiếu / tab DATA. */
    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    /** Ca ngày/đêm — 12 khung giờ. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "shift", nullable = false, length = 10)
    private Shift shift;

    /** Tên SP. */
    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    /** Lệnh rút gọn. */
    @Column(name = "order_code_short", nullable = false, length = 50)
    private String orderCodeShort;

    /** Lệnh đầy đủ — khóa export file tiến độ (làm sau). */
    @Column(name = "order_code_full", nullable = false, length = 50)
    private String orderCodeFull;

    /** Ngày bắt đầu lệnh. */
    @Column(name = "order_start_date", nullable = false)
    private LocalDate orderStartDate;

    /** Tổng kế hoạch cả lệnh (SL). */
    @Column(name = "order_plan_total", nullable = false)
    private Integer orderPlanTotal;

    /** FIXED / FREE — loại phiếu giấy OCR. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "template_type", nullable = false, length = 10)
    private TemplateType templateType;

    /** ACTIVE = đang hiển thị cho line; INACTIVE = lịch sử. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status;

    /** Kế hoạch công đoạn — tab DATA Mùi (Kế hoạch / Kế hoạch giờ). */
    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SessionProcessPlan> processPlans = new ArrayList<>();
}
