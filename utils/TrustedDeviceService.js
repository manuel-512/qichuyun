import {
  bindPrimaryTrustedDevice,
  createTrustedDeviceChallenge,
  logTrustedDeviceDiagnostic,
  registerTrustedDevice
} from '@/api/trustedDevice'
import { getToken } from '@/utils/auth'
import {
  ensureTrustedDeviceKeyPair,
  getTrustedDeviceDiagnostics,
  getTrustedDeviceKeyAlgorithm,
  getTrustedDeviceLastError,
  getTrustedDeviceNativeIdentifier,
  getTrustedDevicePublicKey,
  isTrustedDeviceCryptoSupported,
  signTrustedDeviceChallenge
} from '@/utils/TrustedDeviceCrypto'

const STORAGE_DEVICE_ID = 'trusted_device_id'
const STORAGE_DEVICE_STATUS = 'trusted_device_status'
const STORAGE_DEVICE_ID_PREFIX = 'trusted_device_id:'
const STORAGE_DEVICE_STATUS_PREFIX = 'trusted_device_status:'
const STORAGE_DATA_KEY = 'storage_data'
const STORAGE_USER_ID_KEY = 'user_id'
const STORAGE_INSTALL_ID = 'trusted_device_install_id'
const STORAGE_LAST_DIAGNOSTIC = 'trusted_device_last_diagnostic'
const STORAGE_LAST_DIAGNOSTIC_REPORT = 'trusted_device_last_diagnostic_report'
const REMOTE_DIAGNOSTIC_INTERVAL = 60000
const REMOTE_DIAGNOSTIC_STAGES = [
  'unsupported',
  'keypair_failed',
  'register_failed',
  'register_empty',
  'challenge_failed',
  'challenge_invalid',
  'sign_failed'
]

function randomId(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`
}

function normalizeStorageUserId(userId = '') {
  return userId === null || userId === undefined ? '' : String(userId).trim()
}

function getStorageUserId() {
  try {
    const storageData = uni.getStorageSync(STORAGE_DATA_KEY) || {}
    return normalizeStorageUserId(storageData[STORAGE_USER_ID_KEY])
  } catch (e) {
    return ''
  }
}

function scopedStorageKey(prefix, userId = '') {
  const resolvedUserId = normalizeStorageUserId(userId) || getStorageUserId()
  return resolvedUserId ? `${prefix}${resolvedUserId}` : ''
}

function getOrCreateInstallId() {
  let installId = uni.getStorageSync(STORAGE_INSTALL_ID)
  if (!installId) {
    installId = randomId('install')
    uni.setStorageSync(STORAGE_INSTALL_ID, installId)
  }
  return installId
}

function readSystemInfo() {
  try {
    return uni.getSystemInfoSync() || {}
  } catch (e) {
    return {}
  }
}

function isIosPlatform() {
  return (readSystemInfo().platform || '').toLowerCase() === 'ios'
}

function isHarmonyPlatform() {
  const platform = (readSystemInfo().platform || '').toLowerCase()
  return platform === 'harmony' || platform === 'harmonyos' || platform === 'ohos'
}

function normalizeError(error) {
  if (!error) return ''
  const message = error.errMsg || error.msg || error.message || String(error)
  return String(message).replace(/\s+/g, ' ').slice(0, 120)
}

function normalizeDiagnosticValue(value, maxLength = 160) {
  if (value === null || value === undefined) return ''
  if (typeof value === 'boolean') return value
  if (typeof value === 'number') return Number.isFinite(value) ? value : 0
  return String(value).replace(/\s+/g, ' ').slice(0, maxLength)
}

function shouldReportDiagnosticStage(stage) {
  return REMOTE_DIAGNOSTIC_STAGES.indexOf(stage) !== -1
}

function getDiagnosticSignature(record) {
  return [
    record.stage,
    record.error,
    record.nativeError,
    record.iosLastError,
    record.iosCryptoMode,
    record.iosSupported,
    record.iosNativeSupported,
    record.iosWebCryptoSupported
  ].map(v => normalizeDiagnosticValue(v, 80)).join('|')
}

function buildDiagnosticPayload(record) {
  return {
    stage: normalizeDiagnosticValue(record.stage, 40),
    error: normalizeDiagnosticValue(record.error, 180),
    nativeError: normalizeDiagnosticValue(record.nativeError, 180),
    platform: normalizeDiagnosticValue(record.platform, 32),
    appPlus: !!record.appPlus,
    android: !!record.android,
    ios: !!record.ios,
    supported: !!record.supported,
    iosSupported: !!record.iosSupported,
    iosNativeSupported: !!record.iosNativeSupported,
    iosNativeModuleLoaded: !!record.iosNativeModuleLoaded,
    iosNativeMethods: normalizeDiagnosticValue(record.iosNativeMethods, 120),
    iosWebCryptoSupported: !!record.iosWebCryptoSupported,
    iosCryptoMode: normalizeDiagnosticValue(record.iosCryptoMode, 32),
    iosDeviceIdentifier: normalizeDiagnosticValue(record.iosDeviceIdentifier, 32),
    iosFallbackDeviceIdentifier: normalizeDiagnosticValue(record.iosFallbackDeviceIdentifier, 32),
    iosLastError: normalizeDiagnosticValue(record.iosLastError, 180),
    harmony: !!record.harmony,
    harmonySupported: !!record.harmonySupported,
    harmonyNativeSupported: !!record.harmonyNativeSupported,
    harmonyWebCryptoSupported: !!record.harmonyWebCryptoSupported,
    harmonyCryptoMode: normalizeDiagnosticValue(record.harmonyCryptoMode, 32),
    harmonyDeviceIdentifier: normalizeDiagnosticValue(record.harmonyDeviceIdentifier, 32),
    harmonyFallbackDeviceIdentifier: normalizeDiagnosticValue(record.harmonyFallbackDeviceIdentifier, 32),
    harmonyLastError: normalizeDiagnosticValue(record.harmonyLastError, 180),
    deviceId: normalizeDiagnosticValue(record.deviceId, 64),
    status: normalizeDiagnosticValue(record.status, 32)
  }
}

function reportTrustedDeviceDiagnostic(record) {
  if (!record || (!isIosPlatform() && !isHarmonyPlatform()) || !shouldReportDiagnosticStage(record.stage) || !getToken()) {
    return
  }
  const signature = getDiagnosticSignature(record)
  const now = Date.now()
  try {
    const last = uni.getStorageSync(STORAGE_LAST_DIAGNOSTIC_REPORT) || {}
    if (last.signature === signature && now - Number(last.time || 0) < REMOTE_DIAGNOSTIC_INTERVAL) {
      return
    }
    uni.setStorageSync(STORAGE_LAST_DIAGNOSTIC_REPORT, { signature, time: now })
  } catch (e) {}

  logTrustedDeviceDiagnostic(buildDiagnosticPayload(record), { hideErrorToast: true })
    .catch(error => {
      console.warn('[trusted-device][ios] diagnostic report skipped:', error)
    })
}

function saveTrustedDeviceDiagnostic(stage, error = null, extra = {}) {
  if (!isIosPlatform() && !isHarmonyPlatform()) return null
  const diagnostics = getTrustedDeviceDiagnostics()
  const record = {
    time: new Date().toISOString(),
    stage,
    error: normalizeError(error),
    nativeError: getTrustedDeviceLastError() || diagnostics.iosLastError || '',
    ...diagnostics,
    ...extra
  }
  try {
    uni.setStorageSync(STORAGE_LAST_DIAGNOSTIC, record)
  } catch (e) {}
  console.warn('[trusted-device][ios]', record)
  reportTrustedDeviceDiagnostic(record)
  return record
}

export function getLastTrustedDeviceDiagnostic() {
  return uni.getStorageSync(STORAGE_LAST_DIAGNOSTIC) || null
}

function readAndroidId() {
  // #ifdef APP-PLUS
  try {
    if (typeof plus === 'undefined' || uni.getSystemInfoSync().platform !== 'android') return ''
    const Settings = plus.android.importClass('android.provider.Settings')
    const activity = plus.android.runtimeMainActivity()
    const cr = activity.getContentResolver()
    return Settings.Secure.getString(cr, Settings.Secure.ANDROID_ID) || ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

function getStableDeviceId() {
  // #ifdef APP-PLUS
  try {
    if (typeof plus !== 'undefined' && plus.device && plus.device.uuid) {
      return plus.device.uuid || ''
    }
  } catch (e) {}
  // #endif
  return ''
}

function normalizeIdentityPart(value, maxLength = 80) {
  if (value === null || value === undefined) return ''
  return String(value).trim().toLowerCase().replace(/\s+/g, ' ').slice(0, maxLength)
}

function buildHarmonyRecoveryFingerprint(info) {
  const platform = normalizeIdentityPart(info.platform || 'harmonyos', 32)
  if (platform !== 'harmony' && platform !== 'harmonyos' && platform !== 'ohos') {
    return ''
  }
  const brand = normalizeIdentityPart(info.brand || info.deviceBrand || '', 60)
  const model = normalizeIdentityPart(info.model || info.deviceModel || '', 80)
  if (!brand || !model) return ''
  return ['harmony-profile-v1', 'harmonyos', brand, model].join('|')
}

function buildIOSRecoveryFingerprint(info, nativeDeviceId) {
  const platform = normalizeIdentityPart(info.platform || 'ios', 32)
  if (platform !== 'ios') {
    return ''
  }
  const brand = normalizeIdentityPart(info.brand || info.deviceBrand || 'apple', 60)
  const model = normalizeIdentityPart(info.model || info.deviceModel || '', 80)
  const identifier = normalizeIdentityPart(nativeDeviceId || '', 120)
  if (!model || !identifier) return ''
  return ['ios-profile-v1', brand || 'apple', model, identifier].join('|')
}

function buildIOSDeviceFingerprint(info, nativeDeviceId) {
  const platform = normalizeIdentityPart(info.platform || 'ios', 32)
  if (platform !== 'ios') {
    return ''
  }
  const brand = normalizeIdentityPart(info.brand || info.deviceBrand || 'apple', 60)
  const model = normalizeIdentityPart(info.model || info.deviceModel || '', 80)
  const identifier = normalizeIdentityPart(nativeDeviceId || '', 120)
  if (!model || !identifier) return ''
  return ['ios', brand || 'apple', model, identifier].join('|')
}

function getDeviceMeta() {
  const info = readSystemInfo()
  const installId = getOrCreateInstallId()
  const androidId = readAndroidId()
  const nativeDeviceId = getTrustedDeviceNativeIdentifier()
  const stableDeviceId = getStableDeviceId()
  const fingerprintDeviceId = nativeDeviceId || stableDeviceId
  const platform = info.platform || 'app'
  const deviceModel = [info.brand, info.model || info.deviceModel].filter(Boolean).join(' ') || 'unknown'
  const appVersion = info.appVersion || info.version || ''
  const primaryDeviceAnchor = androidId || fingerprintDeviceId
  const iosDeviceFingerprint = buildIOSDeviceFingerprint(info, nativeDeviceId)
  const legacyFingerprint = [androidId, stableDeviceId].filter(Boolean).length ? [
    platform,
    info.brand || '',
    info.model || info.deviceModel || '',
    info.system || '',
    androidId,
    stableDeviceId
  ].filter(Boolean).join('|') : ''
  return {
    platform,
    deviceModel,
    appVersion,
    installId,
    recoveryFingerprint: buildIOSRecoveryFingerprint(info, nativeDeviceId) || buildHarmonyRecoveryFingerprint(info),
    deviceFingerprint: iosDeviceFingerprint || (primaryDeviceAnchor ? [
      platform,
      info.brand || '',
      info.model || info.deviceModel || '',
      androidId || '',
      androidId ? '' : fingerprintDeviceId
    ].filter(Boolean).join('|') : ''),
    legacyDeviceFingerprint: legacyFingerprint
  }
}

export function saveTrustedDevice(device, userId = '') {
  if (!device || !device.deviceId) return
  uni.setStorageSync(STORAGE_DEVICE_ID, device.deviceId)
  uni.setStorageSync(STORAGE_DEVICE_STATUS, device.status || '')
  const deviceIdKey = scopedStorageKey(STORAGE_DEVICE_ID_PREFIX, userId)
  const statusKey = scopedStorageKey(STORAGE_DEVICE_STATUS_PREFIX, userId)
  if (deviceIdKey) {
    uni.setStorageSync(deviceIdKey, device.deviceId)
  }
  if (statusKey) {
    uni.setStorageSync(statusKey, device.status || '')
  }
}

export function clearTrustedDevice(userId = '') {
  const deviceIdKey = scopedStorageKey(STORAGE_DEVICE_ID_PREFIX, userId)
  const statusKey = scopedStorageKey(STORAGE_DEVICE_STATUS_PREFIX, userId)
  if (deviceIdKey) {
    uni.removeStorageSync(deviceIdKey)
  }
  if (statusKey) {
    uni.removeStorageSync(statusKey)
  }
  uni.removeStorageSync(STORAGE_DEVICE_ID)
  uni.removeStorageSync(STORAGE_DEVICE_STATUS)
}

export function getLocalTrustedDeviceId(userId = '') {
  const deviceIdKey = scopedStorageKey(STORAGE_DEVICE_ID_PREFIX, userId)
  return (deviceIdKey ? uni.getStorageSync(deviceIdKey) : '') || uni.getStorageSync(STORAGE_DEVICE_ID) || ''
}

export function getLocalTrustedDeviceStatus(userId = '') {
  const statusKey = scopedStorageKey(STORAGE_DEVICE_STATUS_PREFIX, userId)
  return (statusKey ? uni.getStorageSync(statusKey) : '') || uni.getStorageSync(STORAGE_DEVICE_STATUS) || ''
}

export function isTrustedDeviceSupported() {
  return isTrustedDeviceCryptoSupported()
}

export async function buildTrustedDeviceRegisterPayload(perfTrace = null) {
  if (!isTrustedDeviceSupported()) {
    saveTrustedDeviceDiagnostic('unsupported')
    return null
  }
  await (perfTrace ? perfTrace.measure('trustedDevice.keypair', () => ensureTrustedDeviceKeyPair()) : ensureTrustedDeviceKeyPair())
  const publicKey = await (perfTrace ? perfTrace.measure('trustedDevice.publicKey', () => getTrustedDevicePublicKey()) : getTrustedDevicePublicKey())
  return {
    publicKey,
    keyAlgorithm: getTrustedDeviceKeyAlgorithm(),
    ...getDeviceMeta()
  }
}

export async function ensureTrustedDeviceRegistered({ silent = true, force = false, preferLocal = false, perfTrace = null } = {}) {
  if (!isTrustedDeviceSupported()) {
    saveTrustedDeviceDiagnostic('unsupported')
    if (!silent) {
      uni.showToast({ title: '当前设备暂不支持可信设备校验', icon: 'none' })
      throw new Error('当前设备暂不支持可信设备校验，请更新APP后重试')
    }
    return null
  }

  const localDeviceId = getLocalTrustedDeviceId()
  if (preferLocal && !force && localDeviceId) {
    return {
      deviceId: localDeviceId,
      status: getLocalTrustedDeviceStatus()
    }
  }

  let payload
  try {
    payload = await buildTrustedDeviceRegisterPayload(perfTrace)
  } catch (error) {
    saveTrustedDeviceDiagnostic('keypair_failed', error)
    if (silent && isIosPlatform()) {
      console.warn('[trusted-device][ios] keypair skipped silently:', error)
      return null
    }
    throw error
  }

  let res
  try {
    res = await (perfTrace
      ? perfTrace.measure('trustedDevice.registerRequest', () => registerTrustedDevice(payload, { hideErrorToast: silent }))
      : registerTrustedDevice(payload, { hideErrorToast: silent }))
  } catch (error) {
    saveTrustedDeviceDiagnostic('register_failed', error)
    if (silent) {
      console.warn('[trusted-device] register skipped silently:', error)
      return null
    }
    throw error
  }
  const device = res.data || res
  if (!device || !device.deviceId) {
    saveTrustedDeviceDiagnostic('register_empty')
    if (!silent) {
      throw new Error('手机校验注册未完成，请重新登录后再试')
    }
    return null
  }
  saveTrustedDevice(device)
  saveTrustedDeviceDiagnostic('registered', null, {
    deviceId: device?.deviceId || '',
    status: device?.status || ''
  })
  if (!silent && device && device.status && device.status !== 'active') {
    uni.showToast({ title: '新设备待审核，暂不能用于强校验打卡', icon: 'none' })
  }
  return device
}

export async function bindCurrentDeviceAsPrimary({ silent = false, perfTrace = null } = {}) {
  const payload = await buildTrustedDeviceRegisterPayload(perfTrace)
  if (!payload) {
    throw new Error('当前手机身份信息不完整，无法绑定主考勤设备')
  }
  const res = await (perfTrace
    ? perfTrace.measure('trustedDevice.bindPrimaryRequest', () => bindPrimaryTrustedDevice(payload, { hideErrorToast: silent }))
    : bindPrimaryTrustedDevice(payload, { hideErrorToast: silent }))
  const device = res.data || res
  if (!device || !device.deviceId) {
    throw new Error('主考勤设备绑定未完成，请重新登录后再试')
  }
  saveTrustedDevice(device)
  saveTrustedDeviceDiagnostic('first_primary_bound', null, {
    deviceId: device.deviceId,
    status: device.status || ''
  })
  return device
}

async function createClockTrustedDeviceChallenge(deviceId, silent, perfTrace = null) {
  const request = () => createTrustedDeviceChallenge({
    deviceId,
    purpose: 'clock'
  }, { hideErrorToast: silent })
  return await (perfTrace ? perfTrace.measure('trustedDevice.challengeRequest', request) : request())
}

function markTrustedDeviceError(error, stage) {
  if (error && typeof error === 'object') {
    try {
      error.trustedDeviceStage = stage
    } catch (e) {}
  }
  return error
}

function getTrustedDeviceErrorStage(error) {
  if (error && typeof error === 'object' && error.trustedDeviceStage) {
    return error.trustedDeviceStage
  }
  if (String(error?.message || error) === 'TRUSTED_DEVICE_CHALLENGE_INVALID') {
    return 'challenge_invalid'
  }
  return ''
}

function canSkipTrustedDeviceError(error, silent) {
  if (!silent) return false
  const stage = getTrustedDeviceErrorStage(error)
  if (stage === 'challenge_failed') return true
  if (stage === 'sign_failed') return isIosPlatform()
  return false
}

async function attachSignedTrustedDeviceChallenge(data, deviceId, silent, perfTrace = null) {
  data.trustedDeviceId = deviceId

  let challengeRes
  try {
    challengeRes = await createClockTrustedDeviceChallenge(deviceId, silent, perfTrace)
  } catch (error) {
    saveTrustedDeviceDiagnostic('challenge_failed', error, { deviceId })
    markTrustedDeviceError(error, 'challenge_failed')
    throw error
  }

  const challengeData = challengeRes.data || challengeRes
  if (!challengeData.challenge || !challengeData.challengeId) {
    const error = new Error('TRUSTED_DEVICE_CHALLENGE_INVALID')
    saveTrustedDeviceDiagnostic('challenge_invalid', error, { deviceId })
    markTrustedDeviceError(error, 'challenge_invalid')
    throw error
  }

  let signature
  try {
    signature = await (perfTrace
      ? perfTrace.measure('trustedDevice.signChallenge', () => signTrustedDeviceChallenge(challengeData.challenge))
      : signTrustedDeviceChallenge(challengeData.challenge))
  } catch (error) {
    saveTrustedDeviceDiagnostic('sign_failed', error, { deviceId })
    markTrustedDeviceError(error, 'sign_failed')
    throw error
  }

  data.trustedChallengeId = challengeData.challengeId
  data.trustedSignature = signature
  saveTrustedDeviceDiagnostic('signed', null, { deviceId })
  return data
}

export async function attachTrustedDeviceSignature(data, { silent = true, perfTrace = null } = {}) {
  if (!isTrustedDeviceSupported()) {
    saveTrustedDeviceDiagnostic('unsupported')
    if (!silent) {
      throw new Error('当前设备暂不支持手机校验，请更新APP后重试')
    }
    return data
  }

  const deviceId = getLocalTrustedDeviceId() ||
    (await ensureTrustedDeviceRegistered({ silent, force: true, perfTrace }))?.deviceId
  if (!deviceId) {
    saveTrustedDeviceDiagnostic('register_empty')
    if (!silent) {
      throw new Error('手机校验未完成，请重新登录后再打卡')
    }
    return data
  }

  try {
    return await attachSignedTrustedDeviceChallenge(data, deviceId, true, perfTrace)
  } catch (error) {
    let refreshedDeviceId = ''
    try {
      const refreshedDevice = await ensureTrustedDeviceRegistered({ silent, force: true, perfTrace })
      refreshedDeviceId = refreshedDevice?.deviceId || getLocalTrustedDeviceId()
    } catch (registerError) {
      if (!silent) {
        throw registerError
      }
      console.warn('[trusted-device] refresh skipped silently:', registerError)
    }

    if (!refreshedDeviceId) {
      if (canSkipTrustedDeviceError(error, silent)) {
        console.warn('[trusted-device] challenge skipped silently:', error)
        return data
      }
      throw error
    }

    try {
      return await attachSignedTrustedDeviceChallenge(data, refreshedDeviceId, silent, perfTrace)
    } catch (retryError) {
      if (canSkipTrustedDeviceError(retryError, silent)) {
        console.warn('[trusted-device] challenge retry skipped silently:', retryError)
        return data
      }
      throw retryError
    }
  }
}
