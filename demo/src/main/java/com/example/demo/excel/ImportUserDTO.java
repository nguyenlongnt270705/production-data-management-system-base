package com.example.demo.excel;

import com.example.demo.util.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ImportUserDTO {

    @NotBlank(message = "Mã người dùng không được để trống")
    @Size(max = 20, message = "Mã người dùng tối đa 20 ký tự")
    private String userCode;

    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 50, message = "Email tối đa 50 ký tự")
    private String email;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = ValidationPatterns.PHONE, message = "Số điện thoại gồm 10 chữ số và bắt đầu bằng 0")
    private String phoneNumber;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @NotBlank(message = "Ngày sinh không được để trống")
    private String dateOfBirth;

    @NotBlank(message = "Trạng thái không được để trống")
    private String status;

    @NotBlank(message = "Vai trò không được để trống")
    private String roles;

    @NotBlank(message = "Quyền không được để trống")
    private String permissions;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 8, max = 72, message = "Mật khẩu từ 8 đến 72 ký tự")
    private String password;

    public static ImportUserDTO fromExcelData(Map<String, String> item) {
        ImportUserDTO dto = new ImportUserDTO();
        dto.setUserCode(value(item, "userCode"));
        dto.setFullName(value(item, "fullName"));
        dto.setEmail(value(item, "email"));
        dto.setPhoneNumber(value(item, "phoneNumber"));
        dto.setAddress(value(item, "address"));
        dto.setDateOfBirth(value(item, "dateOfBirth"));
        dto.setStatus(value(item, "status"));
        dto.setRoles(value(item, "roles"));
        dto.setPermissions(value(item, "permissions"));
        dto.setPassword(value(item, "password"));
        return dto;
    }

    private static String value(Map<String, String> item, String key) {
        String raw = item.get(key);
        return raw == null ? null : raw.trim();
    }
}
