import request from '@/utils/request'

// 查询公海池规则配置列表
export function listPoolConfig() {
  return request({
    url: '/system/poolConfig/list',
    method: 'get'
  })
}

// 批量修改公海池规则配置
export function updatePoolConfig(data) {
  return request({
    url: '/system/poolConfig',
    method: 'put',
    data: data
  })
}
