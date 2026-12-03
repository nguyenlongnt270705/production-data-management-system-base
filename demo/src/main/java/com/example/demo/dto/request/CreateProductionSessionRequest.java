package com.example.demo.dto.request;

import com.example.demo.enums.ProductionType;
import com.example.demo.enums.Shift;
import com.example.demo.enums.TemplateType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreateProductionSessionRequest(
        @NotNull(message = "Loại sản xuất không được để trống")
        ProductionType productionType,

        @NotBlank(message = "Line không được để trống")
        @Size(max = 20, message = "Line tối đa 20 ký tự")
        String lineCode,

        @NotNull(message = "Ngày sản xuất không được để trống")
        LocalDate productionDate,

        @NotNull(message = "Ca không được để trống")
        Shift shift,

        @NotBlank(message = "Sản phẩm không được để trống")
        @Size(max = 150, message = "Sản phẩm tối đa 150 ký tự")
        String productName,

        @NotBlank(message = "Lệnh rút gọn không được để trống")
        @Size(max = 50, message = "Lệnh rút gọn tối đa 50 ký tự")
        String orderCodeShort,

        @NotBlank(message = "Lệnh đầy đủ không được để trống")
        @Size(max = 50, message = "Lệnh đầy đủ tối đa 50 ký tự")
        String orderCodeFull,

        @NotNull(message = "Ngày bắt đầu lệnh không được để trống")
        LocalDate orderStartDate,

        @NotNull(message = "Kế hoạch tổng lệnh không được để trống")
        @PositiveOrZero(message = "Kế hoạch tổng lệnh không được âm")
        Integer orderPlanTotal,

        @NotNull(message = "Loại mẫu không được để trống")
        TemplateType templateType,

        @NotEmpty(message = "Phải có ít nhất một công đoạn")
        List<@Valid @NotNull(message = "Công đoạn không được null") ProcessPlanRequest> processes
) {
    public record ProcessPlanRequest(
            @NotBlank(message = "Tên công đoạn không được để trống")
            @Size(max = 50, message = "Tên công đoạn tối đa 50 ký tự")
            String processName,

            @NotNull(message = "Kế hoạch ngày không được để trống")
            @PositiveOrZero(message = "Kế hoạch ngày không được âm")
            Integer dailyPlan,

            @NotNull(message = "Thời gian kế hoạch không được để trống")
            @DecimalMin(value = "0.00", message = "Thời gian kế hoạch không được âm")
            @Digits(integer = 4, fraction = 2, message = "Thời gian kế hoạch tối đa 4 chữ số và 2 số thập phân")
            BigDecimal plannedHours,

            @NotNull(message = "Kế hoạch giờ không được để trống")
            @Size(min = 12, max = 12, message = "Phải nhập đủ 12 kế hoạch giờ")
            List<@NotNull(message = "Kế hoạch giờ không được null") @PositiveOrZero(message = "Kế hoạch giờ không được âm") Integer> hourlyPlans
    ) {
    }
}
