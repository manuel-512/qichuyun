import request from '@/utils/request'
import upload from '@/utils/upload'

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
 * Excel预解析客户信息（只返回首条数据填充表单，不直接入库）
 * @param {string} filePath
 */
export function importCustomerPreview(filePath) {
    return upload({
        url: '/system/customer/importPreview',
        filePath,
        name: 'file',
        timeout: 60000
    })
}

/**
 * 客情台账批量导入预览
 * @param {string} filePath
 */
export function ledgerImportPreview(filePath) {
    return upload({
        url: '/system/customer/ledger/import/preview',
        filePath,
        name: 'file',
        timeout: 120000
    })
}

/**
 * 客情台账批量导入提交
 * @param {Object} data - { token, auditOnly, mergeConflictStrategy, fieldConflictStrategies, remark }
 */
export function ledgerImportCommit(data) {
    return request({
        url: '/system/customer/ledger/import/commit',
        method: 'post',
        data,
        timeout: 180000
    })
}

/**
 * 按预览token查询客情台账导入结果
 * @param {string} token
 */
export function ledgerImportResult(token) {
    return request({
        url: '/system/customer/ledger/import/result/' + encodeURIComponent(token),
        method: 'get',
        timeout: 30000,
        hideErrorToast: true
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
 * @param {Object} query
 */
export function getCustomerStatistics(query) {
    return request({
        url: '/system/customer/statistics',
        method: 'get',
        params: query
    })
}
