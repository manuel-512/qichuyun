import { defineStore } from 'pinia'
import { ref } from 'vue'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import { isEmpty } from "@/utils/validate"
import { resolveAvatarUrl } from '@/utils/avatarUrl'
import { getInfo, login, logout } from '@/api/login'
import {
  clearAuthStorage,
  getToken,
  setRememberMe,
  setRememberedUsername,
  setRefreshToken,
  setToken
} from '@/utils/auth'

/** 个人中心展示名统一优先真实姓名 realName，与业务字段一致 */
function resolveDisplayName(user) {
  if (isEmpty(user)) return ''
  const pick = (v) => (v != null && String(v).trim() !== '' ? String(v).trim() : '')
  const real = pick(user.realName)
  if (real) return real
  return pick(user.nickName) || pick(user.userName) || ''
}

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const id = ref(storage.get(constant.id))
  const name = ref(storage.get(constant.name))
  // 冷启动时用同一套规则纠正历史里存的 localhost / 错误前缀，避免换真机后仍指向环回地址
  const avatar = ref(resolveAvatarUrl(storage.get(constant.avatar)))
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
        if (isEmpty(user)) {
          reject(new Error('获取用户信息为空'))
          return
        }
        const avatar = resolveAvatarUrl(user.avatar)
        const userid = isEmpty(user.userId) ? '' : user.userId
        const username = resolveDisplayName(user)
        if (res.roles && res.roles.length > 0) {
          SET_ROLES(res.roles)
          SET_PERMISSIONS(res.permissions || [])
        } else {
          SET_ROLES(['ROLE_DEFAULT'])
          SET_PERMISSIONS(res.permissions || [])
        }
        SET_ID(userid)
        SET_NAME(username)
        SET_AVATAR(avatar)
        // 部门：优先嵌套 dept（与库联查一致）；缺失时至少写入 deptId 供权限矩阵等判断
        if (user.dept) {
          const did = user.dept.deptId
          SET_DEPT_ID(did != null && did !== '' ? did : (user.deptId ?? ''))
          SET_DEPT_NAME((user.dept.deptName || '').trim())
        } else {
          SET_DEPT_ID(user.deptId != null && user.deptId !== '' ? user.deptId : '')
          SET_DEPT_NAME('')
        }
        // 角色 ID 与展示名（MyBatis 常带 roles 集合）
        if (user.roleId) {
          SET_ROLE_ID(user.roleId)
        }
        if (user.roles && user.roles.length > 0) {
          const first = user.roles[0]
          if (first && first.roleName) {
            SET_ROLE_NAME(first.roleName)
          }
          if (!user.roleId && first && first.roleId) {
            SET_ROLE_ID(first.roleId)
          }
        }

        // 与 Web 一致：注册阶段已收集资料，登录后不再强制跳转「完善信息」
        profileComplete.value = true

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
        try {
          uni.$emit('userLoggedOut')
        } catch (e) { /* 非 App 环境可能没有 uni */ }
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
