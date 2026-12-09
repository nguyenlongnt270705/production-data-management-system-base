package com.example.demo.controller;

import com.example.demo.annotations.ApiAccess;
import com.example.demo.dto.ApprovalRequestDTO;
import com.example.demo.dto.request.RejectApprovalRequest;
import com.example.demo.dto.request.SearchApprovalReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.enums.AccessType;
import com.example.demo.security.Permissions;
import com.example.demo.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @PostMapping("/search")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.APPROVAL_VIEW)
    public ResponseEntity<ApiResponse<SearchResponse<ApprovalRequestDTO>>> search(
            @RequestBody(required = false) SearchRequest<SearchApprovalReq> request) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.search(request)));
    }

    @GetMapping("/{id}")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.APPROVAL_VIEW)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.getById(id)));
    }

    @PostMapping("/{id}/approve")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.APPROVAL_APPROVE)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> approve(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.approve(id)));
    }

    @PostMapping("/{id}/reject")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.APPROVAL_REJECT)
    public ResponseEntity<ApiResponse<ApprovalRequestDTO>> reject(
            @PathVariable Long id, @Valid @RequestBody RejectApprovalRequest request) {
        return ResponseEntity.ok(ApiResponse.success(approvalService.reject(id, request)));
    }
}
