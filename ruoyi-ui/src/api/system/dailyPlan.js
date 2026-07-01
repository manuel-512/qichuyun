import request from '@/utils/request'

export function listDailyPlan() {
  return request({
    url: '/system/dailyPlan/list',
    method: 'get'
  })
}

export function addDailyPlan(data) {
  return request({
    url: '/system/dailyPlan',
    method: 'post',
    data: data
  })
}

export function updateDailyPlan(data) {
  return request({
    url: '/system/dailyPlan',
    method: 'put',
    data: data
  })
}

export function delDailyPlan(id) {
  return request({
    url: '/system/dailyPlan/' + id,
    method: 'delete'
  })
}
