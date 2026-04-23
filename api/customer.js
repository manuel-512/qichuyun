import request from '@/utils/request'

// ==================== 客户信息 ====================

/**
 * 查询客户列表
 * @param {Object} query - { pageNum, pageSize, customerName, customerLevel, isInPool... }
 */
export function listCustomer(query) {
    return request({
        url: '/system/customer/list',
        method: 'get',
        params: query
    })
}

/**
 * 查询客户详情
 * @param {number} id
 */
export function getCustomer(id) {
    return request({
        url: '/system/customer/' + id,
        method: 'get'
    })
}

/**
 * 新增客户
 * @param {Object} data
 */
export function addCustomer(data) {
    return request({
        url: '/system/customer',
        method: 'post',
        data: data
    })
}

/**
 * 修改客户
 * @param {Object} data
 */
export function updateCustomer(data) {
    return request({
        url: '/system/customer',
        method: 'put',
        data: data
    })
}

/**
 * 删除客户
 * @param {string} ids - 逗号分隔的ID
 */
export function delCustomer(ids) {
    return request({
        url: '/system/customer/' + ids,
        method: 'delete'
    })
}

/**
 * 认领公海客户
 * @param {number} id
 */
export function claimCustomer(id) {
    return request({
        url: '/system/customer/claim/' + id,
        method: 'post'
    })
}

/**
 * 释放客户到公海
 * @param {number} id
 */
export function releaseCustomer(id) {
    return request({
        url: '/system/customer/release/' + id,
        method: 'post'
    })
}

/**
 * 转移客户
 * @param {number} id - 客户ID
 * @param {number} targetUserId - 目标用户ID
 * @param {string} targetUserName - 目标用户姓名
 */
export function transferCustomer(id, targetUserId, targetUserName) {
    return request({
        url: '/system/customer/transfer/' + id,
        method: 'post',
        params: { targetUserId, targetUserName }
    })
}

/** 管理员强制分配（需角色 admin） */
export function adminAssignCustomer(id, targetUserId, targetUserName) {
    return request({
        url: '/system/customer/adminAssign/' + id,
        method: 'post',
        params: { targetUserId, targetUserName }
    })
}

/**
 * 客户统计
 */
export function getCustomerStatistics() {
    return request({
        url: '/system/customer/statistics',
        method: 'get'
    })
}
