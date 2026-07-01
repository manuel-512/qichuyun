-- 修正 AI 厂房获客菜单标题乱码，仅影响展示文案，不改变路由、组件、权限和业务逻辑。
UPDATE sys_menu
SET menu_name = 'AI厂房获客'
WHERE menu_id = 3137
  AND path = 'factory-leads'
  AND component = 'agent/factoryLeads/index';
