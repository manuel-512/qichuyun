import request from '@/utils/request'

export function startAttendanceTrack(data) {
  return request({
    url: '/system/attendance-track/start',
    method: 'post',
    data
  })
}

export function heartbeatAttendanceTrack(sessionId, data) {
  return request({
    url: `/system/attendance-track/${sessionId}/heartbeat`,
    method: 'post',
    data
  })
}

export function closeAttendanceTrack(sessionId, data) {
  return request({
    url: `/system/attendance-track/${sessionId}/close`,
    method: 'post',
    data
  })
}

export function scanInterruptedTrackSessions() {
  return request({
    url: '/system/attendance-track/interrupt-scan',
    method: 'post'
  })
}

export function listAttendanceTrackSessions(query) {
  return request({
    url: '/system/attendance-track/sessions',
    method: 'get',
    params: query
  })
}

export function getAttendanceTrackSession(id) {
  return request({
    url: `/system/attendance-track/sessions/${id}`,
    method: 'get'
  })
}

export function listAttendanceTrackPoints(query) {
  return request({
    url: '/system/attendance-track/points',
    method: 'get',
    params: query
  })
}

export function processAttendanceTrackSession(id, data) {
  return request({
    url: `/system/attendance-track/sessions/${id}/process`,
    method: 'put',
    data
  })
}
