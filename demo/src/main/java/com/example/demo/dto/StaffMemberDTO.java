package com.example.demo.dto;

import com.example.demo.enums.StaffRole;

/** 1 nhân sự của phiên: vị trí + thông tin user hiện tại (tên, SĐT, ảnh lấy lúc đọc, không chụp lại). */
public record StaffMemberDTO(
        StaffRole role,
        String roleLabel,
        Long userId,
        String userCode,
        String fullName,
        String phoneNumber,
        String avatarUrl
) {
}
