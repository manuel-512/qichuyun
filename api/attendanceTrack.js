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

export function listMyAttendanceTrackSessions(query) {
  return request({
    url: '/system/attendance-track/sessions',
    method: 'get',
    params: query
  })
}

export function getDingTalkJsapiSign(url) {
  return request({
    url: '/system/dingtalk-attendance/jsapi/sign',
    method: 'get',
    params: { url }
  })
}

export function dingtalkAuthLogin(authCode) {
  return request({
    url: '/system/dingtalk-attendance/auth/login',
    method: 'post',
    headers: {
      isToken: false
    },
    data: { authCode },
    skipAuthRefresh: true
  })
}
