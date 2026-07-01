SET NAMES utf8mb4;

-- 银行开户：根据基本户/一般户动态校验材料。
-- 基本户：法人身份证、公司章程（电子版）、营业执照正副本原件、公章、印鉴、委托书。
-- 一般户：在基本户基础上额外提交基本户开户许可证。

UPDATE park_entry_material
SET material_name = '公司章程（电子版）',
    update_time = NOW()
WHERE step_code = 'bank_account'
  AND material_name = '公司章程';

INSERT INTO park_entry_material
    (order_id, step_code, material_code, material_name, required_flag, audit_status, create_by, remark, create_time)
SELECT o.id,
       'bank_account',
       'bank_account_7',
       '基本户开户许可证',
       '0',
       'pending',
       'system',
       '一般户额外必传',
       NOW()
FROM park_entry_order o
WHERE NOT EXISTS (
    SELECT 1
    FROM park_entry_material m
    WHERE m.order_id = o.id
      AND m.step_code = 'bank_account'
      AND m.material_name = '基本户开户许可证'
);

UPDATE park_entry_material
SET required_flag = '0',
    remark = '一般户额外必传',
    update_time = NOW()
WHERE step_code = 'bank_account'
  AND material_name = '基本户开户许可证';

UPDATE park_entry_step
SET deadline_time = CASE
    WHEN form_json LIKE '%"bankAccountType":"general"%'
      OR form_json LIKE '%一般户%'
    THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 3 DAY)
    ELSE DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 7 DAY)
END
WHERE step_code = 'bank_account'
  AND status <> 'completed';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'bank_account'
SET o.deadline_time = s.deadline_time
WHERE o.current_step = 'bank_account'
  AND o.status <> 'completed';
