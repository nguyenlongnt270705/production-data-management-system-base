package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Một ô kế hoạch theo giờ của công đoạn.
 * <p>
 * Map Mùi.xlsx <b>tab DATA</b> cột <b>“Kế hoạch giờ”</b> — 1 trong 12 khung giờ của ca.
 * “Thực tế”/giờ cũng nằm tab DATA (OCR phiếu, phase sau). Tab Liên kết chỉ chart show, không map field này.
 */
@Entity
@Table(name = "session_hour_plan",
        uniqueConstraints = @UniqueConstraint(name = "uk_session_hour_plan", columnNames = {"process_plan_id", "hour_slot"}))
@Getter
@Setter
@NoArgsConstructor
public class SessionHourPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "process_plan_id", nullable = false)
    private SessionProcessPlan processPlan;

    /**
     * Chỉ số khung giờ 1..12 trong ca.
     * Ví dụ DAY slot 1 = 07:30–08:30; NIGHT slot 1 = 19:30–20:30
     * (nhãn hiển thị FE; DB chỉ lưu số thứ tự).
     */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "hour_slot", nullable = false)
    private Integer hourSlot;

    /**
     * SL kế hoạch trong khung giờ này — ô “Kế hoạch giờ” trên Mùi / form nhập.
     * Khác “Thực tế” đọc từ phiếu OCR.
     */
    @Column(name = "hourly_plan", nullable = false)
    private Integer hourlyPlan;
}
