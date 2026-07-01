import request from '@/utils/request'

/**
 * 获取仪表盘数据
 */
export function getDashboardData() {
  return request({
    url: '/system/dashboard',
    method: 'get'
  })
}

/**
 * 标记消息已读
 */
export function markMessageRead(type, id) {
  return request({
    url: '/system/dashboard/markRead',
    method: 'post',
    params: { type, id }
  })
}

/**
 * 按类型标记全部消息已读
 */
export function markTypeAllRead(type) {
  return request({
    url: '/system/dashboard/markAllRead',
    method: 'post',
    params: { type }
  })
}
