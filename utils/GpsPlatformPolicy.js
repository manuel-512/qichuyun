import config from '@/config'

function getPlatform() {
  try {
    return uni.getSystemInfoSync().platform || ''
  } catch (e) {
    return ''
  }
}

export function getGpsPlatformPolicy() {
  const platform = getPlatform()
  const isIOS = platform === 'ios'
  const isAndroid = platform === 'android'
  const iosUtsTrackingEnabled = config?.iosRuntime?.enableNativeGpsTracking === true
  const iosXtfTrackingEnabled = config?.iosRuntime?.enableXtfGpsTracking === true
  const iosNativeTrackingEnabled = iosUtsTrackingEnabled || iosXtfTrackingEnabled
  const iosTrackingMode = iosUtsTrackingEnabled
    ? 'ios-uts'
    : iosXtfTrackingEnabled
      ? 'ios-xtf'
      : 'ios-stable'

  return {
    platform,
    isIOS,
    isAndroid,
    iosUtsTrackingEnabled,
    iosXtfTrackingEnabled,
    iosNativeTrackingEnabled,
    iosTrackingMode,
    gpsAutoStartEnabled: !isIOS || iosNativeTrackingEnabled,
    skipForegroundLocationUpload: isIOS,
    bootstrapDelayMs: Number(config?.iosRuntime?.gpsBootstrapDelayMs) || 12000,
    stableModeMessage: iosNativeTrackingEnabled
      ? 'iOS GPS 已启用新定位链路，等待启动保护期后自动启动轨迹追踪'
      : 'iOS GPS 已切换稳定模式，当前版本暂不自动启动轨迹追踪'
  }
}

export function isGpsAutoStartEnabled() {
  return getGpsPlatformPolicy().gpsAutoStartEnabled
}

export function shouldSkipForegroundLocationUpload() {
  return getGpsPlatformPolicy().skipForegroundLocationUpload
}
