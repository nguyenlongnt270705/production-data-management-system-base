package com.example.demo.exception;

import lombok.Getter;

@Getter
public enum ErrorMessage {
    SUCCESS(200, "SUCCESS", "Thành công"),
    FORBIDDEN(403, "FORBIDDEN", "Không có quyền truy cập"),
    UNAUTHORIZED(401, "UNAUTHORIZED", "Chưa xác thực"),
    NOT_FOUND(404, "NOT_FOUND", "Không tìm thấy"),
    INVALID_CREDENTIALS(401, "INVALID_CREDENTIALS", "Email/số điện thoại hoặc mật khẩu không đúng"),
    ACCOUNT_INACTIVE(403, "ACCOUNT_INACTIVE", "Tài khoản đã bị vô hiệu hóa"),
    INVALID_TOKEN(401, "INVALID_TOKEN", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn"),
    BAD_REQUEST(400, "BAD_REQUEST", "Dữ liệu không hợp lệ"),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "Lỗi hệ thống"),
    PERMISSION_NOT_HELD(403, "PERMISSION_NOT_HELD", "Bạn không thể gán quyền mà chính bạn không có"),
    SYSTEM_ROLE_PROTECTED(403, "SYSTEM_ROLE_PROTECTED", "Không thể thay đổi vai trò quản trị hệ thống"),
    SYSTEM_ROLE_ASSIGN_FORBIDDEN(403, "SYSTEM_ROLE_ASSIGN_FORBIDDEN", "Không thể gán vai trò quản trị hệ thống cho người dùng"),
    SYSTEM_ADMIN_PROTECTED(403, "SYSTEM_ADMIN_PROTECTED", "Không thể vô hiệu hóa tài khoản quản trị hệ thống"),
    CANNOT_DEACTIVATE_SELF(403, "CANNOT_DEACTIVATE_SELF", "Không thể tự vô hiệu hóa tài khoản của chính mình"),
    CANNOT_DELETE_SELF(403, "CANNOT_DELETE_SELF", "Không thể tự xóa tài khoản của chính mình"),
    SYSTEM_ADMIN_DELETE_PROTECTED(403, "SYSTEM_ADMIN_DELETE_PROTECTED", "Không thể xóa tài khoản quản trị hệ thống"),
    USER_OUT_OF_SCOPE(403, "USER_OUT_OF_SCOPE", "Bạn không đủ quyền để thao tác với người dùng này"),
    ROLE_NOT_FOUND(404, "ROLE_NOT_FOUND", "Không tìm thấy vai trò"),
    ROLE_NAME_EXISTS(409, "ROLE_NAME_EXISTS", "Tên vai trò đã tồn tại"),
    ROLE_IN_USE(409, "ROLE_IN_USE", "Vai trò đang được người dùng sử dụng"),
    PERMISSION_NOT_FOUND(404, "PERMISSION_NOT_FOUND", "Không tìm thấy quyền"),
    PERMISSION_CODE_EXISTS(409, "PERMISSION_CODE_EXISTS", "Mã quyền đã tồn tại"),
    PERMISSION_IN_USE(409, "PERMISSION_IN_USE", "Quyền đang được sử dụng, không thể xóa"),
    USER_NOT_FOUND(404, "USER_NOT_FOUND", "Không tìm thấy người dùng"),
    USER_CODE_EXISTS(409, "USER_CODE_EXISTS", "Mã người dùng đã tồn tại"),
    EMAIL_EXISTS(409, "EMAIL_EXISTS", "Email đã được sử dụng"),
    PHONE_EXISTS(409, "PHONE_EXISTS", "Số điện thoại đã được sử dụng"),
    ASSIGN_ROLE_FORBIDDEN(403, "ASSIGN_ROLE_FORBIDDEN", "Bạn không có quyền gán vai trò và quyền cho người dùng"),
    SYSTEM_ADMIN_ACCESS_PROTECTED(403, "SYSTEM_ADMIN_ACCESS_PROTECTED", "Không thể thay đổi vai trò và quyền của tài khoản quản trị hệ thống"),
    CURRENT_PASSWORD_INCORRECT(400, "CURRENT_PASSWORD_INCORRECT", "Mật khẩu hiện tại không đúng"),
    INVALID_REFRESH_TOKEN(401, "INVALID_REFRESH_TOKEN", "Phiên làm mới không hợp lệ hoặc đã hết hạn"),
    SESSION_EXPIRED(401, "SESSION_EXPIRED", "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"),
    SESSION_REPLACED(401, "SESSION_REPLACED", "Tài khoản đã được đăng nhập ở nơi khác"),
    API_RULE_NOT_FOUND(404, "API_RULE_NOT_FOUND", "Không tìm thấy quy tắc API"),
    API_RULE_EXISTS(409, "API_RULE_EXISTS", "Quy tắc với method và path này đã tồn tại"),
    API_RULE_LOCKED(403, "API_RULE_LOCKED", "Quy tắc đã bị khóa, không thể sửa hoặc xóa"),
    API_RULE_PATH_RESERVED(400, "API_RULE_PATH_RESERVED", "Không được cấu hình quy tắc cho path quản lý quy tắc hoặc path xác thực"),
    API_RULE_PATH_INVALID(400, "API_RULE_PATH_INVALID", "Đường dẫn không hợp lệ"),
    SESSION_LINE_INVALID(400, "SESSION_LINE_INVALID", "Dây chuyền không thuộc loại sản xuất đã chọn"),
    SESSION_PROCESS_DUPLICATE(400, "SESSION_PROCESS_DUPLICATE", "Công đoạn bị trùng trong phiên sản xuất"),
    STORAGE_ERROR(500, "STORAGE_ERROR", "Lỗi lưu trữ tệp"),
    AVATAR_INVALID(400, "AVATAR_INVALID", "Ảnh đại diện không hợp lệ"),
    IMPORT_EXCEL_ERROR(400, "IMPORT_EXCEL_ERROR", "Lỗi import Excel"),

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
