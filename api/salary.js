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
