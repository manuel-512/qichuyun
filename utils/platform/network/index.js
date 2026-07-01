import { isHarmonyRuntime } from '../runtime.js'
import HarmonyStreamProvider from './HarmonyStreamProvider.js'

export function getStreamProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyStreamProvider
  }
  return null
}

export { HarmonyStreamProvider }
