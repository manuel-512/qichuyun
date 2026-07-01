import { isHarmonyRuntime } from '../runtime.js'
import HarmonyFileProvider from './HarmonyFileProvider.js'

export function getFileProvider() {
  if (isHarmonyRuntime()) {
    return HarmonyFileProvider
  }
  return null
}

export { HarmonyFileProvider }
