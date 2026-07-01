import request from '@/utils/request'

// 查询待办任务列表
export function listTodo(query) {
  return request({
    url: '/system/todo/list',
    method: 'get',
    params: query
  })
}

// 获取未读待办数量
export function getUnreadCount() {
  return request({
    url: '/system/todo/unreadCount',
    method: 'get'
  })
}

// 标记待办为已读
export function markAsRead(data) {
  return request({
    url: '/system/todo/markRead',
    method: 'put',
    data: data
  })
}

// 删除待办任务
export function delTodo(id) {
  return request({
    url: '/system/todo/' + id,
    method: 'delete'
  })
}
