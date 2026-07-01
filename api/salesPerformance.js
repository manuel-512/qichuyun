import request from '@/utils/request'

export function getSalesPerformanceData(year, targetType) {
  return request({
    url: '/system/sales/performance/data',
    method: 'get',
    params: { year, targetType }
  })
}

export function getMarketingUsers() {
  return request({
    url: '/system/sales/performance/users',
    method: 'get'
  })
}

export function getMarketingOverview(year) {
  return request({
    url: '/system/sales/performance/overview',
    method: 'get',
    params: { year }
  })
}

export function saveSalesTarget(data) {
  return request({
    url: '/system/sales/performance/target',
    method: 'post',
    data
  })
}
