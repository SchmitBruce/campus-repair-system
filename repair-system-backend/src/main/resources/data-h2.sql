-- ============================================================
-- 高校后勤报修系统 - H2 初始数据脚本（幂等，重复启动不会冲突）
-- ============================================================

-- 默认管理员账号 (admin / admin123)
INSERT INTO sys_user (username, password, real_name, role)
SELECT 'admin', '$2a$10$kMfMtBR7SvHYnfOGc..gEuRkGhZMoXoCGi03gNcHVNuN6KZ0nFzVu', '系统管理员', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'admin');

-- 初始维修分类
INSERT INTO repair_category (name, sort_order)
SELECT '水电维修', 1 WHERE NOT EXISTS (SELECT 1 FROM repair_category WHERE name = '水电维修');

INSERT INTO repair_category (name, sort_order)
SELECT '家具家电', 2 WHERE NOT EXISTS (SELECT 1 FROM repair_category WHERE name = '家具家电');

INSERT INTO repair_category (name, sort_order)
SELECT '网络设施', 3 WHERE NOT EXISTS (SELECT 1 FROM repair_category WHERE name = '网络设施');

INSERT INTO repair_category (name, sort_order)
SELECT '建筑维护', 4 WHERE NOT EXISTS (SELECT 1 FROM repair_category WHERE name = '建筑维护');

INSERT INTO repair_category (name, sort_order)
SELECT '消防安全', 5 WHERE NOT EXISTS (SELECT 1 FROM repair_category WHERE name = '消防安全');
