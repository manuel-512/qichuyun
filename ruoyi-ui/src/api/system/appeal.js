import request from '@/utils/request'

// 查询考勤异常申诉列表
export function listAppeal(query) {
  return request({
    url: '/system/appeal/list',
    method: 'get',
    params: query
  })
}

// 查询考勤异常申诉详细
export function getAppeal(id) {
  return request({
    url: '/system/appeal/' + id,
    method: 'get'
  })
}

// 新增考勤异常申诉
export function addAppeal(data) {
  return request({
    url: '/system/appeal',
    method: 'post',
    data: data
  })
}

// 修改考勤异常申诉
export function updateAppeal(data) {
  return request({
    url: '/system/appeal',
    method: 'put',
    data: data
  })
}

// 删除考勤异常申诉
export function delAppeal(id) {
  return request({
    url: '/system/appeal/' + id,
    method: 'delete'
  })
}
