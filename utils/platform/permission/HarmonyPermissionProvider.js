import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyPermissionProvider {
  check(permission) {
    if (isHarmonyTestMode()) {
      return featureSupported({ permission, granted: true, provider: 'mock-permission' })
    }
    return featureUnsupported('permission.check', '鸿蒙权限检查 provider 尚未接入', { permission })
  }

  request(permission) {
    if (isHarmonyTestMode()) {
      return featureSupported({ permission, granted: true, provider: 'mock-permission' })
    }
    return featureUnsupported('permission.request', '鸿蒙权限申请 provider 尚未接入', { permission })
  }

  openSettings(permission) {
    return featureUnsupported('permission.openSettings', '鸿蒙权限设置页跳转尚未接入', { permission })
  }
}

export default new HarmonyPermissionProvider()
