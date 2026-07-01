import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyNotificationProvider {
  requestPermission() {
    if (isHarmonyTestMode()) {
      return featureSupported({ granted: true, provider: 'mock-notification' })
    }
    return featureUnsupported('notification.permission', '鸿蒙通知权限 provider 尚未接入')
  }

  show(options = {}) {
    if (isHarmonyTestMode()) {
      return featureSupported({
        shown: true,
        title: options.title || '',
        content: options.content || '',
        provider: 'mock-notification'
      })
    }
    return featureUnsupported('notification.show', '鸿蒙本地通知 provider 尚未接入')
  }

  hide(options = {}) {
    if (isHarmonyTestMode()) {
      return featureSupported({
        hidden: true,
        businessType: options.businessType || '',
        provider: 'mock-notification'
      })
    }
    return featureUnsupported('notification.hide', '鸿蒙本地通知 provider 尚未接入')
  }
}

export default new HarmonyNotificationProvider()
