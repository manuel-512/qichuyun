import request from '@/utils/request'
import { buildTrustedDeviceRegisterPayload } from '@/utils/TrustedDeviceService'

const TRUSTED_DEVICE_ID_KEY = 'trusted_device_id'

async function appLoginMeta() {
  const meta = {
    appClient: true,
    trustedDeviceId: uni.getStorageSync(TRUSTED_DEVICE_ID_KEY) || ''
  }
  try {
    const candidate = await buildTrustedDeviceRegisterPayload()
    if (candidate) {
      meta.trustedDeviceCandidate = candidate
    }
  } catch (error) {
    console.warn('[trusted-device] pre-login payload skipped:', error)
  }
  return meta
}

// 登录方法
export async function login(username, password, code, uuid, rememberMe = false) {
  const data = {
    username,
    password,
    code,
    uuid,
    rememberMe,
    ...(await appLoginMeta())
  }
  return request({
    'url': '/login',
    headers: {
      isToken: false
    },
    'method': 'post',
    'data': data
  })
}

// 刷新令牌
export async function refreshToken(refreshTokenValue) {
  return request({
    url: '/refreshToken',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      refreshToken: refreshTokenValue,
      ...(await appLoginMeta())
    },
    skipAuthRefresh: true
  })
}

export function sendSmsLoginCode(phonenumber) {
  return request({
    url: '/sms/code/login',
    headers: {
      isToken: false
    },
    method: 'post',
    data: { phonenumber }
  })
}

export function sendSmsRegisterCode(phonenumber) {
  return request({
    url: '/sms/code/register',
    headers: {
      isToken: false
    },
    method: 'post',
    data: { phonenumber }
  })
}

export async function smsLogin(phonenumber, smsCode, rememberMe = false) {
  return request({
    url: '/sms/login',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      phonenumber,
      smsCode,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function smsBindFirst(ticket, username, password, rememberMe = false) {
  return request({
    url: '/sms/bind-first',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ticket,
      username,
      password,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function wechatAppLogin(code, rememberMe = false) {
  return request({
    url: '/wechat/app/login',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      code,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function appleAppLogin(data) {
  return request({
    url: '/apple/app/login',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ...data,
      ...(await appLoginMeta())
    }
  })
}

export async function bindAppleByTicket(ticket, username, password, rememberMe = false) {
  return request({
    url: '/apple/bind-by-ticket',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ticket,
      username,
      password,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function bindAppleBySmsTicket(ticket, phonenumber, smsCode, rememberMe = false) {
  return request({
    url: '/apple/bind-by-sms-ticket',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ticket,
      phonenumber,
      smsCode,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function bindWechatByTicket(ticket, username, password, rememberMe = false) {
  return request({
    url: '/wechat/bind-by-ticket',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ticket,
      username,
      password,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export async function bindWechatBySmsTicket(ticket, phonenumber, smsCode, rememberMe = false) {
  return request({
    url: '/wechat/bind-by-sms-ticket',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      ticket,
      phonenumber,
      smsCode,
      rememberMe,
      ...(await appLoginMeta())
    }
  })
}

export function bindWechatCurrentApp(code) {
  return request({
    url: '/wechat/app/bind/current',
    method: 'post',
    data: { code }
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

// 注册方法
export function register(data) {
  return request({
    url: '/register',
    headers: {
      isToken: false
    },
    method: 'post',
    data: data
  })
}

// 获取用户详细信息
export function getInfo() {
  return request({
    'url': '/getInfo',
    'method': 'get'
  })
}

// 退出方法
export function logout() {
  return request({
    'url': '/logout',
    'method': 'post'
  })
}

// 获取验证码
export function getCodeImg() {
  return request({
    'url': '/captchaImage',
    headers: {
      isToken: false
    },
    method: 'get',
    timeout: 20000
  })
}

/** 注册页：部门树（匿名） */
export function registerDeptTree() {
  return request({
    url: '/register/deptTree',
    headers: { isToken: false },
    method: 'get'
  })
}

/** 注册页：角色列表（匿名，不含 admin） */
export function registerRoleList() {
  return request({
    url: '/register/roleList',
    headers: { isToken: false },
    method: 'get'
  })
}
