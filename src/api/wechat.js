import request from '@/utils/request'

// 获取微信登录配置
export function getWechatConfig() {
  return request({
    url: '/wechat/config',
    method: 'get',
    headers: {
      isToken: false
    }
  })
}

// 生成微信登录二维码
export function generateQrCode() {
  return request({
    url: '/wechat/qrcode',
    method: 'get',
    headers: {
      isToken: false
    }
  })
}

// 检查扫码状态
export function checkScanStatus(sceneCode) {
  return request({
    url: '/wechat/check',
    method: 'get',
    params: { sceneCode },
    headers: {
      isToken: false
    }
  })
}

// 微信直接登录（通过openid）
export function wechatLogin(openid) {
  return request({
    url: '/wechat/login',
    method: 'post',
    params: { openid },
    headers: {
      isToken: false
    }
  })
}

// 模拟扫码（测试用）
export function mockScan(sceneCode, openid) {
  return request({
    url: '/wechat/mock/scan',
    method: 'post',
    params: { sceneCode, openid },
    headers: {
      isToken: false
    }
  })
}

// 模拟确认登录（测试用）
export function mockConfirm(sceneCode, userId) {
  return request({
    url: '/wechat/mock/confirm',
    method: 'post',
    params: { sceneCode, userId },
    headers: {
      isToken: false
    }
  })
}

// 获取微信绑定状态
export function getWechatBindStatus() {
  return request({
    url: '/wechat/bind/status',
    method: 'get'
  })
}

// 绑定微信
export function bindWechat(data) {
  return request({
    url: '/wechat/bind',
    method: 'post',
    params: data
  })
}

// 解绑微信
export function unbindWechat() {
  return request({
    url: '/wechat/unbind',
    method: 'post'
  })
}
