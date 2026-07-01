import request from '@/utils/request'

// 查询补卡申请列表
export function listMakeup(query) {
  return request({
    url: '/system/makeup/list',
    method: 'get',
    params: query
  })
}

// 查询补卡申请详细
export function getMakeup(id) {
  return request({
    url: '/system/makeup/' + id,
    method: 'get'
  })
}

// 新增补卡申请
export function addMakeup(data) {
  return request({
    url: '/system/makeup',
    method: 'post',
    data: data
  })
}

// 修改补卡申请
export function updateMakeup(data) {
  return request({
    url: '/system/makeup',
    method: 'put',
    data: data
  })
}

// 删除补卡申请
export function delMakeup(id) {
  return request({
    url: '/system/makeup/' + id,
    method: 'delete'
  })
}

// 审批通过补卡申请
export function approveMakeup(id) {
  return request({
    url: '/system/makeup/approve/' + id,
    method: 'put'
  })
}

// 审批拒绝补卡申请
export function rejectMakeup(id, rejectReason) {
  return request({
    url: '/system/makeup/reject/' + id,
    method: 'put',
    data: rejectReason
  })
}

// 查询当前用户近3天内考勤异常日期（兼容旧逻辑）
export function getAbnormalDates() {
  return request({
    url: '/system/makeup/abnormalDates',
    method: 'get'
  })
}

/** 可补卡异常槽位：日期 + 上班/下班，每项一条 */
export function listAbnormalMakeupSlots() {
  return request({
    url: '/system/makeup/abnormalSlots',
    method: 'get'
  })
}
