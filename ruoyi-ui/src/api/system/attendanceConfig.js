import request from '@/utils/request'

// 查询考勤规则配置列表
export function listConfig(query) {
  return request({
    url: '/system/attendanceConfig/list',
    method: 'get',
    params: query
  })
}

// 查询考勤规则配置详细
export function getConfig(id) {
  return request({
    url: '/system/attendanceConfig/' + id,
    method: 'get'
  })
}

// 新增考勤规则配置
export function addConfig(data) {
  return request({
    url: '/system/attendanceConfig',
    method: 'post',
    data: data
  })
}

// 修改考勤规则配置
export function updateConfig(data) {
  return request({
    url: '/system/attendanceConfig',
    method: 'put',
    data: data
  })
}

// 删除考勤规则配置
export function delConfig(id) {
  return request({
    url: '/system/attendanceConfig/' + id,
    method: 'delete'
  })
}

// 根据配置键获取配置值
export function getConfigByKey(configKey) {
  return request({
    url: '/system/attendanceConfig/configKey/' + configKey,
    method: 'get'
  })
}

// 根据配置键更新配置值
export function updateConfigByKey(configKey, configValue) {
  return request({
    url: '/system/attendanceConfig/configKey/' + configKey,
    method: 'put',
    data: configValue
  })
}

// 获取考勤配置(用于打卡)
export function getConfigForClock() {
  return request({
    url: '/system/attendanceConfig/clockConfig',
    method: 'get'
  })
}
