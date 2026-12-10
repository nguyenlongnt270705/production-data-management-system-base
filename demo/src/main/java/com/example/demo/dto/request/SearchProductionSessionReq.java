package com.example.demo.dto.request;

import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Status;
import com.example.demo.enums.Shift;

import java.time.LocalDate;

public record SearchProductionSessionReq(
        ProductionLine lineCode,
        String productName,
        Shift shift,
        Status status,
        LocalDate productionDate,
        /* Lọc khoảng ngày sản xuất (gồm cả 2 đầu); null = không giới hạn. */
        LocalDate fromDate,
        LocalDate toDate
) {
}
