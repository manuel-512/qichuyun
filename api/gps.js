import request from '@/utils/request'

/**
 * 批量上传GPS轨迹数据
 * @param {Array} data GPS数据数组
 */
export function batchUploadGps(data) {
  return request({
    url: '/system/gps/batch-upload',
    method: 'post',
    data: data
  })
}

/**
 * 查询员工GPS轨迹
 * @param {Object} query 查询参数
 */
export function getGpsTrack(query) {
  return request({
    url: '/system/gps/track',
    method: 'get',
    params: query
  })
}

/**
 * 查询实时位置
 * @param {Object} query 查询参数
 */
export function getRealtimeLocations(query) {
  return request({
    url: '/system/gps/realtime',
    method: 'get',
    params: query
  })
}

/**
 * 获取工作时间配置（GPS追踪）
 */
export function getWorkTime() {
  return request({
    url: '/system/gps/work-time',
    method: 'get'
  })
}

export function listGpsEmployees(query) {
  return request({
    url: '/system/gps/employees',
    method: 'get',
    params: query
  })
}
