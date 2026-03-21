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
