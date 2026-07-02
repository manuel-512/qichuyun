import config from '@/config'
import { isHarmonyRuntime } from './runtime.js'

const DEFAULT_HARMONY_FEATURES = Object.freeze({
  foregroundLocation: false,
  backgroundGps: false,
  keepAlive: false,
  wechatLogin: false,
  wechatBind: false,
  notification: false,
  trustedDevice: false
})

const HARMONY_FEATURE_MESSAGES = Object.freeze({
  foregroundLocation: '\u9e3f\u8499\u524d\u53f0\u5b9a\u4f4d\u6b63\u5728\u63a5\u5165\u4e2d',
  backgroundGps: '\u9e3f\u8499GPS\u8f68\u8ff9\u8ffd\u8e2a\u6b63\u5728\u63a5\u5165\u4e2d',
  keepAlive: '\u9e3f\u8499\u540e\u53f0\u4fdd\u6d3b\u6b63\u5728\u63a5\u5165\u4e2d',
  wechatLogin: '\u9e3f\u8499\u5fae\u4fe1\u767b\u5f55SDK\u6b63\u5728\u63a5\u5165\u4e2d',
  wechatBind: '\u9e3f\u8499\u5fae\u4fe1\u7ed1\u5b9aSDK\u6b63\u5728\u63a5\u5165\u4e2d',
  notification: '\u9e3f\u8499\u901a\u77e5\u80fd\u529b\u6b63\u5728\u63a5\u5165\u4e2d',
  trustedDevice: '\u9e3f\u8499\u8bbe\u5907\u6821\u9a8c\u6b63\u5728\u63a5\u5165\u4e2d'
})

function getRuntimeDerivedFeatures() {
  const runtime = config?.harmonyRuntime || {}
  return {
    backgroundGps: runtime.enableNativeGpsTracking === true || runtime.enableXtfGpsTracking === true,
    keepAlive: runtime.enableKeepAlivePlugin === true
  }
}

export function isHarmonyPlatform() {
  return isHarmonyRuntime()
}

export function getHarmonyFeatureState() {
  return {
    ...DEFAULT_HARMONY_FEATURES,
    ...getRuntimeDerivedFeatures(),
    ...(config?.harmonyFeatures || {})
  }
}

export function isHarmonyFeatureEnabled(featureName) {
  if (!isHarmonyPlatform()) return true
  return getHarmonyFeatureState()[featureName] === true
}

export function getHarmonyFeatureDisabledMessage(featureName) {
  return HARMONY_FEATURE_MESSAGES[featureName] ||
    '\u9e3f\u8499\u5f53\u524d\u529f\u80fd\u6682\u672a\u542f\u7528'
}
