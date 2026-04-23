import request from '@/utils/request'

/**
 * 获取客户产业链位置
 * @param {number} customerId
 */
export function getCustomerIndustryChain(customerId) {
  return request({
    url: '/system/customer/industry-chain/' + customerId,
    method: 'get'
  })
}

/**
 * 保存客户产业链位置（空值会清空已有记录）
 * @param {Object} data
 */
export function saveCustomerIndustryChain(data) {
  return request({
    url: '/system/customer/industry-chain',
    method: 'put',
    data
  })
}
