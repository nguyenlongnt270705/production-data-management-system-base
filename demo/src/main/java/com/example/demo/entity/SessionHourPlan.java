package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "hour_slot", nullable = false)
    private Integer hourSlot;

    @Column(name = "hourly_plan", nullable = false)
    private Integer hourlyPlan;
}
