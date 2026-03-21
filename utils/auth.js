const TokenKey = 'App-Token'
const RefreshTokenKey = 'App-Refresh-Token'
const RememberMeKey = 'App-Remember-Me'
const RememberedUsernameKey = 'App-Remembered-Username'

let sessionRefreshToken = ''

export function getToken() {
  return uni.getStorageSync(TokenKey)
}

export function setToken(token) {
  return uni.setStorageSync(TokenKey, token)
}

export function removeToken() {
  return uni.removeStorageSync(TokenKey)
}

export function getRefreshToken() {
  return sessionRefreshToken || uni.getStorageSync(RefreshTokenKey)
}

export function setRefreshToken(refreshToken, rememberMe = false) {
  sessionRefreshToken = refreshToken || ''
  if (rememberMe && refreshToken) {
    uni.setStorageSync(RefreshTokenKey, refreshToken)
    return
  }
  uni.removeStorageSync(RefreshTokenKey)
}

export function removeRefreshToken() {
  sessionRefreshToken = ''
  return uni.removeStorageSync(RefreshTokenKey)
}

export function getRememberMe() {
  return !!uni.getStorageSync(RememberMeKey)
}

export function setRememberMe(rememberMe) {
  return uni.setStorageSync(RememberMeKey, !!rememberMe)
}

export function removeRememberMe() {
  return uni.removeStorageSync(RememberMeKey)
}

export function getRememberedUsername() {
  return uni.getStorageSync(RememberedUsernameKey)
}

export function setRememberedUsername(username) {
  if (username) {
    return uni.setStorageSync(RememberedUsernameKey, username)
  }
  return uni.removeStorageSync(RememberedUsernameKey)
}

export function clearAuthStorage() {
  removeToken()
  removeRefreshToken()
  removeRememberMe()
  setRememberedUsername('')
}
