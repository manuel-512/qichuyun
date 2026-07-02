-- 入园流程：意向确认升级为意向金缴纳
-- 注意：执行时请使用 utf8mb4，避免中文乱码。
SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

UPDATE park_entry_step
SET step_name = '意向金缴纳'
WHERE step_code = 'intention';

-- 首节点当天 23:59:59 截止；仅调整还未完成的意向金缴纳节点和当前停留在首节点的主单。
UPDATE park_entry_step
SET deadline_time = CONCAT(DATE(COALESCE(start_time, create_time, NOW())), ' 23:59:59')
WHERE step_code = 'intention'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'intention'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'intention'
  AND o.status <> 'completed';

-- 旧版把明细单放在准入材料中；迁移到首节点并统一名称为《签约明细单》。
UPDATE park_entry_material
SET step_code = 'intention',
    material_code = 'intention_1',
    material_name = '签约明细单'
WHERE step_code = 'access'
  AND material_name IN ('登约明细单', '签约明细单');

-- 如果历史单据没有首节点材料，则补齐一条待上传的《签约明细单》。
INSERT INTO park_entry_material
(order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time, update_by, update_time, remark)
SELECT o.id, 'intention', 'intention_1', '签约明细单', '1', 'pending', 'admin', NOW(), '', NOW(), NULL
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1
    FROM park_entry_material m
    WHERE m.order_id = o.id
      AND m.step_code = 'intention'
      AND m.material_name = '签约明细单'
);
