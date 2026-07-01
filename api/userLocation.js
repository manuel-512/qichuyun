import request from '@/utils/request'

/**
 * 上传用户精准位置（App调用）
 * @param {Object} data 位置数据
 * @param {number} data.latitude 纬度
 * @param {number} data.longitude 经度
 * @param {number} data.accuracy 精度（米）
 */
export function uploadLocation(data) {
  return request({
    url: '/system/userLocation/upload',
    method: 'post',
    data: data
  })
}

/**
 * 获取当前用户的精准位置（Web端调用）
 */
export function getCurrentLocation() {
  return request({
    url: '/system/userLocation/get',
    method: 'get'
  })
}
