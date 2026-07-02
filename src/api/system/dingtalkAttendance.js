import request from '@/utils/request'

export function listDingTalkBindings(query) {
  return request({
    url: '/system/dingtalk-attendance/bindings',
    method: 'get',
    params: query
  })
}

export function saveDingTalkBinding(data) {
  return request({
    url: '/system/dingtalk-attendance/bindings',
    method: 'post',
    data
  })
}

export function syncDingTalkAttendance(params) {
  return request({
    url: '/system/dingtalk-attendance/sync/attendance',
    method: 'post',
    params
  })
}

export function syncDingTalkApproval(params) {
  return request({
    url: '/system/dingtalk-attendance/sync/approval',
    method: 'post',
    params
  })
}

export function interpretDingTalkAttendance(params) {
  return request({
    url: '/system/dingtalk-attendance/interpret/attendance',
    method: 'post',
    params
  })
}

export function interpretDingTalkApproval(params) {
  return request({
    url: '/system/dingtalk-attendance/interpret/approval',
    method: 'post',
    params
  })
}

export function listDingTalkAttendanceRaw(query) {
  return request({
    url: '/system/dingtalk-attendance/raw/attendance',
    method: 'get',
    params: query
  })
}

export function listDingTalkApprovalRaw(query) {
  return request({
    url: '/system/dingtalk-attendance/raw/approval',
    method: 'get',
    params: query
  })
}

export function listDingTalkSyncLogs(query) {
  return request({
    url: '/system/dingtalk-attendance/sync/logs',
    method: 'get',
    params: query
  })
}
