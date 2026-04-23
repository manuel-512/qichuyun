import request from '@/utils/request'

/**
 * 绑定推送CID
 * @param {string} cid - 推送客户端标识
 * @param {string} platform - 平台 android/ios
 */
export function registerCid(data) {
  return request({
    url: '/system/push/bind',
    method: 'post',
    data: {
      cid: data.cid,
      platform: data.platform || 'android'
    }
  })
}

/**
 * 解绑推送CID
 */
export function unregisterCid() {
  return request({
    url: '/system/push/unbind',
    method: 'post'
  })
}