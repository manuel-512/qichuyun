import request from '@/utils/request'

// 全公司工资报表
export function companyReport(query) {
  return request({
    url: '/salary/report/company',
    method: 'get',
    params: query
  })
}

// 部门工资报表
export function deptReport(query) {
  return request({
    url: '/salary/report/dept',
    method: 'get',
    params: query
  })
}

// 个人工资报表
export function personalReport(employeeId) {
  return request({
    url: '/salary/report/personal/' + employeeId,
    method: 'get'
  })
}

// 全公司工资统计
export function companyStatistics(month) {
  return request({
    url: '/salary/report/statistics/company',
    method: 'get',
    params: { month }
  })
}

// 部门工资统计
export function deptStatistics(month) {
  return request({
    url: '/salary/report/statistics/dept',
    method: 'get',
    params: { month }
  })
}
