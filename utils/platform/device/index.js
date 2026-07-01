import { isHarmonyRuntime } from '../runtime.js'
import HarmonyTrustedDeviceProvider from './HarmonyTrustedDeviceProvider.js'

export function getTrustedDeviceProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyTrustedDeviceProvider
  }
  return null
}

export { HarmonyTrustedDeviceProvider }
