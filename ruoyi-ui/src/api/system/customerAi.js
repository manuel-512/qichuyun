import request from '@/utils/request'

// 获取客户AI分析
export function getCustomerAiAnalysis(customerId) {
  return request({
    url: '/system/customer/ai/' + customerId,
    method: 'get',
    timeout: 120000
  })
}

// 重新分析客户
export function reAnalyzeCustomer(customerId) {
  return request({
    url: '/system/customer/ai/' + customerId,
    method: 'post',
    timeout: 120000
  })
}

// 获取客户AI分析实时进度
export function getCustomerAiProgress(customerId) {
  return request({
    url: '/system/customer/ai/progress/' + customerId,
    method: 'get'
  })
}

// 获取每条跟进记录的AI分析
export function getFollowAiList(customerId) {
  return request({
    url: '/system/customer/ai/follows/' + customerId,
    method: 'get',
    timeout: 120000
  })
}

// 获取客户AI等级历史
export function getLevelHistory(customerId) {
  return request({
    url: '/system/customer/ai/history/' + customerId,
    method: 'get'
  })
}
