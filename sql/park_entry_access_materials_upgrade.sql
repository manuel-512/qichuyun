-- 入园流程：准入材料精简为三项，并将时限调整为上一流程完成后 7 天内
-- 注意：执行时请使用 utf8mb4，避免中文乱码。
SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

-- 旧名称统一为老板确认的新名称。
UPDATE park_entry_material
SET material_name = '拟入园项目基本情况表',
    material_code = 'access_1'
WHERE step_code = 'access'
  AND material_name = '入园项目基本情况表';

UPDATE park_entry_material
SET material_code = CASE material_name
    WHEN '拟入园项目基本情况表' THEN 'access_1'
    WHEN '项目入驻申请表' THEN 'access_2'
    WHEN '项目建议书制作所需数据表' THEN 'access_3'
    ELSE material_code
END
WHERE step_code = 'access';

-- 准入材料现在只提交三份，移除旧版多余材料项，避免页面继续显示旧清单。
DELETE FROM park_entry_material
WHERE step_code = 'access'
  AND material_name NOT IN ('拟入园项目基本情况表', '项目入驻申请表', '项目建议书制作所需数据表');

-- 为历史单据补齐缺失的三项准入材料。
INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'access', 'access_1', '拟入园项目基本情况表', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'access' AND m.material_name = '拟入园项目基本情况表'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'access', 'access_2', '项目入驻申请表', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'access' AND m.material_name = '项目入驻申请表'
);

INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'access', 'access_3', '项目建议书制作所需数据表', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1 FROM park_entry_material m
    WHERE m.order_id = o.id AND m.step_code = 'access' AND m.material_name = '项目建议书制作所需数据表'
);

-- 已进入准入材料但未完成的单据，截止时间按该节点开始时间后 7 天计算。
UPDATE park_entry_step
SET deadline_time = DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 7 DAY)
WHERE step_code = 'access'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'access'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'access'
  AND o.status <> 'completed';
