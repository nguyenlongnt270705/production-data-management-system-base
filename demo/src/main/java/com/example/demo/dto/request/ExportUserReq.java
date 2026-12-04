package com.example.demo.dto.request;

import com.example.demo.enums.Status;

import java.util.List;

public record ExportUserReq(
        List<Long> userIds,
        String userCode,
        String fullName,
        String email,
        Status status,
        Long roleId
) {
}
