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

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "production_type", nullable = false, length = 20)
    private ProductionType productionType;

    @Column(name = "line_code", nullable = false, length = 20)
    private String lineCode;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "shift", nullable = false, length = 10)
    private Shift shift;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(name = "order_code_short", nullable = false, length = 50)
    private String orderCodeShort;

    @Column(name = "order_code_full", nullable = false, length = 50)
    private String orderCodeFull;

    @Column(name = "order_start_date", nullable = false)
    private LocalDate orderStartDate;

    @Column(name = "order_plan_total", nullable = false)
    private Integer orderPlanTotal;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "template_type", nullable = false, length = 10)
    private TemplateType templateType;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SessionProcessPlan> processPlans = new ArrayList<>();
}
