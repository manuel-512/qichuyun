import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyPushProvider {
  constructor() {
    this._listener = null
  }

  getClientId() {
    if (isHarmonyTestMode()) {
      return Promise.resolve(featureSupported({
        cid: 'mock-harmony-cid',
        platform: 'harmony',
        provider: 'mock-push'
      }))
    }
    return Promise.reject(featureUnsupported(
      'push.clientId',
      '鸿蒙推送 token provider 尚未接入'
    ))
  }

  onMessage(listener) {
    this._listener = typeof listener === 'function' ? listener : null
    return featureSupported({ registered: !!this._listener, provider: 'harmony-push-placeholder' })
  }

  simulateMessage(payload = {}) {
    if (!isHarmonyTestMode() || !this._listener) {
      return featureUnsupported('push.simulateMessage', '仅测试模式支持模拟推送')
    }
    this._listener({
      type: payload.type || 'receive',
      data: payload.data || payload
    })
    return featureSupported({ emitted: true, provider: 'mock-push' })
  }
}

export default new HarmonyPushProvider()
