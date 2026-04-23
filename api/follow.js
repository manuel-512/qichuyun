import request from '@/utils/request'

/**
 * 查询某客户的跟进记录列表
 * @param {number} customerId
 */
export function listFollowByCustomer(customerId) {
    return request({
        url: '/system/follow/customer/' + customerId,
        method: 'get',
        // 兼容旧后端若仍带分页时的兜底（新后端已返回全量）
        params: { pageNum: 1, pageSize: 999 }
    })
}

/**
 * 查询跟进记录详情
 * @param {number} id
 */
export function getFollow(id) {
    return request({
        url: '/system/follow/' + id,
        method: 'get'
    })
}

/**
 * 新增跟进记录
 * @param {Object} data - { customerId, followType, followContent, followTime, nextFollowTime... }
 */
export function addFollow(data) {
    return request({
        url: '/system/follow',
        method: 'post',
        data: data
    })
}

/**
 * 修改跟进记录
 * @param {Object} data
 */
export function updateFollow(data) {
    return request({
        url: '/system/follow',
        method: 'put',
        data: data
    })
}

/**
 * 删除跟进记录
 * @param {string} ids
 */
export function delFollow(ids) {
    return request({
        url: '/system/follow/' + ids,
        method: 'delete'
    })
}

/**
 * 查询最新跟进记录列表
 */
export function listLatestFollow() {
    return request({
        url: '/system/follow/latestList',
        method: 'get'
    })
}

/**
 * 查询跟进统计
 */
export function getFollowStatistics() {
    return request({
        url: '/system/follow/statistics',
        method: 'get'
    })
}

/**
 * 上传跟进附件
 * @param {number} id - 跟进记录ID
 * @param {Object} data - 文件数据
 */
export function uploadFollowAttachment(id, data) {
    return request({
        url: '/system/follow/upload',
        method: 'post',
        data: data
    })
}
