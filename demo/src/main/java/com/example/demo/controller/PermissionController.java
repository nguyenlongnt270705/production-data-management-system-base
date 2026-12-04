package com.example.demo.controller;

import com.example.demo.dto.PermissionDTO;
import com.example.demo.dto.request.PermissionRequest;
import com.example.demo.dto.request.SearchPermissionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @PostMapping("/search")
    public ResponseEntity<ApiResponse<SearchResponse<PermissionDTO>>> search(
            @RequestBody(required = false) SearchRequest<SearchPermissionReq> request) {
        return ResponseEntity.ok(ApiResponse.success(permissionService.search(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PermissionDTO>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(permissionService.getById(id)));
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<PermissionDTO>> create(@Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(permissionService.create(request)));
    }

    @PostMapping("/{id}")
    public ResponseEntity<ApiResponse<PermissionDTO>> update(
            @PathVariable Long id, @Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(permissionService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        permissionService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
