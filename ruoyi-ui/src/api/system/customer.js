import request from '@/utils/request'

// 查询客户列表
export function listCustomer(query) {
  return request({
    url: '/system/customer/list',
    method: 'get',
    params: query
  })
}

// 查询客户详细
export function getCustomer(id) {
  return request({
    url: '/system/customer/' + id,
    method: 'get'
  })
}

// 新增客户
export function addCustomer(data) {
  return request({
    url: '/system/customer',
    method: 'post',
    data: data
  })
}

// 修改客户
export function updateCustomer(data) {
  return request({
    url: '/system/customer',
    method: 'put',
    data: data
  })
}

// 删除客户
export function delCustomer(ids) {
  return request({
    url: '/system/customer/' + ids,
    method: 'delete'
  })
}

// 导出客户
export function clearAllCustomersForTest() {
  return request({
    url: '/system/customer/test/clearAll',
    method: 'delete',
    timeout: 180000
  })
}

export function exportCustomer(query) {
  return request({
    url: '/system/customer/export',
    method: 'post',
    params: query
  })
}

// 获取客户统计数据
export function getCustomerStatistics(query) {
  return request({
    url: '/system/customer/statistics',
    method: 'get',
    params: query
  })
}

// 获取客户画像统计分析
export function getCustomerPortraitStatistics(query) {
  return request({
    url: '/system/customer/portrait/statistics',
    method: 'get',
    params: query
  })
}

// 认领客户
export function claimCustomer(id) {
  return request({
    url: '/system/customer/claim/' + id,
    method: 'post'
  })
}

// 释放客户到公海池
export function releaseCustomer(id) {
  return request({
    url: '/system/customer/release/' + id,
    method: 'post'
  })
}

// 下载导入模板
export function downloadTemplate() {
  return request({
    url: '/system/customer/importTemplate',
    method: 'post',
    responseType: 'blob'
  }).then(response => {
    const url = window.URL.createObjectURL(new Blob([response]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', '客户信息导入模板.xlsx')
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  })
}

// 导入客户数据
export function importCustomer(data) {
  return request({
    url: '/system/customer/importData',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: data
  })
}

// 客情台账导入预览
export function previewCustomerLedgerImport(data) {
  return request({
    url: '/system/customer/ledger/import/preview',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000,
    data: data
  })
}

// 客情台账导入提交
export function commitCustomerLedgerImport(data) {
  return request({
    url: '/system/customer/ledger/import/commit',
    method: 'post',
    timeout: 180000,
    data: data
  })
}

// 客情台账导入批次历史
export function listCustomerLedgerImportHistory(query) {
  return request({
    url: '/system/customer/ledger/import/history',
    method: 'get',
    params: query
  })
}

// 客情台账导入问题列表
export function listCustomerLedgerImportIssues(query) {
  return request({
    url: '/system/customer/ledger/import/issues',
    method: 'get',
    params: query
  })
}

// 客户字段变更日志，仅超级管理员可查
export function listCustomerChangeLogs(query) {
  return request({
    url: '/system/customer/changeLog/list',
    method: 'get',
    params: query
  })
}
