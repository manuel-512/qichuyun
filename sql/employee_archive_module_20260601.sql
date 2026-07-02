-- 员工档案与劳动合同管理模块
-- 包含：员工主档、劳动合同归档、合同到期提醒菜单与定时任务

create table if not exists employee_profile (
  id bigint not null auto_increment comment '员工档案ID',
  employee_no varchar(50) default null comment '员工工号',
  employee_name varchar(50) not null comment '员工姓名',
  gender varchar(10) default null comment '性别',
  phone varchar(30) default null comment '手机号',
  id_card_no varchar(80) default null comment '身份证号',
  user_id bigint default null comment '关联登录用户ID',
  dept_id bigint default null comment '部门ID',
  dept_name varchar(100) default null comment '部门名称',
  post_id bigint default null comment '岗位ID',
  post_name varchar(100) default null comment '岗位名称',
  hire_date date default null comment '入职日期',
  probation_end_date date default null comment '转正日期',
  employment_status tinyint default 1 comment '在职状态：0试用 1在职 2离职',
  leave_date date default null comment '离职日期',
  remark varchar(500) default null comment '备注',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_employee_profile_user_id (user_id),
  key idx_employee_profile_no (employee_no),
  key idx_employee_profile_name (employee_name),
  key idx_employee_profile_dept (dept_id),
  key idx_employee_profile_hire_date (hire_date)
) engine=innodb default charset=utf8mb4 comment='员工档案';

create table if not exists employee_contract (
  id bigint not null auto_increment comment '合同ID',
  employee_id bigint not null comment '员工档案ID',
  contract_no varchar(80) default null comment '合同编号',
  contract_type varchar(50) default null comment '合同类型',
  party_a varchar(150) default null comment '甲方',
  party_b varchar(80) default null comment '乙方',
  sign_date date default null comment '签约日期',
  start_date date default null comment '合同开始日期',
  end_date date default null comment '合同到期日期',
  term_text varchar(255) default null comment '合同期限文本',
  job_position varchar(100) default null comment '工作岗位',
  work_location varchar(200) default null comment '工作地点',
  salary_text varchar(255) default null comment '薪资文本',
  probation_text varchar(255) default null comment '试用期文本',
  file_name varchar(255) default null comment '文件名',
  file_type varchar(30) default null comment '文件类型',
  file_size bigint default null comment '文件大小',
  file_url varchar(500) default null comment '文件地址',
  current_flag tinyint default 1 comment '是否当前合同：0否 1是',
  contract_status tinyint default 0 comment '合同状态：0有效 1终止 2作废',
  extract_status tinyint default 0 comment '提取状态：0未提取 1提取中 2成功 3失败',
  extract_json longtext comment '结构化提取JSON',
  extract_text longtext comment '合同提取文本',
  extract_error varchar(500) default null comment '提取错误',
  extract_confidence int default null comment '提取置信度',
  confirmed_flag tinyint default 0 comment '是否已人工确认',
  reminder_user_id bigint default null comment '提醒接收人ID',
  reminder_user_name varchar(64) default null comment '提醒接收人名称',
  reminder_days int default 30 comment '提前提醒天数',
  last_reminder_time datetime default null comment '最近提醒时间',
  remark varchar(500) default null comment '备注',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_employee_contract_employee (employee_id),
  key idx_employee_contract_end_date (end_date),
  key idx_employee_contract_current (current_flag),
  key idx_employee_contract_reminder_user (reminder_user_id)
) engine=innodb default charset=utf8mb4 comment='员工劳动合同';

insert into employee_profile (
    employee_no, employee_name, gender, phone, id_card_no, user_id, dept_id, dept_name,
    post_id, post_name, employment_status, create_by, create_time
)
select concat('YG', lpad(su.user_id, 5, '0')),
       coalesce(nullif(su.real_name, ''), nullif(su.nick_name, ''), su.user_name),
       case su.sex when '0' then '男' when '1' then '女' else null end,
       su.phonenumber,
       su.id_card,
       su.user_id,
       su.dept_id,
       sd.dept_name,
       sup.post_id,
       sp.post_name,
       1,
       'system',
       sysdate()
from sys_user su
left join sys_dept sd on su.dept_id = sd.dept_id
left join (
    select up.user_id, min(up.post_id) as post_id
    from sys_user_post up
    group by up.user_id
) sup on su.user_id = sup.user_id
left join sys_post sp on sup.post_id = sp.post_id
where su.del_flag = '0'
  and not exists (
      select 1
      from sys_user_role eur
      left join sys_role er on eur.role_id = er.role_id
      where eur.user_id = su.user_id
        and er.role_key in ('admin', 'general_manager')
  )
  and not exists (
      select 1 from employee_profile ep where ep.user_id = su.user_id
  );

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案', 1, 10, 'employee', 'system/employee/index', null, 'Employee', 1, 0, 'C', '0', '0', 'system:employee:list', 'peoples', 'admin', sysdate(), '员工档案与劳动合同管理'
where not exists (select 1 from sys_menu where perms = 'system:employee:list');

set @employee_menu_id := (select menu_id from sys_menu where perms = 'system:employee:list' limit 1);

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案查询', @employee_menu_id, 1, '#', '', null, '', 1, 0, 'F', '0', '0', 'system:employee:query', '#', 'admin', sysdate(), ''
where @employee_menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:employee:query');

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案新增', @employee_menu_id, 2, '#', '', null, '', 1, 0, 'F', '0', '0', 'system:employee:add', '#', 'admin', sysdate(), ''
where @employee_menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:employee:add');

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案修改', @employee_menu_id, 3, '#', '', null, '', 1, 0, 'F', '0', '0', 'system:employee:edit', '#', 'admin', sysdate(), ''
where @employee_menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:employee:edit');

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案删除', @employee_menu_id, 4, '#', '', null, '', 1, 0, 'F', '0', '0', 'system:employee:remove', '#', 'admin', sysdate(), ''
where @employee_menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:employee:remove');

insert into sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
select '员工档案导出', @employee_menu_id, 5, '#', '', null, '', 1, 0, 'F', '0', '0', 'system:employee:export', '#', 'admin', sysdate(), ''
where @employee_menu_id is not null and not exists (select 1 from sys_menu where perms = 'system:employee:export');

insert into sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
select '劳动合同到期提醒', 'DEFAULT', 'employeeContractReminderTask.execute()', '0 0 9 * * ?', '3', '1', '0', 'admin', sysdate(), '每天9点扫描30天内到期的当前劳动合同并生成待办提醒'
where not exists (select 1 from sys_job where invoke_target = 'employeeContractReminderTask.execute()');
