import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyStreamProvider {
  request(options = {}) {
    if (isHarmonyTestMode()) {
      if (typeof options.onMessage === 'function') {
        options.onMessage({ content: options.mockContent || 'mock harmony stream message' })
      }
      if (typeof options.onComplete === 'function') {
        options.onComplete()
      }
      return featureSupported({ started: true, provider: 'mock-stream' })
    }
    return featureUnsupported(
      'network.streamRequest',
      '鸿蒙流式请求 provider 尚未接入'
    )
  }
}

export default new HarmonyStreamProvider()
