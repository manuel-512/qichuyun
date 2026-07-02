-- 入园流程：工商注册材料与前置审核确认升级
-- 注意：执行时请使用 utf8mb4，避免中文乱码。
SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

-- 统一材料名称和编码。
UPDATE park_entry_material
SET material_name = '市场主体自主申报名称信用承诺书'
WHERE step_code = 'registration'
  AND material_name IN ('市场主题自主申报名称信用承诺书', '市场主体自主申报名称信用承诺书');

UPDATE park_entry_material
SET material_name = '住所（经营场所）信息申报表'
WHERE step_code = 'registration'
  AND material_name IN ('住所/经营场所信息申报表', '住所（经营场所）信息申报表');

UPDATE park_entry_material
SET material_code = CASE material_name
    WHEN '新企业注册信息表' THEN 'registration_1'
    WHEN '股东身份证照片原图' THEN 'registration_2'
    WHEN '市场主体自主申报名称信用承诺书' THEN 'registration_3'
    WHEN '住所（经营场所）信息申报表' THEN 'registration_4'
    WHEN '房屋无偿使用证明' THEN 'registration_5'
    ELSE material_code
END
WHERE step_code = 'registration';

-- 工商注册现在只提交这五项，移除旧版材料项。
DELETE FROM park_entry_material
WHERE step_code = 'registration'
  AND material_name NOT IN ('新企业注册信息表', '股东身份证照片原图', '市场主体自主申报名称信用承诺书', '住所（经营场所）信息申报表', '房屋无偿使用证明');

-- 为历史单据补齐缺失材料。
INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'registration', 'registration_1', '新企业注册信息表', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'registration' AND m.material_name = '新企业注册信息表'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'registration', 'registration_2', '股东身份证照片原图', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'registration' AND m.material_name = '股东身份证照片原图'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'registration', 'registration_3', '市场主体自主申报名称信用承诺书', '1', 'pending', 'admin', NOW(), '', NOW(), '企业名称预审核出现相似名称时用到'
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'registration' AND m.material_name = '市场主体自主申报名称信用承诺书'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'registration', 'registration_4', '住所（经营场所）信息申报表', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'registration' AND m.material_name = '住所（经营场所）信息申报表'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'registration', 'registration_5', '房屋无偿使用证明', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'registration' AND m.material_name = '房屋无偿使用证明'
);

-- 已进入工商注册但未完成的单据，截止时间按该节点开始时间后 7 天计算。
UPDATE park_entry_step
SET deadline_time = DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 7 DAY)
WHERE step_code = 'registration'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'registration'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'registration'
  AND o.status <> 'completed';
