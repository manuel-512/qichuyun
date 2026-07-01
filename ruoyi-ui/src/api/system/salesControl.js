import request from '@/utils/request'

export function getSalesControlBoard() {
  return request({
    url: '/system/sales-control/board',
    method: 'get'
  })
}

export function previewSalesControlImport(file) {
  const data = new FormData()
  data.append('file', file)
  return request({
    url: '/system/sales-control/import/preview',
    method: 'post',
    data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function commitSalesControlImport(data) {
  return request({
    url: '/system/sales-control/import/commit',
    method: 'post',
    data
  })
}

export function listSalesControlImportHistory(query) {
  return request({
    url: '/system/sales-control/import/history',
    method: 'get',
    params: query
  })
}

export function listSalesControlChanges(query) {
  return request({
    url: '/system/sales-control/changes',
    method: 'get',
    params: query
  })
}

export function updateSalesControlSpace(data) {
  return request({
    url: '/system/sales-control/space',
    method: 'put',
    data
  })
}

export function updateSalesControlBuilding(data) {
  return request({
    url: '/system/sales-control/building',
    method: 'put',
    data
  })
}

export function exportSalesControlBoard() {
  return request({
    url: '/system/sales-control/export',
    method: 'post',
    responseType: 'blob'
  })
}
