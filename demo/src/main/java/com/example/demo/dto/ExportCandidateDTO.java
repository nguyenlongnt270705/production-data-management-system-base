package com.example.demo.dto;

import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Status;

/** Phiếu để chọn trong popup xuất file tiến độ; pendingApproval = đang có yêu cầu sửa chờ duyệt. */
public record ExportCandidateDTO(Long id, ProductionLine lineCode, String lineName, String productName,
                                 String orderCode, Status status, boolean pendingApproval) {
}
