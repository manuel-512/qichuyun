import request from '@/utils/request'

// 查询请假申请列表
export function listLeave(query) {
  return request({
    url: '/system/leave/list',
    method: 'get',
    params: query
  })
}

// 查询请假申请详细
export function getLeave(id) {
  return request({
    url: '/system/leave/' + id,
    method: 'get'
  })
}

// 新增请假申请
export function addLeave(data) {
  return request({
    url: '/system/leave',
    method: 'post',
    data: data
  })
}

// 修改请假申请
export function updateLeave(data) {
  return request({
    url: '/system/leave',
    method: 'put',
    data: data
  })
}

// 删除请假申请
export function delLeave(id) {
  return request({
    url: '/system/leave/' + id,
    method: 'delete'
  })
}

// 审批通过请假申请
export function approveLeave(id, approvalComment) {
  return request({
    url: '/system/leave/approve/' + id,
    method: 'put',
    data: { approvalComment }
  })
}

// 审批拒绝请假申请
export function rejectLeave(id, rejectReason) {
  return request({
    url: '/system/leave/reject/' + id,
    method: 'put',
    data: { rejectReason }
  })
}

// 撤销请假申请
export function cancelLeave(id) {
  return request({
    url: '/system/leave/cancel/' + id,
    method: 'put'
  })
}

// 获取员工列表
export function getEmployeeList() {
  return request({
    url: '/system/leave/employees',
    method: 'get'
  })
}

// 获取指定年份的法定节假日列表
export function getHolidays(year) {
  return request({
    url: '/system/leave/holidays/' + year,
    method: 'get'
  })
}

// 获取员工已占用的日期列表（待审批+已审批的请假及调休），供日历组件禁用
// employeeId: 员工ID（管理员可指定他人，其他角色传自身ID）
// excludeId: 修改请假时传入当前记录ID，避免自身日期被禁用
export function getOccupiedDates(employeeId, excludeId) {
  return request({
    url: '/system/leave/occupiedDates',
    method: 'get',
    params: { employeeId, excludeId }
  })
}
