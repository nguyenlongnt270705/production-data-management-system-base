package com.example.demo.dto;

import com.example.demo.entity.ApiRule;

import java.time.Instant;

public record ApiRuleDTO(
        Long id,
        String httpMethod,
        String pathPattern,
        Long permissionId,
        String permissionCode,
        boolean locked,
        String description,
        String createdBy,
        Instant createdDate,
        String modifiedBy,
        Instant modifiedDate
) {
    public static ApiRuleDTO fromEntity(ApiRule rule) {
        return new ApiRuleDTO(
                rule.getId(),
                rule.getHttpMethod(),
                rule.getPathPattern(),
                rule.getPermission().getId(),
                rule.getPermission().getCode(),
                rule.isLocked(),
                rule.getDescription(),
                rule.getCreatedBy(),
                rule.getCreatedDate(),
                rule.getModifiedBy(),
                rule.getModifiedDate());
    }
}
