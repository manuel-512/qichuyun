import { isHarmonyRuntime } from '../runtime.js'
import HarmonyPermissionProvider from './HarmonyPermissionProvider.js'

export function getPermissionProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyPermissionProvider
  }
  return null
}

export { HarmonyPermissionProvider }
