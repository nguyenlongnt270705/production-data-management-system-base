package com.example.demo.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 3 phiếu của 3 line khác nhau, cùng ngày + ca. */
public record ExportProgressReq(
        @NotNull(message = "Chưa chọn phiếu") @Size(min = 3, max = 3, message = "Phải chọn đúng 3 phiếu của 3 line")
        List<@NotNull Long> sessionIds
) {
}
