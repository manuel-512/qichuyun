import { isHarmonyRuntime } from '../runtime.js'
import HarmonyGpsProvider from './HarmonyGpsProvider.js'

export function getLocationProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyGpsProvider
  }
  return null
}

export { HarmonyGpsProvider }
