-- V8: audit log thao tác ghi (trace ai làm gì, lên bản ghi nào, kết quả ra sao).
-- Ghi bằng transaction riêng nên lỗi nghiệp vụ rollback thì dòng log FAILED vẫn còn.

CREATE TABLE audit_log
(
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    action       VARCHAR(100)  NOT NULL,
    result       VARCHAR(20)   NOT NULL,
    actor        VARCHAR(100)  NOT NULL,
    target_id    BIGINT        NULL,
    error_code   VARCHAR(100)  NULL,
    details      VARCHAR(1000) NULL,
    duration_ms  BIGINT        NOT NULL,
    created_date DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_audit_log_action_target (action, target_id),
    KEY idx_audit_log_actor_created (actor, created_date),
    KEY idx_audit_log_created (created_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
