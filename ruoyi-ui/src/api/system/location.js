import request from '@/utils/request'

// 查询公司位置列表
export function listLocation(query) {
  return request({
    url: '/system/location/list',
    method: 'get',
    params: query
  })
}

// 查询公司位置详细
export function getLocation(id) {
  return request({
    url: '/system/location/' + id,
    method: 'get'
  })
}

// 新增公司位置
export function addLocation(data) {
  return request({
    url: '/system/location',
    method: 'post',
    data: data
  })
}

// 修改公司位置
export function updateLocation(data) {
  return request({
    url: '/system/location',
    method: 'put',
    data: data
  })
}

// 删除公司位置
export function delLocation(id) {
  return request({
    url: '/system/location/' + id,
    method: 'delete'
  })
}

// 获取启用的公司位置(用于打卡)
export function getActiveLocation() {
  return request({
    url: '/system/location/getActive',
    method: 'get'
  })
}
