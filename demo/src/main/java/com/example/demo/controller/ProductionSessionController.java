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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    @PostMapping
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CREATE)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> create(
            @Valid @RequestBody CreateProductionSessionReq request) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.submitCreate(request)));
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

}
