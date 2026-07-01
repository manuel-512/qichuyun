-- AI厂房获客完整版本：任务表、企业线索表、菜单和权限

create table if not exists factory_lead_task (
  id bigint not null auto_increment comment '任务ID',
  address varchar(500) default '' comment '筛选中心地址',
  center_location varchar(64) not null comment '中心坐标，经度,纬度',
  radius_meters int default 20000 comment '搜索半径（米）',
  industry_ids varchar(1000) default '' comment '行业ID，逗号分隔',
  industry_names varchar(2000) default '' comment '行业名称，逗号分隔',
  keywords text comment '搜索关键词，逗号分隔',
  lead_count int default 0 comment '筛选企业数',
  status varchar(32) default 'running' comment '任务状态 running/completed/failed',
  error_message varchar(1000) default '' comment '错误信息',
  created_by_user_id bigint default null comment '创建人ID',
  created_by_user_name varchar(64) default '' comment '创建人',
  started_at datetime default null comment '开始时间',
  finished_at datetime default null comment '结束时间',
  create_time datetime default current_timestamp comment '创建时间',
  update_time datetime default null on update current_timestamp comment '更新时间',
  primary key (id),
  key idx_factory_lead_task_user (created_by_user_id),
  key idx_factory_lead_task_status (status),
  key idx_factory_lead_task_create_time (create_time)
) engine=innodb default charset=utf8mb4 comment='AI厂房获客筛选任务';

create table if not exists factory_lead (
  id bigint not null auto_increment comment '线索ID',
  task_id bigint not null comment '任务ID',
  poi_id varchar(128) default '' comment '高德POI ID',
  company_name varchar(200) not null comment '企业名称',
  address varchar(500) default '' comment '企业地址',
  tel varchar(100) default '' comment '高德返回电话',
  poi_type varchar(200) default '' comment '高德分类',
  location varchar(64) default '' comment '企业坐标，经度,纬度',
  distance_meters int default null comment '距离中心点（米）',
  keyword varchar(100) default '' comment '命中关键词',
  source varchar(50) default '高德地图POI' comment '来源',
  follow_status varchar(32) default '未联系' comment '跟进状态',
  ai_score int default null comment 'AI评分',
  ai_level varchar(20) default '' comment 'AI等级',
  ai_summary varchar(500) default '' comment 'AI摘要',
  ai_result text comment 'AI分析完整结果',
  ai_model varchar(100) default '' comment 'AI模型',
  ai_analyzed_at datetime default null comment 'AI分析时间',
  contact_person varchar(100) default '' comment '联系人',
  contact_phone varchar(100) default '' comment '联系方式',
  remark varchar(1000) default '' comment '备注',
  create_time datetime default current_timestamp comment '创建时间',
  update_time datetime default null on update current_timestamp comment '更新时间',
  primary key (id),
  key idx_factory_lead_task (task_id),
  key idx_factory_lead_poi (poi_id),
  key idx_factory_lead_company (company_name),
  key idx_factory_lead_status (follow_status),
  key idx_factory_lead_distance (distance_meters)
) engine=innodb default charset=utf8mb4 comment='AI厂房获客企业线索';

-- 前端已加入常量路由；如果需要后端动态菜单，请执行下面菜单脚本。
set @parent_id := (select menu_id from sys_menu where menu_name = 'Agent' limit 1);
set @parent_id := ifnull(@parent_id, 0);

insert into sys_menu(menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select 'AI厂房获客', @parent_id, 5, 'factory-leads', 'agent/factoryLeads/index', 1, 0, 'C', '0', '0', 'system:factoryLead:list', 'skill', 'admin', now(), 'AI厂房地图半径获客'
where not exists (select 1 from sys_menu where perms = 'system:factoryLead:list');

set @menu_id := (select menu_id from sys_menu where perms = 'system:factoryLead:list' limit 1);

insert into sys_menu(menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '厂房获客查询', @menu_id, 1, '#', '', 1, 0, 'F', '0', '0', 'system:factoryLead:query', '#', 'admin', now(), ''
where @menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:factoryLead:query');

insert into sys_menu(menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '厂房获客筛选', @menu_id, 2, '#', '', 1, 0, 'F', '0', '0', 'system:factoryLead:scan', '#', 'admin', now(), ''
where @menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:factoryLead:scan');

insert into sys_menu(menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '厂房获客编辑', @menu_id, 3, '#', '', 1, 0, 'F', '0', '0', 'system:factoryLead:edit', '#', 'admin', now(), ''
where @menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:factoryLead:edit');
