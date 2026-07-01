import request from '@/utils/request'

export function getBoardData() {
  return request({
    url: '/system/building/board',
    method: 'get'
  })
}

export function getBuildingInfo(buildingId) {
  return request({
    url: '/system/building/' + buildingId,
    method: 'get'
  })
}

export function updateBuilding(data) {
  return request({
    url: '/system/building',
    method: 'put',
    data: data
  })
}

export function updateUnit(data) {
  return request({
    url: '/system/building/unit',
    method: 'put',
    data: data
  })
}
