import request from '@/utils/request'

/**
 * 获取当前用户的精准位置（从App上传）
 */
export function getCurrentUserLocation() {
  return request({
    url: '/system/userLocation/get',
    method: 'get'
  })
}
