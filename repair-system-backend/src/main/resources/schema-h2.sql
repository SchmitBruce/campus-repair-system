-- ============================================================
-- 高校后勤报修系统 - H2 内嵌数据库建表脚本 (MySQL 兼容模式)
-- 启动后端时自动执行，已存在的表和数据会被保留
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    phone VARCHAR(20) DEFAULT NULL,
    email VARCHAR(100) DEFAULT NULL,
    avatar VARCHAR(500) DEFAULT NULL,
    gender TINYINT DEFAULT 0,
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    status TINYINT DEFAULT 1,
    last_login_time DATETIME DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_user_role_status ON sys_user (role, status);
CREATE INDEX IF NOT EXISTS idx_user_username ON sys_user (username);

CREATE TABLE IF NOT EXISTS building (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(200) DEFAULT NULL,
    floors INT DEFAULT 1,
    type VARCHAR(50) DEFAULT 'DORM',
    contact VARCHAR(50) DEFAULT NULL,
    manager_id BIGINT DEFAULT NULL,
    status TINYINT DEFAULT 1,
    sort_order INT DEFAULT 0,
    remark VARCHAR(500) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_building_type_status ON building (type, status);

CREATE TABLE IF NOT EXISTS room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    building_id BIGINT NOT NULL,
    floor_num INT NOT NULL,
    room_no VARCHAR(50) NOT NULL,
    room_type VARCHAR(50) DEFAULT 'NORMAL',
    area DECIMAL(10,2) DEFAULT NULL,
    capacity INT DEFAULT NULL,
    description TEXT DEFAULT NULL,
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (building_id) REFERENCES building(id),
    CONSTRAINT uk_building_room UNIQUE (building_id, floor_num, room_no)
);

CREATE TABLE IF NOT EXISTS repair_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT DEFAULT 0,
    name VARCHAR(50) NOT NULL,
    icon VARCHAR(100) DEFAULT NULL,
    sort_order INT DEFAULT 0,
    remark VARCHAR(200) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_category_parent_id ON repair_category (parent_id);

CREATE TABLE IF NOT EXISTS repair_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(30) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    user_id BIGINT NOT NULL,
    category_id BIGINT DEFAULT NULL,
    building_id BIGINT DEFAULT NULL,
    room_id BIGINT DEFAULT NULL,
    location_detail VARCHAR(200) DEFAULT NULL,
    ai_category VARCHAR(50) DEFAULT NULL,
    ai_confidence DECIMAL(5,2) DEFAULT NULL,
    priority_level TINYINT DEFAULT 1,
    ai_keywords TEXT DEFAULT NULL,
    images TEXT DEFAULT NULL,
    worker_id BIGINT DEFAULT NULL,
    dispatch_method VARCHAR(20) DEFAULT 'MANUAL',
    dispatch_remark VARCHAR(200) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 0,
    accept_time DATETIME DEFAULT NULL,
    start_time DATETIME DEFAULT NULL,
    complete_time DATETIME DEFAULT NULL,
    deadline DATETIME DEFAULT NULL,
    evaluation_score TINYINT DEFAULT NULL,
    evaluation_comment VARCHAR(500) DEFAULT NULL,
    evaluate_time DATETIME DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (category_id) REFERENCES repair_category(id),
    FOREIGN KEY (building_id) REFERENCES building(id),
    FOREIGN KEY (worker_id) REFERENCES sys_user(id)
);
CREATE INDEX IF NOT EXISTS idx_order_user_status ON repair_order (user_id, status);
CREATE INDEX IF NOT EXISTS idx_order_worker_status ON repair_order (worker_id, status);
CREATE INDEX IF NOT EXISTS idx_order_priority_status ON repair_order (priority_level, status);
CREATE INDEX IF NOT EXISTS idx_order_create_time ON repair_order (create_time);

CREATE TABLE IF NOT EXISTS repair_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    old_value VARCHAR(500) DEFAULT NULL,
    new_value VARCHAR(500) DEFAULT NULL,
    remark VARCHAR(500) DEFAULT NULL,
    images TEXT DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (operator_id) REFERENCES sys_user(id)
);
CREATE INDEX IF NOT EXISTS idx_log_order_id ON repair_log (order_id);

CREATE TABLE IF NOT EXISTS notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    content TEXT DEFAULT NULL,
    is_read TINYINT DEFAULT 0,
    related_order_id BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);
CREATE INDEX IF NOT EXISTS idx_notification_user_unread ON notification (user_id, is_read);

CREATE TABLE IF NOT EXISTS sys_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value VARCHAR(500) DEFAULT NULL,
    config_desc VARCHAR(200) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
);
