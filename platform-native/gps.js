// #ifdef APP-PLUS
import * as xtfGpsAppPlus from '@/uni_modules/xtf-gpslocation'
import * as keepLiveAppPlus from '@/uni_modules/android-keeplive'
import * as utsGpsTrackerAppPlus from '@/uni_modules/uts-gps-tracker'
// #endif

export function getXtfGpsNativeModule() {
  // #ifdef APP-PLUS
  return xtfGpsAppPlus
  // #endif

  return null
}

export function getKeepLiveNativeModule() {
  // #ifdef APP-PLUS
  return keepLiveAppPlus
  // #endif

  return null
}

export function getUtsGpsTrackerNativeModule() {
  // #ifdef APP-PLUS
  return utsGpsTrackerAppPlus
  // #endif

  return null
}
