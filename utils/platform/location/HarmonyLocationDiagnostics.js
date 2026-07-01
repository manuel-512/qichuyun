import { isHarmonyRuntime } from '@/utils/platform/runtime'
import { getHarmonyFeatureState, isHarmonyFeatureEnabled } from '@/utils/platform/HarmonyFeatureFlags'
import QcyHarmonyGpsProvider from '@/utils/platform/location/QcyHarmonyGpsProvider'
import { calcDistance } from '@/utils/CoordinateConverter.js'

function safeCall(factory, fallback) {
  try {
    return factory()
  } catch (e) {
    return fallback
  }
}

function normalizeLocation(location) {
  if (!location) return null
  const latitude = Number(location.latitude)
  const longitude = Number(location.longitude)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  const rawLatitude = Number(location.rawLatitude)
  const rawLongitude = Number(location.rawLongitude)
  const hasRawCoordinate = Number.isFinite(rawLatitude) && Number.isFinite(rawLongitude)
  return {
    latitude,
    longitude,
    rawLatitude: hasRawCoordinate ? rawLatitude : null,
    rawLongitude: hasRawCoordinate ? rawLongitude : null,
    accuracy: Number(location.accuracy || 0),
    speed: Number(location.speed || 0),
    timestamp: location.timestamp || location.timeStamp || Date.now(),
    sourceType: Number(location.sourceType || 0),
    sourceTypeName: location.sourceTypeName || '',
    provider: location.provider || 'qcy-harmony-location',
    coordinateType: location.coordinateType || 'wgs84',
    rawCoordinateType: location.rawCoordinateType || '',
    coordinateOffsetMeters: hasRawCoordinate ? calcDistance(rawLatitude, rawLongitude, latitude, longitude) : 0
  }
}

export function getHarmonyLocationDiagnostics(locationService = null) {
  const isHarmony = isHarmonyRuntime()
  const features = getHarmonyFeatureState()
  const serviceState = safeCall(() => locationService?.getDebugState?.(), {})
  const providerState = safeCall(() => QcyHarmonyGpsProvider.getState(), {
    running: false,
    supported: false,
    pluginVersion: 'unavailable',
    queueSize: 0,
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
    backgroundTaskHasLocation: false,
    backgroundTaskHasDataTransfer: false,
    backgroundTaskUseStructuredRequest: false,
    backgroundTaskModeSupported: false,
    backgroundTaskReportedSuspendState: false,
    backgroundTaskRequestLastResult: '',
    backgroundTaskLastError: '',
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
    lastLocation: null,
    lastError: ''
  })

  const lastLocation = normalizeLocation(providerState?.lastLocation) ||
    normalizeLocation(serviceState?.lastLocation)

  return {
    isHarmony,
    visible: isHarmony,
    foregroundLocationEnabled: isHarmonyFeatureEnabled('foregroundLocation'),
    backgroundGpsEnabled: features.backgroundGps === true,
    keepAliveEnabled: features.keepAlive === true,
    provider: providerState?.provider || 'qcy-harmony-location',
    providerSupported: providerState?.supported === true,
    providerRunning: providerState?.running === true,
    pluginVersion: providerState?.pluginVersion || 'unavailable',
    coordinateType: lastLocation?.coordinateType || 'wgs84',
    cacheSize: Number(serviceState?.cacheSize || 0),
    unsyncedSize: Number(serviceState?.unsyncedSize || 0),
    nativeQueueEnabled: providerState?.nativeQueueEnabled === true || serviceState?.harmonyNativeQueueEnabled === true,
    nativeQueueSize: Number(providerState?.queueSize || serviceState?.harmonyNativeQueueSize || 0),
    nativeFlushCount: Number(serviceState?.harmonyNativeFlushCount || 0),
    nativeUploadEnabled: providerState?.nativeUploadEnabled === true || serviceState?.harmonyNativeUploadEnabled === true,
    nativeUploadInFlight: providerState?.nativeUploadInFlight === true || serviceState?.harmonyNativeUploadInFlight === true,
    nativeUploadSuccessCount: Number(providerState?.nativeUploadSuccessCount || serviceState?.harmonyNativeUploadSuccessCount || 0),
    nativeUploadFailureCount: Number(providerState?.nativeUploadFailureCount || serviceState?.harmonyNativeUploadFailureCount || 0),
    nativeUploadLastAttemptAt: Number(providerState?.nativeUploadLastAttemptAt || serviceState?.harmonyNativeUploadLastAttemptAt || 0),
    nativeUploadLastAt: Number(providerState?.nativeUploadLastAt || serviceState?.harmonyNativeUploadLastAt || 0),
    nativeUploadLastError: providerState?.nativeUploadLastError || serviceState?.harmonyNativeUploadLastError || '',
    nativeDedupSkipCount: Number(providerState?.nativeDedupSkipCount || 0),
    lastLocationCallbackAt: Number(providerState?.lastLocationCallbackAt || serviceState?.harmonyLastLocationCallbackAt || 0),
    lastContinuousLocationAt: Number(providerState?.lastContinuousLocationAt || serviceState?.harmonyLastContinuousLocationAt || 0),
    lastPollSuccessAt: Number(providerState?.lastPollSuccessAt || serviceState?.harmonyLastPollSuccessAt || 0),
    lastFreshLocationAt: Number(providerState?.lastFreshLocationAt || serviceState?.harmonyLastFreshLocationAt || 0),
    lastNativeQueuedAt: Number(providerState?.lastNativeQueuedAt || serviceState?.harmonyLastNativeQueuedAt || 0),
    freshnessWatchdogRestartCount: Number(providerState?.freshnessWatchdogRestartCount || serviceState?.harmonyFreshnessWatchdogRestartCount || 0),
    freshnessWatchdogLastReason: providerState?.freshnessWatchdogLastReason || serviceState?.harmonyFreshnessWatchdogLastReason || '',
    permissionRequestInFlight: providerState?.permissionRequestInFlight === true || serviceState?.harmonyPermissionRequestInFlight === true,
    permissionRequestCount: Number(providerState?.permissionRequestCount || serviceState?.harmonyPermissionRequestCount || 0),
    permissionRequestLastAt: Number(providerState?.permissionRequestLastAt || serviceState?.harmonyPermissionRequestLastAt || 0),
    permissionRequestLastError: providerState?.permissionRequestLastError || serviceState?.harmonyPermissionRequestLastError || '',
    permissionRequestLastResult: providerState?.permissionRequestLastResult || serviceState?.harmonyPermissionRequestLastResult || '',
    permissionSettingInFlight: providerState?.permissionSettingInFlight === true,
    permissionSettingCount: Number(providerState?.permissionSettingCount || 0),
    permissionSettingLastAt: Number(providerState?.permissionSettingLastAt || 0),
    permissionSettingLastError: providerState?.permissionSettingLastError || '',
    permissionSettingLastResult: providerState?.permissionSettingLastResult || '',
    backgroundTaskActive: providerState?.backgroundTaskActive === true || serviceState?.harmonyBackgroundTaskActive === true,
    backgroundTaskStarting: providerState?.backgroundTaskStarting === true || serviceState?.harmonyBackgroundTaskStarting === true,
    backgroundTaskStartCount: Number(providerState?.backgroundTaskStartCount || serviceState?.harmonyBackgroundTaskStartCount || 0),
    backgroundTaskStopCount: Number(providerState?.backgroundTaskStopCount || serviceState?.harmonyBackgroundTaskStopCount || 0),
    backgroundTaskHasLocation: providerState?.backgroundTaskHasLocation === true || serviceState?.harmonyBackgroundTaskHasLocation === true,
    backgroundTaskHasDataTransfer: providerState?.backgroundTaskHasDataTransfer === true || serviceState?.harmonyBackgroundTaskHasDataTransfer === true,
    backgroundTaskUseStructuredRequest: providerState?.backgroundTaskUseStructuredRequest === true || serviceState?.harmonyBackgroundTaskUseStructuredRequest === true,
    backgroundTaskModeSupported: providerState?.backgroundTaskModeSupported === true || serviceState?.harmonyBackgroundTaskModeSupported === true,
    backgroundTaskReportedSuspendState: providerState?.backgroundTaskReportedSuspendState === true || serviceState?.harmonyBackgroundTaskReportedSuspendState === true,
    backgroundTaskRequestLastResult: providerState?.backgroundTaskRequestLastResult || serviceState?.harmonyBackgroundTaskRequestLastResult || '',
    backgroundTaskLastError: providerState?.backgroundTaskLastError || serviceState?.harmonyBackgroundTaskLastError || '',
    locationSubscriptionActive: providerState?.locationSubscriptionActive === true || serviceState?.harmonyLocationSubscriptionActive === true,
    locationSubscriptionStartCount: Number(providerState?.locationSubscriptionStartCount || serviceState?.harmonyLocationSubscriptionStartCount || 0),
    locationSubscriptionRestartCount: Number(providerState?.locationSubscriptionRestartCount || serviceState?.harmonyLocationSubscriptionRestartCount || 0),
    locationSubscriptionLastAt: Number(providerState?.locationSubscriptionLastAt || serviceState?.harmonyLocationSubscriptionLastAt || 0),
    locationSubscriptionLastError: providerState?.locationSubscriptionLastError || serviceState?.harmonyLocationSubscriptionLastError || '',
    nativePollEnabled: providerState?.nativePollEnabled === true || serviceState?.harmonyNativePollEnabled === true,
    nativePollInFlight: providerState?.nativePollInFlight === true || serviceState?.harmonyNativePollInFlight === true,
    nativePollCount: Number(providerState?.nativePollCount || serviceState?.harmonyNativePollCount || 0),
    nativePollLastAt: Number(providerState?.nativePollLastAt || serviceState?.harmonyNativePollLastAt || 0),
    nativePollStartedAt: Number(providerState?.nativePollStartedAt || serviceState?.harmonyNativePollStartedAt || 0),
    nativePollLastError: providerState?.nativePollLastError || serviceState?.harmonyNativePollLastError || '',
    nativePollInterval: Number(providerState?.nativePollInterval || serviceState?.harmonyNativePollInterval || 0),
    harmonyLastNativeEventAt: Number(serviceState?.harmonyLastNativeEventAt || 0),
    keepAliveRunning: serviceState?.harmonyKeepAliveRunning === true,
    keepAliveLastCheckAt: Number(serviceState?.harmonyKeepAliveLastCheckAt || 0),
    keepAliveRestartCount: Number(serviceState?.harmonyKeepAliveRestartCount || 0),
    keepAliveLastRestartAt: Number(serviceState?.harmonyKeepAliveLastRestartAt || 0),
    keepAliveLastError: serviceState?.harmonyKeepAliveLastError || '',
    uploadInProgress: serviceState?.uploadInProgress === true,
    tracking: serviceState?.isTracking === true,
    harmonyProviderActive: serviceState?.usingHarmonyNativeProvider === true,
    lastLocation,
    lastError: providerState?.lastError || providerState?.permissionSettingLastError || providerState?.permissionRequestLastError || providerState?.nativeUploadLastError || providerState?.backgroundTaskLastError || providerState?.locationSubscriptionLastError || providerState?.freshnessWatchdogLastReason || providerState?.nativePollLastError || serviceState?.harmonyPermissionRequestLastError || serviceState?.harmonyNativeUploadLastError || serviceState?.harmonyNativePollLastError || serviceState?.harmonyBackgroundTaskLastError || serviceState?.harmonyLocationSubscriptionLastError || serviceState?.harmonyFreshnessWatchdogLastReason || serviceState?.harmonyKeepAliveLastError || serviceState?.lastStartFailureReason || '',
    mode: features.backgroundGps === true ? 'background' : 'foreground'
  }
}

export function formatHarmonyLocationDiagnostics(diagnostics) {
  if (!diagnostics?.isHarmony) return '非鸿蒙运行环境'
  if (!diagnostics.foregroundLocationEnabled) return '鸿蒙前台定位未启用'
  if (!diagnostics.providerSupported) return '鸿蒙定位插件未就绪'
  if (diagnostics.providerRunning) return '鸿蒙前台定位运行中'
  return diagnostics.tracking ? '业务追踪已启动，等待原生定位事件' : '等待启动定位追踪'
}
