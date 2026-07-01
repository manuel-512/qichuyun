import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyFileProvider {
  chooseFile(options = {}) {
    if (isHarmonyTestMode()) {
      const file = {
        name: options.mockName || 'harmony-mock-file.xlsx',
        path: options.mockPath || '/tmp/harmony-mock-file.xlsx',
        size: Number(options.mockSize || 0),
        type: options.type || 'file'
      }
      return Promise.resolve(featureSupported({
        files: [file],
        tempFiles: [file],
        provider: 'mock-file'
      }))
    }
    return Promise.reject(featureUnsupported(
      'file.choose',
      '鸿蒙文件选择 provider 尚未接入'
    ))
  }
}

export default new HarmonyFileProvider()
