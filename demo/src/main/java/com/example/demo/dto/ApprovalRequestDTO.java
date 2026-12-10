package com.example.demo.dto;

import com.example.demo.enums.ApprovalRequestType;

import com.example.demo.entity.ApprovalRequest;
import com.example.demo.entity.ApprovalRequestHour;
import com.example.demo.entity.ApprovalRequestHourDefect;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.Shift;
import com.example.demo.enums.ProductionStage;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Yêu cầu phê duyệt; danh sách trả hours rỗng, chi tiết trả đủ hours. */
@Getter
@Setter
@NoArgsConstructor
public class ApprovalRequestDTO {
    private Long id;
    private ApprovalStatus status;
    private LocalDate productionDate;
    private Shift shift;
    private ProductionLine lineCode;
    private String lineName;
    private String productName;
    private String orderCode;
    private Integer manPower;
    private Integer orderPlan;
    private ProductionStage stage1;
    private ProductionStage stage2;
    private ProductionStage stage3;
    private Integer dailyPlan1;
    private Integer dailyPlan2;
    private Integer dailyPlan3;
    /** Người duyệt / từ chối (mã nhân viên); người gửi = createdBy. */
    private String checkerUsername;
    private Instant checkedDate;
    private String rejectReason;
    private Long sessionId;
    private ApprovalRequestType requestType;
    private String createdBy;
    private Instant createdDate;
    private String modifiedBy;
    private Instant modifiedDate;

    private List<ProductionSessionDTO.HourRow> hours;
    /** Nhân sự (chỉ có ở chi tiết). */
    private List<StaffMemberDTO> staff = List.of();

    /** Dùng cho danh sách: không đụng tới hours. */
    public static ApprovalRequestDTO fromEntity(ApprovalRequest entity) {
        if (entity == null) {
            return null;
        }
        ApprovalRequestDTO dto = fill(entity);
        dto.hours = List.of();
        return dto;
    }

    /** Dùng cho chi tiết: entity phải được load kèm hours (xem findWithHoursById). */
    public static ApprovalRequestDTO fromEntityWithHours(ApprovalRequest entity) {
        if (entity == null) {
            return null;
        }
        ApprovalRequestDTO dto = fill(entity);
        dto.hours = entity.getHours().stream().map(ApprovalRequestDTO::toHour).toList();
        return dto;
    }

    private static ProductionSessionDTO.HourRow toHour(ApprovalRequestHour hour) {
        return new ProductionSessionDTO.HourRow(
                hour.getHourSlot(),
                hour.getPlan1(),
                hour.getPlan2(),
                hour.getPlan3(),
                hour.getSl1(),
                hour.getSl2(),
                hour.getSl3(),
                hour.getDefectQty1(),
                hour.getDefectQty2(),
                hour.getDefectQty3(),
                hour.getIssue(),
                hour.getDowntime(),
                hour.getCause(),
                hour.getCorrectiveAction(),
                hour.getResult(),
                hour.getDefects().stream().map(ApprovalRequestDTO::toDefect).toList()
        );
    }

    private static ProductionSessionDTO.DefectRow toDefect(ApprovalRequestHourDefect defect) {
        return new ProductionSessionDTO.DefectRow(defect.getStageNo(), defect.getDefectName(), defect.getQty());
    }

    private static ApprovalRequestDTO fill(ApprovalRequest entity) {
        ApprovalRequestDTO dto = new ApprovalRequestDTO();
        dto.id = entity.getId();
        dto.status = entity.getStatus();
        dto.productionDate = entity.getProductionDate();
        dto.shift = entity.getShift();
        dto.lineCode = entity.getLineCode();
        dto.lineName = entity.getLineName();
        dto.productName = entity.getProductName();
        dto.orderCode = entity.getOrderCode();
        dto.manPower = entity.getManPower();
        dto.orderPlan = entity.getOrderPlan();
        dto.stage1 = entity.getStage1();
        dto.stage2 = entity.getStage2();
        dto.stage3 = entity.getStage3();
        dto.dailyPlan1 = entity.getDailyPlan1();
        dto.dailyPlan2 = entity.getDailyPlan2();
        dto.dailyPlan3 = entity.getDailyPlan3();
        dto.checkerUsername = entity.getCheckerBy();
        dto.checkedDate = entity.getCheckedDate();
        dto.rejectReason = entity.getRejectReason();
        dto.sessionId = entity.getSessionId();
        dto.requestType = entity.getRequestType();
        dto.createdBy = entity.getCreatedBy();
        dto.createdDate = entity.getCreatedDate();
        dto.modifiedBy = entity.getModifiedBy();
        dto.modifiedDate = entity.getModifiedDate();
        return dto;
    }
}
