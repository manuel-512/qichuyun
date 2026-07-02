import request from '@/utils/request'

export function getSalesDailyToday(date) {
  return request({
    url: '/system/salesDailyReport/today',
    method: 'get',
    params: { date }
  })
}

export function saveSalesDailyReport(data) {
  return request({
    url: '/system/salesDailyReport/save',
    method: 'post',
    data
  })
}

export function submitSalesDailyReport(data) {
  return request({
    url: '/system/salesDailyReport/submit',
    method: 'post',
    data
  })
}

export function getSalesDailyReport(id) {
  return request({
    url: '/system/salesDailyReport/' + id,
    method: 'get'
  })
}

export function getSalesDailyDashboard(date) {
  return request({
    url: '/system/salesDailyReport/dashboard',
    method: 'get',
    params: { date }
  })
}

export function getSalesDailyWechatText(query) {
  return request({
    url: '/system/salesDailyReport/wechat-text',
    method: 'get',
    params: query
  })
}
