import request from '@/utils/request'

/**
 * 查询工资列表
 * @param {Object} query - { pageNum, pageSize, month, employeeId... }
 */
export function listSalary(query) {
    return request({
        url: '/salary/calculation/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询工资详情
 * @param {number} id
 */
export function getSalary(id) {
    return request({
        url: '/salary/calculation/' + id,
        method: 'get'
    })
}

/**
 * 个人工资报表 (近几月汇总)
 */
export function getPersonalReport(employeeId) {
    return request({
        url: '/salary/report/personal/' + employeeId,
        method: 'get'
    })
}

/**
 * 查询用户列表用于员工切换
 */
export function listUser(query) {
    return request({
        url: '/system/user/list',
        method: 'get',
        params: query
    })
}
