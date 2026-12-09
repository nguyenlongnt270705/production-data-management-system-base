package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Một hàng giờ trên phiếu theo dõi sản lượng (12 slot / ca).
 * 3 cột SL (theo công đoạn của phiếu): KH giờ + thực tế + lỗi; kèm các cột ghi chú.
 */
@Entity
@Table(name = "session_hour",
        uniqueConstraints = @UniqueConstraint(name = "uk_session_hour", columnNames = {"session_id", "hour_slot"}))
@Getter
@Setter
@NoArgsConstructor
public class SessionHour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ProductionSession session;

    /** Chỉ số khung giờ 0..11 trong ca (nhãn hiển thị do FE theo DAY/NIGHT). */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "hour_slot", nullable = false)
    private Integer hourSlot;

    /** Kế hoạch giờ của cột SL 1..3. */
    @Column(name = "plan1")
    private Integer plan1;

    @Column(name = "plan2")
    private Integer plan2;

    @Column(name = "plan3")
    private Integer plan3;

    @Column(name = "sl1")
    private Integer sl1;

    @Column(name = "sl2")
    private Integer sl2;

    @Column(name = "sl3")
    private Integer sl3;

    /** Tổng lỗi của giờ ở cột SL 1..3 (gõ tay; tổng các tên lỗi của cột ≤ số này). */
    @Column(name = "defect_qty1")
    private Integer defectQty1;

    @Column(name = "defect_qty2")
    private Integer defectQty2;

    @Column(name = "defect_qty3")
    private Integer defectQty3;

    @Column(name = "issue", length = 500)
    private String issue;

    @Column(name = "downtime", length = 200)
    private String downtime;

    @Column(name = "cause", length = 500)
    private String cause;

    @Column(name = "corrective_action", length = 500)
    private String correctiveAction;

    @Column(name = "result", length = 300)
    private String result;

    /** Lỗi theo cột SL; BatchSize: load lỗi của cả phiếu trong 1 query thay vì 12. */
    @OneToMany(mappedBy = "hour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stageNo ASC, id ASC")
    @BatchSize(size = 12)
    private List<SessionHourDefect> defects = new ArrayList<>();
}
