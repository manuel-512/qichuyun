import { defineStore } from 'pinia'
import { ref } from 'vue'
import config from '@/config'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import { isHttp, isEmpty } from "@/utils/validate"
import { getInfo, login, logout } from '@/api/login'
import {
  clearAuthStorage,
  getToken,
  setRememberMe,
  setRememberedUsername,
  setRefreshToken,
  setToken
} from '@/utils/auth'
import defAva from '@/static/images/profile.jpg'

const baseUrl = config.baseUrl

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const id = ref(storage.get(constant.id))
  const name = ref(storage.get(constant.name))
  const avatar = ref(storage.get(constant.avatar))
  const roles = ref(storage.get(constant.roles))
  const permissions = ref(storage.get(constant.permissions))
  const deptId = ref(storage.get(constant.deptId))
  const deptName = ref(storage.get(constant.deptName))
  const roleId = ref(storage.get('roleId'))
  const roleName = ref(storage.get('roleName') || '')
  const profileComplete = ref(true)

  const SET_TOKEN = (val) => {
    token.value = val
  }
  const clearLocalAuth = () => {
    SET_TOKEN('')
    SET_ROLES([])
    SET_PERMISSIONS([])
    clearAuthStorage()
    storage.clean()
  }
  const SET_ID = (val) => {
    id.value = val
    storage.set(constant.id, val)
  }
  const SET_NAME = (val) => {
    name.value = val
    storage.set(constant.name, val)
  }
  const SET_AVATAR = (val) => {
    avatar.value = val
    storage.set(constant.avatar, val)
  }
  const SET_ROLES = (val) => {
    roles.value = val
    storage.set(constant.roles, val)
  }
  const SET_PERMISSIONS = (val) => {
    permissions.value = val
    storage.set(constant.permissions, val)
  }
  const SET_DEPT_ID = (val) => {
    deptId.value = val
    storage.set(constant.deptId, val)
  }
  const SET_DEPT_NAME = (val) => {
    deptName.value = val
    storage.set(constant.deptName, val)
  }
  const SET_ROLE_ID = (val) => {
    roleId.value = val
    storage.set('roleId', val)
  }
  const SET_ROLE_NAME = (val) => {
    roleName.value = val
    storage.set('roleName', val)
  }

  // 登录
  const loginAction = (userInfo) => {
    const username = userInfo.username.trim()
    const password = userInfo.password
    const code = userInfo.code
    const uuid = userInfo.uuid
    const rememberMe = !!userInfo.rememberMe
    return new Promise((resolve, reject) => {
      login(username, password, code, uuid, rememberMe).then(res => {
        setToken(res.token)
        setRefreshToken(res.refreshToken, rememberMe)
        setRememberMe(rememberMe)
        setRememberedUsername(rememberMe ? username : '')
        SET_TOKEN(res.token)
        resolve()
      }).catch(error => {
        reject(error)
      })
    })
  }

  // 获取用户信息
  const getInfoAction = () => {
    return new Promise((resolve, reject) => {
      getInfo().then(res => {
        const user = res.user
        let avatar = user.avatar || ""
        if (!isHttp(avatar)) {
          avatar = (isEmpty(avatar)) ? defAva : baseUrl + avatar
        }
        const userid = (isEmpty(user) || isEmpty(user.userId)) ? "" : user.userId
        const username = (isEmpty(user) || isEmpty(user.nickName)) ? "" : user.nickName
        if (res.roles && res.roles.length > 0) {
          SET_ROLES(res.roles)
          SET_PERMISSIONS(res.permissions)
        } else {
          SET_ROLES(['ROLE_DEFAULT'])
        }
		SET_ID(userid)
        SET_NAME(username)
        SET_AVATAR(avatar)
        // 提取部门信息
        if (user.dept) {
          SET_DEPT_ID(user.dept.deptId || '')
          SET_DEPT_NAME(user.dept.deptName || '')
        }
        // 提取角色ID和显示名称
        if (user.roleId) {
          SET_ROLE_ID(user.roleId)
        }
        if (user.roles && user.roles.length > 0 && user.roles[0].roleName) {
          SET_ROLE_NAME(user.roles[0].roleName)
        }

        // 检查信息完整性
        const isComplete = user.phonenumber && user.roleId && user.idCard && user.realName
        profileComplete.value = isComplete

        resolve(res)
      }).catch(error => {
        reject(error)
      })
    })
  }

  // 退出系统
  const logOutAction = () => {
    return new Promise((resolve) => {
      logout().catch(() => null).finally(() => {
        clearLocalAuth()
        resolve()
      })
    })
  }

  return {
    token,
    id,
    name,
    avatar,
    roles,
    permissions,
    deptId,
    deptName,
    roleId,
    roleName,
    profileComplete,
    SET_AVATAR,
    clearLocalAuth,
    login: loginAction,
    getInfo: getInfoAction,
    logOut: logOutAction
  }
})
