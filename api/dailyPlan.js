import request from '@/utils/request'

// 获取今日计划列表
export function getDailyPlanList() {
  return request({
    url: '/system/dailyPlan/list',
    method: 'get'
  })
}

// 添加今日计划
export function addDailyPlan(data) {
  return request({
    url: '/system/dailyPlan',
    method: 'post',
    data
  })
}

// 更新今日计划
export function updateDailyPlan(data) {
  return request({
    url: '/system/dailyPlan',
    method: 'put',
    data
  })
}

// 删除今日计划
export function deleteDailyPlan(id) {
  return request({
    url: `/system/dailyPlan/${id}`,
    method: 'delete'
  })
}
