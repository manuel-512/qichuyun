import request from '@/utils/request'

export function reportAttendanceLocationRisk(data) {
  return request({
    url: '/system/location-risk/report',
    method: 'post',
    data,
    hideErrorToast: true
  })
}
