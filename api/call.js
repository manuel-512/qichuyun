import request from '@/utils/request'

// 获取通话记录列表
export function getCallList(params) {
  return request({
    url: '/api/call/list',
    method: 'get',
    params
  })
}

// 新增通话记录
export function addCall(data) {
  return request({
    url: '/api/call',
    method: 'post',
    data
  })
}

// 修改通话记录
export function updateCall(data) {
  return request({
    url: '/api/call',
    method: 'put',
    data
  })
}

// AI分析通话内容
export function analyzeCall(id) {
  return request({
    url: '/api/call/analyze/' + id,
    method: 'post'
  })
}
