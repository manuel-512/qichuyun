import request from '@/utils/request'

/**
 * 查询个人考勤统计
 * @param {number} employeeId - 员工ID
 * @param {string} month - 月份，格式 yyyy-MM
 */
export function getPersonalStatistics(employeeId, month) {
    return request({
        url: '/system/attendance/statistics/personal/' + employeeId + '/' + month,
        method: 'get'
    })
}

/**
 * 查询月度考勤汇总
 * @param {number} employeeId - 员工ID
 * @param {string} month - 月份，格式 yyyy-MM
 */
export function getMonthlySummary(employeeId, month) {
    return request({
        url: '/system/attendance/statistics/monthly/' + employeeId + '/' + month,
        method: 'get'
    })
}

/**
 * 查询考勤异常统计
 * @param {string} month - 月份
 */
export function getAbnormalStatistics(month) {
    return request({
        url: '/system/attendance/statistics/abnormal/' + month,
        method: 'get'
    })
}
