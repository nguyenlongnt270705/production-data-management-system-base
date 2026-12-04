package com.example.demo.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoleRequest(
        @NotBlank(message = "Tên vai trò không được để trống")
        @Size(max = 50, message = "Tên vai trò tối đa 50 ký tự") String name,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự") String description) {
}
