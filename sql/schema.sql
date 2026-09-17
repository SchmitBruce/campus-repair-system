-- ============================================================
-- 高校后勤报修系统 - 数据库初始化脚本
-- 数据库名: repair_system
-- MySQL 8.0+
-- ============================================================

CREATE DATABASE IF NOT EXISTS repair_system 
    DEFAULT CHARACTER SET utf8mb4 
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE repair_system;

-- -----------------------------------------------------------
-- 1. 用户表 (sys_user)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '登录用户名',
    password VARCHAR(100) NOT NULL COMMENT 'BCrypt加密密码',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
    gender TINYINT DEFAULT 0 COMMENT '性别 0-未知 1-男 2-女',
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT' COMMENT '角色 ADMIN/OPERATOR/WORKER/STUDENT',
    status TINYINT DEFAULT 1 COMMENT '状态 0-禁用 1-正常',
    last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    INDEX idx_role_status (role, status),
    INDEX idx_username (username)
) ENGINE=InnoDB COMMENT='用户表';

-- 默认管理员账号 (密码 admin123 BCrypt hash)
INSERT INTO sys_user (id, username, password, real_name, role) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsMlEZ3yOEBMGjOGVX4KS', '系统管理员', 'ADMIN');

-- -----------------------------------------------------------
-- 2. 楼栋表 (building)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS building;
CREATE TABLE building (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '楼栋名称',
    address VARCHAR(200) DEFAULT NULL COMMENT '地址描述',
    floors INT DEFAULT 1 COMMENT '总楼层数',
    type VARCHAR(50) DEFAULT 'DORM' COMMENT '类型 DORMITORY宿舍/CANTEEN食堂/CLASSROOM教室/OFFICE办公室/OTHER其他',
    contact VARCHAR(50) DEFAULT NULL COMMENT '负责人联系电话',
    manager_id BIGINT DEFAULT NULL COMMENT '负责管理员ID',
    status TINYINT DEFAULT 1 COMMENT '状态 0-停用 1-正常',
    sort_order INT DEFAULT 0 COMMENT '排序权重',
    remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_type_status (type, status)
) ENGINE=InnoDB COMMENT='楼栋信息表';

-- -----------------------------------------------------------
-- 3. 房间表 (room)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS room;
CREATE TABLE room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    building_id BIGINT NOT NULL COMMENT '所属楼栋ID',
    floor_num INT NOT NULL COMMENT '楼层号',
    room_no VARCHAR(50) NOT NULL COMMENT '房间号',
    room_type VARCHAR(50) DEFAULT 'NORMAL' COMMENT '房间类型 NORMAL普通/EXPERIMENT实验室/SERVER机房/GYM健身房',
    area DECIMAL(10,2) DEFAULT NULL COMMENT '面积(平方米)',
    capacity INT DEFAULT NULL COMMENT '容纳人数',
    description TEXT DEFAULT NULL COMMENT '房间描述',
    status TINYINT DEFAULT 1 COMMENT '状态 0-停用 1-正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    FOREIGN KEY (building_id) REFERENCES building(id),
    UNIQUE KEY uk_building_room (building_id, floor_num, room_no)
) ENGINE=InnoDB COMMENT='房间信息表';

-- -----------------------------------------------------------
-- 4. 维修类型表 (repair_category)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS repair_category;
CREATE TABLE repair_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_id BIGINT DEFAULT 0 COMMENT '父级分类ID，0表示一级分类',
    name VARCHAR(50) NOT NULL COMMENT '分类名称',
    icon VARCHAR(100) DEFAULT NULL COMMENT '图标标识',
    sort_order INT DEFAULT 0 COMMENT '排序',
    remark VARCHAR(200) DEFAULT NULL COMMENT '说明',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB COMMENT='维修分类表';

-- 初始分类数据
INSERT INTO repair_category (name, sort_order) VALUES
('水电维修', 1), ('家具家电', 2), ('网络设施', 3), ('建筑维护', 4), ('消防安全', 5);

-- -----------------------------------------------------------
-- 5. 报修工单表 (repair_order) — 核心表
-- -----------------------------------------------------------
DROP TABLE IF EXISTS repair_order;
CREATE TABLE repair_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    order_no VARCHAR(30) NOT NULL UNIQUE COMMENT '工单号 RP202609170001',
    title VARCHAR(200) NOT NULL COMMENT '报修标题',
    description TEXT NOT NULL COMMENT '详细描述',
    
    -- 关联关系
    user_id BIGINT NOT NULL COMMENT '报修人ID',
    category_id BIGINT DEFAULT NULL COMMENT '维修分类ID',
    
    -- 位置信息
    building_id BIGINT DEFAULT NULL COMMENT '所在楼栋ID',
    room_id BIGINT DEFAULT NULL COMMENT '所在房间ID',
    location_detail VARCHAR(200) DEFAULT NULL COMMENT '详细位置描述',
    
    -- AI分析结果
    ai_category VARCHAR(50) DEFAULT NULL COMMENT 'AI自动分类',
    ai_confidence DECIMAL(5,2) DEFAULT NULL COMMENT 'AI置信度 0-1.0',
    priority_level TINYINT DEFAULT 1 COMMENT '优先级 1-普通 2-紧急 3-特急',
    ai_keywords JSON DEFAULT NULL COMMENT 'AI提取关键词',
    
    -- 图片附件
    images JSON DEFAULT NULL COMMENT '上报图片URL列表',
    
    -- 调度信息
    worker_id BIGINT DEFAULT NULL COMMENT '被指派维修人员ID',
    dispatch_method VARCHAR(20) DEFAULT 'MANUAL' COMMENT '分配方式 MANUAL人工/AUTO智能/AI_RECOMMENDED推荐',
    dispatch_remark VARCHAR(200) DEFAULT NULL COMMENT '派单备注',
    
    -- 状态流转
    status TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0-待受理 1-已受理 2-处理中 3-已完成 4-已评价 5-已取消',
    
    -- 时间线
    accept_time DATETIME DEFAULT NULL COMMENT '受理时间',
    start_time DATETIME DEFAULT NULL COMMENT '开始处理时间',
    complete_time DATETIME DEFAULT NULL COMMENT '完成时间',
    deadline DATETIME DEFAULT NULL COMMENT '期望完成时间',
    
    -- 评价
    evaluation_score TINYINT DEFAULT NULL COMMENT '评分 1-5星',
    evaluation_comment VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    evaluate_time DATETIME DEFAULT NULL COMMENT '评价时间',
    
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (category_id) REFERENCES repair_category(id),
    FOREIGN KEY (building_id) REFERENCES building(id),
    FOREIGN KEY (worker_id) REFERENCES sys_user(id),
    
    INDEX idx_user_status (user_id, status),
    INDEX idx_worker_status (worker_id, status),
    INDEX idx_priority_status (priority_level, status),
    INDEX idx_create_time (create_time DESC)
) ENGINE=InnoDB COMMENT='报修工单表';

-- -----------------------------------------------------------
-- 6. 处理记录表 (repair_log)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS repair_log;
CREATE TABLE repair_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    order_id BIGINT NOT NULL COMMENT '关联工单ID',
    operator_id BIGINT NOT NULL COMMENT '操作人ID',
    action VARCHAR(50) NOT NULL COMMENT '动作 STATUS_CHANGE/COMMENT/IMAGE_UPLOAD/DISPATCH/REASSIGN',
    old_value VARCHAR(500) DEFAULT NULL COMMENT '变更前值',
    new_value VARCHAR(500) DEFAULT NULL COMMENT '变更后值',
    remark VARCHAR(500) DEFAULT NULL COMMENT '操作备注',
    images JSON DEFAULT NULL COMMENT '附带图片',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (operator_id) REFERENCES sys_user(id),
    INDEX idx_order_id (order_id)
) ENGINE=InnoDB COMMENT='工单处理日志表';

-- -----------------------------------------------------------
-- 7. 通知消息表 (notification)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS notification;
CREATE TABLE notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '接收人ID',
    type VARCHAR(20) NOT NULL COMMENT '类型 ORDER_CREATED/ORDER_ASSIGNED/STATUS_CHANGED/EVALUATION',
    title VARCHAR(100) NOT NULL COMMENT '通知标题',
    content TEXT DEFAULT NULL COMMENT '通知内容',
    is_read TINYINT DEFAULT 0 COMMENT '是否已读 0-未读 1-已读',
    related_order_id BIGINT DEFAULT NULL COMMENT '关联工单ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    INDEX idx_user_unread (user_id, is_read)
) ENGINE=InnoDB COMMENT='通知消息表';

-- -----------------------------------------------------------
-- 8. 系统配置表 (sys_config)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS sys_config;
CREATE TABLE sys_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_key VARCHAR(100) NOT NULL UNIQUE COMMENT '配置键',
    config_value VARCHAR(500) DEFAULT NULL COMMENT '配置值',
    config_desc VARCHAR(200) DEFAULT NULL COMMENT '说明',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB COMMENT='系统配置表';

