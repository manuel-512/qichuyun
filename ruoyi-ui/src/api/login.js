import request from '@/utils/request'

// 登录方法
export function login(username, password, code, uuid) {
  const data = {
    username,
    password,
    code,
    uuid
  }
  return request({
    url: '/login',
    headers: {
      isToken: false,
      repeatSubmit: false
    },
    method: 'post',
    data: data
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

export function smsLogin(phonenumber, smsCode, rememberMe) {
  return request({
    url: '/sms/login',
    headers: {
      isToken: false,
      repeatSubmit: false
    },
    method: 'post',
    data: {
      phonenumber,
      smsCode,
      rememberMe
    }
  })
}

// 注册方法
export function smsBindFirst(ticket, username, password, rememberMe) {
  return request({
    url: '/sms/bind-first',
    headers: {
      isToken: false,
      repeatSubmit: false
    },
    method: 'post',
    data: {
      ticket,
      username,
      password,
      rememberMe
    }
  })
}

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
    url: '/getInfo',
    method: 'get'
  })
}

// 退出方法
export function logout() {
  return request({
    url: '/logout',
    method: 'post'
  })
}

// 获取验证码
export function getCodeImg() {
  return request({
    url: '/captchaImage',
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

/** 注册页：角色列表（匿名） */
export function registerRoleList() {
  return request({
    url: '/register/roleList',
    headers: { isToken: false },
    method: 'get'
  })
}
