import request from '@/utils/request'

// 查询法定节假日列表
export function listHoliday(query) {
  return request({
    url: '/system/holiday/list',
    method: 'get',
    params: query
  })
}

// 查询法定节假日详细
export function getHoliday(id) {
  return request({
    url: '/system/holiday/' + id,
    method: 'get'
  })
}

// 新增法定节假日
export function addHoliday(data) {
  return request({
    url: '/system/holiday',
    method: 'post',
    data: data
  })
}

// 修改法定节假日
export function updateHoliday(data) {
  return request({
    url: '/system/holiday',
    method: 'put',
    data: data
  })
}

// 删除法定节假日
export function delHoliday(id) {
  return request({
    url: '/system/holiday/' + id,
    method: 'delete'
  })
}

// 同步节假日
export function syncHoliday(year) {
  return request({
    url: '/system/holiday/sync/' + year,
    method: 'post'
  })
}

// 查询公司月度法定节假日额度
export function listMonthQuota(year) {
  return request({
    url: '/system/holiday/monthQuota/' + year,
    method: 'get'
  })
}

// 修改公司月度法定节假日额度
export function updateMonthQuota(data) {
  return request({
    url: '/system/holiday/monthQuota',
    method: 'put',
    data: data
  })
}

// 重置ID
export function resetId() {
  return request({
    url: '/system/holiday/resetId',
    method: 'post'
  })
}
