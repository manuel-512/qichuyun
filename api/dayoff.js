import request from '@/utils/request'

/**
 * 提交调休申请
 * @param {Object} data - 调休表单数据
 */
export function addDayoff(data) {
    return request({
        url: '/system/dayoff',
        method: 'post',
        data: data
    })
}

/**
 * 查询调休申请列表
 * @param {Object} query - 查询参数
 */
export function listDayoff(query) {
    return request({
        url: '/system/dayoff/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询调休申请详情
 * @param {number} id
 */
export function getDayoff(id) {
    return request({
        url: '/system/dayoff/' + id,
        method: 'get'
    })
}

/**
 * 撤销调休申请（仅待审批状态可撤销）
 * @param {number} id
 */
export function cancelDayoff(id) {
    return request({
        url: '/system/dayoff/cancel/' + id,
        method: 'put'
    })
}

/**
 * 审批通过调休申请
 * @param {Object} data - { id, approvalComment(可选) }
 */
export function approveDayoff(data) {
    return request({
        url: '/system/dayoff/approve',
        method: 'put',
        data: data
    })
}

/**
 * 审批拒绝调休申请
 * @param {number} id - 申请ID
 * @param {string} rejectReason - 拒绝原因
 */
export function rejectDayoff(id, rejectReason) {
    return request({
        url: '/system/dayoff/reject/' + id,
        method: 'put',
        data: { rejectReason: rejectReason }
    })
}
