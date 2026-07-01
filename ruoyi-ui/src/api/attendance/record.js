import request from '@/utils/request'

// 查询打卡记录列表
export function listRecord(query) {
  return request({
    url: '/system/record/list',
    method: 'get',
    params: query
  })
}

// 查询打卡记录详细
export function getRecord(id) {
  return request({
    url: '/system/record/' + id,
    method: 'get'
  })
}

// 修改打卡记录
export function updateRecord(data) {
  return request({
    url: '/system/record',
    method: 'put',
    data: data
  })
}

// 处理异常打卡
export function processAbnormalRecord(data) {
  return request({
    url: '/system/record/abnormal/process',
    method: 'put',
    data: data
  })
}

// 删除打卡记录
export function delRecord(id) {
  return request({
    url: '/system/record/' + id,
    method: 'delete'
  })
}
