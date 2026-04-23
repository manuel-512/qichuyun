import request from '@/utils/request'

/**
 * 提交请假申请
 * @param {Object} data - 请假表单数据
 */
export function addLeave(data) {
    return request({
        url: '/system/leave',
        method: 'post',
        data: data
    })
}

/**
 * 查询请假列表
 * @param {Object} query - 查询参数 { pageNum, pageSize, status... }
 */
export function listLeave(query) {
    return request({
        url: '/system/leave/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询请假详情
 * @param {number} id
 */
export function getLeave(id) {
    return request({
        url: '/system/leave/' + id,
        method: 'get'
    })
}

/**
 * 修改请假申请
 * @param {Object} data - 请假表单数据
 */
export function updateLeave(data) {
    return request({
        url: '/system/leave',
        method: 'put',
        data: data
    })
}

/**
 * 删除请假申请
 * @param {Array} ids - 申请ID数组
 */
export function delLeave(ids) {
    return request({
        url: '/system/leave/' + ids,
        method: 'delete'
    })
}

/**
 * 撤销请假申请
 * @param {number} id
 */
export function cancelLeave(id) {
    return request({
        url: '/system/leave/cancel/' + id,
        method: 'put'
    })
}

/**
 * 获取员工信息（请假页面用）
 * @param {number} employeeId - 员工ID
 */
export function getEmployeeInfo(employeeId) {
    return request({
        url: '/system/leave/employee/' + employeeId,
        method: 'get'
    })
}

/**
 * 获取员工列表（管理员代提用）
 */
export function getEmployeeList() {
    return request({
        url: '/system/leave/employees',
        method: 'get'
    })
}

/**
 * 获取法定节假日列表
 * @param {number} year - 年份
 */
export function getHolidays(year) {
    return request({
        url: '/system/leave/holidays/' + year,
        method: 'get'
    })
}

/**
 * 审批通过请假申请
 * @param {number} id - 申请ID
 * @param {string} approvalComment - 审批意见(可选)
 */
export function approveLeave(id, approvalComment) {
    return request({
        url: '/system/leave/approve/' + id,
        method: 'put',
        data: { approvalComment }
    })
}

/**
 * 审批拒绝请假申请
 * @param {number} id - 申请ID
 * @param {string} rejectReason - 拒绝原因
 */
export function rejectLeave(id, rejectReason) {
    return request({
        url: '/system/leave/reject/' + id,
        method: 'put',
        data: { rejectReason: rejectReason }
    })
}

/**
 * 检查当前用户是否在请假/调休期间
 */
export function checkLeaveStatus() {
    return request({
        url: '/system/leave/checkLeaveStatus',
        method: 'get'
    })
}

/**
 * 获取员工已占用的日期列表（待审批+已通过的请假/调休）
 * @param {number} employeeId
 * @param {number} excludeId
 */
export function getOccupiedDates(employeeId, excludeId) {
    return request({
        url: '/system/leave/occupiedDates',
        method: 'get',
        params: { employeeId, excludeId }
    })
}
