import request from '@/utils/request'

/**
 * 查询录音分析列表
 * @param {Object} query - 查询参数
 */
export function listAudioAnalysis(query) {
    return request({
        url: '/system/audioAnalysis/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询录音分析详情
 * @param {number} id
 */
export function getAudioAnalysis(id) {
    return request({
        url: '/system/audioAnalysis/' + id,
        method: 'get'
    })
}

/**
 * 同步录音到跟进记录
 * @param {number} id - 录音分析记录ID
 */
export function syncToFollow(id) {
    return request({
        url: '/system/audioAnalysis/syncToFollow/' + id,
        method: 'post'
    })
}
