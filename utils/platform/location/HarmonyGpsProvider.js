import { isHarmonyTestMode } from '../runtime.js'
import { featureUnsupported } from '../result.js'
import MockGpsProvider from './MockGpsProvider.js'

class HarmonyGpsProvider {
  startTracking(options = {}) {
    if (isHarmonyTestMode()) {
      return MockGpsProvider.startTracking(options)
    }
    return featureUnsupported(
      'location.backgroundTracking',
      '鸿蒙后台 GPS provider 尚未接入，当前仅提供安全降级结果'
    )
  }

  stopTracking() {
    if (isHarmonyTestMode()) {
      return MockGpsProvider.stopTracking()
    }
    return featureUnsupported(
      'location.backgroundTracking.stop',
      '鸿蒙后台 GPS provider 尚未接入，当前无需停止真实服务'
    )
  }

  getCurrentLocation() {
    if (isHarmonyTestMode()) {
      return MockGpsProvider.getCurrentLocation()
    }
    return Promise.reject(featureUnsupported(
      'location.current',
      '鸿蒙前台定位 provider 尚未接入'
    ))
  }

  getState() {
    if (isHarmonyTestMode()) {
      return MockGpsProvider.getState()
    }
    return {
      running: false,
      provider: 'harmony-gps',
      supported: false
    }
  }
}

export default new HarmonyGpsProvider()
