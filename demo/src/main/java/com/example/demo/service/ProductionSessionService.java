package com.example.demo.service;

import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.CreateProductionSessionRequest;
import com.example.demo.dto.request.CreateProductionSessionRequest.ProcessPlanRequest;
import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHourPlan;
import com.example.demo.entity.SessionProcessPlan;
import com.example.demo.enums.ProductionType;
import com.example.demo.enums.SessionStatus;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.repository.ProductionSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductionSessionService {

    private final ProductionSessionRepository productionSessionRepository;

    @Transactional
    public ProductionSessionDTO create(CreateProductionSessionRequest request) {
        String lineCode = request.lineCode().trim().toUpperCase(Locale.ROOT);
        assertLineMatchesType(request.productionType(), lineCode);

        List<ProcessPlanRequest> processes = request.processes();
        assertProcessesUnique(processes);

        ProductionSession session = ProductionSession.builder()
                .productionType(request.productionType())
                .lineCode(lineCode)
                .productionDate(request.productionDate())
                .shift(request.shift())
                .productName(request.productName().trim())
                .orderCodeShort(request.orderCodeShort().trim())
                .orderCodeFull(request.orderCodeFull().trim())
                .orderStartDate(request.orderStartDate())
                .orderPlanTotal(request.orderPlanTotal())
                .templateType(request.templateType())
                .status(SessionStatus.DRAFT)
                .processPlans(new java.util.ArrayList<>())
                .build();

        for (ProcessPlanRequest process : processes) {
            session.getProcessPlans().add(toProcessPlan(session, process));
        }

        return ProductionSessionDTO.from(productionSessionRepository.saveAndFlush(session));
    }

    private SessionProcessPlan toProcessPlan(ProductionSession session, ProcessPlanRequest request) {
        SessionProcessPlan plan = new SessionProcessPlan();
        plan.setSession(session);
        plan.setProcessName(request.processName().trim());
        plan.setDailyPlan(request.dailyPlan());
        plan.setPlannedHours(request.plannedHours());

        List<Integer> hourlyPlans = request.hourlyPlans();
        for (int i = 0; i < hourlyPlans.size(); i++) {
            SessionHourPlan hour = new SessionHourPlan();
            hour.setProcessPlan(plan);
            hour.setHourSlot(i + 1);
            hour.setHourlyPlan(hourlyPlans.get(i));
            plan.getHourPlans().add(hour);
        }
        return plan;
    }

    private void assertLineMatchesType(ProductionType type, String lineCode) {
        int number = lineNumber(type, lineCode);
        boolean valid = switch (type) {
            case SMT -> number >= 1 && number <= 6;
            case PCBA -> number >= 1 && number <= 2;
            case ASM -> number >= 1 && number <= 10;
        };
        if (!valid) {
            throw AppException.error(ErrorMessage.SESSION_LINE_INVALID);
        }
    }

    private int lineNumber(ProductionType type, String lineCode) {
        String prefix = type.name();
        if (!lineCode.startsWith(prefix)) {
            throw AppException.error(ErrorMessage.SESSION_LINE_INVALID);
        }
        String suffix = lineCode.substring(prefix.length());
        try {
            return Integer.parseInt(suffix);
        } catch (NumberFormatException e) {
            throw AppException.error(ErrorMessage.SESSION_LINE_INVALID);
        }
    }

    private void assertProcessesUnique(List<ProcessPlanRequest> processes) {
        Set<String> names = new HashSet<>();
        for (ProcessPlanRequest process : processes) {
            String key = process.processName().trim().toLowerCase(Locale.ROOT);
            if (!names.add(key)) {
                throw AppException.error(ErrorMessage.SESSION_PROCESS_DUPLICATE);
            }
        }
    }
}
