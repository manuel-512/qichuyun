import {
  COMPILE_TARGET,
  PLATFORM,
  getCompileTarget,
  getRuntimePlatform,
  isAppPlusRuntime,
  isHarmonyRuntime,
  isHarmonyTestMode,
  normalizePlatform
} from './runtime.js'
import { getLocationProvider } from './location/index.js'
import { getPushProvider } from './push/index.js'
import { getNotificationProvider } from './notification/index.js'
import { getFileProvider } from './file/index.js'
import { getPermissionProvider } from './permission/index.js'
import { getTrustedDeviceProvider } from './device/index.js'
import { getStreamProvider } from './network/index.js'

export {
  COMPILE_TARGET,
  PLATFORM,
  getCompileTarget,
  getRuntimePlatform,
  isAppPlusRuntime,
  isHarmonyRuntime,
  isHarmonyTestMode,
  normalizePlatform
}

export function getPlatformAdapters() {
  return {
    platform: getRuntimePlatform(),
    compileTarget: getCompileTarget(),
    isHarmony: isHarmonyRuntime(),
    isHarmonyTestMode: isHarmonyTestMode(),
    location: getLocationProvider(),
    push: getPushProvider(),
    notification: getNotificationProvider(),
    file: getFileProvider(),
    permission: getPermissionProvider(),
    trustedDevice: getTrustedDeviceProvider(),
    stream: getStreamProvider()
  }
}
