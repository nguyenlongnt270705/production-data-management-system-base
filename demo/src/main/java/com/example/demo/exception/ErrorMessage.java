package com.example.demo.exception;

import lombok.Getter;

@Getter
public enum ErrorMessage {
    SUCCESS(200, "SUCCESS", "Success"),
    FORBIDDEN(403, "FORBIDDEN", "Forbidden"),
    UNAUTHORIZED(401, "UNAUTHORIZED", "Unauthorized"),
    NOT_FOUND(404, "NOT_FOUND", "Not found"),
    INVALID_CREDENTIALS(401, "INVALID_CREDENTIALS", "Email/số điện thoại hoặc mật khẩu không đúng"),
    ACCOUNT_INACTIVE(403, "ACCOUNT_INACTIVE", "Tài khoản đã bị vô hiệu hóa"),
    INVALID_TOKEN(401, "INVALID_TOKEN", "Token không hợp lệ hoặc đã hết hạn"),
    BAD_REQUEST(400, "BAD_REQUEST", "Dữ liệu không hợp lệ"),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "Lỗi hệ thống"),
    PERMISSION_NOT_HELD(403, "PERMISSION_NOT_HELD", "Bạn không thể gán quyền mà chính bạn không có"),
    SYSTEM_ROLE_PROTECTED(403, "SYSTEM_ROLE_PROTECTED", "Không thể thay đổi role System Admin"),
    SYSTEM_ROLE_ASSIGN_FORBIDDEN(403, "SYSTEM_ROLE_ASSIGN_FORBIDDEN", "Không thể gán role System Admin cho người dùng"),
    SYSTEM_ADMIN_PROTECTED(403, "SYSTEM_ADMIN_PROTECTED", "Không thể vô hiệu hóa tài khoản System Admin"),
    CANNOT_DEACTIVATE_SELF(403, "CANNOT_DEACTIVATE_SELF", "Không thể tự vô hiệu hóa tài khoản của chính mình"),
    USER_OUT_OF_SCOPE(403, "USER_OUT_OF_SCOPE", "Bạn không đủ quyền để thao tác với người dùng này"),
    ROLE_NOT_FOUND(404, "ROLE_NOT_FOUND", "Không tìm thấy role"),
    ROLE_NAME_EXISTS(409, "ROLE_NAME_EXISTS", "Tên role đã tồn tại"),
    ROLE_IN_USE(409, "ROLE_IN_USE", "Role đang được người dùng sử dụng"),
    USER_NOT_FOUND(404, "USER_NOT_FOUND", "Không tìm thấy người dùng"),
    USER_CODE_EXISTS(409, "USER_CODE_EXISTS", "Mã người dùng đã tồn tại"),
    EMAIL_EXISTS(409, "EMAIL_EXISTS", "Email đã được sử dụng"),
    PHONE_EXISTS(409, "PHONE_EXISTS", "Số điện thoại đã được sử dụng"),
    ASSIGN_ROLE_FORBIDDEN(403, "ASSIGN_ROLE_FORBIDDEN", "Bạn không có quyền gán role và permission cho người dùng"),
    SYSTEM_ADMIN_ACCESS_PROTECTED(403, "SYSTEM_ADMIN_ACCESS_PROTECTED", "Không thể thay đổi role và permission của tài khoản System Admin"),
    CURRENT_PASSWORD_INCORRECT(400, "CURRENT_PASSWORD_INCORRECT", "Mật khẩu hiện tại không đúng"),
    INVALID_REFRESH_TOKEN(401, "INVALID_REFRESH_TOKEN", "Refresh token không hợp lệ hoặc đã hết hạn"),
    SESSION_EXPIRED(401, "SESSION_EXPIRED", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"),
    SESSION_REPLACED(401, "SESSION_REPLACED", "Tài khoản đã được đăng nhập ở nơi khác"),
    API_RULE_NOT_FOUND(404, "API_RULE_NOT_FOUND", "Không tìm thấy rule"),
    API_RULE_EXISTS(409, "API_RULE_EXISTS", "Rule với method và path này đã tồn tại"),
    API_RULE_LOCKED(403, "API_RULE_LOCKED", "Rule đã bị khóa, không thể sửa hoặc xóa"),
    API_RULE_PATH_RESERVED(400, "API_RULE_PATH_RESERVED", "Không được cấu hình rule cho path quản lý rule hoặc path auth"),
    API_RULE_PATH_INVALID(400, "API_RULE_PATH_INVALID", "Path không hợp lệ"),
    SESSION_LINE_INVALID(400, "SESSION_LINE_INVALID", "Line không thuộc loại sản xuất đã chọn"),
    SESSION_PROCESS_DUPLICATE(400, "SESSION_PROCESS_DUPLICATE", "Công đoạn bị trùng trong session"),


    ;

    ErrorMessage(final int code, final String errorCode, final String message) {
        this.code = code;
        this.errorCode = errorCode;
        this.message = message;
    }

    private final int code;
    private final String errorCode;
    private final String message;
}
