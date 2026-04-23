import request from '@/utils/request'

// 查询抖音账号列表
export function listDouyinAccount(query) {
  return request({
    url: '/publicity/douyin/account/list',
    method: 'get',
    params: query
  })
}

// 获取授权链接
export function getDouyinAuthUrl() {
  return request({
    url: '/publicity/douyin/account/authUrl',
    method: 'get'
  })
}

// 同步账号数据
export function syncDouyinAccount(id) {
  return request({
    url: `/publicity/douyin/account/sync/${id}`,
    method: 'post'
  })
}

// 刷新账号Token
export function refreshDouyinAccount(id) {
  return request({
    url: `/publicity/douyin/account/refresh/${id}`,
    method: 'post'
  })
}
