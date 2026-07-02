import request from '@/utils/request'

export function listParkEntry(query) {
  return request({
    url: '/system/parkEntry/list',
    method: 'get',
    params: query
  })
}

export function getParkEntry(id) {
  return request({
    url: '/system/parkEntry/' + id,
    method: 'get'
  })
}

export function getParkEntryStatistics() {
  return request({
    url: '/system/parkEntry/statistics',
    method: 'get'
  })
}

export function addParkEntry(data) {
  return request({
    url: '/system/parkEntry',
    method: 'post',
    data
  })
}

export function updateParkEntry(data) {
  return request({
    url: '/system/parkEntry',
    method: 'put',
    data
  })
}

export function delParkEntry(ids) {
  return request({
    url: '/system/parkEntry/' + ids,
    method: 'delete'
  })
}

export function saveParkEntryStep(data) {
  return request({
    url: '/system/parkEntry/step/save',
    method: 'post',
    data
  })
}

export function completeParkEntryStep(data) {
  return request({
    url: '/system/parkEntry/step/complete',
    method: 'post',
    data
  })
}

export function rejectParkEntryStep(data) {
  return request({
    url: '/system/parkEntry/step/reject',
    method: 'post',
    data
  })
}

export function saveParkEntryMaterial(data) {
  return request({
    url: '/system/parkEntry/material/save',
    method: 'post',
    data
  })
}
