import config from '@/config'

function getPlatform() {
  try {
    return uni.getSystemInfoSync().platform || ''
  } catch (e) {
    return ''
  }
}

function isHarmonyTarget(platform) {
  let compileTargetIsHarmony = false
  // #ifdef APP-HARMONY
  compileTargetIsHarmony = true
  // #endif
  const value = String(platform || '').toLowerCase()
  return compileTargetIsHarmony || value === 'harmony' || value === 'harmonyos' || value === 'ohos'
}

export function getGpsPlatformPolicy() {
  const platform = getPlatform()
  const isIOS = platform === 'ios'
  const isAndroid = platform === 'android'
  const isHarmony = isHarmonyTarget(platform)
  const iosUtsTrackingEnabled = config?.iosRuntime?.enableNativeGpsTracking === true
  const iosXtfTrackingEnabled = config?.iosRuntime?.enableXtfGpsTracking === true
  const iosNativeTrackingEnabled = iosUtsTrackingEnabled || iosXtfTrackingEnabled
  const iosTrackingMode = iosUtsTrackingEnabled
    ? 'ios-uts'
    : iosXtfTrackingEnabled
      ? 'ios-xtf'
      : 'ios-stable'
  const harmonyXtfTrackingEnabled = config?.harmonyRuntime?.enableXtfGpsTracking === true
  const harmonyForegroundLocationEnabled = config?.harmonyFeatures?.foregroundLocation === true
  const harmonyQcyNativeTrackingEnabled = config?.harmonyRuntime?.enableNativeGpsTracking === true
  const harmonyNativeTrackingEnabled = harmonyForegroundLocationEnabled || harmonyQcyNativeTrackingEnabled || harmonyXtfTrackingEnabled
  const harmonyTrackingMode = harmonyForegroundLocationEnabled
    ? 'harmony-qcy-foreground'
    : harmonyQcyNativeTrackingEnabled
      ? 'harmony-qcy-native'
    : harmonyXtfTrackingEnabled
      ? 'harmony-xtf'
      : 'harmony-stable'
  const gpsAutoStartEnabled = isHarmony
    ? harmonyNativeTrackingEnabled
    : (!isIOS || iosNativeTrackingEnabled)
  const stableModeMessage = isHarmony
    ? '鸿蒙后台 GPS 原生追踪尚未接入，当前仅保留前台定位和打卡定位'
    : iosNativeTrackingEnabled
      ? 'iOS GPS 已启用新定位链路，等待启动保护期后自动启动轨迹追踪'
      : 'iOS GPS 已切换稳定模式，当前版本暂不自动启动轨迹追踪'

  return {
    platform,
    isIOS,
    isAndroid,
    isHarmony,
    iosUtsTrackingEnabled,
    iosXtfTrackingEnabled,
    iosNativeTrackingEnabled,
    iosTrackingMode,
    harmonyXtfTrackingEnabled,
    harmonyForegroundLocationEnabled,
    harmonyQcyNativeTrackingEnabled,
    harmonyNativeTrackingEnabled,
    harmonyTrackingMode,
    gpsAutoStartEnabled,
    skipForegroundLocationUpload: isIOS,
    bootstrapDelayMs: Number(config?.iosRuntime?.gpsBootstrapDelayMs) || 12000,
    stableModeMessage
  }
}

export function isGpsAutoStartEnabled() {
  return getGpsPlatformPolicy().gpsAutoStartEnabled
}

export function shouldSkipForegroundLocationUpload() {
  return getGpsPlatformPolicy().skipForegroundLocationUpload
}
