package com.example.demo.dto.request;

import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.ProductionLine;

import java.time.LocalDate;

public record SearchApprovalReq(
        ProductionLine lineCode,
        String productName,
        ApprovalStatus status,
        LocalDate productionDate,
        /* Lọc khoảng ngày sản xuất (gồm cả 2 đầu); null = không giới hạn. */
        LocalDate fromDate,
        LocalDate toDate
) {
}
