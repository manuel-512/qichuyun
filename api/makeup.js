import request from '@/utils/request'

/**
 * 提交补卡申请
 * @param {Object} data - 补卡表单数据
 */
export function addMakeup(data) {
    return request({
        url: '/system/makeup',
        method: 'post',
        data: data
    })
}

/**
 * 查询补卡申请列表
 * @param {Object} query - 查询参数
 */
export function listMakeup(query) {
    return request({
        url: '/system/makeup/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询补卡申请详情
 * @param {number} id
 */
export function getMakeup(id) {
    return request({
        url: '/system/makeup/' + id,
        method: 'get'
    })
}

/**
 * 修改补卡申请
 * @param {Object} data - 补卡表单数据
 */
export function updateMakeup(data) {
    return request({
        url: '/system/makeup',
        method: 'put',
        data: data
    })
}

/**
 * 删除补卡申请
 * @param {number} id
 */
export function delMakeup(id) {
    return request({
        url: '/system/makeup/' + id,
        method: 'delete'
    })
}

/**
 * 查询近3天考勤异常日期（供补卡日期选择器使用）
 */
export function getAbnormalDates() {
    return request({
        url: '/system/makeup/abnormalDates',
        method: 'get'
    })
}

/**
 * 查询异常补卡槽位（含日期和打卡类型，自动识别上班/下班）
 */
export function listAbnormalMakeupSlots() {
    return request({
        url: '/system/makeup/abnormalSlots',
        method: 'get'
    })
}

/**
 * 审批通过补卡申请
 * @param {number} id - 补卡申请ID
 */
export function approveMakeup(id) {
    return request({
        url: '/system/makeup/approve/' + id,
        method: 'put'
    })
}

/**
 * 审批拒绝补卡申请
 * @param {number} id - 补卡申请ID
 * @param {string} rejectReason - 拒绝原因
 */
export function rejectMakeup(id, rejectReason) {
    return request({
        url: '/system/makeup/reject/' + id,
        method: 'put',
        data: { rejectReason: rejectReason }
    })
}
