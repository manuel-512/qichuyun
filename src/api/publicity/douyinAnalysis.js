import request from '@/utils/request'

// 获取抖音分析总览
export function getDouyinOverview(accountId) {
  return request({
    url: '/publicity/douyin/analysis/overview',
    method: 'get',
    params: { accountId }
  })
}

// 获取转化漏斗数据
export function getDouyinFunnel(params) {
  return request({
    url: '/publicity/douyin/analysis/funnel',
    method: 'get',
    params
  })
}

// 同步抖音数据
export function syncDouyinAnalysis(accountId) {
  return request({
    url: '/publicity/douyin/analysis/sync',
    method: 'post',
    params: { accountId }
  })
}
