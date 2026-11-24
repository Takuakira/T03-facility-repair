-- Select the empty project database before running this script.
CREATE TABLE sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(32) NOT NULL,
    password_hash VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    role VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_role_enabled (role, enabled),
    CONSTRAINT ck_user_role CHECK (role IN ('REQUESTER', 'DISPATCHER', 'TECHNICIAN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE facility_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(60) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE facility (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(80) NOT NULL,
    location VARCHAR(120) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_facility_code (code),
    KEY idx_facility_category_enabled (category_id, enabled),
    CONSTRAINT fk_facility_category FOREIGN KEY (category_id) REFERENCES facility_category (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE work_order (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    reporter_id BIGINT NOT NULL,
    facility_id BIGINT NOT NULL,
    assignee_id BIGINT NULL,
    title VARCHAR(100) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    repair_round INT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    closed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_reporter_request (reporter_id, request_id),
    KEY idx_order_reporter_status_created (reporter_id, status, created_at),
    KEY idx_order_assignee_status_created (assignee_id, status, created_at),
    KEY idx_order_status_created (status, created_at),
    KEY idx_order_created (created_at),
    KEY idx_order_closed (closed_at),
    KEY idx_order_facility (facility_id),
    CONSTRAINT fk_order_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
    CONSTRAINT fk_order_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id),
    CONSTRAINT fk_order_facility FOREIGN KEY (facility_id) REFERENCES facility (id),
    CONSTRAINT ck_order_status CHECK (status IN (
        'PENDING_ASSIGNMENT', 'ASSIGNED', 'REPAIRING', 'PENDING_ACCEPTANCE',
        'REWORK_REQUIRED', 'ACCEPTED', 'CLOSED'
    )),
    CONSTRAINT ck_order_assignment CHECK ((status = 'PENDING_ASSIGNMENT') = (assignee_id IS NULL)),
    CONSTRAINT ck_order_round CHECK (
        (status IN ('PENDING_ASSIGNMENT', 'ASSIGNED') AND repair_round = 0)
        OR (status NOT IN ('PENDING_ASSIGNMENT', 'ASSIGNED') AND repair_round > 0)
    ),
    CONSTRAINT ck_order_closed CHECK ((status = 'CLOSED') = (closed_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE repair_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    technician_id BIGINT NOT NULL,
    round_no INT NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    finished_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_repair_order_round (work_order_id, round_no),
    KEY idx_repair_technician (technician_id),
    CONSTRAINT fk_repair_order FOREIGN KEY (work_order_id) REFERENCES work_order (id),
    CONSTRAINT fk_repair_technician FOREIGN KEY (technician_id) REFERENCES sys_user (id),
    CONSTRAINT ck_repair_round CHECK (round_no > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE work_order_status_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    from_status VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NULL,
    to_status VARCHAR(24) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    note VARCHAR(500) NOT NULL,
    changed_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_log_order_time (work_order_id, changed_at, id),
    KEY idx_log_status_time_order (to_status, changed_at, work_order_id),
    KEY idx_log_operator (operator_id),
    CONSTRAINT fk_log_order FOREIGN KEY (work_order_id) REFERENCES work_order (id),
    CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
