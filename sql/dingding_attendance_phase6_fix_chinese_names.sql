SET NAMES utf8mb4;

UPDATE sys_menu
SET menu_name = '钉钉考勤',
    remark = '钉钉考勤同步与原始数据工作台'
WHERE component = 'system/dingtalkAttendance/index'
   OR perms = 'system:dingtalkAttendance:list';

UPDATE sys_menu
SET menu_name = '轨迹中断审核',
    remark = '钉钉 H5 考勤轨迹中断审核'
WHERE component = 'system/attendanceTrack/index'
   OR perms = 'system:attendanceTrack:list';

UPDATE sys_config
SET config_name = '钉钉考勤同步开关',
    remark = '配置钉钉应用参数和权限后设置为 true'
WHERE config_key = 'dingtalk_attendance_enabled';

UPDATE sys_config
SET config_name = '钉钉接口地址',
    remark = '钉钉 OpenAPI 基础地址'
WHERE config_key = 'dingtalk_api_base_url';

UPDATE sys_config
SET config_name = '钉钉企业 CorpId',
    remark = '钉钉企业 CorpId'
WHERE config_key = 'dingtalk_corp_id';

UPDATE sys_config
SET config_name = '钉钉应用 AppKey',
    remark = '钉钉内部应用 AppKey'
WHERE config_key = 'dingtalk_app_key';

UPDATE sys_config
SET config_name = '钉钉应用 AppSecret',
    remark = '钉钉内部应用 AppSecret'
WHERE config_key = 'dingtalk_app_secret';

UPDATE sys_config
SET config_name = '钉钉应用 AgentId',
    remark = '钉钉内部应用 AgentId，用于 H5 JSAPI 鉴权'
WHERE config_key = 'dingtalk_agent_id';

UPDATE sys_config
SET config_name = '轨迹心跳超时秒数',
    remark = '超过该秒数未收到 H5 心跳时标记为轨迹中断'
WHERE config_key = 'track_heartbeat_timeout_seconds';

UPDATE sys_config
SET config_name = '轨迹采集来源',
    remark = '默认使用钉钉 H5 微应用采集轨迹'
WHERE config_key = 'track_collection_source';
