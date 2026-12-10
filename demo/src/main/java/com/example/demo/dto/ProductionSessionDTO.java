package com.example.demo.dto;

import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHour;
import com.example.demo.entity.SessionHourDefect;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Status;
import com.example.demo.enums.Shift;
import com.example.demo.enums.ProductionStage;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductionSessionDTO {
    private Long id;
    private ProductionLine lineCode;
    private LocalDate productionDate;
    private Shift shift;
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
    private Status status;
    private String makerBy;
    /** Chốt ca (TC xác nhận); null = chưa chốt. */
    private String tcConfirmedBy;
    private String tcConfirmedName;
    private String tcConfirmedEmail;
    private Instant tcConfirmedDate;
    private String dcConfirmedBy;
    private String dcConfirmedName;
    private String dcConfirmedEmail;
    private Instant dcConfirmedDate;
    private String createdBy;
    private Instant createdDate;
    private String modifiedBy;
    private Instant modifiedDate;
    private List<HourRow> hours;
    /** Nhân sự (chỉ có ở chi tiết / chart; danh sách để trống). */
    private List<StaffMemberDTO> staff = List.of();

    public record HourRow(
            Integer hourSlot,
            Integer plan1,
            Integer plan2,
            Integer plan3,
            Integer sl1,
            Integer sl2,
            Integer sl3,
            Integer defectQty1,
            Integer defectQty2,
            Integer defectQty3,
            String issue,
            String downtime,
            String cause,
            String correctiveAction,
            String result,
            List<DefectRow> defects
    ) {
    }

    /** 1 lỗi của cột SL stageNo (1..3) trong 1 giờ. */
    public record DefectRow(Integer stageNo, String name, Integer qty) {
    }

    /** Dùng cho danh sách: không đụng tới hours (tránh lazy load từng session). */
    public static ProductionSessionDTO fromEntity(ProductionSession entity) {
        if (entity == null) {
            return null;
        }
        ProductionSessionDTO dto = new ProductionSessionDTO();
        dto.fill(entity);
        dto.hours = List.of();
        return dto;
    }

    /** Dùng cho chi tiết: entity phải được load kèm hours (xem findWithHoursById). */
    public static ProductionSessionDTO fromEntityWithHours(ProductionSession entity) {
        if (entity == null) {
            return null;
        }
        ProductionSessionDTO dto = new ProductionSessionDTO();
        dto.fill(entity);
        dto.hours = entity.getHours().stream().map(ProductionSessionDTO::toHour).toList();
        return dto;
    }

    protected void fill(ProductionSession entity) {
        this.id = entity.getId();
        this.lineCode = entity.getLineCode();
        this.productionDate = entity.getProductionDate();
        this.shift = entity.getShift();
        this.lineName = entity.getLineName();
        this.productName = entity.getProductName();
        this.orderCode = entity.getOrderCode();
        this.manPower = entity.getManPower();
        this.orderPlan = entity.getOrderPlan();
        this.stage1 = entity.getStage1();
        this.stage2 = entity.getStage2();
        this.stage3 = entity.getStage3();
        this.dailyPlan1 = entity.getDailyPlan1();
        this.dailyPlan2 = entity.getDailyPlan2();
        this.dailyPlan3 = entity.getDailyPlan3();
        this.status = entity.getStatus();
        this.makerBy = entity.getMakerBy();
        this.tcConfirmedBy = entity.getTcConfirmedBy();
        this.tcConfirmedName = entity.getTcConfirmedName();
        this.tcConfirmedEmail = entity.getTcConfirmedEmail();
        this.tcConfirmedDate = entity.getTcConfirmedDate();
        this.dcConfirmedBy = entity.getDcConfirmedBy();
        this.dcConfirmedName = entity.getDcConfirmedName();
        this.dcConfirmedEmail = entity.getDcConfirmedEmail();
        this.dcConfirmedDate = entity.getDcConfirmedDate();
        this.createdBy = entity.getCreatedBy();
        this.createdDate = entity.getCreatedDate();
        this.modifiedBy = entity.getModifiedBy();
        this.modifiedDate = entity.getModifiedDate();
    }

    private static HourRow toHour(SessionHour hour) {
        return new HourRow(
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
                hour.getDefects().stream().map(ProductionSessionDTO::toDefect).toList()
        );
    }

    private static DefectRow toDefect(SessionHourDefect defect) {
        return new DefectRow(defect.getStageNo(), defect.getDefectName(), defect.getQty());
    }
}
