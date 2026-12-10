package com.example.demo.dto.request;

import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.ProductionStage;
import com.example.demo.enums.Shift;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Trưởng chuyền tạo phiên sản xuất → sinh yêu cầu phê duyệt PENDING. */
public record CreateProductionSessionReq(
        @NotNull(message = "Ngày sản xuất không được để trống") LocalDate productionDate,
        @NotNull(message = "Ca không được để trống") Shift shift,
        @NotNull(message = "Line không được để trống") ProductionLine lineCode,
        @NotBlank(message = "Tên line không được để trống") @Size(max = 100) String lineName,
        @NotBlank(message = "Sản phẩm không được để trống") @Size(max = 150) String productName,
        @NotBlank(message = "Mã lệnh không được để trống") @Size(max = 50) String orderCode,
        @NotNull(message = "Số công nhân không được để trống")
        @Min(value = 1, message = "Số công nhân phải lớn hơn 0")
        @Max(value = 9999, message = "Số công nhân không hợp lệ") Integer manPower,
        @NotNull(message = "Kế hoạch tổng lệnh không được để trống")
        @Min(value = 1, message = "Kế hoạch tổng lệnh phải lớn hơn 0") Integer orderPlan,
        ProductionStage stage1,
        ProductionStage stage2,
        ProductionStage stage3,
        @PositiveOrZero Integer dailyPlan1,
        @PositiveOrZero Integer dailyPlan2,
        @PositiveOrZero Integer dailyPlan3,
        @NotNull(message = "Chưa chọn trưởng chuyền") Long leaderUserId,
        @NotNull(message = "Chưa chọn nhân sự vật tư") Long materialUserId,
        @NotNull(message = "Chưa chọn nhân sự kỹ thuật") Long technicianUserId,
        @NotNull(message = "Chưa chọn IPQC") Long ipqcUserId,
        @NotNull(message = "Chưa chọn đốc công") Long foremanUserId,
        @NotNull @Size(max = 12) List<@Valid @NotNull HourInput> hours
) {

    /** hourSlot 0–11 theo thứ tự khung giờ của ca. Ô trống = null. */
    public record HourInput(
            @NotNull @Min(0) @Max(11) Integer hourSlot,
            @PositiveOrZero Integer plan1,
            @PositiveOrZero Integer plan2,
            @PositiveOrZero Integer plan3,
            @PositiveOrZero Integer sl1,
            @PositiveOrZero Integer sl2,
            @PositiveOrZero Integer sl3,
            /* Tổng lỗi của giờ ở cột SL 1..3; có ghi tên lỗi thì tổng số lượng các tên lỗi không vượt quá số này. */
            @PositiveOrZero Integer defectQty1,
            @PositiveOrZero Integer defectQty2,
            @PositiveOrZero Integer defectQty3,
            @Size(max = 500) String issue,
            @Size(max = 200) String downtime,
            @Size(max = 500) String cause,
            @Size(max = 500) String correctiveAction,
            @Size(max = 300) String result,
            @Size(max = 60) List<@Valid @NotNull DefectInput> defects
    ) {
    }

    /** 1 lỗi của cột SL stageNo (1..3): tên lỗi gõ tay + số lượng. */
    public record DefectInput(
            @NotNull @Min(1) @Max(3) Integer stageNo,
            @NotBlank(message = "Tên lỗi không được để trống") @Size(max = 150) String name,
            @NotNull(message = "Số lượng lỗi không được để trống")
            @Min(value = 1, message = "Số lượng lỗi phải lớn hơn 0") Integer qty
    ) {
    }
}
