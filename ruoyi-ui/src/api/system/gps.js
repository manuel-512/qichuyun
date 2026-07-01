import request from '@/utils/request'

// 查询员工实时位置
export function getRealtimeLocations(query) {
  return request({
    url: '/system/gps/realtime',
    method: 'get',
    params: query
  })
}

// 查询员工GPS轨迹
export function getTrackList(query) {
  return request({
    url: '/system/gps/track',
    method: 'get',
    params: query
  })
}

// 批量上报GPS数据
export function batchUploadGps(data) {
  return request({
    url: '/system/gps/batch-upload',
    method: 'post',
    data: data
  })
}

// 获取工作时间配置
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

export function listGpsDepts(query) {
  return request({
    url: '/system/gps/depts',
    method: 'get',
    params: query
  })
}
