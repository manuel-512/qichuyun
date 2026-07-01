import request from '@/utils/request'

// 查询个人考勤统计
export function getPersonalStatistics(employeeId, month) {
  return request({
    url: `/system/attendance/statistics/personal/${employeeId}/${month}`,
    method: 'get'
  })
}

// 查询部门考勤统计
export function getDepartmentStatistics(deptId, month) {
  return request({
    url: `/system/attendance/statistics/department/${deptId}/${month}`,
    method: 'get'
  })
}

// 查询全公司考勤统计
export function getCompanyStatistics(month) {
  return request({
    url: `/system/attendance/statistics/company/${month}`,
    method: 'get'
  })
}

// 查询全公司单日考勤统计
export function getCompanyDailyStatistics(date) {
  return request({
    url: '/system/attendance/statistics/company/day',
    method: 'get',
    params: { date }
  })
}

// 查询考勤异常统计
export function getAbnormalStatistics(month) {
  return request({
    url: `/system/attendance/statistics/abnormal/${month}`,
    method: 'get'
  })
}

// 查询月度考勤汇总
export function getMonthlySummary(employeeId, month) {
  return request({
    url: `/system/attendance/statistics/monthly/${employeeId}/${month}`,
    method: 'get'
  })
}

// 查询考勤月报表数据
export function getMonthlyReport(params) {
  return request({
    url: '/system/attendance/statistics/report/monthly',
    method: 'get',
    params
  })
}

// 查询月报单日详情
export function getMonthlyReportDay(params) {
  return request({
    url: '/system/attendance/statistics/report/day',
    method: 'get',
    params
  })
}

// 编辑月报单日数据
export function editMonthlyReport(data) {
  return request({
    url: '/system/attendance/statistics/report/monthly/edit',
    method: 'post',
    data
  })
}

// 导出考勤月报表
export function exportMonthlyReport(params) {
  return request({
    url: '/system/attendance/statistics/export/monthly',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 导出考勤明细
export function exportAttendanceDetails(params) {
  return request({
    url: '/system/attendance/statistics/export/details',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 导出考勤异常记录
export function exportAbnormalRecords(params) {
  return request({
    url: '/system/attendance/statistics/export/abnormal',
    method: 'get',
    params,
    responseType: 'blob'
  })
}
