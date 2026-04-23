-- =============================================
-- 企宣部抖音分析菜单扩展
-- =============================================

-- 三级菜单：账号授权
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3101, '账号授权', 3001, 2, 'account', 'publicity/douyin/account/index', 1, 0, 'C', '0', '0', 'publicity:douyin:account:list', 'user', 'admin', sysdate(), '抖音账号授权与管理');

-- 三级菜单：数据分析
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3102, '数据分析', 3001, 3, 'analysis', 'publicity/douyin/analysis/index', 1, 0, 'C', '0', '0', 'publicity:douyin:analysis:overview', 'data-analysis', 'admin', sysdate(), '抖音数据分析总览');

-- 三级菜单：转化率
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3103, '转化率', 3001, 4, 'conversion', 'publicity/douyin/conversion/index', 1, 0, 'C', '0', '0', 'publicity:douyin:analysis:funnel', 'pie-chart', 'admin', sysdate(), '转化率与漏斗分析');

-- 三级菜单：视频评论
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3104, '视频评论', 3001, 5, 'comment', 'publicity/douyin/comment/index', 1, 0, 'C', '0', '0', 'publicity:douyin:comment:list', 'chat-line-round', 'admin', sysdate(), '抖音视频评论管理');

-- 按钮权限：账号授权
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (3111, '账号授权', 3101, 1, '#', '', 1, 0, 'F', '0', '0', 'publicity:douyin:account:auth', '#', 'admin', sysdate());
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (3112, '账号同步', 3101, 2, '#', '', 1, 0, 'F', '0', '0', 'publicity:douyin:account:sync', '#', 'admin', sysdate());
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (3113, '刷新Token', 3101, 3, '#', '', 1, 0, 'F', '0', '0', 'publicity:douyin:account:refresh', '#', 'admin', sysdate());

-- 按钮权限：数据分析
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (3114, '数据同步', 3102, 1, '#', '', 1, 0, 'F', '0', '0', 'publicity:douyin:analysis:sync', '#', 'admin', sysdate());

-- 按钮权限：评论管理
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (3115, '同步评论', 3104, 1, '#', '', 1, 0, 'F', '0', '0', 'publicity:douyin:comment:sync', '#', 'admin', sysdate());
