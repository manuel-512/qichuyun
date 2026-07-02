import { getCompileTarget, getRuntimePlatform } from './runtime.js'

export function featureSupported(data = {}) {
  return {
    supported: true,
    ...data
  }
}

export function featureUnsupported(feature, reason = '当前平台暂未实现该能力', extra = {}) {
  return {
    supported: false,
    code: 'UNSUPPORTED_PLATFORM_FEATURE',
    feature,
    reason,
    platform: getRuntimePlatform(),
    compileTarget: getCompileTarget(),
    ...extra
  }
}

export function isUnsupportedResult(result) {
  return !!result && result.supported === false && result.code === 'UNSUPPORTED_PLATFORM_FEATURE'
}
