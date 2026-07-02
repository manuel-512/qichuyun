import config from '@/config'
import { getQcyHarmonyLocationNativeModule } from '@/platform-native/qcyHarmonyLocation'
import { isValidCoordinate, wgs84ToGcj02 } from '@/utils/CoordinateConverter.js'
import { isHarmonyRuntime } from '@/utils/platform/runtime.js'

function getPlatform() {
  try {
    return uni.getSystemInfoSync().platform || ''
  } catch (e) {
    return ''
  }
}

function isHarmonyPlatform(platform = getPlatform()) {
  const value = String(platform || '').toLowerCase()
  return isHarmonyRuntime() || value === 'harmony' || value === 'harmonyos' || value === 'ohos'
}

function getNativeModule() {
  try {
    return getQcyHarmonyLocationNativeModule()
  } catch (e) {
    console.warn('[QCY-Harmony-GPS] native module load failed:', e)
    return null
  }
}

function normalizeResult(result, fallback = {}) {
  return {
    ...fallback,
    success: result?.success === true || result?.started === true,
    supported: result?.supported !== false,
    reason: result?.reason || result?.message || fallback.reason || '',
    raw: result || null
  }
}

function normalizeHarmonyLocationEvent(event) {
  if (!event || event.type !== 'location' || event.success !== true) return event

  const latitude = Number(event.latitude)
  const longitude = Number(event.longitude)
  if (!isValidCoordinate(latitude, longitude)) return event

  const coordinateType = String(event.coordinateType || 'wgs84').toLowerCase()
  if (coordinateType !== 'wgs84') {
    return {
      ...event,
      latitude,
      longitude,
      coordinateType: coordinateType || event.coordinateType || 'gcj02'
    }
  }

  const converted = wgs84ToGcj02(latitude, longitude)
  return {
    ...event,
    rawLatitude: latitude,
    rawLongitude: longitude,
    rawCoordinateType: event.coordinateType || 'wgs84',
    latitude: converted.lat,
    longitude: converted.lng,
    coordinateType: 'gcj02'
  }
}

function normalizeHarmonyQueueRecord(record) {
  if (!record) return null
  const latitude = Number(record.gpsLat || record.latitude)
  const longitude = Number(record.gpsLng || record.longitude)
  if (!isValidCoordinate(latitude, longitude)) return null

  const coordinateType = String(record.coordinateType || 'wgs84').toLowerCase()
  let gpsLat = latitude
  let gpsLng = longitude
  let rawLatitude = record.rawLatitude
  let rawLongitude = record.rawLongitude
  let rawCoordinateType = record.rawCoordinateType || ''

  if (coordinateType === 'wgs84') {
    const converted = wgs84ToGcj02(latitude, longitude)
    gpsLat = converted.lat
    gpsLng = converted.lng
    rawLatitude = latitude
    rawLongitude = longitude
    rawCoordinateType = record.coordinateType || 'wgs84'
  }

  return {
    employeeId: record.employeeId,
    gpsLat,
    gpsLng,
    address: record.address || '',
    accuracy: Number(record.accuracy || 0),
    speed: Number.isNaN(Number(record.speed)) ? 0 : Number(record.speed),
    recordTime: record.recordTime || new Date().toISOString().replace('T', ' ').slice(0, 19),
    trackMode: Number(record.trackMode || 1),
    isSynced: 0,
    deviceInfo: record.deviceInfo || '',
    rawLatitude,
    rawLongitude,
    rawCoordinateType,
    coordinateType: 'gcj02',
    provider: record.provider || 'qcy-harmony-location',
    nativeSequence: record.nativeSequence || record.sequence || 0
  }
}

class QcyHarmonyGpsProvider {
  constructor() {
    this._running = false
    this._lastLocation = null
    this._lastError = ''
    this._pluginVersion = ''
  }

  isHarmonyPlatform() {
    return isHarmonyPlatform()
  }

  isSupported() {
    if (!this.isHarmonyPlatform()) return false
    const mod = getNativeModule()
    return typeof mod?.getPluginVersion === 'function'
  }

  getPluginVersion() {
    try {
      const mod = getNativeModule()
      if (typeof mod?.getPluginVersion === 'function') {
        this._pluginVersion = String(mod.getPluginVersion() || '')
        return this._pluginVersion
      }
    } catch (e) {
      this._lastError = e?.message || 'getPluginVersion failed'
    }
    return this._pluginVersion || 'unavailable'
  }

  requestPermission() {
    if (!this.isSupported()) {
      return { success: false, supported: false, reason: 'qcy-harmony-location unavailable' }
    }
    try {
      const mod = getNativeModule()
      return normalizeResult(mod.requestPermission?.(), { reason: 'permission requested' })
    } catch (e) {
      this._lastError = e?.message || 'requestPermission failed'
      return { success: false, supported: true, reason: this._lastError }
    }
  }

  openSettings() {
    if (!this.isSupported()) {
      return { success: false, supported: false, reason: 'qcy-harmony-location unavailable' }
    }
    try {
      const mod = getNativeModule()
      return normalizeResult(mod.openSettings?.(), { reason: 'settings requested' })
    } catch (e) {
      this._lastError = e?.message || 'openSettings failed'
      return { success: false, supported: true, reason: this._lastError }
    }
  }

  startTracking(options = {}, callback = null) {
    const platform = getPlatform()
    if (!isHarmonyPlatform(platform)) {
      return { started: false, supported: false, reason: `not harmony platform: ${platform || 'unknown'}` }
    }

    const mod = getNativeModule()
    if (typeof mod?.startTracking !== 'function') {
      return { started: false, supported: false, reason: 'qcy-harmony-location startTracking unavailable' }
    }

    const safeOptions = {
      interval: Number(options.interval) > 0 ? Number(options.interval) : 15000,
      baseUrl: options.baseUrl || config.baseUrl,
      token: options.token || '',
      employeeId: options.employeeId || '',
      trackMode: Number(options.trackMode || 1),
      locationEngine: options.locationEngine || 'amap',
      amapKey: options.amapKey || '',
      workStartTime: options.workStartTime || '09:00',
      morningEndTime: options.morningEndTime || '11:30',
      afternoonStartTime: options.afternoonStartTime || '13:30',
      workEndTime: options.workEndTime || '17:30',
      title: options.title || 'GPS tracking',
      content: options.content || 'Recording foreground location',
      enableBackground: options.enableBackground === true,
      enableNativeQueue: options.enableNativeQueue === true,
      uploadInNative: options.uploadInNative !== false && options.enableNativeQueue === true
    }

    try {
      console.log(`[QCY-Harmony-GPS] provider startTracking platform=${platform || 'unknown'} interval=${safeOptions.interval} background=${safeOptions.enableBackground} nativeUpload=${safeOptions.uploadInNative}`)
      const result = mod.startTracking(safeOptions, (rawEvent) => {
        const event = normalizeHarmonyLocationEvent(rawEvent)
        if (event?.type === 'location' && event.success === true) {
          this._lastLocation = event
        }
        if (event?.type === 'error') {
          this._lastError = event.message || event.reason || 'native error'
        }
        if (typeof callback === 'function') callback(event)
      })
      const normalized = normalizeResult(result, { reason: 'start returned' })
      this._running = normalized.success
      this._lastError = normalized.success ? '' : normalized.reason
      return {
        started: this._running,
        supported: normalized.supported,
        reason: normalized.reason,
        result: normalized.raw
      }
    } catch (e) {
      this._running = false
      this._lastError = e?.message || 'startTracking failed'
      return { started: false, supported: true, reason: this._lastError }
    }
  }

  stopTracking() {
    try {
      const mod = getNativeModule()
      if (typeof mod?.stopTracking === 'function') {
        const result = mod.stopTracking()
        this._running = false
        return normalizeResult(result, { reason: 'stopped' })
      }
    } catch (e) {
      this._lastError = e?.message || 'stopTracking failed'
      return { success: false, supported: true, reason: this._lastError }
    }
    this._running = false
    return { success: true, supported: false, reason: 'qcy-harmony-location stopTracking unavailable' }
  }

  getCurrentLocation() {
    return new Promise((resolve, reject) => {
      const mod = getNativeModule()
      if (typeof mod?.getCurrentLocation !== 'function') {
        reject(new Error('qcy-harmony-location getCurrentLocation unavailable'))
        return
      }
      try {
        mod.getCurrentLocation((rawEvent) => {
          const event = normalizeHarmonyLocationEvent(rawEvent)
          if (event?.success === true) {
            this._lastLocation = event
            resolve(event)
            return
          }
          reject(event || new Error('harmony current location unavailable'))
        })
      } catch (e) {
        reject(e)
      }
    })
  }

  getState() {
    try {
      const mod = getNativeModule()
      if (typeof mod?.getState === 'function') {
        const nativeState = mod.getState()
        return {
          running: nativeState?.running === true,
          provider: 'qcy-harmony-location',
          supported: this.isSupported(),
          pluginVersion: nativeState?.pluginVersion || this.getPluginVersion(),
          queueSize: Number(nativeState?.queueSize || 0),
          updateCount: Number(nativeState?.updateCount || 0),
          backgroundEnabled: nativeState?.backgroundEnabled === true,
          nativeQueueEnabled: nativeState?.nativeQueueEnabled === true,
          nativeUploadEnabled: nativeState?.nativeUploadEnabled === true,
          nativeUploadInFlight: nativeState?.nativeUploadInFlight === true,
          nativeUploadSuccessCount: Number(nativeState?.nativeUploadSuccessCount || 0),
          nativeUploadFailureCount: Number(nativeState?.nativeUploadFailureCount || 0),
          nativeUploadLastAttemptAt: Number(nativeState?.nativeUploadLastAttemptAt || 0),
          nativeUploadLastAt: Number(nativeState?.nativeUploadLastAt || 0),
          nativeUploadLastError: nativeState?.nativeUploadLastError || '',
          nativeDedupSkipCount: Number(nativeState?.nativeDedupSkipCount || 0),
          nativeStaleSkipCount: Number(nativeState?.nativeStaleSkipCount || 0),
          nativeBackgroundTaskSkipCount: Number(nativeState?.nativeBackgroundTaskSkipCount || 0),
          nativePollUploadSkipCount: Number(nativeState?.nativePollUploadSkipCount || 0),
          lastNativeBackgroundTaskSkipReason: nativeState?.lastNativeBackgroundTaskSkipReason || '',
          lastLocationCallbackAt: Number(nativeState?.lastLocationCallbackAt || 0),
          lastContinuousLocationAt: Number(nativeState?.lastContinuousLocationAt || 0),
          lastPollSuccessAt: Number(nativeState?.lastPollSuccessAt || 0),
          lastFreshLocationAt: Number(nativeState?.lastFreshLocationAt || 0),
          lastNativeQueuedAt: Number(nativeState?.lastNativeQueuedAt || 0),
          freshnessWatchdogRestartCount: Number(nativeState?.freshnessWatchdogRestartCount || 0),
          freshnessWatchdogLastReason: nativeState?.freshnessWatchdogLastReason || '',
          permissionRequestInFlight: nativeState?.permissionRequestInFlight === true,
          permissionRequestCount: Number(nativeState?.permissionRequestCount || 0),
          permissionRequestLastAt: Number(nativeState?.permissionRequestLastAt || 0),
          permissionRequestLastError: nativeState?.permissionRequestLastError || '',
          permissionRequestLastResult: nativeState?.permissionRequestLastResult || '',
          permissionSettingInFlight: nativeState?.permissionSettingInFlight === true,
          permissionSettingCount: Number(nativeState?.permissionSettingCount || 0),
          permissionSettingLastAt: Number(nativeState?.permissionSettingLastAt || 0),
          permissionSettingLastError: nativeState?.permissionSettingLastError || '',
          permissionSettingLastResult: nativeState?.permissionSettingLastResult || '',
          backgroundTaskActive: nativeState?.backgroundTaskActive === true,
          backgroundTaskStarting: nativeState?.backgroundTaskStarting === true,
          backgroundTaskStartCount: Number(nativeState?.backgroundTaskStartCount || 0),
          backgroundTaskStopCount: Number(nativeState?.backgroundTaskStopCount || 0),
          backgroundTaskHasLocation: nativeState?.backgroundTaskHasLocation === true,
          backgroundTaskHasDataTransfer: nativeState?.backgroundTaskHasDataTransfer === true,
          backgroundTaskUseStructuredRequest: nativeState?.backgroundTaskUseStructuredRequest === true,
          backgroundTaskModeSupported: nativeState?.backgroundTaskModeSupported === true,
          backgroundTaskReportedSuspendState: nativeState?.backgroundTaskReportedSuspendState === true,
          backgroundTaskRequestLastResult: nativeState?.backgroundTaskRequestLastResult || '',
          backgroundTaskLastError: nativeState?.backgroundTaskLastError || '',
          locationEngine: nativeState?.locationEngine || 'amap',
          amapLocationActive: nativeState?.amapLocationActive === true,
          amapLocationStartCount: Number(nativeState?.amapLocationStartCount || 0),
          amapLocationStopCount: Number(nativeState?.amapLocationStopCount || 0),
          amapLocationRestartCount: Number(nativeState?.amapLocationRestartCount || 0),
          amapLocationLastAt: Number(nativeState?.amapLocationLastAt || 0),
          amapLocationLastError: nativeState?.amapLocationLastError || '',
          amapAllowsBackgroundLocationUpdates: nativeState?.amapAllowsBackgroundLocationUpdates === true,
          amapContinuousTaskActive: nativeState?.amapContinuousTaskActive === true,
          amapContinuousTaskStartCount: Number(nativeState?.amapContinuousTaskStartCount || 0),
          amapContinuousTaskStopCount: Number(nativeState?.amapContinuousTaskStopCount || 0),
          amapContinuousTaskLastError: nativeState?.amapContinuousTaskLastError || '',
          locationSubscriptionActive: nativeState?.locationSubscriptionActive === true,
          locationSubscriptionStartCount: Number(nativeState?.locationSubscriptionStartCount || 0),
          locationSubscriptionRestartCount: Number(nativeState?.locationSubscriptionRestartCount || 0),
          locationSubscriptionLastAt: Number(nativeState?.locationSubscriptionLastAt || 0),
          locationSubscriptionLastError: nativeState?.locationSubscriptionLastError || '',
          nativePollEnabled: nativeState?.nativePollEnabled === true,
          nativePollInFlight: nativeState?.nativePollInFlight === true,
          nativePollCount: Number(nativeState?.nativePollCount || 0),
          nativePollLastAt: Number(nativeState?.nativePollLastAt || 0),
          nativePollStartedAt: Number(nativeState?.nativePollStartedAt || 0),
          nativePollLastError: nativeState?.nativePollLastError || '',
          nativePollInterval: Number(nativeState?.nativePollInterval || 0),
          maxQueueSize: Number(nativeState?.maxQueueSize || 0),
          lastLocation: this._lastLocation,
          lastError: this._lastError
        }
      }
    } catch (e) {
      this._lastError = e?.message || 'getState failed'
    }
    return {
      running: this._running,
      provider: 'qcy-harmony-location',
      supported: this.isSupported(),
      pluginVersion: this.getPluginVersion(),
      queueSize: 0,
      updateCount: 0,
      backgroundEnabled: false,
      nativeQueueEnabled: false,
      nativeUploadEnabled: false,
      nativeUploadInFlight: false,
      nativeUploadSuccessCount: 0,
      nativeUploadFailureCount: 0,
      nativeUploadLastAttemptAt: 0,
      nativeUploadLastAt: 0,
      nativeUploadLastError: '',
      nativeDedupSkipCount: 0,
      nativeStaleSkipCount: 0,
      nativeBackgroundTaskSkipCount: 0,
      nativePollUploadSkipCount: 0,
      lastNativeBackgroundTaskSkipReason: '',
      lastLocationCallbackAt: 0,
      lastContinuousLocationAt: 0,
      lastPollSuccessAt: 0,
      lastFreshLocationAt: 0,
      lastNativeQueuedAt: 0,
      freshnessWatchdogRestartCount: 0,
      freshnessWatchdogLastReason: '',
      permissionRequestInFlight: false,
      permissionRequestCount: 0,
      permissionRequestLastAt: 0,
      permissionRequestLastError: '',
      permissionRequestLastResult: '',
      permissionSettingInFlight: false,
      permissionSettingCount: 0,
      permissionSettingLastAt: 0,
      permissionSettingLastError: '',
      permissionSettingLastResult: '',
      backgroundTaskActive: false,
      backgroundTaskStarting: false,
      backgroundTaskStartCount: 0,
      backgroundTaskStopCount: 0,
      backgroundTaskHasLocation: false,
      backgroundTaskHasDataTransfer: false,
      backgroundTaskUseStructuredRequest: false,
      backgroundTaskModeSupported: false,
      backgroundTaskReportedSuspendState: false,
      backgroundTaskRequestLastResult: '',
      backgroundTaskLastError: '',
      locationEngine: 'amap',
      amapLocationActive: false,
      amapLocationStartCount: 0,
      amapLocationStopCount: 0,
      amapLocationRestartCount: 0,
      amapLocationLastAt: 0,
      amapLocationLastError: '',
      amapAllowsBackgroundLocationUpdates: false,
      amapContinuousTaskActive: false,
      amapContinuousTaskStartCount: 0,
      amapContinuousTaskStopCount: 0,
      amapContinuousTaskLastError: '',
      locationSubscriptionActive: false,
      locationSubscriptionStartCount: 0,
      locationSubscriptionRestartCount: 0,
      locationSubscriptionLastAt: 0,
      locationSubscriptionLastError: '',
      nativePollEnabled: false,
      nativePollInFlight: false,
      nativePollCount: 0,
      nativePollLastAt: 0,
      nativePollStartedAt: 0,
      nativePollLastError: '',
      nativePollInterval: 0,
      maxQueueSize: 0,
      lastLocation: this._lastLocation,
      lastError: this._lastError
    }
  }

  flushQueue() {
    try {
      const mod = getNativeModule()
      if (typeof mod?.flushQueue !== 'function') {
        return { success: true, supported: false, records: [], queueSize: 0, flushedCount: 0 }
      }
      const result = mod.flushQueue() || {}
      const records = Array.isArray(result.records)
        ? result.records.map(normalizeHarmonyQueueRecord).filter(Boolean)
        : []
      return {
        success: result.success !== false,
        supported: result.supported !== false,
        records,
        queueSize: Number(result.queueSize || 0),
        flushedCount: Number(result.flushedCount || records.length),
        backgroundEnabled: result.backgroundEnabled === true,
        nativeQueueEnabled: result.nativeQueueEnabled === true,
        nativeUploadEnabled: result.nativeUploadEnabled === true,
        nativeUploadInFlight: result.nativeUploadInFlight === true,
        nativeUploadSuccessCount: Number(result.nativeUploadSuccessCount || 0),
        nativeUploadFailureCount: Number(result.nativeUploadFailureCount || 0),
        nativeUploadLastAttemptAt: Number(result.nativeUploadLastAttemptAt || 0),
        nativeUploadLastAt: Number(result.nativeUploadLastAt || 0),
        nativeUploadLastError: result.nativeUploadLastError || '',
        nativeDedupSkipCount: Number(result.nativeDedupSkipCount || 0),
        nativeStaleSkipCount: Number(result.nativeStaleSkipCount || 0),
        nativeBackgroundTaskSkipCount: Number(result.nativeBackgroundTaskSkipCount || 0),
        nativePollUploadSkipCount: Number(result.nativePollUploadSkipCount || 0),
        lastNativeBackgroundTaskSkipReason: result.lastNativeBackgroundTaskSkipReason || '',
        lastLocationCallbackAt: Number(result.lastLocationCallbackAt || 0),
        lastContinuousLocationAt: Number(result.lastContinuousLocationAt || 0),
        lastPollSuccessAt: Number(result.lastPollSuccessAt || 0),
        lastFreshLocationAt: Number(result.lastFreshLocationAt || 0),
        lastNativeQueuedAt: Number(result.lastNativeQueuedAt || 0),
        freshnessWatchdogRestartCount: Number(result.freshnessWatchdogRestartCount || 0),
        freshnessWatchdogLastReason: result.freshnessWatchdogLastReason || '',
        backgroundTaskActive: result.backgroundTaskActive === true,
        backgroundTaskStarting: result.backgroundTaskStarting === true,
        backgroundTaskHasLocation: result.backgroundTaskHasLocation === true,
        backgroundTaskHasDataTransfer: result.backgroundTaskHasDataTransfer === true,
        backgroundTaskUseStructuredRequest: result.backgroundTaskUseStructuredRequest === true,
        backgroundTaskModeSupported: result.backgroundTaskModeSupported === true,
        backgroundTaskReportedSuspendState: result.backgroundTaskReportedSuspendState === true,
        backgroundTaskRequestLastResult: result.backgroundTaskRequestLastResult || '',
        backgroundTaskLastError: result.backgroundTaskLastError || '',
        locationSubscriptionActive: result.locationSubscriptionActive === true,
        locationSubscriptionStartCount: Number(result.locationSubscriptionStartCount || 0),
        locationSubscriptionRestartCount: Number(result.locationSubscriptionRestartCount || 0),
        locationSubscriptionLastAt: Number(result.locationSubscriptionLastAt || 0),
        locationSubscriptionLastError: result.locationSubscriptionLastError || '',
        nativePollEnabled: result.nativePollEnabled === true,
        nativePollInFlight: result.nativePollInFlight === true,
        nativePollCount: Number(result.nativePollCount || 0),
        nativePollLastAt: Number(result.nativePollLastAt || 0),
        nativePollStartedAt: Number(result.nativePollStartedAt || 0),
        nativePollLastError: result.nativePollLastError || '',
        raw: result
      }
    } catch (e) {
      this._lastError = e?.message || 'flushQueue failed'
      return { success: false, supported: true, records: [], queueSize: 0, flushedCount: 0, reason: this._lastError }
    }
  }
}

export default new QcyHarmonyGpsProvider()
