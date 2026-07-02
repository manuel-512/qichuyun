import { isHarmonyRuntime } from '../runtime.js'
import HarmonyNotificationProvider from './HarmonyNotificationProvider.js'

export function getNotificationProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyNotificationProvider
  }
  return null
}

export { HarmonyNotificationProvider }
