import request from '@/utils/request'

// 查询客户档案列表
export function listArchive(query) {
  return request({
    url: '/system/archive/list',
    method: 'get',
    params: query
  })
}

// 查询客户档案详细
export function getArchive(id) {
  return request({
    url: '/system/archive/' + id,
    method: 'get'
  })
}

// 新增客户档案
export function addArchive(data) {
  return request({
    url: '/system/archive',
    method: 'post',
    data: data
  })
}

// 修改客户档案
export function updateArchive(data) {
  return request({
    url: '/system/archive',
    method: 'put',
    data: data
  })
}

// 删除客户档案
export function delArchive(ids) {
  return request({
    url: '/system/archive/' + ids,
    method: 'delete'
  })
}

// 上传客户档案文件
export function uploadArchive(data) {
  return request({
    url: '/system/archive/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data', repeatSubmit: false },
    data: data
  })
}

// 下载客户档案文件
export function downloadArchive(id) {
  return request({
    url: '/system/archive/download/' + id,
    method: 'get',
    responseType: 'blob'
  })
}

// 获取客户档案树状结构
export function getArchiveTree() {
  return request({
    url: '/system/archive/tree',
    method: 'get'
  })
}
