import request from '@/utils/request'

export function listLocationRisk(query) {
  return request({
    url: '/system/location-risk/list',
    method: 'get',
    params: query
  })
}

export function getLocationRisk(id) {
  return request({
    url: '/system/location-risk/' + id,
    method: 'get'
  })
}

export function delLocationRisk(id) {
  return request({
    url: '/system/location-risk/' + id,
    method: 'delete'
  })
}

export function ignoreLocationRisk(id, data) {
  return request({
    url: '/system/location-risk/ignore/' + id,
    method: 'put',
    data
  })
}

export function confirmLocationRisk(id, data) {
  return request({
    url: '/system/location-risk/confirm/' + id,
    method: 'put',
    data
  })
}

export function pendingLocationRisk(id, data) {
  return request({
    url: '/system/location-risk/pending/' + id,
    method: 'put',
    data
  })
}
