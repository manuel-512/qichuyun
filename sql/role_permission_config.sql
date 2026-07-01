-- =============================================
-- 客户管理模块 - 角色和权限配置
-- =============================================

-- =============================================
-- 第一部分：补充缺失的菜单权限
-- =============================================

-- 客户导入权限（假设客户信息菜单ID为2101）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2107, '客户信息导入', 2101, 6, '#', '', 1, 0, 'F', '0', '0', 'system:customer:import', '#', 'admin', sysdate(), '', NULL, '');

-- 跟进记录菜单（假设父菜单ID为2100）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2110, '跟进记录', 2100, 2, 'follow', 'customer/follow/index', 1, 0, 'C', '0', '0', 'system:follow:list', 'edit', 'admin', sysdate(), '', NULL, '跟进记录菜单');

-- 跟进记录按钮权限
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2111, '跟进记录查询', 2110, 1, '#', '', 1, 0, 'F', '0', '0', 'system:follow:query', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2112, '跟进记录新增', 2110, 2, '#', '', 1, 0, 'F', '0', '0', 'system:follow:add', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2113, '跟进记录修改', 2110, 3, '#', '', 1, 0, 'F', '0', '0', 'system:follow:edit', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2114, '跟进记录删除', 2110, 4, '#', '', 1, 0, 'F', '0', '0', 'system:follow:remove', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2115, '跟进记录导出', 2110, 5, '#', '', 1, 0, 'F', '0', '0', 'system:follow:export', '#', 'admin', sysdate(), '', NULL, '');

-- 公海池菜单
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2120, '公海池', 2100, 3, 'pool', 'customer/pool/index', 1, 0, 'C', '0', '0', 'system:customer:list', 'star', 'admin', sysdate(), '', NULL, '公海池菜单');

-- 客户档案菜单
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2130, '客户档案', 2100, 4, 'archive', 'customer/file/index', 1, 0, 'C', '0', '0', 'system:archive:list', 'documentation', 'admin', sysdate(), '', NULL, '客户档案菜单');

-- 客户档案按钮权限
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2131, '档案查询', 2130, 1, '#', '', 1, 0, 'F', '0', '0', 'system:archive:query', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2132, '档案新增', 2130, 2, '#', '', 1, 0, 'F', '0', '0', 'system:archive:add', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2133, '档案修改', 2130, 3, '#', '', 1, 0, 'F', '0', '0', 'system:archive:edit', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2134, '档案删除', 2130, 4, '#', '', 1, 0, 'F', '0', '0', 'system:archive:remove', '#', 'admin', sysdate(), '', NULL, '');

-- =============================================
-- 第二部分：创建角色定义
-- =============================================

-- 销售人员角色（只能看到自己的客户）
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
VALUES (100, '销售人员', 'sales_staff', 3, '2', 1, 1, '0', '0', 'admin', sysdate(), '', NULL, '销售人员角色，只能查看和管理自己的客户');

-- 销售主管角色（可以看到所有客户）
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
VALUES (101, '销售主管', 'sales_supervisor', 2, '1', 1, 1, '0', '0', 'admin', sysdate(), '', NULL, '销售主管角色，可以查看所有客户数据');

-- 总经理角色（可以看到所有客户）
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
VALUES (102, '总经理', 'general_manager', 1, '1', 1, 1, '0', '0', 'admin', sysdate(), '', NULL, '总经理角色，可以查看所有客户数据和统计报表');

-- =============================================
-- 第三部分：配置角色和菜单权限的映射关系
-- =============================================

-- 销售人员角色权限配置（role_id=100）
-- 客户管理目录
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2100);

-- 客户信息菜单及其所有按钮权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2101);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2102); -- 查询
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2103); -- 新增
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2104); -- 修改
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2105); -- 删除
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2106); -- 导出
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2107); -- 导入

-- 跟进记录菜单及其所有按钮权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2110);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2111); -- 查询
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2112); -- 新增
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2113); -- 修改
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2114); -- 删除
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2115); -- 导出

-- 公海池菜单
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2120);

-- 客户档案菜单（只有查询权限）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2130);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (100, 2131); -- 查询

-- 销售主管角色权限配置（role_id=101）
-- 继承销售人员的所有权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2100);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2101);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2102);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2103);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2104);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2105);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2106);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2107);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2110);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2111);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2112);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2113);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2114);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2115);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2120);

-- 客户档案的完整权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2130);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2131); -- 查询
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2132); -- 新增
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2133); -- 修改
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (101, 2134); -- 删除

-- 总经理角色权限配置（role_id=102）
-- 继承销售主管的所有权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2100);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2101);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2102);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2103);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2104);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2105);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2106);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2107);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2110);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2111);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2112);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2113);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2114);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2115);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2120);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2130);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2131);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2132);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2133);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (102, 2134);

-- =============================================
-- 使用说明
-- =============================================
-- 1. 执行此SQL前，请先确认菜单ID（2100-2134）是否与实际数据库中的ID一致
-- 2. 如果菜单ID不一致，请先查询sys_menu表获取实际的menu_id，然后替换本脚本中的ID
-- 3. 角色ID（100-102）也需要确认是否与现有角色冲突，如有冲突请调整
-- 4. 数据权限说明：
--    - data_scope='1': 全部数据权限（销售主管、总经理）
--    - data_scope='2': 自定义数据权限（销售人员，通过代码控制只能看自己的数据）
-- 5. 角色权限说明：
--    - 销售人员：只能查看和管理自己的客户，客户档案只有查询权限
--    - 销售主管：可以查看所有客户，客户档案有完整权限
--    - 总经理：可以查看所有客户和统计数据，客户档案有完整权限
--    - 管理员：拥有所有权限，包括强制分配客户的特殊权限
-- 6. 执行顺序：
--    - 第一部分：补充缺失的菜单权限
--    - 第二部分：创建角色定义
--    - 第三部分：配置角色和菜单权限的映射关系
-- 7. 验证方法：
--    - 创建测试用户并分配不同角色
--    - 登录系统验证菜单显示和数据权限是否正确
--    - 测试各个功能按钮是否按预期显示和工作
