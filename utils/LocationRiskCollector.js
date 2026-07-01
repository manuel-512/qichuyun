import { reportAttendanceLocationRisk } from '@/api/attendanceRisk'
import { requestIosLocationRiskEvidence } from '@/platform-native/iosLocationRisk'

let lastRiskReportAt = 0
const IOS_LOCATION_HISTORY_KEY = 'attendance_ios_location_history_v1'
const IOS_HISTORY_WINDOW_MS = 30 * 60 * 1000
const IOS_HISTORY_MAX_ITEMS = 24
const IOS_IMPOSSIBLE_JUMP_MIN_DISTANCE = 2000
const IOS_IMPOSSIBLE_JUMP_MAX_SPEED = 70
const IOS_ZERO_ALTITUDE_EPSILON = 0.01

function toNumber(value, fallback = 0) {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

function calcDistance(lat1, lng1, lat2, lng2) {
  const r = 6371000
  const toRad = v => v * Math.PI / 180
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return 2 * r * Math.asin(Math.sqrt(a))
}

function getAndroidSecureInt(name) {
  // #ifdef APP-PLUS
  try {
    if (typeof plus === 'undefined' || uni.getSystemInfoSync().platform !== 'android') return null
    const Settings = plus.android.importClass('android.provider.Settings')
    const activity = plus.android.runtimeMainActivity()
    const cr = activity.getContentResolver()
    return Settings.Secure.getInt(cr, name, 0)
  } catch (e) {
    return null
  }
  // #endif
  return null
}

function getAndroidSecureString(name) {
  // #ifdef APP-PLUS
  try {
    if (typeof plus === 'undefined' || uni.getSystemInfoSync().platform !== 'android') return ''
    const Settings = plus.android.importClass('android.provider.Settings')
    const activity = plus.android.runtimeMainActivity()
    const cr = activity.getContentResolver()
    return Settings.Secure.getString(cr, name) || ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

function getDeviceMeta() {
  try {
    const info = uni.getSystemInfoSync() || {}
    return {
      appPlatform: info.platform || '',
      appVersion: info.appVersion || info.version || ''
    }
  } catch (e) {
    return { appPlatform: '', appVersion: '' }
  }
}

function readAndroidEnvironment() {
  const developerMode = getAndroidSecureInt('development_settings_enabled')
  const mockLocationEnabled = getAndroidSecureInt('mock_location')
  const mockLocationApp = getAndroidSecureString('mock_location_app')
  return {
    developerMode: developerMode === null ? null : developerMode !== 0,
    mockLocationEnabled: mockLocationEnabled === null ? null : mockLocationEnabled !== 0,
    mockLocationApp: String(mockLocationApp || '').trim()
  }
}

function isAndroidAppPlus() {
  // #ifdef APP-PLUS
  try {
    return typeof plus !== 'undefined' && uni.getSystemInfoSync().platform === 'android'
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function isIosAppPlus() {
  // #ifdef APP-PLUS
  try {
    return typeof plus !== 'undefined' && uni.getSystemInfoSync().platform === 'ios'
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function callNoArgBoolean(target, method) {
  try {
    if (!target || typeof target[method] !== 'function') return null
    return !!target[method]()
  } catch (e) {
    return null
  }
}

function readAndroidNativeLocationEvidence() {
  // #ifdef APP-PLUS
  try {
    if (!isAndroidAppPlus()) return {}
    const Context = plus.android.importClass('android.content.Context')
    const BuildVersion = plus.android.importClass('android.os.Build$VERSION')
    const activity = plus.android.runtimeMainActivity()
    const appContext = activity.getApplicationContext()
    const locationManager = appContext.getSystemService(Context.LOCATION_SERVICE)
    plus.android.importClass(locationManager)
    const providers = locationManager.getProviders(true)
    plus.android.importClass(providers)
    const size = providers.size()
    for (let i = 0; i < size; i++) {
      const provider = String(providers.get(i) || '')
      const location = locationManager.getLastKnownLocation(provider)
      if (!location) continue
      plus.android.importClass(location)
      let mocked = null
      if (BuildVersion.SDK_INT >= 31) {
        mocked = callNoArgBoolean(location, 'isMock')
      }
      if (mocked === null) {
        mocked = callNoArgBoolean(location, 'isFromMockProvider')
      }
      if (mocked === true) {
        return { mocked: true, provider }
      }
    }
  } catch (e) {
    return {}
  }
  // #endif
  return {}
}

function fileExists(path) {
  // #ifdef APP-PLUS
  try {
    const File = plus.android.importClass('java.io.File')
    const file = new File(path)
    return !!file.exists()
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function hasPackage(packageName) {
  // #ifdef APP-PLUS
  try {
    if (!isAndroidAppPlus()) return false
    const activity = plus.android.runtimeMainActivity()
    const pm = activity.getPackageManager()
    plus.android.importClass(pm)
    const directPackageInfo = pm.getPackageInfo(packageName, 0)
    if (directPackageInfo) {
      plus.android.importClass(directPackageInfo)
      if (String(directPackageInfo.packageName || '') === packageName) {
        return true
      }
    }
    const packages = pm.getInstalledPackages(0)
    plus.android.importClass(packages)
    const size = packages.size()
    for (let i = 0; i < size; i++) {
      const packageInfo = packages.get(i)
      plus.android.importClass(packageInfo)
      if (String(packageInfo.packageName || '') === packageName) {
        return true
      }
    }
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function readAndroidDeviceFlags() {
  const flags = []
  // #ifdef APP-PLUS
  try {
    if (!isAndroidAppPlus()) return flags
    const Build = plus.android.importClass('android.os.Build')
    const tags = String(Build.TAGS || '')
    const fingerprint = String(Build.FINGERPRINT || '').toLowerCase()
    const model = String(Build.MODEL || '').toLowerCase()
    const product = String(Build.PRODUCT || '').toLowerCase()
    const manufacturer = String(Build.MANUFACTURER || '').toLowerCase()
    const brand = String(Build.BRAND || '').toLowerCase()
    const device = String(Build.DEVICE || '').toLowerCase()
    if (tags.includes('test-keys')) flags.push('ROOT_BUILD_TAGS')
    if ([
      '/system/bin/su',
      '/system/xbin/su',
      '/sbin/su',
      '/su/bin/su',
      '/data/local/bin/su',
      '/data/local/xbin/su',
      '/system/app/Superuser.apk'
    ].some(fileExists)) {
      flags.push('ROOT_BINARY_FOUND')
    }
    if (hasPackage('com.topjohnwu.magisk')) flags.push('MAGISK_APP_FOUND')
    if ([
      'de.robv.android.xposed.installer',
      'org.lsposed.manager',
      'io.github.lsposed.manager',
      'me.weishu.exp',
      'com.saurik.substrate'
    ].some(hasPackage)) {
      flags.push('HOOK_FRAMEWORK_APP')
    }
    const emulatorText = `${fingerprint} ${model} ${product} ${manufacturer} ${brand} ${device}`
    if (/generic|emulator|sdk_gphone|goldfish|ranchu|vbox86|genymotion|android sdk built for/.test(emulatorText)) {
      flags.push('EMULATOR_BUILD')
    }
  } catch (e) {
    return flags
  }
  // #endif
  return Array.from(new Set(flags))
}

async function readIosLocationSourceEvidence() {
  if (!isIosAppPlus()) return {}
  try {
    const result = await requestIosLocationRiskEvidence()
    if (!result || result.skipped) return {}
    return {
      sourceInfoAvailable: result.sourceInfoAvailable === true,
      simulatedBySoftware: result.simulatedBySoftware === true,
      producedByAccessory: result.producedByAccessory === true,
      latitude: toNumber(result.latitude, null),
      longitude: toNumber(result.longitude, null),
      altitude: toNumber(result.altitude, null),
      horizontalAccuracy: toNumber(result.horizontalAccuracy, null),
      verticalAccuracy: toNumber(result.verticalAccuracy, null),
      speed: toNumber(result.speed, null),
      speedAccuracy: toNumber(result.speedAccuracy, null),
      course: toNumber(result.course, null),
      courseAccuracy: toNumber(result.courseAccuracy, null),
      timestampMillis: toNumber(result.timestampMillis, null),
      timestampAgeMillis: toNumber(result.timestampAgeMillis, null),
      sourceProbeReason: result.reason || '',
      sourceProbeSuccess: result.success === true
    }
  } catch (e) {
    return {
      sourceProbeSuccess: false,
      sourceProbeReason: e?.message || String(e)
    }
  }
}

function cleanWifiText(value) {
  const text = String(value || '').trim()
  if (text.length > 1 && text.startsWith('"') && text.endsWith('"')) {
    return text.slice(1, -1)
  }
  return text
}

function getNetworkType() {
  return new Promise(resolve => {
    uni.getNetworkType({
      success: res => resolve(res.networkType || ''),
      fail: () => resolve('')
    })
  })
}

function readWifiInfo() {
  // #ifdef APP-PLUS
  try {
    if (typeof plus === 'undefined' || uni.getSystemInfoSync().platform !== 'android') return {}
    const Context = plus.android.importClass('android.content.Context')
    const activity = plus.android.runtimeMainActivity()
    const appContext = activity.getApplicationContext()
    const wifiManager = appContext.getSystemService(Context.WIFI_SERVICE)
    plus.android.importClass(wifiManager)
    const connectionInfo = wifiManager.getConnectionInfo()
    plus.android.importClass(connectionInfo)
    return {
      wifiSsid: cleanWifiText(connectionInfo.getSSID && connectionInfo.getSSID()),
      wifiBssid: cleanWifiText(connectionInfo.getBSSID && connectionInfo.getBSSID())
    }
  } catch (e) {
    return {}
  }
  // #endif
  return {}
}

function normalizeLocation(res) {
  if (!res) return null
  const latitude = toNumber(res.latitude, NaN)
  const longitude = toNumber(res.longitude, NaN)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  const rawTimestamp = toNumber(res.timestamp || res.time || res.recordTime, 0)
  return {
    latitude,
    longitude,
    accuracy: toNumber(res.accuracy, 0),
    speed: toNumber(res.speed, 0),
    altitude: toNumber(res.altitude, 0),
    timestamp: rawTimestamp > 0 ? rawTimestamp : Date.now(),
    mocked: !!(res.isFromMockProvider || res.isMocked),
    provider: res.provider || res.locationType || ''
  }
}

function readLocationHistory() {
  if (!isIosAppPlus()) return []
  try {
    const raw = uni.getStorageSync(IOS_LOCATION_HISTORY_KEY)
    const list = Array.isArray(raw) ? raw : JSON.parse(raw || '[]')
    const cutoff = Date.now() - IOS_HISTORY_WINDOW_MS
    return list
      .map(normalizeLocation)
      .filter(item => item && item.timestamp >= cutoff)
      .slice(-IOS_HISTORY_MAX_ITEMS)
  } catch (e) {
    return []
  }
}

function writeLocationHistory(list) {
  if (!isIosAppPlus()) return
  try {
    uni.setStorageSync(IOS_LOCATION_HISTORY_KEY, list.slice(-IOS_HISTORY_MAX_ITEMS))
  } catch (e) {}
}

export function rememberLocationRiskSample(location = {}) {
  const sample = normalizeLocation(location)
  if (!sample || sample.mocked || !isIosAppPlus()) return
  const history = readLocationHistory()
  history.push(sample)
  writeLocationHistory(history)
}

function getOneLocation() {
  return new Promise(resolve => {
    uni.getLocation({
      type: 'gcj02',
      geocode: false,
      isHighAccuracy: true,
      highAccuracyExpireTime: 5000,
      success: res => resolve(normalizeLocation(res)),
      fail: () => resolve(null)
    })
  })
}

function summarizeSamples(samples) {
  let maxJumpDistance = 0
  let maxSpeedMps = 0
  for (let i = 1; i < samples.length; i++) {
    const prev = samples[i - 1]
    const curr = samples[i]
    const dist = calcDistance(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
    maxJumpDistance = Math.max(maxJumpDistance, dist)
    const seconds = Math.max(1, Math.abs((curr.timestamp || 0) - (prev.timestamp || 0)) / 1000)
    maxSpeedMps = Math.max(maxSpeedMps, dist / seconds)
  }
  return {
    maxJumpDistance: Number(maxJumpDistance.toFixed(2)),
    maxSpeedMps: Number(maxSpeedMps.toFixed(2)),
    locationStable: maxJumpDistance <= 30
  }
}

function getCoordinateSpanMeters(samples) {
  if (!Array.isArray(samples) || samples.length < 2) return 0
  let maxDistance = 0
  for (let i = 0; i < samples.length; i++) {
    for (let j = i + 1; j < samples.length; j++) {
      maxDistance = Math.max(maxDistance, calcDistance(
        samples[i].latitude,
        samples[i].longitude,
        samples[j].latitude,
        samples[j].longitude
      ))
    }
  }
  return Number(maxDistance.toFixed(2))
}

function analyzeIosLocationAttributes(samples, iosSource = {}) {
  const result = {
    suspicious: false,
    reasons: [],
    score: 0,
    coordinateSpanMeters: getCoordinateSpanMeters(samples)
  }
  if (!isIosAppPlus() || !iosSource.sourceProbeSuccess) return result

  const altitude = toNumber(iosSource.altitude, NaN)
  const horizontalAccuracy = toNumber(iosSource.horizontalAccuracy, NaN)
  const verticalAccuracy = toNumber(iosSource.verticalAccuracy, NaN)
  const speed = toNumber(iosSource.speed, NaN)
  const speedAccuracy = toNumber(iosSource.speedAccuracy, NaN)
  const course = toNumber(iosSource.course, NaN)
  const courseAccuracy = toNumber(iosSource.courseAccuracy, NaN)
  const timestampAgeMillis = toNumber(iosSource.timestampAgeMillis, 0)

  const zeroAltitude = Number.isFinite(altitude) && Math.abs(altitude) <= IOS_ZERO_ALTITUDE_EPSILON
  const invalidAltitude = Number.isFinite(verticalAccuracy) && verticalAccuracy <= 0
  const preciseHorizontal = Number.isFinite(horizontalAccuracy) && horizontalAccuracy > 0 && horizontalAccuracy <= 20
  const invalidSpeed = Number.isFinite(speed) && speed <= 0 && Number.isFinite(speedAccuracy) && speedAccuracy < 0
  const invalidCourse = Number.isFinite(course) && course < 0 && Number.isFinite(courseAccuracy) && courseAccuracy < 0
  const frozenSamples = Array.isArray(samples) && samples.length >= 3 && result.coordinateSpanMeters <= 0.5
  const freshTimestamp = timestampAgeMillis >= 0 && timestampAgeMillis <= 15000

  if (zeroAltitude) {
    result.score += 2
    result.reasons.push('ZERO_ALTITUDE')
  }
  if (invalidAltitude) {
    result.score += 2
    result.reasons.push('INVALID_VERTICAL_ACCURACY')
  }
  if (preciseHorizontal) {
    result.score += 1
    result.reasons.push('PRECISE_HORIZONTAL_ACCURACY')
  }
  if (invalidSpeed && invalidCourse) {
    result.score += 1
    result.reasons.push('INVALID_MOTION_ATTRIBUTES')
  }
  if (frozenSamples) {
    result.score += 1
    result.reasons.push('FROZEN_COORDINATES')
  }
  if (freshTimestamp) {
    result.score += 1
    result.reasons.push('FRESH_NATIVE_TIMESTAMP')
  }

  result.suspicious = zeroAltitude
    && invalidAltitude
    && preciseHorizontal
    && freshTimestamp
    && (invalidSpeed || invalidCourse || frozenSamples)
  return result
}

function summarizeHistoricalMovement(samples, history) {
  const result = {
    historicalSampleCount: history.length,
    maxHistoricalJumpDistance: 0,
    maxHistoricalSpeedMps: 0,
    impossibleJump: false
  }
  if (!samples.length || !history.length) return result
  samples.forEach(sample => {
    history.forEach(historyItem => {
      const seconds = Math.abs((sample.timestamp || 0) - (historyItem.timestamp || 0)) / 1000
      if (seconds < 5 || seconds > IOS_HISTORY_WINDOW_MS / 1000) return
      const dist = calcDistance(historyItem.latitude, historyItem.longitude, sample.latitude, sample.longitude)
      const speed = dist / Math.max(1, seconds)
      result.maxHistoricalJumpDistance = Math.max(result.maxHistoricalJumpDistance, dist)
      result.maxHistoricalSpeedMps = Math.max(result.maxHistoricalSpeedMps, speed)
      if (dist >= IOS_IMPOSSIBLE_JUMP_MIN_DISTANCE && speed >= IOS_IMPOSSIBLE_JUMP_MAX_SPEED) {
        result.impossibleJump = true
      }
    })
  })
  result.maxHistoricalJumpDistance = Number(result.maxHistoricalJumpDistance.toFixed(2))
  result.maxHistoricalSpeedMps = Number(result.maxHistoricalSpeedMps.toFixed(2))
  return result
}

export async function collectLocationRiskEvidence(context = {}) {
  const samples = []
  const first = normalizeLocation(context.currentLocation)
  if (first) samples.push(first)
  const networkType = await getNetworkType()
  const wifiInfo = readWifiInfo()

  for (let i = samples.length; i < 3; i++) {
    if (i > 0 || samples.length > 0) {
      await sleep(600)
    }
    const sample = await getOneLocation()
    if (sample) samples.push(sample)
  }

  const latest = samples[samples.length - 1] || first || {}
  const summary = summarizeSamples(samples)
  const env = readAndroidEnvironment()
  const nativeLocation = readAndroidNativeLocationEvidence()
  const androidDeviceFlags = readAndroidDeviceFlags()
  const iosSource = await readIosLocationSourceEvidence()
  const iosHistory = isIosAppPlus() ? readLocationHistory() : []
  const historicalMovement = summarizeHistoricalMovement(samples, iosHistory)
  const iosAttributeAnalysis = analyzeIosLocationAttributes(samples, iosSource)
  const flags = []
  if (samples.some(item => item.mocked) || nativeLocation.mocked) flags.push('CLIENT_MOCKED')
  if (nativeLocation.mocked) flags.push('ANDROID_NATIVE_MOCK_LOCATION')
  if (env.developerMode) {
    flags.push('DEVELOPER_MODE')
    flags.push('ANDROID_DEVELOPER_OPTIONS_ENABLED')
  }
  if (env.mockLocationEnabled) flags.push('MOCK_LOCATION_ENABLED')
  if (env.mockLocationApp) flags.push('MOCK_LOCATION_APP_SELECTED')
  androidDeviceFlags.forEach(flag => flags.push(flag))
  if (iosSource.simulatedBySoftware) flags.push('IOS_SOFTWARE_SIMULATED_LOCATION')
  if (iosSource.producedByAccessory) flags.push('IOS_LOCATION_FROM_ACCESSORY')
  if (historicalMovement.impossibleJump) flags.push('IOS_IMPOSSIBLE_LOCATION_JUMP')
  if (iosAttributeAnalysis.suspicious) flags.push('IOS_LOCATION_ATTRIBUTE_ANOMALY')
  if (toNumber(latest.accuracy, 0) > 100) flags.push('LOW_ACCURACY')
  if (summary.maxJumpDistance > 100) flags.push('LOCATION_JUMP')
  if (networkType === 'wifi' && !wifiInfo.wifiSsid && !wifiInfo.wifiBssid) flags.push('WIFI_INFO_MISSING')

  return {
    clientMocked: samples.some(item => item.mocked) || nativeLocation.mocked || iosSource.simulatedBySoftware,
    developerMode: env.developerMode,
    mockLocationEnabled: env.mockLocationEnabled,
    provider: latest.provider || nativeLocation.provider || '',
    gpsAccuracy: toNumber(latest.accuracy, 0),
    gpsSpeed: toNumber(latest.speed, 0),
    gpsAltitude: toNumber(latest.altitude, 0),
    sampleCount: samples.length,
    locationStable: summary.locationStable,
    maxJumpDistance: summary.maxJumpDistance,
    maxSpeedMps: summary.maxSpeedMps,
    historicalSampleCount: historicalMovement.historicalSampleCount,
    maxHistoricalJumpDistance: historicalMovement.maxHistoricalJumpDistance,
    maxHistoricalSpeedMps: historicalMovement.maxHistoricalSpeedMps,
    distanceToCompany: toNumber(context.distanceToCompany, 0),
    networkType,
    wifiSsid: wifiInfo.wifiSsid || '',
    wifiBssid: wifiInfo.wifiBssid || '',
    clientTimeMillis: Date.now(),
    timezoneOffsetMinutes: new Date().getTimezoneOffset(),
    ...getDeviceMeta(),
    iosLocationSource: iosSource,
    iosLocationAttributeAnalysis: iosAttributeAnalysis,
    locationHistory: iosHistory,
    riskFlags: flags,
    samples
  }
}

export function hasHardMockLocationEvidence(evidence = {}) {
  if (!evidence || typeof evidence !== 'object') return false
  if (evidence.clientMocked === true || evidence.mockLocationEnabled === true) return true
  const flags = Array.isArray(evidence.riskFlags) ? evidence.riskFlags : []
  return flags.some(flag => [
    'CLIENT_MOCKED',
    'MOCK_PROVIDER',
    'MOCK_LOCATION_ENABLED',
    'ANDROID_NATIVE_MOCK_LOCATION',
    'MOCK_LOCATION_APP_SELECTED',
    'IOS_SOFTWARE_SIMULATED_LOCATION',
    'IOS_IMPOSSIBLE_LOCATION_JUMP',
    'IOS_LOCATION_ATTRIBUTE_ANOMALY',
    'SERVER_IMPOSSIBLE_LOCATION_JUMP'
  ].includes(flag))
}

export async function reportPreparedLocationRiskEvidence(evidence = {}, extraFlags = [], options = {}) {
  const flags = Array.isArray(evidence.riskFlags) ? evidence.riskFlags.slice() : []
  ;(Array.isArray(extraFlags) ? extraFlags : [extraFlags]).forEach(flag => {
    if (flag && !flags.includes(flag)) flags.push(flag)
  })
  const payload = {
    ...evidence,
    riskFlags: flags
  }
  const now = Date.now()
  if (!options.force && now - lastRiskReportAt < 60000) {
    return { skipped: true, reason: 'throttled' }
  }
  lastRiskReportAt = now
  await reportAttendanceLocationRisk(payload)
  return { skipped: false }
}

export async function reportLocationRiskEvidence(context = {}, extraFlags = []) {
  const now = Date.now()
  if (now - lastRiskReportAt < 60000) {
    return { skipped: true, reason: 'throttled' }
  }
  const evidence = await collectLocationRiskEvidence(context)
  const flags = Array.isArray(evidence.riskFlags) ? evidence.riskFlags.slice() : []
  ;(Array.isArray(extraFlags) ? extraFlags : [extraFlags]).forEach(flag => {
    if (flag && !flags.includes(flag)) flags.push(flag)
  })
  evidence.riskFlags = flags
  return await reportPreparedLocationRiskEvidence(evidence, flags, { force: false })
}
