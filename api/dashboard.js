import request from '@/utils/request'

/**
 * 获取仪表盘数据（根据当前登录用户角色自动适配）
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
 * 按类型标记所有消息已读
 */
export function markTypeAllRead(type) {
    return request({
        url: '/system/dashboard/markAllRead',
        method: 'post',
        params: { type }
    })
}

/**
 * 获取待审批数量（轻量 API，用于 APP 轮询）
 */
export function getPendingCount() {
    return request({
        url: '/system/dashboard/pending-count',
        method: 'get'
    })
}

/**
 * 获取按类型分类的待审批数量（用于 APP 轮询显示通知）
 */
export function getPendingCountByType() {
    return request({
        url: '/system/dashboard/pending-count-by-type',
        method: 'get'
    })
}
