import request from '@/utils/request'

// 查询录音分析列表
export function listAudioAnalysis(query) {
  return request({
    url: '/system/audioAnalysis/list',
    method: 'get',
    params: query
  })
}

// 查询录音分析详情
export function getAudioAnalysis(id) {
  return request({
    url: '/system/audioAnalysis/' + id,
    method: 'get'
  })
}

// 删除录音分析记录
export function delAudioAnalysis(id) {
  return request({
    url: '/system/audioAnalysis/' + id,
    method: 'delete'
  })
}

// 同步录音到跟进记录
export function syncToFollow(id) {
  return request({
    url: '/system/audioAnalysis/syncToFollow/' + id,
    method: 'post'
  })
}

// 更新通话内容并触发AI分析
export function updateAudioContent(id, content) {
  return request({
    url: '/system/audioAnalysis/content/' + id,
    method: 'put',
    data: { content }
  })
}
