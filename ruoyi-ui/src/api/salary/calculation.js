import request from '@/utils/request'

// 查询工资列表
export function listSalary(query) {
  return request({
    url: '/salary/calculation/list',
    method: 'get',
    params: query
  })
}

// 获取工资详情
export function getSalary(id) {
  return request({
    url: '/salary/calculation/' + id,
    method: 'get'
  })
}

// 计算单个员工工资
export function calculateSalary(employeeId, month) {
  return request({
    url: '/salary/calculation/calculate',
    method: 'post',
    params: { employeeId, month }
  })
}

// 批量计算全公司工资
export function batchCalculate(month) {
  return request({
    url: '/salary/calculation/batchCalculate',
    method: 'post',
    params: { month }
  })
}

// 重新计算工资
export function recalculateSalary(id) {
  return request({
    url: '/salary/calculation/recalculate/' + id,
    method: 'post'
  })
}

// 删除工资记录
export function delSalary(ids) {
  return request({
    url: '/salary/calculation/' + ids,
    method: 'delete'
  })
}
