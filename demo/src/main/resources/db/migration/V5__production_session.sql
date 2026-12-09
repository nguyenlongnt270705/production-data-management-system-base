-- V5: phiếu sản xuất 1–N (production_session → session_hour → session_hour_defect).
-- 1 kiểu phiếu: 3 cột SL (mỗi cột gắn 1 công đoạn), mỗi cột có KH ngày, KH giờ, SL thực tế và danh sách lỗi.
-- maker_by = trưởng chuyền tạo phiếu (created_by là checker duyệt) → chỉ maker thấy phiếu của mình.
-- Luôn có 3 line (ASM / SMT / PCBA): mỗi line chỉ có 1 phiếu cho 1 ngày + 1 ca. 1 lệnh có thể chạy nhiều ngày / ca.
-- Không xóa phiên (cần trace). status: ACTIVE = chưa chốt ca (tạo / sửa được duyệt vẫn ACTIVE); INACTIVE = đã chốt ca.

CREATE TABLE production_session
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
    maker_by        VARCHAR(100) NOT NULL,
    -- Chốt ca (TC xác nhận): lưu kèm họ tên + email lúc bấm để phần ký tên không đổi khi user sửa hồ sơ.
    -- NULL = chưa chốt. Chốt 1 lần, không mở lại.
    tc_confirmed_by    VARCHAR(100) NULL,
    tc_confirmed_name  VARCHAR(150) NULL,
    tc_confirmed_email VARCHAR(50)  NULL,
    tc_confirmed_date  DATETIME(6)  NULL,
    created_by      VARCHAR(100) NOT NULL,
    created_date    DATETIME(6)  NOT NULL,
    modified_by     VARCHAR(100) NULL,
    modified_date   DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_production_session_maker_by (maker_by),
    KEY idx_production_session_order_code (order_code),
    CONSTRAINT uk_production_session_line_date_shift UNIQUE (line_code, production_date, shift),
    CONSTRAINT fk_production_session_leader FOREIGN KEY (leader_user_id) REFERENCES users (id),
    CONSTRAINT fk_production_session_material FOREIGN KEY (material_user_id) REFERENCES users (id),
    CONSTRAINT fk_production_session_technician FOREIGN KEY (technician_user_id) REFERENCES users (id),
    CONSTRAINT fk_production_session_ipqc FOREIGN KEY (ipqc_user_id) REFERENCES users (id),
    CONSTRAINT fk_production_session_foreman FOREIGN KEY (foreman_user_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- plan1..3 = kế hoạch giờ (FE chia đều KH ngày để điền sẵn, trưởng chuyền sửa được); sl1..3 = thực tế.
CREATE TABLE session_hour
(
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    session_id        BIGINT       NOT NULL,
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
    CONSTRAINT uk_session_hour UNIQUE (session_id, hour_slot),
    CONSTRAINT fk_session_hour_session FOREIGN KEY (session_id) REFERENCES production_session (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;

-- Lỗi trong 1 giờ của 1 cột SL (stage_no 1..3). Số lỗi của cột = tổng qty.
-- defect_key = tên lỗi bỏ dấu + chữ thường + gộp khoảng trắng → gom "Lỗi PCBA" / "lôĩ pcba" thành 1 lỗi khi xếp Top 5.
CREATE TABLE session_hour_defect
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    hour_id     BIGINT       NOT NULL,
    stage_no    TINYINT      NOT NULL,
    defect_name VARCHAR(150) NOT NULL,
    defect_key  VARCHAR(150) NOT NULL,
    qty         INT          NOT NULL,
    PRIMARY KEY (id),
    KEY idx_session_hour_defect_key (defect_key),
    CONSTRAINT fk_session_hour_defect_hour FOREIGN KEY (hour_id) REFERENCES session_hour (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
