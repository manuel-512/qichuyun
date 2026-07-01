-- =============================================
-- 成交档案流程优化：签约改上传、银行开户小流程、银行放款节点、重复材料沿用
-- 编码要求：执行本脚本时必须使用 UTF-8/utf8mb4，避免中文乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

SET @hasLoanDisbursementAmount := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'loan_disbursement_amount'
);
SET @addLoanDisbursementAmountSql := IF(
  @hasLoanDisbursementAmount = 0,
  'ALTER TABLE park_entry_order ADD COLUMN loan_disbursement_amount decimal(14,2) DEFAULT NULL COMMENT ''放款金额'' AFTER loan_amount',
  'SELECT 1'
);
PREPARE addLoanDisbursementAmountStmt FROM @addLoanDisbursementAmountSql;
EXECUTE addLoanDisbursementAmountStmt;
DEALLOCATE PREPARE addLoanDisbursementAmountStmt;

UPDATE park_entry_step SET step_sort = 9 WHERE step_code = 'archive';
UPDATE park_entry_step SET step_sort = 8 WHERE step_code = 'power';

INSERT INTO park_entry_step
  (order_id, step_code, step_name, step_sort, status, create_time, update_time)
SELECT o.id, 'bank_loan', '银行放款', 7, 'pending', NOW(), NOW()
FROM park_entry_order o
WHERE NOT EXISTS (
  SELECT 1 FROM park_entry_step s WHERE s.order_id = o.id AND s.step_code = 'bank_loan'
);

UPDATE park_entry_step
SET step_name = '银行放款', step_sort = 7
WHERE step_code = 'bank_loan';

INSERT INTO park_entry_material
  (order_id, step_code, material_code, material_name, required_flag, audit_status, create_time, update_time)
SELECT o.id, 'contract', 'contract_1', '入园合同', '1', 'pending', NOW(), NOW()
FROM park_entry_order o
WHERE NOT EXISTS (
  SELECT 1 FROM park_entry_material m
  WHERE m.order_id = o.id AND m.step_code = 'contract' AND m.material_name = '入园合同'
);

INSERT INTO park_entry_material
  (order_id, step_code, material_code, material_name, required_flag, audit_status, create_time, update_time)
SELECT o.id, 'contract', 'contract_2', '商品房买卖合同', '1', 'pending', NOW(), NOW()
FROM park_entry_order o
WHERE NOT EXISTS (
  SELECT 1 FROM park_entry_material m
  WHERE m.order_id = o.id AND m.step_code = 'contract' AND m.material_name = '商品房买卖合同'
);

UPDATE park_entry_material
SET required_flag = '0'
WHERE step_code = 'bank_account' AND material_name = '基本户开户许可证';
