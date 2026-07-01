// #ifdef APP-IOS
import * as iosLocationRiskNative from '@/uni_modules/uts-ios-location-risk'
// #endif

const IOS_LOCATION_RISK_TIMEOUT_MS = 3200

function isIosRuntime() {
  // #ifdef APP-PLUS
  try {
    return typeof plus !== 'undefined' && String((uni.getSystemInfoSync() || {}).platform || '').toLowerCase() === 'ios'
  } catch (e) {
    return false
  }
  // #endif
  return false
}

export function requestIosLocationRiskEvidence() {
  if (!isIosRuntime()) {
    return Promise.resolve({ success: false, skipped: true, reason: 'NON_IOS' })
  }

  // #ifdef APP-IOS
  return new Promise(resolve => {
    let settled = false
    const finish = payload => {
      if (settled) return
      settled = true
      resolve(payload || { success: false, reason: 'EMPTY_RESULT' })
    }
    const timer = setTimeout(() => {
      finish({ success: false, reason: 'IOS_LOCATION_RISK_TIMEOUT' })
    }, IOS_LOCATION_RISK_TIMEOUT_MS)
    try {
      if (!iosLocationRiskNative || typeof iosLocationRiskNative.requestEvidence !== 'function') {
        clearTimeout(timer)
        finish({ success: false, reason: 'IOS_LOCATION_RISK_UNAVAILABLE' })
        return
      }
      iosLocationRiskNative.requestEvidence(event => {
        clearTimeout(timer)
        finish(event)
      })
    } catch (e) {
      clearTimeout(timer)
      finish({ success: false, reason: 'IOS_LOCATION_RISK_FAILED', message: e?.message || String(e) })
    }
  })
  // #endif

  return Promise.resolve({ success: false, skipped: true, reason: 'APP_IOS_ONLY' })
}
