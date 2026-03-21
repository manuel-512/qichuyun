-- =============================================
-- 运营管理菜单初始化脚本（2.2）
-- 执行库：ry-vue
-- =============================================

START TRANSACTION;

-- 1) 根菜单：运营管理
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2200, '运营管理', 0, 5, 'operation', NULL, '', '', 1, 0, 'M', '0', '0', '', 'chart', 'admin', NOW(), '', NULL, '运营管理根菜单'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2200 OR path = 'operation');

-- 2) 子菜单
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2201, '运营驾驶舱', 2200, 1, 'dashboard', 'operation/dashboard/index', '', '', 1, 0, 'C', '0', '0', 'operation:dashboard:list', 'dashboard', 'admin', NOW(), '', NULL, '运营总览看板'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2201);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2202, '渠道账号管理', 2200, 2, 'account', 'operation/account/index', '', '', 1, 0, 'C', '0', '0', 'operation:account:list', 'peoples', 'admin', NOW(), '', NULL, '渠道账号授权管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2202);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2203, '内容数据中心', 2200, 3, 'content', 'operation/content/index', '', '', 1, 0, 'C', '0', '0', 'operation:content:list', 'form', 'admin', NOW(), '', NULL, '内容数据中心'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2203);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2204, '评论与私信池', 2200, 4, 'comment', 'operation/comment/index', '', '', 1, 0, 'C', '0', '0', 'operation:comment:list', 'message', 'admin', NOW(), '', NULL, '评论私信池'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2204);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2205, 'AI意向线索', 2200, 5, 'lead', 'operation/lead/index', '', '', 1, 0, 'C', '0', '0', 'operation:lead:list', 'edit', 'admin', NOW(), '', NULL, 'AI意向线索'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2205);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2206, '企业画像补全', 2200, 6, 'profile', 'operation/profile/index', '', '', 1, 0, 'C', '0', '0', 'operation:profile:list', 'documentation', 'admin', NOW(), '', NULL, '企业画像补全'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2206);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2207, '线索转客户', 2200, 7, 'transfer', 'operation/transfer/index', '', '', 1, 0, 'C', '0', '0', 'operation:transfer:list', 'user', 'admin', NOW(), '', NULL, '线索转客户'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2207);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2208, '转化归因报表', 2200, 8, 'attribution', 'operation/attribution/index', '', '', 1, 0, 'C', '0', '0', 'operation:attribution:list', 'excel', 'admin', NOW(), '', NULL, '转化归因报表'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2208);

-- 3) 按钮权限（每个子菜单：查询/导出）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2211, '驾驶舱查询', 2201, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:dashboard:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2211);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2212, '驾驶舱导出', 2201, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:dashboard:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2212);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2221, '渠道账号查询', 2202, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:account:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2221);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2222, '渠道账号导出', 2202, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:account:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2222);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2223, '渠道账号新增', 2202, 3, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:account:add', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2223);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2224, '渠道账号修改', 2202, 4, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:account:edit', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2224);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2225, '渠道账号删除', 2202, 5, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:account:remove', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2225);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2231, '内容数据查询', 2203, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:content:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2231);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2232, '内容数据导出', 2203, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:content:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2232);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2241, '评论私信查询', 2204, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:comment:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2241);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2242, '评论私信导出', 2204, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:comment:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2242);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2251, '意向线索查询', 2205, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:lead:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2251);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2252, '意向线索导出', 2205, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:lead:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2252);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2261, '企业画像查询', 2206, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:profile:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2261);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2262, '企业画像导出', 2206, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:profile:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2262);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2271, '线索转客户查询', 2207, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:transfer:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2271);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2272, '线索转客户导出', 2207, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:transfer:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2272);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2281, '归因报表查询', 2208, 1, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:attribution:query', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2281);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT 2282, '归因报表导出', 2208, 2, '#', '', '', '', 1, 0, 'F', '0', '0', 'operation:attribution:export', '#', 'admin', NOW(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2282);

-- 4) 给企宣部角色授权（主管+员工）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 10, m.menu_id
FROM sys_menu m
WHERE m.menu_id BETWEEN 2200 AND 2282
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 10 AND rm.menu_id = m.menu_id);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 11, m.menu_id
FROM sys_menu m
WHERE m.menu_id BETWEEN 2200 AND 2282
  AND m.menu_type IN ('M','C','F')
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 11 AND rm.menu_id = m.menu_id);

COMMIT;

-- 5) 校验
SELECT menu_id, menu_name, parent_id, order_num, path, component, menu_type, perms
FROM sys_menu
WHERE menu_id BETWEEN 2200 AND 2282
ORDER BY menu_id;

SELECT role_id, COUNT(*) menu_cnt
FROM sys_role_menu
WHERE role_id IN (10,11)
GROUP BY role_id
ORDER BY role_id;
