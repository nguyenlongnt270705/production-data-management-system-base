-- V2: dữ liệu khởi tạo: permission + api_rules. Thời gian lưu kiểu timestamptz (now()).

-- ===== seed permissions =====

-- Permission quản lý user / role / permission
INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('USER_VIEW', 'Xem người dùng', 'Xem danh sách và chi tiết người dùng', 'system', now()),
       ('USER_CREATE', 'Tạo người dùng', 'Tạo người dùng mới', 'system', now()),
       ('USER_UPDATE', 'Sửa người dùng', 'Sửa thông tin người dùng', 'system', now()),
       ('USER_CHANGE_STATUS', 'Đổi trạng thái người dùng', 'Kích hoạt hoặc vô hiệu hóa người dùng', 'system',
        now()),
       ('USER_ASSIGN_ROLE', 'Gán role cho người dùng', 'Gán hoặc gỡ role của người dùng', 'system', now()),
       ('USER_DELETE', 'Xóa người dùng', 'Xóa người dùng', 'system', now()),
       ('ROLE_VIEW', 'Xem role', 'Xem danh sách và chi tiết role', 'system', now()),
       ('ROLE_CREATE', 'Tạo role', 'Tạo role mới', 'system', now()),
       ('ROLE_UPDATE', 'Sửa role', 'Sửa tên và mô tả role', 'system', now()),
       ('ROLE_DELETE', 'Xóa role', 'Xóa role', 'system', now()),
       ('ROLE_ASSIGN_PERMISSION', 'Gán permission cho role', 'Gán hoặc gỡ permission của role', 'system',
        now()),
       ('PERMISSION_VIEW', 'Xem permission', 'Xem danh sách permission', 'system', now()),
       ('PERMISSION_CREATE', 'Tạo permission', 'Tạo permission mới', 'system', now()),
       ('PERMISSION_UPDATE', 'Sửa permission', 'Sửa tên và mô tả permission', 'system', now()),
       ('PERMISSION_DELETE', 'Xóa permission', 'Xóa permission', 'system', now());

-- ===== api rules =====

-- phân quyền theo path. 4 permission mới + bảng api_rules + seed rule của các API hiện có
INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('API_RULE_VIEW', 'Xem cấu hình API', 'Xem danh sách và chi tiết rule phân quyền theo path', 'system', now()),
       ('API_RULE_CREATE', 'Tạo cấu hình API', 'Thêm rule phân quyền theo path', 'system', now()),
       ('API_RULE_UPDATE', 'Sửa cấu hình API', 'Sửa rule phân quyền theo path', 'system', now()),
       ('API_RULE_DELETE', 'Xóa cấu hình API', 'Xóa rule phân quyền theo path', 'system', now());

-- Seed rule: user/role/permission + quản lý rule (locked)
INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES
    -- user
    ('POST', '/api/users/search', (SELECT id FROM permissions WHERE code = 'USER_VIEW'), FALSE, 'Tìm kiếm người dùng', 'system', now()),
    ('GET', '/api/users/{id}', (SELECT id FROM permissions WHERE code = 'USER_VIEW'), FALSE, 'Chi tiết người dùng', 'system', now()),
    ('POST', '/api/users/export', (SELECT id FROM permissions WHERE code = 'USER_VIEW'), FALSE, 'Xuất Excel người dùng', 'system', now()),
    ('GET', '/api/users/import/template', (SELECT id FROM permissions WHERE code = 'USER_CREATE'), FALSE, 'Tải mẫu Excel nhập người dùng', 'system', now()),
    ('POST', '/api/users/import', (SELECT id FROM permissions WHERE code = 'USER_CREATE'), FALSE, 'Nhập Excel người dùng', 'system', now()),
    ('POST', '/api/users/create', (SELECT id FROM permissions WHERE code = 'USER_CREATE'), FALSE, 'Tạo người dùng', 'system', now()),
    ('POST', '/api/users/{id}', (SELECT id FROM permissions WHERE code = 'USER_UPDATE'), FALSE, 'Sửa người dùng', 'system', now()),
    ('POST', '/api/users/{id}/status', (SELECT id FROM permissions WHERE code = 'USER_CHANGE_STATUS'), FALSE, 'Đổi trạng thái người dùng', 'system', now()),
    ('POST', '/api/users/{id}/assign-role-permission', (SELECT id FROM permissions WHERE code = 'USER_ASSIGN_ROLE'), FALSE, 'Gán role và permission cho người dùng', 'system', now()),
    ('POST', '/api/users/{id}/reset-password', (SELECT id FROM permissions WHERE code = 'USER_UPDATE'), FALSE, 'Reset mật khẩu người dùng', 'system', now()),
    ('POST', '/api/users/{id}/avatar', (SELECT id FROM permissions WHERE code = 'USER_UPDATE'), FALSE, 'Upload ảnh đại diện người dùng', 'system', now()),
    ('DELETE', '/api/users/{id}', (SELECT id FROM permissions WHERE code = 'USER_DELETE'), FALSE, 'Xóa người dùng', 'system', now()),
    -- role
    ('POST', '/api/roles/search', (SELECT id FROM permissions WHERE code = 'ROLE_VIEW'), FALSE, 'Tìm kiếm role', 'system', now()),
    ('GET', '/api/roles/{id}', (SELECT id FROM permissions WHERE code = 'ROLE_VIEW'), FALSE, 'Chi tiết role', 'system', now()),
    ('POST', '/api/roles/create', (SELECT id FROM permissions WHERE code = 'ROLE_CREATE'), FALSE, 'Tạo role', 'system', now()),
    ('POST', '/api/roles/{id}', (SELECT id FROM permissions WHERE code = 'ROLE_UPDATE'), FALSE, 'Sửa role', 'system', now()),
    ('DELETE', '/api/roles/{id}', (SELECT id FROM permissions WHERE code = 'ROLE_DELETE'), FALSE, 'Xóa role', 'system', now()),
    ('POST', '/api/roles/{id}/permissions', (SELECT id FROM permissions WHERE code = 'ROLE_ASSIGN_PERMISSION'), FALSE, 'Gán permission cho role', 'system', now()),
    -- permission
    ('POST', '/api/permissions/search', (SELECT id FROM permissions WHERE code = 'PERMISSION_VIEW'), FALSE, 'Tìm kiếm permission', 'system', now()),
    ('GET', '/api/permissions/{id}', (SELECT id FROM permissions WHERE code = 'PERMISSION_VIEW'), FALSE, 'Chi tiết permission', 'system', now()),
    ('POST', '/api/permissions/create', (SELECT id FROM permissions WHERE code = 'PERMISSION_CREATE'), FALSE, 'Tạo permission', 'system', now()),
    ('POST', '/api/permissions/{id}', (SELECT id FROM permissions WHERE code = 'PERMISSION_UPDATE'), FALSE, 'Sửa permission', 'system', now()),
    ('DELETE', '/api/permissions/{id}', (SELECT id FROM permissions WHERE code = 'PERMISSION_DELETE'), FALSE, 'Xóa permission', 'system', now()),
    -- quản lý rule (locked: tránh tự khoá chính mình)
    ('POST', '/api/api-rules/search', (SELECT id FROM permissions WHERE code = 'API_RULE_VIEW'), TRUE, 'Tìm kiếm rule', 'system', now()),
    ('GET', '/api/api-rules/{id}', (SELECT id FROM permissions WHERE code = 'API_RULE_VIEW'), TRUE, 'Chi tiết rule', 'system', now()),
    ('POST', '/api/api-rules/create', (SELECT id FROM permissions WHERE code = 'API_RULE_CREATE'), TRUE, 'Tạo rule', 'system', now()),
    ('POST', '/api/api-rules/{id}', (SELECT id FROM permissions WHERE code = 'API_RULE_UPDATE'), TRUE, 'Sửa rule', 'system', now()),
    ('DELETE', '/api/api-rules/{id}', (SELECT id FROM permissions WHERE code = 'API_RULE_DELETE'), TRUE, 'Xóa rule', 'system', now());

-- ===== session workflow foundation =====

-- permission + api_rules phiên sản xuất.
-- SESSION_VIEW_ALL: xem phiên của mọi người; thiếu quyền này chỉ thấy phiên do mình tạo (maker_by)
-- hoặc phiên mình được gán làm đốc công (foreman_user_id).
-- Chart home (GET /api/sessions/dashboard) không có rule ở đây: ai đăng nhập cũng xem được (@ApiAccess AUTHENTICATED).
INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('SESSION_VIEW', 'Xem phiên sản xuất', 'Xem danh sách session sản xuất do mình tạo', 'system', now()),
       ('SESSION_VIEW_ALL', 'Xem tất cả phiên sản xuất', 'Xem phiên sản xuất của mọi trưởng chuyền', 'system',
        now()),
       ('SESSION_CREATE', 'Tạo phiên sản xuất', 'Tạo phiên sản xuất (gửi yêu cầu phê duyệt)', 'system',
        now()),
       ('SESSION_UPDATE', 'Sửa phiên sản xuất', 'Sửa phiên sản xuất chưa chốt ca (gửi yêu cầu phê duyệt)', 'system',
        now()),
       ('SESSION_CLOSE', 'Chốt ca phiên sản xuất', 'TC xác nhận cuối ca (lưu họ tên + email người chốt)', 'system',
        now()),
       ('SESSION_FOREMAN_CONFIRM', 'Đốc công xác nhận phiên sản xuất',
        'Đốc công được gán xác nhận phiên sau khi TC chốt ca', 'system', now()),
       ('SESSION_EXPORT', 'Xuất file theo dõi tiến độ',
        'Xuất Excel tiến độ SX từ 3 phiếu của 3 line cùng ngày, cùng ca', 'system', now());

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/sessions/search', (SELECT id FROM permissions WHERE code = 'SESSION_VIEW'), FALSE,
        'Tìm kiếm session sản xuất', 'system', now()),
       ('GET', '/api/sessions/{id:[0-9]+}', (SELECT id FROM permissions WHERE code = 'SESSION_VIEW'), FALSE,
        'Chi tiết session sản xuất', 'system', now()),
       ('POST', '/api/sessions', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), FALSE,
        'Tạo phiên sản xuất (gửi yêu cầu phê duyệt)', 'system', now()),
       ('PUT', '/api/sessions/{id:[0-9]+}', (SELECT id FROM permissions WHERE code = 'SESSION_UPDATE'), FALSE,
        'Sửa phiên sản xuất (gửi yêu cầu phê duyệt)', 'system', now()),
       ('POST', '/api/sessions/{id}/close', (SELECT id FROM permissions WHERE code = 'SESSION_CLOSE'), FALSE,
        'Chốt ca phiên sản xuất (TC xác nhận)', 'system', now()),
       ('POST', '/api/sessions/{id}/foreman-confirm',
        (SELECT id FROM permissions WHERE code = 'SESSION_FOREMAN_CONFIRM'), FALSE,
        'Đốc công xác nhận phiên sản xuất', 'system', now()),
       ('GET', '/api/sessions/defect-names', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), FALSE,
        'Gợi ý tên lỗi đã nhập của line', 'system', now()),
       ('GET', '/api/sessions/export/candidates', (SELECT id FROM permissions WHERE code = 'SESSION_EXPORT'), FALSE,
        'Phiếu của ngày + ca để chọn xuất file tiến độ', 'system', now()),
       ('POST', '/api/sessions/export', (SELECT id FROM permissions WHERE code = 'SESSION_EXPORT'), FALSE,
        'Xuất file Excel theo dõi tiến độ SX', 'system', now()),
       ('GET', '/api/sessions/staff-options', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), FALSE,
        'Danh sách user để chọn nhân sự cho phiên', 'system', now());

-- ===== approval request =====

INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('APPROVAL_VIEW', 'Xem yêu cầu phê duyệt', 'Xem danh sách yêu cầu phê duyệt do mình tạo', 'system',
        now()),
       ('APPROVAL_VIEW_ALL', 'Xem tất cả yêu cầu phê duyệt', 'Xem yêu cầu phê duyệt của mọi người (checker)',
        'system', now()),
       ('APPROVAL_APPROVE', 'Duyệt yêu cầu', 'Duyệt yêu cầu phê duyệt phiếu sản xuất', 'system', now()),
       ('APPROVAL_REJECT', 'Từ chối yêu cầu', 'Từ chối yêu cầu phê duyệt phiếu sản xuất', 'system', now());

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/approvals/search', (SELECT id FROM permissions WHERE code = 'APPROVAL_VIEW'), FALSE,
        'Tìm kiếm yêu cầu phê duyệt', 'system', now()),
       ('GET', '/api/approvals/{id}', (SELECT id FROM permissions WHERE code = 'APPROVAL_VIEW'), FALSE,
        'Chi tiết yêu cầu phê duyệt', 'system', now()),
       ('POST', '/api/approvals/{id}/approve', (SELECT id FROM permissions WHERE code = 'APPROVAL_APPROVE'), FALSE,
        'Duyệt yêu cầu phê duyệt', 'system', now()),
       ('POST', '/api/approvals/{id}/reject', (SELECT id FROM permissions WHERE code = 'APPROVAL_REJECT'), FALSE,
        'Từ chối yêu cầu phê duyệt', 'system', now());
