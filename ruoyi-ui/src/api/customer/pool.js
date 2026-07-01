import request from '@/utils/request'

// 认领客户
export function claimCustomer(customerId) {
  return request({
    url: '/system/customer/claim/' + customerId,
    method: 'post'
  })
}

// 释放客户到公海池
export function releaseCustomer(customerId) {
  return request({
    url: '/system/customer/release/' + customerId,
    method: 'post'
  })
}

// 转移客户
export function transferCustomer(customerId, targetUserId, targetUserName) {
  return request({
    url: '/system/customer/transfer/' + customerId,
    method: 'post',
    params: {
      targetUserId: targetUserId,
      targetUserName: targetUserName
    }
  })
}

// 管理员强制分配客户
export function adminAssignCustomer(customerId, targetUserId, targetUserName) {
  return request({
    url: '/system/customer/adminAssign/' + customerId,
    method: 'post',
    params: {
      targetUserId: targetUserId,
      targetUserName: targetUserName
    }
  })
}
