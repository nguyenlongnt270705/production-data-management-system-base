package com.example.demo.controller;

import com.example.demo.annotations.ApiAccess;
import com.example.demo.dto.ProductionSessionDTO;
import com.example.demo.dto.request.CreateProductionSessionRequest;
import com.example.demo.dto.response.ApiResponse;
import com.example.demo.enums.AccessType;
import com.example.demo.security.Permissions;
import com.example.demo.service.ProductionSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    @PostMapping("/create")
    @ApiAccess(type = AccessType.PERMISSION, permission = Permissions.SESSION_CREATE)
    public ResponseEntity<ApiResponse<ProductionSessionDTO>> create(
            @Valid @RequestBody CreateProductionSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(productionSessionService.create(request)));
    }
}
