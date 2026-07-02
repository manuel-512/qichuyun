SET NAMES utf8mb4;

-- 电力开户：补齐材料清单，并将未完成节点时限调整为上一流程完成后 3 天。

INSERT INTO park_entry_material
    (order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, create_time)
SELECT o.id,
       'power',
       'power_6',
       '法人、财务、电器三人联系电话及姓名',
       '1',
       'pending',
       'system',
       NOW()
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1
    FROM park_entry_material m
    WHERE m.order_id = o.id
      AND m.step_code = 'power'
      AND m.material_name = '法人、财务、电器三人联系电话及姓名'
);

UPDATE park_entry_material
SET required_flag = '1',
    update_time = NOW()
WHERE step_code = 'power'
  AND material_name IN (
      '法人身份证复印件',
      '经办人身份证原件',
      '公章',
      '营业执照复印件',
      '购房买卖合同',
      '法人、财务、电器三人联系电话及姓名',
      '企业开票信息',
      '委托书'
  );

UPDATE park_entry_step
SET deadline_time = DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 3 DAY)
WHERE step_code = 'power'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'power'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'power'
  AND o.status <> 'completed';
