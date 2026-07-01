import request from '@/utils/request'

// 查询工资规则列表
export function listRules(query) {
  return request({
    url: '/salary/rules/list',
    method: 'get',
    params: query
  })
}

// 获取工资规则详情
export function getRules(id) {
  return request({
    url: '/salary/rules/' + id,
    method: 'get'
  })
}

// 获取默认规则
export function getDefaultRules() {
  return request({
    url: '/salary/rules/default',
    method: 'get'
  })
}

// 新增工资规则
export function addRules(data) {
  return request({
    url: '/salary/rules',
    method: 'post',
    data
  })
}

// 修改工资规则
export function updateRules(data) {
  return request({
    url: '/salary/rules',
    method: 'put',
    data
  })
}

// 删除工资规则
export function delRules(ids) {
  return request({
    url: '/salary/rules/' + ids,
    method: 'delete'
  })
}
