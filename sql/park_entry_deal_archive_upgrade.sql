-- =============================================
-- 成交档案升级：入园流程菜单改名、成交单字段重建
-- 注意：执行时请使用 utf8mb4，避免中文乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

-- 当前库仅保留测试数据，按需求可直接清理。
DELETE FROM park_entry_remind;
DELETE FROM park_entry_log;
DELETE FROM park_entry_material;
DELETE FROM park_entry_step;
DELETE FROM park_entry_order;

ALTER TABLE park_entry_order
  ADD COLUMN `factory_room_no` varchar(120) NOT NULL COMMENT '厂房/房源号' AFTER `park_name`,
  ADD COLUMN `dormitory_room_no` varchar(120) NOT NULL COMMENT '宿舍/房源号' AFTER `factory_room_no`,
  ADD COLUMN `total_house_payment` decimal(14,2) NOT NULL COMMENT '总房款' AFTER `area`,
  ADD COLUMN `first_payment_amount` decimal(14,2) NOT NULL COMMENT '首付款金额' AFTER `total_house_payment`,
  ADD COLUMN `first_payment_ratio` decimal(8,2) NOT NULL COMMENT '首付款比例' AFTER `first_payment_amount`,
  ADD COLUMN `loan_amount` decimal(14,2) NOT NULL COMMENT '贷款金额' AFTER `first_payment_ratio`,
  ADD COLUMN `annual_interest_rate` decimal(8,4) NOT NULL COMMENT '年利率' AFTER `loan_amount`,
  ADD COLUMN `bank_name` varchar(120) NOT NULL COMMENT '银行' AFTER `annual_interest_rate`;

ALTER TABLE park_entry_order DROP INDEX idx_owner_id;

ALTER TABLE park_entry_order
  DROP COLUMN `project_name`,
  DROP COLUMN `contact_person`,
  DROP COLUMN `building_name`,
  DROP COLUMN `room_no`,
  DROP COLUMN `owner_id`,
  DROP COLUMN `owner_name`;

ALTER TABLE park_entry_order
  ADD KEY `idx_factory_room_no` (`factory_room_no`),
  ADD KEY `idx_dormitory_room_no` (`dormitory_room_no`);

UPDATE sys_menu
SET menu_name = '成交档案',
    remark = '成交档案工作台',
    update_time = NOW()
WHERE perms = 'system:parkEntry:list' OR menu_name = '入园流程';

UPDATE sys_menu
SET menu_name = REPLACE(menu_name, '入园流程', '成交档案'),
    update_time = NOW()
WHERE perms LIKE 'system:parkEntry:%';

UPDATE sys_menu
SET menu_name = CASE perms
    WHEN 'system:parkEntry:step' THEN '成交节点办理'
    ELSE menu_name
END,
update_time = NOW()
WHERE perms IN ('system:parkEntry:step');

DELETE rm
FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE m.perms IN ('system:parkEntry:audit', 'system:parkEntry:archive');

DELETE FROM sys_menu WHERE perms IN ('system:parkEntry:audit', 'system:parkEntry:archive');
