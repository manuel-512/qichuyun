import request from '@/utils/request'

// 登录方法
export function login(username, password, code, uuid, rememberMe = false) {
  const data = {
    username,
    password,
    code,
    uuid,
    rememberMe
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
export function refreshToken(refreshTokenValue) {
  return request({
    url: '/refreshToken',
    headers: {
      isToken: false
    },
    method: 'post',
    data: {
      refreshToken: refreshTokenValue
    },
    skipAuthRefresh: true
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
