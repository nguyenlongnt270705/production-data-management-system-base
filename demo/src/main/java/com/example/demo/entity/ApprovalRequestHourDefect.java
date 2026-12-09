package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 1 lỗi trong 1 giờ của 1 cột SL (stageNo 1..3). defectKey: xem {@link com.example.demo.util.DefectNames#key}. */
@Entity
@Table(name = "approval_request_hour_defect")
@Getter
@Setter
@NoArgsConstructor
public class ApprovalRequestHourDefect {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hour_id", nullable = false)
    private ApprovalRequestHour hour;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "stage_no", nullable = false)
    private Integer stageNo;

    @Column(name = "defect_name", nullable = false, length = 150)
    private String defectName;

    @Column(name = "defect_key", nullable = false, length = 150)
    private String defectKey;

    @Column(name = "qty", nullable = false)
    private Integer qty;
}
