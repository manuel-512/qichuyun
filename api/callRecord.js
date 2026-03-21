import request from '@/utils/request'

// 查询通话录音列表
export function listCallRecord(query) {
  return request({
    url: '/system/audioAnalysis/list',
    method: 'get',
    params: query
  })
}

// 查询通话录音详细
export function getCallRecord(id) {
  return request({
    url: '/system/audioAnalysis/' + id,
    method: 'get'
  })
}

// 上传通话录音
export function uploadCallRecord(data) {
  return request({
    url: '/system/audioAnalysis/upload',
    method: 'post',
    data: data
  })
}

// 删除通话录音
export function delCallRecord(id) {
  return request({
    url: '/system/audioAnalysis/' + id,
    method: 'delete'
  })
}
