import request from '@/utils/request'

// 查询考勤记录列表
export function listRecord(query) {
  return request({
    url: '/system/record/list',
    method: 'get',
    params: query
  })
}

// 查询考勤记录详细
export function getRecord(id) {
  return request({
    url: '/system/record/' + id,
    method: 'get'
  })
}

// 新增考勤记录
export function addRecord(data) {
  return request({
    url: '/system/record',
    method: 'post',
    data: data
  })
}

// 修改考勤记录
export function updateRecord(data) {
  return request({
    url: '/system/record',
    method: 'put',
    data: data
  })
}

// 处理异常打卡
export function processAbnormalRecord(data) {
  return request({
    url: '/system/record/abnormal/process',
    method: 'put',
    data: data
  })
}

// 删除考勤记录
export function delRecord(id) {
  return request({
    url: '/system/record/' + id,
    method: 'delete'
  })
}

// 员工打卡
export function clock(data) {
  return request({
    url: '/system/record/clock',
    method: 'post',
    data: { ...(data || {}), deviceType: 'web' }
  })
}

export function checkClockDevice(data) {
  return request({
    url: '/system/record/clock/device-check',
    method: 'post',
    data: data
  })
}

// 打卡风险预检
export function precheckClock(data) {
  return request({
    url: '/system/record/clock/precheck',
    method: 'post',
    data: data
  })
}

// 打卡页面：查询本人今日打卡记录
export function myTodayRecords() {
  return request({
    url: '/system/record/myToday',
    method: 'get'
  })
}

// 打卡页面：查询本人指定月份打卡记录
export function myMonthRecords(month) {
  return request({
    url: '/system/record/myMonth',
    method: 'get',
    params: { month }
  })
}
