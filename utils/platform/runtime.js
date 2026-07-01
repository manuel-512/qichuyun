export const PLATFORM = Object.freeze({
  ANDROID: 'android',
  IOS: 'ios',
  HARMONY: 'harmony',
  UNKNOWN: 'unknown'
})

export const COMPILE_TARGET = Object.freeze({
  APP_PLUS: 'app-plus',
  APP_HARMONY: 'app-harmony',
  H5: 'h5',
  UNKNOWN: 'unknown'
})

export function normalizePlatform(platform = '') {
  const value = String(platform || '').toLowerCase()
  if (value === 'android') return PLATFORM.ANDROID
  if (value === 'ios') return PLATFORM.IOS
  if (value === 'harmony' || value === 'harmonyos' || value === 'ohos') {
    return PLATFORM.HARMONY
  }
  return PLATFORM.UNKNOWN
}

export function getRuntimePlatform() {
  try {
    return normalizePlatform(uni.getSystemInfoSync()?.platform)
  } catch (e) {
    return PLATFORM.UNKNOWN
  }
}

export function getCompileTarget() {
  let target = COMPILE_TARGET.UNKNOWN
  // #ifdef APP-PLUS
  target = COMPILE_TARGET.APP_PLUS
  // #endif
  // #ifdef APP-HARMONY
  target = COMPILE_TARGET.APP_HARMONY
  // #endif
  // #ifdef H5
  target = COMPILE_TARGET.H5
  // #endif
  return target
}

export function isHarmonyRuntime() {
  return getCompileTarget() === COMPILE_TARGET.APP_HARMONY ||
    getRuntimePlatform() === PLATFORM.HARMONY
}

export function isAppPlusRuntime() {
  return getCompileTarget() === COMPILE_TARGET.APP_PLUS
}

export function isHarmonyTestMode() {
  try {
    const runtimeScope = typeof globalThis !== 'undefined' ? globalThis : {}
    if (runtimeScope.__HARMONY_TEST_MODE__ === true) return true
    const stored = uni.getStorageSync('HARMONY_TEST_MODE')
    return stored === true || stored === 'true' || stored === '1'
  } catch (e) {
    return false
  }
}
