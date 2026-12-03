package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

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

    @Column(name = "process_name", nullable = false, length = 50)
    private String processName;

    @Column(name = "daily_plan", nullable = false)
    private Integer dailyPlan;

    @Column(name = "planned_hours", nullable = false, precision = 6, scale = 2)
    private BigDecimal plannedHours;

    @OneToMany(mappedBy = "processPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("hourSlot ASC")
    private List<SessionHourPlan> hourPlans = new ArrayList<>();
}
