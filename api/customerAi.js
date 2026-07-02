import request from '@/utils/request'

/**
 * 获取客户AI智能分析（优先读缓存）
 * @param {number} customerId
 */
export function getCustomerAiAnalysis(customerId) {
    return request({
        url: '/system/customer/ai/' + customerId,
        method: 'get',
        timeout: 120000
    })
}

/**
 * 强制重新分析客户
 * @param {number} customerId
 */
export function reAnalyzeCustomer(customerId) {
    return request({
        url: '/system/customer/ai/' + customerId,
        method: 'post',
        timeout: 120000
    })
}

/**
 * 获取客户AI分析实时进度
 * @param {number} customerId
 */
export function getCustomerAiProgress(customerId) {
    return request({
        url: '/system/customer/ai/progress/' + customerId,
        method: 'get'
    })
}

/**
 * 获取每条跟进记录的独立AI分析
 * @param {number} customerId
 */
export function getFollowAiList(customerId) {
    return request({
        url: '/system/customer/ai/follows/' + customerId,
        method: 'get',
        timeout: 120000
    })
}

/**
 * 获取客户等级变化历史
 * @param {number} customerId
 */
export function getLevelHistory(customerId) {
    return request({
        url: '/system/customer/ai/history/' + customerId,
        method: 'get'
    })
}
