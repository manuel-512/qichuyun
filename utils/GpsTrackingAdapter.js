import LocationService from '@/utils/LocationServiceV2.js'
import { getGpsPlatformPolicy } from '@/utils/GpsPlatformPolicy'

export function getGpsTrackingMode() {
  const policy = getGpsPlatformPolicy()
  if (policy.isIOS) {
    return policy.iosTrackingMode || (policy.iosNativeTrackingEnabled ? 'ios-native' : 'ios-stable')
  }
  if (policy.isAndroid) {
    return 'android-native'
  }
  return 'js-fallback'
}

export function canAutoStartGpsTracking() {
  const policy = getGpsPlatformPolicy()
  return policy.gpsAutoStartEnabled
}

export function startUnifiedGpsTracking({ interval = 15000, callback = null, trackMode = 1, source = 'unknown' } = {}) {
  const policy = getGpsPlatformPolicy()
  if (!policy.gpsAutoStartEnabled) {
    console.warn(`[GPS适配] 已阻止自动启动 source=${source} mode=${getGpsTrackingMode()}`)
    return {
      started: false,
      mode: getGpsTrackingMode(),
      reason: policy.stableModeMessage
    }
  }

  LocationService.startTracking(interval, callback, trackMode)
  return {
    started: !!LocationService.isTracking,
    mode: getGpsTrackingMode(),
    reason: LocationService.isTracking ? 'started' : 'not-started'
  }
}

export function stopUnifiedGpsTracking() {
  LocationService.stopTracking()
  return {
    stopped: !LocationService.isTracking,
    mode: getGpsTrackingMode()
  }
}

export function getUnifiedGpsTrackingState() {
  const policy = getGpsPlatformPolicy()
  return {
    mode: getGpsTrackingMode(),
    isTracking: !!LocationService.isTracking,
    trackingEmployeeId: LocationService.trackingEmployeeId || null,
    gpsAutoStartEnabled: policy.gpsAutoStartEnabled,
    stableModeMessage: policy.stableModeMessage
  }
}
