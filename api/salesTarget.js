import request from '@/utils/request'

// 获取目标完成率
export function getTargetCompletion() {
  return request({
    url: '/system/sales/target/completion',
    method: 'get'
  })
}
