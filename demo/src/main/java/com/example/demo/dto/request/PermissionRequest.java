package com.example.demo.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank(message = "Mã quyền không được để trống")
        @Size(max = 100, message = "Mã quyền tối đa 100 ký tự")
        String code,

        @NotBlank(message = "Tên quyền không được để trống")
        @Size(max = 150, message = "Tên quyền tối đa 150 ký tự")
        String name,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description
) {
}
