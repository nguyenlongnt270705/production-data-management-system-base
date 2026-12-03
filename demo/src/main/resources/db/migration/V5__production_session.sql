-- V5: tạo session sản xuất (DRAFT) cùng kế hoạch công đoạn và kế hoạch giờ

INSERT INTO permissions (code, name, description, created_by, created_date)
VALUES ('SESSION_CREATE', 'Tạo session sản xuất', 'Tạo session và nhập kế hoạch cho một ca', 'system', UTC_TIMESTAMP(6));

CREATE TABLE production_session
(
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    production_type    VARCHAR(20)  NOT NULL,
    line_code          VARCHAR(20)  NOT NULL,
    production_date    DATE         NOT NULL,
    shift              VARCHAR(10)  NOT NULL,
    product_name       VARCHAR(150) NOT NULL,
    order_code_short   VARCHAR(50)  NOT NULL,
    order_code_full    VARCHAR(50)  NOT NULL,
    order_start_date   DATE         NOT NULL,
    order_plan_total   INT          NOT NULL,
    template_type      VARCHAR(10)  NOT NULL,
    status             VARCHAR(20)  NOT NULL,
    version            BIGINT       NOT NULL,
    approved_by        VARCHAR(100) NULL,
    approved_at        DATETIME(6)  NULL,
    created_by         VARCHAR(100) NOT NULL,
    created_date       DATETIME(6)  NOT NULL,
    modified_by        VARCHAR(100) NULL,
    modified_date      DATETIME(6)  NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE session_process_plan
(
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    session_id    BIGINT         NOT NULL,
    process_name  VARCHAR(50)    NOT NULL,
    daily_plan    INT            NOT NULL,
    planned_hours DECIMAL(6, 2)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_session_process_plan UNIQUE (session_id, process_name),
    CONSTRAINT fk_session_process_plan_session FOREIGN KEY (session_id) REFERENCES production_session (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

CREATE TABLE session_hour_plan
(
    id              BIGINT NOT NULL AUTO_INCREMENT,
    process_plan_id BIGINT NOT NULL,
    hour_slot       TINYINT NOT NULL,
    hourly_plan     INT    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_session_hour_plan UNIQUE (process_plan_id, hour_slot),
    CONSTRAINT fk_session_hour_plan_process FOREIGN KEY (process_plan_id) REFERENCES session_process_plan (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

INSERT INTO api_rules (http_method, path_pattern, permission_id, locked, description, created_by, created_date)
VALUES ('POST', '/api/sessions/create', (SELECT id FROM permissions WHERE code = 'SESSION_CREATE'), b'0',
        'Tạo session sản xuất', 'system', UTC_TIMESTAMP(6));
