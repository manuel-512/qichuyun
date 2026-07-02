import request from '@/utils/request'

export function registerTrustedDevice(data, options = {}) {
  return request({
    url: '/system/trusted-device/register',
    method: 'post',
    data,
    hideErrorToast: !!options.hideErrorToast
  })
}

export function bindPrimaryTrustedDevice(data, options = {}) {
  return request({
    url: '/system/trusted-device/bind-primary',
    method: 'post',
    data,
    hideErrorToast: !!options.hideErrorToast
  })
}

export function createTrustedDeviceChallenge(data, options = {}) {
  return request({
    url: '/system/trusted-device/challenge',
    method: 'post',
    data,
    hideErrorToast: !!options.hideErrorToast
  })
}

export function logTrustedDeviceDiagnostic(data, options = {}) {
  return request({
    url: '/system/trusted-device/diagnostic',
    method: 'post',
    data,
    hideErrorToast: !!options.hideErrorToast
  })
}

export function getMyTrustedDevices() {
  return request({
    url: '/system/trusted-device/my',
    method: 'get'
  })
}

export function listTrustedDevice(params = {}, options = {}) {
  return request({
    url: '/system/trusted-device/list',
    method: 'get',
    params,
    hideErrorToast: !!options.hideErrorToast
  })
}
