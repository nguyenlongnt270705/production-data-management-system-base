-- V6: permission + api_rules phiên sản xuất.
-- SESSION_VIEW_ALL: xem phiên của mọi người; thiếu quyền này chỉ thấy phiên do mình tạo (maker_by).
-- Chart home (GET /api/sessions/dashboard) không có rule ở đây: ai đăng nhập cũng xem được (@ApiAccess AUTHENTICATED).

INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('SESSION_VIEW', 'Xem phiên sản xuất', 'Xem danh sách session sản xuất do mình tạo', 'system', UTC_TIMESTAMP(6)),
       ('SESSION_VIEW_ALL', 'Xem tất cả phiên sản xuất', 'Xem phiên sản xuất của mọi trưởng chuyền', 'system',
        UTC_TIMESTAMP(6)),
       ('SESSION_CREATE', 'Tạo phiên sản xuất', 'Tạo phiên sản xuất (gửi yêu cầu phê duyệt)', 'system',
        UTC_TIMESTAMP(6)),
       ('SESSION_CLOSE', 'Chốt ca phiên sản xuất', 'TC xác nhận cuối ca (lưu họ tên + email người chốt)', 'system',
        UTC_TIMESTAMP(6));

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/sessions/search', (SELECT id FROM permissions WHERE code = 'SESSION_VIEW'), b'0',
        'Tìm kiếm session sản xuất', 'system', UTC_TIMESTAMP(6)),
       ('GET', '/api/sessions/{id:[0-9]+}', (SELECT id FROM permissions WHERE code = 'SESSION_VIEW'), b'0',
        'Chi tiết session sản xuất', 'system', UTC_TIMESTAMP(6)),
       ('POST', '/api/sessions', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), b'0',
        'Tạo phiên sản xuất (gửi yêu cầu phê duyệt)', 'system', UTC_TIMESTAMP(6)),
       ('POST', '/api/sessions/{id}/close', (SELECT id FROM permissions WHERE code = 'SESSION_CLOSE'), b'0',
        'Chốt ca phiên sản xuất (TC xác nhận)', 'system', UTC_TIMESTAMP(6)),
       ('GET', '/api/sessions/defect-names', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), b'0',
        'Gợi ý tên lỗi đã nhập của line', 'system', UTC_TIMESTAMP(6)),
       ('GET', '/api/sessions/staff-options', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), b'0',
        'Danh sách user để chọn nhân sự cho phiên', 'system', UTC_TIMESTAMP(6));
