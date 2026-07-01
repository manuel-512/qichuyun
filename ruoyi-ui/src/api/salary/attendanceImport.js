import request from '@/utils/request'

// 导入考勤Excel
export function importAttendanceExcel(data) {
  return request({
    url: '/system/attendance/import/data',
    method: 'post',
    data: data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 查询导入日志列表
export function listImportLog(query) {
  return request({
    url: '/system/attendance/import/log',
    method: 'get',
    params: query
  })
}
