import { getHarmonyFeatureDisabledMessage, isHarmonyFeatureEnabled } from '@/utils/platform/HarmonyFeatureFlags'

function requestUniWechatCode() {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      onlyAuthorize: true,
      success: (res) => {
        const code = res?.code || res?.authResult?.code
        if (code) {
          resolve(code)
        } else {
          reject(new Error('未获取到微信授权code'))
        }
      },
      fail: reject
    })
  })
}

// #ifdef APP-PLUS
const appPlusWechatProvider = {
  async requestWechatCode() {
    return requestUniWechatCode()
  }
}
// #endif

// #ifdef APP-HARMONY
const appHarmonyWechatProvider = {
  async requestWechatCode(featureName = 'wechatLogin') {
    if (!isHarmonyFeatureEnabled(featureName)) {
      throw new Error(getHarmonyFeatureDisabledMessage(featureName))
    }
    return requestUniWechatCode()
  }
}
// #endif

export function getWechatLoginProvider() {
  // #ifdef APP-HARMONY
  return appHarmonyWechatProvider
  // #endif

  // #ifdef APP-PLUS
  return appPlusWechatProvider
  // #endif

  return null
}
