package com.example.demo.dto.request;

import com.example.demo.enums.ProductionType;
import com.example.demo.enums.SessionStatus;

import java.time.LocalDate;


public record SearchProductionSessionReq(
        String lineCode,
        String productName,
        ProductionType productionType,
        SessionStatus status,
        LocalDate productionDate
) {
}
