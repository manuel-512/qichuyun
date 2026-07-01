import request from '@/utils/request'

// 查询个人通知列表
export function listUserNotice() {
  return request({
    url: '/system/userNotice/list',
    method: 'get'
  })
}

// 标记通知为已读
export function markAsRead(noticeId) {
  return request({
    url: '/system/userNotice/read/' + noticeId,
    method: 'put'
  })
}
