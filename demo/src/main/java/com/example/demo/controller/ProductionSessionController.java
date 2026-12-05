package com.example.demo.controller;

import com.example.demo.annotations.ApiAccess;
import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.SearchProductionSessionReq;
import com.example.demo.dto.request.SearchRequest;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.dto.response.SearchResponse;
import com.example.demo.enums.AccessType;
import com.example.demo.security.Permissions;
import com.example.demo.service.ProductionSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ProductionSessionController {

    private final ProductionSessionService productionSessionService;

    @PostMapping("/search")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_VIEW)
    public ResponseEntity<ApiResponse<SearchResponse<ProductionSessionDTO>>> search(
            @RequestBody(required = false) SearchRequest<SearchProductionSessionReq> request) {
        return ResponseEntity.ok(ApiResponse.success(productionSessionService.search(request)));
    }
}
