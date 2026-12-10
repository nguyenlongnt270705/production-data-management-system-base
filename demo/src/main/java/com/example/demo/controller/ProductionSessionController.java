package com.example.demo.controller;

import com.example.demo.dto.StaffOptionDTO;
import com.example.demo.annotations.ApiAccess;
import com.example.demo.dto.ApprovalRequestDTO;
import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.CreateProductionSessionReq;
import com.example.demo.dto.request.SearchProductionSessionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.enums.AccessType;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;
import com.example.demo.security.Permissions;
import com.example.demo.service.ApprovalService;
import com.example.demo.service.ProductionSessionService;
import com.example.demo.service.ProgressExportService;
import com.example.demo.dto.ExportCandidateDTO;
import com.example.demo.dto.request.ExportProgressReq;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.nio.charset.StandardCharsets;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ProductionSessionController {

    private final ProductionSessionService productionSessionService;
    private final ApprovalService approvalService;
    private final ProgressExportService progressExportService;

    @PostMapping
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CREATE)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> create(
            @Valid @RequestBody CreateProductionSessionReq request) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.submitCreate(request)));
    }

    /** Sửa phiếu: gửi yêu cầu phê duyệt loại UPDATE; duyệt xong mới ghi đè phiếu. */
    @PutMapping("/{id:[0-9]+}")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_UPDATE)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> update(
            @PathVariable Long id, @Valid @RequestBody CreateProductionSessionReq request) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.submitUpdate(id, request)));
    }

    /** Phiếu của ngày + ca để chọn trong popup xuất file tiến độ. */
    @GetMapping("/export/candidates")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_EXPORT)
    public ResponseEntity<ApiResponse<List<ExportCandidateDTO>>> exportCandidates(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productionDate,
            @RequestParam Shift shift) {
        return ResponseEntity.ok(ApiResponse.success(progressExportService.candidates(productionDate, shift)));
    }

    /** File Excel "Theo dõi tiến độ SX" từ 3 phiếu của 3 line (cùng ngày, cùng ca). */
    @PostMapping("/export")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_EXPORT)
    public ResponseEntity<byte[]> export(@Valid @RequestBody ExportProgressReq request) {
        ProgressExportService.ExportFile file = progressExportService.export(request.sessionIds());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file.content());
    }

    @PostMapping("/search")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_VIEW)
    public ResponseEntity<ApiResponse<SearchResponse<ProductionSessionDTO>>> search(
            @RequestBody(required = false) SearchRequest<SearchProductionSessionReq> request) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.search(request)));
    }

    @GetMapping("/dashboard")
    @ApiAccess(type = AccessType.AUTHENTICATED)
    public ResponseEntity<ApiResponse<ProductionSessionDTO>> dashboard(
            @RequestParam ProductionLine lineCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate productionDate,
            @RequestParam Shift shift) {
        return ResponseEntity.ok(ApiResponse.success(
                productionSessionService.dashboard(lineCode, productionDate, shift)));
    }

    @GetMapping("/defect-names")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CREATE)
    public ResponseEntity<ApiResponse<List<String>>> defectNames(@RequestParam ProductionLine lineCode) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.defectNames(lineCode)));
    }

    /** User đang hoạt động để chọn trưởng chuyền / vật tư / kỹ thuật / IPQC / đốc công khi tạo phiên. */
    @GetMapping("/staff-options")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CREATE)
    public ResponseEntity<ApiResponse<List<StaffOptionDTO>>> staffOptions() {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.staffOptions()));
    }

    @GetMapping("/{id}")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_VIEW)
    public ResponseEntity<ApiResponse<ProductionSessionDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.getById(id)));
    }

    @PostMapping("/{id}/close")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CLOSE)
    public ResponseEntity<ApiResponse<ProductionSessionDTO>> close(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.close(id)));
    }

    @PostMapping("/{id}/foreman-confirm")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_FOREMAN_CONFIRM)
    public ResponseEntity<ApiResponse<ProductionSessionDTO>> foremanConfirm(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.foremanConfirm(id)));
    }

}
