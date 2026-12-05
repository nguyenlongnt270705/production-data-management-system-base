package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Kế hoạch 1 công đoạn trong session (lớp A — Data Entry).
 * <p>
 * Map Excel Mùi — <b>chỉ tab DATA</b> (vd. {@code DATA SMT6}), không map tab Liên kết:
 * <ul>
 *   <li>{@code processName} → tên công đoạn / series (SPI, MOUNT, ASSY…)</li>
 *   <li>{@code dailyPlan} → cột <b>“Kế hoạch”</b> trên tab DATA</li>
 *   <li>{@code hourPlans} → cột <b>“Kế hoạch giờ”</b> trên tab DATA (12 ô theo ca)</li>
 * </ul>
 * Cột <b>“Thực tế”</b> (cũng trên tab DATA) không nằm entity này — từ OCR phiếu sau approve.
 * Tab <b>Liên kết</b> Mùi chỉ là chart show cuối (= home chart), không phải nguồn field.
 */
@Entity
@Table(name = "session_process_plan",
        uniqueConstraints = @UniqueConstraint(name = "uk_session_process_plan", columnNames = {"session_id", "process_name"}))
@Getter
@Setter
@NoArgsConstructor
public class SessionProcessPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ProductionSession session;

    /**
     * Tên công đoạn.
     * FIXED: khớp cột in sẵn trên phiếu (SPI/MOUNT/…);
     * FREE: tên viết tay / gán sau OCR cho từng cột trống.
     */
    @Column(name = "process_name", nullable = false, length = 50)
    private String processName;

    /**
     * Mùi.xlsx cột <b>“Kế hoạch”</b> — SL kế hoạch cả ca/ngày cho công đoạn này.
     * Không nhầm với {@code hourlyPlan} (kế hoạch từng giờ).
     */
    @Column(name = "daily_plan", nullable = false)
    private Integer dailyPlan;

    /**
     * Thời lượng kế hoạch (giờ) — <b>không có trên Mùi</b>.
     * Giữ cột DB tương thích; form không nhập, mặc định 0.
     * Không phải cột “Kế hoạch giờ” của Excel.
     */
    @Column(name = "planned_hours", nullable = false, precision = 6, scale = 2)
    private BigDecimal plannedHours;

    /**
     * 12 ô <b>“Kế hoạch giờ”</b> trên Mùi — slot 1..12 theo ca
     * (DAY: 07:30–08:30 …; NIGHT: 19:30–20:30 …).
     */
    @OneToMany(mappedBy = "processPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("hourSlot ASC")
    private List<SessionHourPlan> hourPlans = new ArrayList<>();
}
