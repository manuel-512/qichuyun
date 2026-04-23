import request from '@/utils/request'

// 查询抖音评论列表
export function listDouyinComment(query) {
  return request({
    url: '/publicity/douyin/comment/list',
    method: 'get',
    params: query
  })
}

// 同步抖音评论
export function syncDouyinComment(params) {
  return request({
    url: '/publicity/douyin/comment/sync',
    method: 'post',
    params
  })
}
