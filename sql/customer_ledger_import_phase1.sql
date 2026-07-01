-- =============================================
-- 客情台账导入阶段1：客户字段无损承接能力
-- 目的：先让 customer_info 可以保存 Excel 原文、解析区间、租金口径和台账四态。
-- 执行前建议备份数据库。
-- =============================================

SET @db_name = DATABASE();

DROP PROCEDURE IF EXISTS add_customer_info_column;
DROP PROCEDURE IF EXISTS add_customer_info_index;

DELIMITER //

CREATE PROCEDURE add_customer_info_column(
    IN p_column_name varchar(64),
    IN p_column_definition text,
    IN p_after_column varchar(64)
)
BEGIN
    IF (
        SELECT COUNT(*)
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'customer_info'
          AND COLUMN_NAME = p_column_name
    ) = 0 THEN
        SET @alter_sql = CONCAT(
            'ALTER TABLE customer_info ADD COLUMN `',
            p_column_name,
            '` ',
            p_column_definition,
            IF(p_after_column IS NULL OR p_after_column = '', '', CONCAT(' AFTER `', p_after_column, '`'))
        );
        PREPARE stmt FROM @alter_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//

CREATE PROCEDURE add_customer_info_index(
    IN p_index_name varchar(64),
    IN p_index_definition text
)
BEGIN
    IF (
        SELECT COUNT(*)
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = @db_name
          AND TABLE_NAME = 'customer_info'
          AND INDEX_NAME = p_index_name
    ) = 0 THEN
        SET @alter_sql = CONCAT('ALTER TABLE customer_info ADD INDEX `', p_index_name, '` ', p_index_definition);
        PREPARE stmt FROM @alter_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//

DELIMITER ;

-- 多号码原文会超过 20 位，先扩容现有字段。
ALTER TABLE customer_info
    MODIFY COLUMN contact_phone varchar(255) DEFAULT NULL COMMENT '联系电话（支持多号码原文）';

CALL add_customer_info_column('visit_status', 'varchar(20) DEFAULT NULL COMMENT ''台账状态（到访/非到访/交付/签约）''', 'customer_status');
CALL add_customer_info_column('deal_resistance', 'text DEFAULT NULL COMMENT ''成交抗性''', 'pain_points');

CALL add_customer_info_column('output_value_raw', 'varchar(100) DEFAULT NULL COMMENT ''上年产值原文''', 'output_value');
CALL add_customer_info_column('output_value_min', 'decimal(14,2) DEFAULT NULL COMMENT ''上年产值最小值（万元）''', 'output_value_raw');
CALL add_customer_info_column('output_value_max', 'decimal(14,2) DEFAULT NULL COMMENT ''上年产值最大值（万元）''', 'output_value_min');
CALL add_customer_info_column('tax_revenue_raw', 'varchar(100) DEFAULT NULL COMMENT ''上年税收原文''', 'tax_revenue');
CALL add_customer_info_column('tax_revenue_min', 'decimal(14,2) DEFAULT NULL COMMENT ''上年税收最小值（万元）''', 'tax_revenue_raw');
CALL add_customer_info_column('tax_revenue_max', 'decimal(14,2) DEFAULT NULL COMMENT ''上年税收最大值（万元）''', 'tax_revenue_min');

CALL add_customer_info_column('registered_capital', 'decimal(12,2) DEFAULT NULL COMMENT ''注册金（万元）''', 'tax_revenue_max');

CALL add_customer_info_column('rent_raw', 'varchar(100) DEFAULT NULL COMMENT ''租金原文''', 'rent');
CALL add_customer_info_column('rent_min', 'decimal(14,2) DEFAULT NULL COMMENT ''租金最小值（元）''', 'rent_raw');
CALL add_customer_info_column('rent_max', 'decimal(14,2) DEFAULT NULL COMMENT ''租金最大值（元）''', 'rent_min');
CALL add_customer_info_column('rent_unit_type', 'varchar(30) DEFAULT NULL COMMENT ''租金口径：year/month/total/unit_price/floor_unit_price/unknown''', 'rent_max');
CALL add_customer_info_column('rent_period', 'varchar(30) DEFAULT NULL COMMENT ''租金周期或总租期''', 'rent_unit_type');
CALL add_customer_info_column('rent_note', 'varchar(255) DEFAULT NULL COMMENT ''租金解析备注''', 'rent_period');

CALL add_customer_info_column('area_raw', 'varchar(100) DEFAULT NULL COMMENT ''面积原文''', 'area');
CALL add_customer_info_column('area_min', 'decimal(12,2) DEFAULT NULL COMMENT ''面积最小值（平方米）''', 'area_raw');
CALL add_customer_info_column('area_max', 'decimal(12,2) DEFAULT NULL COMMENT ''面积最大值（平方米）''', 'area_min');

CALL add_customer_info_column('required_area_raw', 'varchar(100) DEFAULT NULL COMMENT ''需求面积原文''', 'required_area');
CALL add_customer_info_column('required_area_min', 'decimal(12,2) DEFAULT NULL COMMENT ''需求面积最小值（平方米）''', 'required_area_raw');
CALL add_customer_info_column('required_area_max', 'decimal(12,2) DEFAULT NULL COMMENT ''需求面积最大值（平方米）''', 'required_area_min');
CALL add_customer_info_column('required_floor', 'varchar(50) DEFAULT NULL COMMENT ''需求楼层''', 'required_area_max');
CALL add_customer_info_column('required_space_note', 'varchar(255) DEFAULT NULL COMMENT ''需求空间诉求备注''', 'required_floor');

CALL add_customer_info_column('dormitory_count', 'int DEFAULT NULL COMMENT ''宿舍数量''', 'required_layout');
CALL add_customer_info_column('dormitory_count_raw', 'varchar(50) DEFAULT NULL COMMENT ''宿舍数量原文''', 'dormitory_count');

CALL add_customer_info_index('idx_visit_status', '(visit_status)');
CALL add_customer_info_index('idx_customer_category', '(customer_category)');

DROP PROCEDURE IF EXISTS add_customer_info_column;
DROP PROCEDURE IF EXISTS add_customer_info_index;
