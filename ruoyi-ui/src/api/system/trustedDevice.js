import request from '@/utils/request'

export function listTrustedDevice(query) {
  return request({
    url: '/system/trusted-device/list',
    method: 'get',
    params: query
  })
}

export function approveTrustedDevice(deviceId) {
  return request({
    url: '/system/trusted-device/approve/' + encodeURIComponent(deviceId),
    method: 'put'
  })
}

export function blockTrustedDevice(deviceId) {
  return request({
    url: '/system/trusted-device/block/' + encodeURIComponent(deviceId),
    method: 'put'
  })
}

export function reviewTrustedDevice(deviceId) {
  return request({
    url: '/system/trusted-device/review/' + encodeURIComponent(deviceId),
    method: 'put'
  })
}

export function primaryTrustedDevice(deviceId) {
  return request({
    url: '/system/trusted-device/primary/' + encodeURIComponent(deviceId),
    method: 'put'
  })
}

export function deleteTrustedDevice(deviceId) {
  return request({
    url: '/system/trusted-device/' + encodeURIComponent(deviceId),
    method: 'delete'
  })
}
