import request from '@/utils/request'

// 查询调休申请列表
export function listDayOff(query) {
  return request({
    url: '/system/dayoff/list',
    method: 'get',
    params: query
  })
}

// 查询调休申请详细
export function getDayOff(id) {
  return request({
    url: '/system/dayoff/' + id,
    method: 'get'
  })
}

// 员工提交调休申请
export function addDayOff(data) {
  return request({
    url: '/system/dayoff',
    method: 'post',
    data: data
  })
}

// 管理员直接安排调休
export function assignDayOff(data) {
  return request({
    url: '/system/dayoff/assign',
    method: 'post',
    data: data
  })
}

// 审批通过
export function approveDayOff(id, data) {
  return request({
    url: '/system/dayoff/approve/' + id,
    method: 'put',
    data: data
  })
}

// 审批拒绝
export function rejectDayOff(id, data) {
  return request({
    url: '/system/dayoff/reject/' + id,
    method: 'put',
    data: data
  })
}

// 删除调休申请
export function delDayOff(id) {
  return request({
    url: '/system/dayoff/' + id,
    method: 'delete'
  })
}

// 获取当前用户调休额度（月度汇总）
export function getDayOffQuota(month) {
  const params = typeof month === 'object' && month !== null ? month : { month }
  return request({
    url: '/system/dayoff/quota',
    method: 'get',
    params
  })
}

export function getDayOffEmployeeList() {
  return request({
    url: '/system/dayoff/employees',
    method: 'get'
  })
}
