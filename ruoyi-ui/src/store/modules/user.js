import router from '@/router'
import { ElMessageBox, } from 'element-plus'
import { login, smsLogin, smsBindFirst, logout, getInfo } from '@/api/login'
import { getToken, setToken, removeToken } from '@/utils/auth'
import { isHttp, isEmpty } from "@/utils/validate"
import defAva from '@/assets/images/profile.jpg'

function normalizeAvatarUrl(avatar) {
  if (isEmpty(avatar)) {
    return defAva
  }
  if (isHttp(avatar)) {
    return avatar
  }
  const normalizedAvatar = avatar.startsWith("/") ? avatar : `/${avatar}`
  return `${import.meta.env.VITE_APP_BASE_API}${normalizedAvatar}`
}

function hasTokenResult(res) {
  return res && res.token
}

const useUserStore = defineStore(
  'user',
  {
    state: () => ({
      token: getToken(),
      id: '',
      name: '',
      nickName: '',
      avatar: '',
      roles: [],
      permissions: [],
      profileComplete: true,
      phonenumber: '',
      deptId: null,
      roleId: null,
      email: '',
      idCard: '',
      realName: ''
    }),
    actions: {
      // 登录
      login(userInfo) {
        const username = userInfo.username.trim()
        const password = userInfo.password
        const code = userInfo.code
        const uuid = userInfo.uuid
        return new Promise((resolve, reject) => {
          login(username, password, code, uuid).then(res => {
            setToken(res.token)
            this.token = res.token
            resolve()
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 短信验证码登录
      smsLogin(userInfo) {
        const phonenumber = userInfo.phonenumber.trim()
        const smsCode = userInfo.smsCode
        const rememberMe = !!userInfo.rememberMe
        return new Promise((resolve, reject) => {
          smsLogin(phonenumber, smsCode, rememberMe).then(res => {
            if (res.bindRequired) {
              resolve({
                bindRequired: true,
                bindTicket: res.bindTicket,
                phonenumber: res.phonenumber || phonenumber
              })
              return
            }
            if (hasTokenResult(res)) {
              setToken(res.token)
              this.token = res.token
            }
            resolve({ bindRequired: false })
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 首次短信登录绑定员工账号
      smsBindFirst(userInfo) {
        const ticket = userInfo.ticket
        const username = userInfo.username.trim()
        const password = userInfo.password
        const rememberMe = !!userInfo.rememberMe
        return new Promise((resolve, reject) => {
          smsBindFirst(ticket, username, password, rememberMe).then(res => {
            if (hasTokenResult(res)) {
              setToken(res.token)
              this.token = res.token
            }
            resolve()
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 获取用户信息
      getInfo() {
        return new Promise((resolve, reject) => {
          getInfo().then(res => {
            const user = res.user
            const avatar = normalizeAvatarUrl(user.avatar || "")
            // 权限必须与角色同步写入；仅当 roles 有值才写 permissions 会导致 permissions 一直为 []，页面上所有 v-hasPermi/依赖权限的按钮消失
            this.permissions = Array.isArray(res.permissions) ? res.permissions : []
            if (res.roles && res.roles.length > 0) {
              this.roles = res.roles
            } else {
              this.roles = ['ROLE_DEFAULT']
            }
            this.id = user.userId
            this.name = user.userName
            this.nickName = user.nickName
            this.avatar = avatar
            this.phonenumber = user.phonenumber || ''
            this.deptId = user.deptId || null
            this.roleId = user.roleId || null
            this.email = user.email || ''
            this.idCard = user.idCard || ''
            this.realName = user.realName || ''

            // 注册阶段已收集完整资料，登录后不再拦截「完善信息」
            this.profileComplete = true

            /* 初始密码提示 */
            if(res.isDefaultModifyPwd) {
              ElMessageBox.confirm('您的密码还是初始密码，请修改密码！',  '安全提示', {  confirmButtonText: '确定',  cancelButtonText: '取消',  type: 'warning' }).then(() => {
                router.push({ name: 'Profile', params: { activeTab: 'resetPwd' } })
              }).catch(() => {})
            }
            /* 过期密码提示 */
            if(!res.isDefaultModifyPwd && res.isPasswordExpired) {
              ElMessageBox.confirm('您的密码已过期，请尽快修改密码！',  '安全提示', {  confirmButtonText: '确定',  cancelButtonText: '取消',  type: 'warning' }).then(() => {
                router.push({ name: 'Profile', params: { activeTab: 'resetPwd' } })
              }).catch(() => {})
            }
            resolve(res)
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 退出系统
      logOut() {
        return new Promise((resolve, reject) => {
          logout(this.token).then(() => {
            this.token = ''
            this.roles = []
            this.permissions = []
            this.phonenumber = ''
            this.deptId = null
            this.roleId = null
            this.email = ''
            this.idCard = ''
            this.realName = ''
            removeToken()
            resolve()
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 设置token（用于微信登录等场景）
      setToken(token) {
        this.token = token
        setToken(token)
      }
    }
  })

export default useUserStore
