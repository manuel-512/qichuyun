-- =============================================
-- 企宣部智能运营管理菜单配置
-- =============================================

-- 一级菜单：企宣部运营管理
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (3000, '企宣部运营', 0, 5, 'publicity', NULL, 1, 0, 'M', '0', '0', '', 'chart', 'admin', sysdate(), '', NULL, '企宣部智能运营管理');

-- 二级菜单：抖音分析
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (3001, '抖音分析', 3000, 1, 'douyin', NULL, 1, 0, 'M', '0', '0', '', 'video-play', 'admin', sysdate(), '', NULL, '抖音数据分析');

-- 三级菜单：热门话题
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (3002, '热门话题', 3001, 1, 'topic', 'publicity/douyin/topic/index', 1, 0, 'C', '0', '0', 'publicity:topic:list', 'hot-water', 'admin', sysdate(), '', NULL, '抖音热门话题分析');

-- 按钮权限：查询
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (3003, '热门话题查询', 3002, 1, '#', '', 1, 0, 'F', '0', '0', 'publicity:topic:query', '#', 'admin', sysdate(), '', NULL, '');
