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
    USER_IN_USE(409, "USER_IN_USE", "Người dùng đang được gán nhân sự trong phiếu sản xuất, không xoá được; hãy chuyển sang ngừng hoạt động"),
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
    PRODUCTION_SESSION_NOT_FOUND(404, "PRODUCTION_SESSION_NOT_FOUND", "Không tìm thấy phiên sản xuất"),
    PRODUCTION_SESSION_LEADER_FIXED(403, "PRODUCTION_SESSION_LEADER_FIXED", "Chỉ quản trị hệ thống mới được chọn hoặc đổi trưởng chuyền của phiếu"),
    PRODUCTION_SESSION_DUPLICATE(409, "PRODUCTION_SESSION_DUPLICATE", "Line này đã có phiên sản xuất cho ngày và ca đã chọn"),
    PRODUCTION_SESSION_PENDING_EXISTS(409, "PRODUCTION_SESSION_PENDING_EXISTS", "Line này đang có yêu cầu chờ phê duyệt cho ngày và ca đã chọn"),
    PRODUCTION_SESSION_MAKER_PENDING_EXISTS(409, "PRODUCTION_SESSION_MAKER_PENDING_EXISTS", "Bạn đang có 1 yêu cầu chờ phê duyệt, vui lòng chờ duyệt xong rồi gửi tiếp"),
    PRODUCTION_SESSION_MAKER_LOCKED(409, "PRODUCTION_SESSION_MAKER_LOCKED", "Yêu cầu trước của bạn đang được gửi, vui lòng thử lại sau"),
    PRODUCTION_SESSION_SLOT_LOCKED(409, "PRODUCTION_SESSION_SLOT_LOCKED", "Phiếu của line này (cùng ngày, ca) đang được gửi duyệt, vui lòng thử lại sau"),
    PRODUCTION_SESSION_HOURS_EMPTY(400, "PRODUCTION_SESSION_HOURS_EMPTY", "Cần nhập dữ liệu cho ít nhất 1 khung giờ"),
    PRODUCTION_SESSION_HOUR_SLOT_INVALID(400, "PRODUCTION_SESSION_HOUR_SLOT_INVALID", "Khung giờ không hợp lệ hoặc bị trùng"),
    PRODUCTION_SESSION_STAGE_REQUIRED(400, "PRODUCTION_SESSION_STAGE_REQUIRED", "Cột SL có dữ liệu phải chọn công đoạn"),
    PRODUCTION_SESSION_STAGE_EMPTY(400, "PRODUCTION_SESSION_STAGE_EMPTY", "Cột SL đã chọn công đoạn phải có ít nhất 1 giá trị"),
    PRODUCTION_SESSION_DAILY_PLAN_REQUIRED(400, "PRODUCTION_SESSION_DAILY_PLAN_REQUIRED", "Cột SL đã chọn công đoạn phải nhập kế hoạch ngày"),
    PRODUCTION_SESSION_DEFECT_DUPLICATE(400, "PRODUCTION_SESSION_DEFECT_DUPLICATE", "Trong 1 giờ, 1 cột SL không được nhập trùng tên lỗi"),
    PRODUCTION_SESSION_DEFECT_TOTAL_MISMATCH(400, "PRODUCTION_SESSION_DEFECT_TOTAL_MISMATCH", "Tổng số lượng các tên lỗi không được lớn hơn số lỗi của giờ"),
    PRODUCTION_SESSION_STAFF_INVALID(400, "PRODUCTION_SESSION_STAFF_INVALID", "Nhân sự đã chọn không hợp lệ hoặc không còn hoạt động"),
    PRODUCTION_SESSION_ALREADY_CLOSED(409, "PRODUCTION_SESSION_ALREADY_CLOSED", "Phiên sản xuất này đã được chốt ca"),
    PRODUCTION_SESSION_EXPORT_INVALID(400, "PRODUCTION_SESSION_EXPORT_INVALID", "Phải chọn đúng 3 phiếu của 3 line ASM, SMT, PCBA cùng ngày, cùng ca"),
    PRODUCTION_SESSION_EXPORT_PENDING(409, "PRODUCTION_SESSION_EXPORT_PENDING", "Có phiếu đang chờ duyệt sửa, duyệt xong mới xuất được"),
    PRODUCTION_SESSION_NO_CHANGE(400, "PRODUCTION_SESSION_NO_CHANGE", "Phiếu không có thay đổi nào so với hiện tại"),
    PRODUCTION_SESSION_SLOT_CHANGED(400, "PRODUCTION_SESSION_SLOT_CHANGED", "Không được đổi ngày, ca hoặc line khi sửa phiếu"),
    PRODUCTION_SESSION_NOT_CLOSED(409, "PRODUCTION_SESSION_NOT_CLOSED", "Phiên sản xuất chưa chốt ca, đốc công chưa thể xác nhận"),
    PRODUCTION_SESSION_NOT_FOREMAN(403, "PRODUCTION_SESSION_NOT_FOREMAN", "Chỉ đốc công được gán cho phiên mới được xác nhận"),
    PRODUCTION_SESSION_FOREMAN_CONFIRMED(409, "PRODUCTION_SESSION_FOREMAN_CONFIRMED", "Đốc công đã xác nhận phiên sản xuất này"),
    PRODUCTION_SESSION_STAGE_DUPLICATE(400, "PRODUCTION_SESSION_STAGE_DUPLICATE", "Các cột SL không được chọn trùng công đoạn"),
    APPROVAL_REQUEST_NOT_FOUND(404, "APPROVAL_REQUEST_NOT_FOUND", "Không tìm thấy yêu cầu phê duyệt"),
    APPROVAL_REQUEST_LOCKED(409, "APPROVAL_REQUEST_LOCKED", "Yêu cầu đang được người khác xử lý, vui lòng thử lại sau"),
    APPROVAL_REQUEST_NOT_PENDING(409, "APPROVAL_REQUEST_NOT_PENDING", "Yêu cầu đã được xử lý, không thể duyệt hoặc từ chối"),
    API_RULE_NOT_FOUND(404, "API_RULE_NOT_FOUND", "Không tìm thấy quy tắc API"),
    API_RULE_EXISTS(409, "API_RULE_EXISTS", "Quy tắc với method và path này đã tồn tại"),
    API_RULE_LOCKED(403, "API_RULE_LOCKED", "Quy tắc đã bị khóa, không thể sửa hoặc xóa"),
    API_RULE_PATH_RESERVED(400, "API_RULE_PATH_RESERVED", "Không được cấu hình quy tắc cho path quản lý quy tắc hoặc path xác thực"),
    API_RULE_PATH_INVALID(400, "API_RULE_PATH_INVALID", "Đường dẫn không hợp lệ"),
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
