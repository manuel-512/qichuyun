import request from '@/utils/request'

// 查询热门话题列表
export function listHotTopic(query) {
  return request({
    url: '/publicity/douyin/topic/list',
    method: 'get',
    params: query
  })
}
