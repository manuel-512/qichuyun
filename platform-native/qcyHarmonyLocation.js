// #ifdef APP-HARMONY
import * as qcyHarmonyLocationHarmony from '@/uni_modules/qcy-harmony-location'
// #endif

export function getQcyHarmonyLocationNativeModule() {
  // #ifdef APP-HARMONY
  return qcyHarmonyLocationHarmony
  // #endif

  return null
}
