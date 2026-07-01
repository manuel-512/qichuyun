import upload from '@/utils/upload'
import request from '@/utils/request'

/** 用户列表（需 system:user:list，用于客户转移选择接手人） */
export function listUser(query) {
  return request({
    url: '/system/user/list',
    method: 'get',
    params: query
  })
}

// 用户密码重置
export function updateUserPwd(oldPassword, newPassword) {
  const data = {
    oldPassword,
    newPassword
  }
  return request({
    url: '/system/user/profile/updatePwd',
    method: 'put',
    data: data
  })
}

// 查询用户个人信息
export function getUserProfile() {
  return request({
    url: '/system/user/profile',
    method: 'get'
  })
}

// 修改用户个人信息
export function updateUserProfile(data) {
  return request({
    url: '/system/user/profile',
    method: 'put',
    data: data
  })
}

// 发送个人资料手机号变更验证码
export function sendProfilePhoneCode(phonenumber) {
  return request({
    url: '/system/user/profile/phone/code',
    method: 'post',
    data: { phonenumber }
  })
}

// 用户头像上传
export function uploadAvatar(data) {
  return upload({
    url: '/system/user/profile/avatar',
    name: data.name,
    filePath: data.filePath
  })
}

// 查询角色列表（用于信息完善页面）
export function roleListSelect() {
  return request({
    url: '/system/user/roleList',
    method: 'get'
  })
}
