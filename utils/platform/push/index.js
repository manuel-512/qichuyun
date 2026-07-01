import { isHarmonyRuntime } from '../runtime.js'
import HarmonyPushProvider from './HarmonyPushProvider.js'

export function getPushProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyPushProvider
  }
  return null
}

export { HarmonyPushProvider }
