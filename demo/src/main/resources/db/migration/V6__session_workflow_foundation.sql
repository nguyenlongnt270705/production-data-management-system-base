-- V6: permission + api_rules search session.
-- Create/detail/update/OCR sẽ seed lại khi làm PaddleOCR.

INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('SESSION_VIEW', 'Xem phiên sản xuất', 'Xem danh sách session sản xuất', 'system', UTC_TIMESTAMP(6));

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/sessions/search', (SELECT id FROM permissions WHERE code = 'SESSION_VIEW'), b'0',
        'Tìm kiếm session sản xuất', 'system', UTC_TIMESTAMP(6));
