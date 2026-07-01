import request from '@/utils/request'

// 查询跟进记录列表
export function listFollow(query) {
  return request({
    url: '/system/follow/list',
    method: 'get',
    params: query
  })
}

// 查询跟进记录详细
export function getFollow(id) {
  return request({
    url: '/system/follow/' + id,
    method: 'get'
  })
}

// 新增跟进记录
export function addFollow(data) {
  return request({
    url: '/system/follow',
    method: 'post',
    data: data
  })
}

// 修改跟进记录
export function updateFollow(data) {
  return request({
    url: '/system/follow',
    method: 'put',
    data: data
  })
}

// 删除跟进记录
export function delFollow(ids) {
  return request({
    url: '/system/follow/' + ids,
    method: 'delete'
  })
}

// 导出跟进记录
export function exportFollow(query) {
  return request({
    url: '/system/follow/export',
    method: 'post',
    params: query
  })
}

// 查询最新跟进记录列表，每个客户的最新一条
export function listLatestFollow(query) {
  return request({
    url: '/system/follow/latestList',
    method: 'get',
    params: query
  })
}

// 根据客户ID查询所有跟进记录
export function listCustomerFollow(customerId) {
  return request({
    url: '/system/follow/customer/' + customerId,
    method: 'get'
  })
}

// 查询客户趋势数据（每日新增客户量 + 每日维护更新率）
export function getFollowTrend(days) {
  return request({
    url: '/system/follow/trend',
    method: 'get',
    params: { days }
  })
}

