import request from '@/utils/request'

/**
 * 查询当前用户的通知列表
 * @param {Object} query - 查询参数 { pageNum, pageSize }
 */
export function listNotice(query) {
    return request({
        url: '/system/userNotice/list',
        method: 'get',
        params: query
    })
}

/**
 * 标记通知为已读
 * @param {number} noticeId
 */
export function markAsRead(noticeId) {
    return request({
        url: '/system/userNotice/read/' + noticeId,
        method: 'put'
    })
}

/**
 * 全部标记为已读
 */
export function markAllAsRead() {
    return request({
        url: '/system/userNotice/readAll',
        method: 'put'
    })
}

/**
 * 获取未读数量
 */
export function getUnreadCount() {
    return request({
        url: '/system/userNotice/unreadCount',
        method: 'get'
    })
}
export function deleteNotice(ids) {
  return request({
    url: '/system/userNotice/' + ids,
    method: 'delete'
  })
}