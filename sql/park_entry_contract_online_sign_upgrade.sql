-- 入园流程：签约节点改为站内签署，不再上传合同材料
-- 注意：执行时请使用 utf8mb4，避免中文乱码。
SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

UPDATE park_entry_step
SET step_name = '签约'
WHERE step_code = 'contract';

-- 签约改为站内签署《入园合同》《商品房买卖合同》，不再通过材料上传完成。
DELETE FROM park_entry_material
WHERE step_code = 'contract';

-- 已进入签约但未完成的单据，截止时间按该节点开始时间后 7 天计算。
UPDATE park_entry_step
SET deadline_time = DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 7 DAY)
WHERE step_code = 'contract'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'contract'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'contract'
  AND o.status <> 'completed';
