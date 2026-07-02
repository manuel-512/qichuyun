import request from '@/utils/request'

export function getWechatConfig() {
  return request({
    url: '/wechat/config',
    method: 'get',
    headers: { isToken: false }
  })
}

export function getWechatWebLoginUrl(params = {}) {
  return request({
    url: '/wechat/web/login-url',
    method: 'get',
    params,
    headers: { isToken: false }
  })
}

export function consumeWechatLoginTicket(data) {
  return request({
    url: '/wechat/login/consume',
    method: 'post',
    data,
    headers: { isToken: false }
  })
}

export function bindWechatByTicket(data) {
  return request({
    url: '/wechat/bind-by-ticket',
    method: 'post',
    data,
    headers: { isToken: false }
  })
}

export function bindWechatBySmsTicket(data) {
  return request({
    url: '/wechat/bind-by-sms-ticket',
    method: 'post',
    data,
    headers: { isToken: false }
  })
}

export function bindWechatCurrent(data) {
  return request({
    url: '/wechat/bind/current',
    method: 'post',
    data
  })
}

export function getWechatBindStatus() {
  return request({
    url: '/wechat/bind/status',
    method: 'get'
  })
}

export function unbindWechat() {
  return request({
    url: '/wechat/unbind',
    method: 'post',
    data: {}
  })
}
