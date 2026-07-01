-- 工资、客户管理菜单与 APP 下载入口第一阶段菜单调整
-- 说明：
-- 1. 成交档案从一级菜单移动到客户管理下。
-- 2. 客户档案对所有用户隐藏，但保留菜单与权限数据，便于回滚。
-- 3. 工资管理隐藏考勤表导入入口，工资计算改以考勤统计月报为准。

UPDATE sys_menu
SET parent_id = 2107,
    order_num = 8,
    path = 'dealArchive',
    update_time = NOW()
WHERE menu_id = 3127
  AND menu_name = '成交档案';

UPDATE sys_menu
SET visible = '1',
    update_time = NOW()
WHERE menu_id = 2121
  AND menu_name = '客户档案';

UPDATE sys_menu
SET visible = '1',
    update_time = NOW()
WHERE menu_id = 2130
  AND menu_name = '考勤表导入';
