-- V7: yêu cầu phê duyệt phiếu sản xuất (snapshot phiếu maker gửi, cùng format production_session) + permission + api_rules.

CREATE TABLE approval_request
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    line_code       VARCHAR(10)  NOT NULL,
    production_date DATE         NOT NULL,
    shift           VARCHAR(10)  NOT NULL,
    line_name       VARCHAR(100) NOT NULL COMMENT 'Tên line nhập tay, hiện trên chart trước Model',
    product_name    VARCHAR(150) NOT NULL,
    order_code      VARCHAR(50)  NOT NULL,
    man_power       INT          NOT NULL,
    stage_1         VARCHAR(10)  NULL,
    stage_2         VARCHAR(10)  NULL,
    stage_3         VARCHAR(10)  NULL,
    daily_plan_1    INT          NULL,
    daily_plan_2    INT          NULL,
    daily_plan_3    INT          NULL,
    status          VARCHAR(20)  NOT NULL,
    -- Nhân sự của phiếu (chọn khi tạo): trưởng chuyền, vật tư, kỹ thuật, IPQC, đốc công → users.id.
    leader_user_id     BIGINT       NOT NULL,
    material_user_id   BIGINT       NOT NULL,
    technician_user_id BIGINT       NOT NULL,
    ipqc_user_id       BIGINT       NOT NULL,
    foreman_user_id    BIGINT       NOT NULL,
    checker_by      VARCHAR(100) NULL,
    checked_date    DATETIME(6)  NULL,
    reject_reason   VARCHAR(500) NULL,
    session_id      BIGINT       NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    created_by      VARCHAR(100) NOT NULL,
    created_date    DATETIME(6)  NOT NULL,
    modified_by     VARCHAR(100) NULL,
    modified_date   DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_approval_request_status (status),
    KEY idx_approval_request_slot (line_code, production_date, shift, status),
    CONSTRAINT fk_approval_request_session FOREIGN KEY (session_id) REFERENCES production_session (id) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE approval_request_hour
(
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    request_id        BIGINT       NOT NULL,
    hour_slot         TINYINT      NOT NULL,
    plan1             INT          NULL,
    plan2             INT          NULL,
    plan3             INT          NULL,
    sl1               INT          NULL,
    sl2               INT          NULL,
    sl3               INT          NULL,
    -- Tổng lỗi của giờ ở từng cột SL; tổng số lượng các tên lỗi của cột không vượt quá số này.
    defect_qty1       INT          NULL,
    defect_qty2       INT          NULL,
    defect_qty3       INT          NULL,
    issue             VARCHAR(500) NULL,
    downtime          VARCHAR(200) NULL,
    cause             VARCHAR(500) NULL,
    corrective_action VARCHAR(500) NULL,
    result            VARCHAR(300) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_approval_request_hour UNIQUE (request_id, hour_slot),
    CONSTRAINT fk_approval_request_hour_request FOREIGN KEY (request_id) REFERENCES approval_request (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE approval_request_hour_defect
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    hour_id     BIGINT       NOT NULL,
    stage_no    TINYINT      NOT NULL,
    defect_name VARCHAR(150) NOT NULL,
    defect_key  VARCHAR(150) NOT NULL,
    qty         INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_approval_request_hour_defect_hour FOREIGN KEY (hour_id) REFERENCES approval_request_hour (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('APPROVAL_VIEW', 'Xem yêu cầu phê duyệt', 'Xem danh sách yêu cầu phê duyệt do mình tạo', 'system',
        UTC_TIMESTAMP(6)),
       ('APPROVAL_VIEW_ALL', 'Xem tất cả yêu cầu phê duyệt', 'Xem yêu cầu phê duyệt của mọi người (checker)',
        'system', UTC_TIMESTAMP(6)),
       ('APPROVAL_APPROVE', 'Duyệt yêu cầu', 'Duyệt yêu cầu phê duyệt phiếu sản xuất', 'system', UTC_TIMESTAMP(6)),
       ('APPROVAL_REJECT', 'Từ chối yêu cầu', 'Từ chối yêu cầu phê duyệt phiếu sản xuất', 'system', UTC_TIMESTAMP(6));

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/approvals/search', (SELECT id FROM permissions WHERE code = 'APPROVAL_VIEW'), b'0',
        'Tìm kiếm yêu cầu phê duyệt', 'system', UTC_TIMESTAMP(6)),
       ('GET', '/api/approvals/{id}', (SELECT id FROM permissions WHERE code = 'APPROVAL_VIEW'), b'0',
        'Chi tiết yêu cầu phê duyệt', 'system', UTC_TIMESTAMP(6)),
       ('POST', '/api/approvals/{id}/approve', (SELECT id FROM permissions WHERE code = 'APPROVAL_APPROVE'), b'0',
        'Duyệt yêu cầu phê duyệt', 'system', UTC_TIMESTAMP(6)),
       ('POST', '/api/approvals/{id}/reject', (SELECT id FROM permissions WHERE code = 'APPROVAL_REJECT'), b'0',
        'Từ chối yêu cầu phê duyệt', 'system', UTC_TIMESTAMP(6));
