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
 * 管理员直接安排调休（免审批）
 * @param {Object} data - 调休表单数据
 */
export function assignDayoff(data) {
    return request({
        url: '/system/dayoff/assign',
        method: 'post',
        data: data
    })
}

/**
 * 删除调休申请
 * @param {Array} ids - 申请ID数组
 */
export function delDayoff(ids) {
    return request({
        url: '/system/dayoff/' + ids,
        method: 'delete'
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
 * @param {number} id - 申请ID
 * @param {string} approvalComment - 审批意见(可选)
 */
export function approveDayoff(id, approvalComment) {
    return request({
        url: '/system/dayoff/approve/' + id,
        method: 'put',
        data: { approveRemark: approvalComment }
    })
}

/**
 * 审批拒绝调休申请
 * @param {number} id - 申请ID
 * @param {string} approveRemark - 拒绝原因
 */
export function rejectDayoff(id, approveRemark) {
    return request({
        url: '/system/dayoff/reject/' + id,
        method: 'put',
        data: { approveRemark: approveRemark }
    })
}

/**
 * 获取当前用户调休额度（月度汇总）
 * @param {string} month - yyyy-MM
 */
export function getDayoffQuota(month) {
    const params = typeof month === 'object' && month !== null ? month : { month }
    return request({
        url: '/system/dayoff/quota',
        method: 'get',
        params
    })
}
