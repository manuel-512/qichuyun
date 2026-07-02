import config from '@/config'
import { getRefreshToken, getRememberMe, getToken, setRefreshToken, setToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { useUserStore } from '@/store/modules/user'
import { toast, tansParams } from '@/utils/common'
import { sanitizeBackendMessage } from '@/utils/attendanceRiskText'

let timeout = 10000
const baseUrl = config.baseUrl
let refreshTokenPromise = null
let relaunching = false
const TRUSTED_DEVICE_ID_KEY = 'trusted_device_id'
const TRUSTED_DEVICE_ID_PREFIX = 'trusted_device_id:'
const STORAGE_DATA_KEY = 'storage_data'
const STORAGE_USER_ID_KEY = 'user_id'

function getStoredUserId() {
  try {
    const storageData = uni.getStorageSync(STORAGE_DATA_KEY) || {}
    return storageData[STORAGE_USER_ID_KEY] ? String(storageData[STORAGE_USER_ID_KEY]).trim() : ''
  } catch (e) {
    return ''
  }
}

function getRequestTrustedDeviceId() {
  const userId = getStoredUserId()
  const scopedKey = userId ? `${TRUSTED_DEVICE_ID_PREFIX}${userId}` : ''
  return (scopedKey ? uni.getStorageSync(scopedKey) : '') || uni.getStorageSync(TRUSTED_DEVICE_ID_KEY) || ''
}

function appLoginMeta() {
  return {
    appClient: true,
    trustedDeviceId: getRequestTrustedDeviceId()
  }
}

function withAuthHeader(requestConfig) {
  const isToken = (requestConfig.headers || {}).isToken === false
  requestConfig.header = requestConfig.header || {}
  if (getToken() && !isToken) {
    requestConfig.header['Authorization'] = 'Bearer ' + getToken()
  }
}

function appendQueryParams(requestConfig) {
  if (requestConfig.params) {
    let url = requestConfig.url + '?' + tansParams(requestConfig.params)
    requestConfig.url = url.slice(0, -1)
  }
}

function getRequestUrl(requestConfig) {
  return requestConfig.baseUrl || baseUrl + requestConfig.url
}

function sendUniRequest(requestConfig) {
  return uni.request({
    method: requestConfig.method || 'get',
    timeout: requestConfig.timeout || timeout,
    url: getRequestUrl(requestConfig),
    data: requestConfig.data,
    header: requestConfig.header,
    dataType: 'json'
  })
}

export function hasAuthSession() {
  return !!getToken() || !!getRefreshToken()
}

export function redirectToLogin(message = '登录状态已过期，请重新登录') {
  if (relaunching) {
    return Promise.resolve()
  }
  relaunching = true
  toast(message)
  return useUserStore().logOut().catch(() => null).finally(() => {
    uni.reLaunch({ url: '/pages/login' })
    setTimeout(() => {
      relaunching = false
    }, 1000)
  })
}

export function refreshAccessTokenIfNeeded() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    return Promise.reject(new Error('NO_REFRESH_TOKEN'))
  }
  if (!refreshTokenPromise) {
    refreshTokenPromise = sendUniRequest({
      url: '/refreshToken',
      method: 'post',
      data: { refreshToken, ...appLoginMeta() },
      skipAuthRefresh: true
    }).then((response) => {
      const data = response.data || {}
      const code = data.code || 200
      const msg = sanitizeBackendMessage(errorCode[code] || data.msg || errorCode['default'], errorCode['default'])
      if (code !== 200 || !data.token) {
        throw new Error(msg)
      }
      const rememberMe = data.rememberMe === undefined ? getRememberMe() : !!data.rememberMe
      setToken(data.token)
      setRefreshToken(data.refreshToken, rememberMe)
      return data
    }).finally(() => {
      refreshTokenPromise = null
    })
  }
  return refreshTokenPromise
}

const request = config => {
  const requestConfig = config.header ? { ...config, header: { ...config.header } } : { ...config }
  const showErrorToast = requestConfig.hideErrorToast !== true
  withAuthHeader(requestConfig)
  appendQueryParams(requestConfig)

  return new Promise((resolve, reject) => {
    sendUniRequest(requestConfig).then(async (response) => {
      const data = response.data || {}
      const code = data.code || 200
      const msg = sanitizeBackendMessage(errorCode[code] || data.msg || errorCode['default'], errorCode['default'])
      if (code === 401) {
        if (requestConfig.skipAuthRefresh || requestConfig.__isRetryRequest || !getRefreshToken()) {
          await redirectToLogin()
          reject('无效的会话，或者会话已过期，请重新登录。')
          return
        }
        try {
          await refreshAccessTokenIfNeeded()
          const retryConfig = {
            ...config,
            ...(config.header ? { header: { ...config.header } } : {}),
            __isRetryRequest: true
          }
          resolve(await request(retryConfig))
          return
        } catch (error) {
          await redirectToLogin()
          reject(error)
          return
        }
      } else if (code === 500) {
        if (showErrorToast) {
          toast(msg)
        }
        reject(msg)
      } else if (code === 200) {
        resolve(data)
      } else {
        if (showErrorToast) {
          toast(msg)
        }
        reject(code)
      }
    }).catch(error => {
      let { message } = error
      if (message === 'Network Error') {
        message = '后端接口连接异常'
      } else if (message.includes('timeout')) {
        message = '系统接口请求超时'
      } else if (message.includes('Request failed with status code')) {
        message = '系统接口' + message.slice(-3) + '异常'
      }
      if (showErrorToast) {
        toast(sanitizeBackendMessage(message, '系统接口请求异常'))
      }
      reject(error)
    })
  })
}

export default request
