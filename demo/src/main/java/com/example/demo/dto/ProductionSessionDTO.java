package com.example.demo.dto;

import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHourPlan;
import com.example.demo.entity.SessionProcessPlan;
import com.example.demo.enums.ProductionType;
import com.example.demo.enums.SessionStatus;
import com.example.demo.enums.Shift;
import com.example.demo.enums.TemplateType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProductionSessionDTO(
        Long id,
        ProductionType productionType,
        String lineCode,
        LocalDate productionDate,
        Shift shift,
        String productName,
        String orderCodeShort,
        String orderCodeFull,
        LocalDate orderStartDate,
        Integer orderPlanTotal,
        TemplateType templateType,
        SessionStatus status,
        Long version,
        List<ProcessPlan> processes
) {
    public record ProcessPlan(
            String processName,
            Integer dailyPlan,
            BigDecimal plannedHours,
            List<Integer> hourlyPlans
    ) {
    }

    public static ProductionSessionDTO from(ProductionSession session) {
        List<ProcessPlan> processes = session.getProcessPlans().stream()
                .map(ProductionSessionDTO::toProcess)
                .toList();
        return new ProductionSessionDTO(
                session.getId(),
                session.getProductionType(),
                session.getLineCode(),
                session.getProductionDate(),
                session.getShift(),
                session.getProductName(),
                session.getOrderCodeShort(),
                session.getOrderCodeFull(),
                session.getOrderStartDate(),
                session.getOrderPlanTotal(),
                session.getTemplateType(),
                session.getStatus(),
                session.getVersion(),
                processes
        );
    }

    private static ProcessPlan toProcess(SessionProcessPlan plan) {
        List<Integer> hourlyPlans = plan.getHourPlans().stream()
                .map(SessionHourPlan::getHourlyPlan)
                .toList();
        return new ProcessPlan(plan.getProcessName(), plan.getDailyPlan(), plan.getPlannedHours(), hourlyPlans);
    }
}
