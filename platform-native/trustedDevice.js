// #ifdef APP-PLUS
import * as trustedDeviceAppPlus from '@/uni_modules/uts-trusted-device'
// #endif

// #ifdef APP-HARMONY
import * as trustedDeviceHarmony from '@/uni_modules/uts-trusted-device'
// #endif

export function getIOSTrustedDeviceNativeModule() {
  // #ifdef APP-PLUS
  try {
    return uni.getSystemInfoSync().platform === 'ios' ? trustedDeviceAppPlus : null
  } catch (e) {
    return null
  }
  // #endif

  return null
}

export function getHarmonyTrustedDeviceNativeModule() {
  // #ifdef APP-HARMONY
  return trustedDeviceHarmony
  // #endif

  return null
}
