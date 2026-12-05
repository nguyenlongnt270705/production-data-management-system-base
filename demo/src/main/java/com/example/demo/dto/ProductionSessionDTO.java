package com.example.demo.dto;

import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHourPlan;
import com.example.demo.entity.SessionProcessPlan;
import com.example.demo.enums.ProductionType;
import com.example.demo.enums.SessionStatus;
import com.example.demo.enums.Shift;
import com.example.demo.enums.TemplateType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionSessionDTO {
    private Long id;
    private ProductionType productionType;
    private String lineCode;
    private LocalDate productionDate;
    private Shift shift;
    private String productName;
    private String orderCodeShort;
    private String orderCodeFull;
    private LocalDate orderStartDate;
    private Integer orderPlanTotal;
    private TemplateType templateType;
    private SessionStatus status;
    private String createdBy;
    private Instant createdDate;
    private String modifiedBy;
    private Instant modifiedDate;
    private List<ProcessPlan> processes;

    public record ProcessPlan(
            String processName,
            Integer dailyPlan,
            BigDecimal plannedHours,
            List<Integer> hourlyPlans
    ) {
    }

    public static ProductionSessionDTO fromEntity(ProductionSession entity) {
        if (entity == null) {
            return null;
        }
        ProductionSessionDTO dto = new ProductionSessionDTO();
        dto.fill(entity);
        return dto;
    }

    protected void fill(ProductionSession entity) {
        this.id = entity.getId();
        this.productionType = entity.getProductionType();
        this.lineCode = entity.getLineCode();
        this.productionDate = entity.getProductionDate();
        this.shift = entity.getShift();
        this.productName = entity.getProductName();
        this.orderCodeShort = entity.getOrderCodeShort();
        this.orderCodeFull = entity.getOrderCodeFull();
        this.orderStartDate = entity.getOrderStartDate();
        this.orderPlanTotal = entity.getOrderPlanTotal();
        this.templateType = entity.getTemplateType();
        this.status = entity.getStatus();
        this.createdBy = entity.getCreatedBy();
        this.createdDate = entity.getCreatedDate();
        this.modifiedBy = entity.getModifiedBy();
        this.modifiedDate = entity.getModifiedDate();

        List<SessionProcessPlan> plans = entity.getProcessPlans();
        if (plans != null && Hibernate.isInitialized(plans)) {
            this.processes = plans.stream().map(ProductionSessionDTO::toProcess).toList();
        } else {
            this.processes = List.of();
        }
    }

    private static ProcessPlan toProcess(SessionProcessPlan plan) {
        List<Integer> hourlyPlans = plan.getHourPlans().stream()
                .map(SessionHourPlan::getHourlyPlan)
                .toList();
        return new ProcessPlan(plan.getProcessName(), plan.getDailyPlan(), plan.getPlannedHours(), hourlyPlans);
    }
}
