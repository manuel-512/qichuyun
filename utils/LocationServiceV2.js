/**
 * GPS定位服务 V2 (统一版)
 * 合并V1业务逻辑 + V2技术架构
 * 支持Android前台通知保活 + iOS后台定位
 * 时间段过滤：上班时间-上午结束，下午开始-下班时间
 */
import { batchUploadGps } from '@/api/gps.js'
import { getMyTodayRecord } from '@/api/attendance'
import { useUserStore } from '@/store/modules/user'
import { getToken } from '@/utils/auth'
import config from '@/config'
import XtfGpsProvider from '@/utils/XtfGpsProvider.js'
import QcyHarmonyGpsProvider from '@/utils/platform/location/QcyHarmonyGpsProvider.js'
import { isHarmonyFeatureEnabled } from '@/utils/platform/HarmonyFeatureFlags'
import { isHarmonyRuntime } from '@/utils/platform/runtime.js'
import { getKeepLiveNativeModule, getUtsGpsTrackerNativeModule } from '@/platform-native/gps'

function loadUniModule(moduleName) {
  try {
    // #ifdef APP-PLUS
    // #ifndef APP-HARMONY
    if (typeof require === 'function') {
      return require('@/uni_modules/' + moduleName) || null
    }
    // #endif
    // #endif
  } catch (e) {
    console.warn(`[GPS] 原生模块加载失败: ${moduleName}`, e.message || e)
  }
  return null
}

function getKeepLiveClass() {
  return getKeepLiveNativeModule()?.KeepLive || loadUniModule('android-' + 'keeplive')?.KeepLive || null
}

function getUtsGpsTrackerModule() {
  return getUtsGpsTrackerNativeModule() || loadUniModule('uts-' + 'gps-' + 'tracker')
}

/**
 * iOS 默认优先尝试 UTS 原生定位链路。
 * 若基座未包含插件或门禁失败，则自动回退到经过验证的 JS 定位链路。
 * Android 继续使用 UTS 原生链路，不受影响。
 */
const USE_IOS_UTS_GPS = config?.iosRuntime?.enableNativeGpsTracking === true
const USE_IOS_XTF_GPS = config?.iosRuntime?.enableXtfGpsTracking === true
const USE_IOS_KEEP_LIVE = config?.iosRuntime?.enableKeepAlivePlugin === true
const USE_ANDROID_XTF_GPS = config?.androidRuntime?.enableXtfGpsTracking !== false
const USE_ANDROID_UTS_GPS = config?.androidRuntime?.enableNativeGpsTracking === true
const USE_HARMONY_XTF_GPS = config?.harmonyRuntime?.enableXtfGpsTracking === true
const USE_HARMONY_NATIVE_GPS = config?.harmonyRuntime?.enableNativeGpsTracking === true
const USE_HARMONY_FOREGROUND_GPS = config?.harmonyFeatures?.foregroundLocation === true
const USE_HARMONY_KEEP_LIVE = config?.harmonyFeatures?.keepAlive === true ||
  config?.harmonyRuntime?.enableKeepAlivePlugin === true

class LocationServiceV2 {
  constructor() {
    /** 当前追踪所绑定的登录用户 ID，用于换账号时检测并强制重启原生服务 */
    this.trackingEmployeeId = null
    this.isTracking = false
    this.trackingTimer = null
    this.uploadTimer = null
    this.locationCallback = null
    this.locationCache = []
    this.trackMode = 1            // 1=正常上班 2=外勤
    this.workStartTime = '09:00'  // 默认上班时间
    this.workEndTime = '17:30'    // 默认下班时间
    this.morningEndTime = '11:30'
    this.afternoonStartTime = '13:30'
    this.afternoonCheckinEndTime = '14:00'
    this.allowMorning = true
    this.allowAfternoon = true
    this.lastRecordTime = 0
    this.recordInterval = 15000   // 15秒记录一次
    this.notificationShowing = false
    this.wakeLockAcquired = false
    this._wakeLock = null
    this._uploading = false
    this._locationPlugin = null
    this._usingNativePlugin = false
    this._nativePluginEventCount = 0
    this._nativePluginModuleName = ''
    this._nativePluginStartSuccess = false
    this._nativePluginLocationCount = 0
    this._nativePluginUploadSuccessCount = 0
    this._nativePluginGateTimers = []
    this._nativePluginGateFailed = false
    this._nativePluginLastError = ''
    this.lastStartFailureReason = ''
    this._usingXtfProvider = false
    this._usingIosXtfProvider = false
    this._usingHarmonyNativeProvider = false
    this._harmonyNativeEventCount = 0
    this._lastHarmonyLocation = null
    this._harmonyNativeQueueEnabled = false
    this._harmonyStrictNativeTracking = false
    this._harmonyNativeQueueSize = 0
    this._harmonyNativeFlushCount = 0
    this._harmonyNativeUploadEnabled = false
    this._harmonyNativeUploadInFlight = false
    this._harmonyNativeUploadSuccessCount = 0
    this._harmonyNativeUploadFailureCount = 0
    this._harmonyNativeUploadLastAttemptAt = 0
    this._harmonyNativeUploadLastAt = 0
    this._harmonyNativeUploadLastError = ''
    this._harmonyNativeDedupSkipCount = 0
    this._harmonyNativeStaleSkipCount = 0
    this._harmonyNativeBackgroundTaskSkipCount = 0
    this._harmonyNativePollUploadSkipCount = 0
    this._harmonyLastNativeBackgroundTaskSkipReason = ''
    this._harmonyLastLocationCallbackAt = 0
    this._harmonyLastContinuousLocationAt = 0
    this._harmonyLastPollSuccessAt = 0
    this._harmonyLastFreshLocationAt = 0
    this._harmonyLastNativeQueuedAt = 0
    this._harmonyFreshnessWatchdogRestartCount = 0
    this._harmonyFreshnessWatchdogLastReason = ''
    this._harmonyPermissionRequestInFlight = false
    this._harmonyPermissionRequestCount = 0
    this._harmonyPermissionRequestLastAt = 0
    this._harmonyPermissionRequestLastError = ''
    this._harmonyPermissionRequestLastResult = ''
    this._harmonyBackgroundTaskActive = false
    this._harmonyBackgroundTaskStarting = false
    this._harmonyBackgroundTaskStartCount = 0
    this._harmonyBackgroundTaskStopCount = 0
    this._harmonyBackgroundTaskHasLocation = false
    this._harmonyBackgroundTaskHasDataTransfer = false
    this._harmonyBackgroundTaskUseStructuredRequest = false
    this._harmonyBackgroundTaskModeSupported = false
    this._harmonyBackgroundTaskReportedSuspendState = false
    this._harmonyBackgroundTaskRequestLastResult = ''
    this._harmonyBackgroundTaskLastError = ''
    this._harmonyLocationEngine = 'amap'
    this._harmonyAmapLocationActive = false
    this._harmonyAmapLocationStartCount = 0
    this._harmonyAmapLocationStopCount = 0
    this._harmonyAmapLocationRestartCount = 0
    this._harmonyAmapLocationLastAt = 0
    this._harmonyAmapLocationLastError = ''
    this._harmonyAmapAllowsBackgroundLocationUpdates = false
    this._harmonyAmapContinuousTaskActive = false
    this._harmonyAmapContinuousTaskStartCount = 0
    this._harmonyAmapContinuousTaskStopCount = 0
    this._harmonyAmapContinuousTaskLastError = ''
    this._harmonyLocationSubscriptionActive = false
    this._harmonyLocationSubscriptionStartCount = 0
    this._harmonyLocationSubscriptionRestartCount = 0
    this._harmonyLocationSubscriptionLastAt = 0
    this._harmonyLocationSubscriptionLastError = ''
    this._harmonyNativePollEnabled = false
    this._harmonyNativePollInFlight = false
    this._harmonyNativePollCount = 0
    this._harmonyNativePollLastAt = 0
    this._harmonyNativePollStartedAt = 0
    this._harmonyNativePollLastError = ''
    this._harmonyNativePollInterval = 0
    this._lastHarmonyNativeEventAt = 0
    this._harmonyKeepAliveTimer = null
    this._harmonyKeepAliveRunning = false
    this._harmonyKeepAliveLastCheckAt = 0
    this._harmonyKeepAliveRestartCount = 0
    this._harmonyKeepAliveLastRestartAt = 0
    this._harmonyKeepAliveLastError = ''
    this._iosNativePermissionReady = false
    this._iosNativePermissionPreparing = false
    this._iosPermissionGuideShown = false
    this._iosNativeBootstrapStartedAt = 0
    this._iosKeepLive = null
    this._iosKeepLiveTimerSeconds = 0
    this._attendancePermissionRefreshInFlight = false
    this._lastAttendancePermissionRefreshAt = 0
    this._afternoonAttendanceConfirmedDate = ''

    // 静音音频保活（防止系统冻结WebView JS）
    this._silentPlayer = null

    // Android 原生定位（Java层，后台不会被WebView冻结）
    this._nativeLocationListener = null
    this._nativeLocationManager = null
    this._nativeHandler = null
    this._nativeUploadRunnable = null
    this._nativeBackupRunnable = null

    // AlarmManager 定时唤醒Activity（解冻JS的核心机制）
    this._alarmManager = null
    this._alarmPendingIntent = null

    // 亮屏广播接收器（息屏亮屏时触发GPS恢复）
    this._screenReceiver = null
    this._lastResumeTime = 0
  }

  // ==================== 工作时间配置 ====================

  /**
   * 设置工作时间（用于GPS追踪时间段判断）
   * @param {string} startTime "HH:MM" 格式的上班时间
   * @param {string} endTime "HH:MM" 格式的下班时间
   */
  setWorkingHours(startTime, endTime, allowMorning = true, allowAfternoon = true, morningEndTime, afternoonStartTime, afternoonCheckinEndTime) {
    this.workStartTime = startTime
    this.workEndTime = endTime
    this.allowMorning = allowMorning
    this.allowAfternoon = allowAfternoon
    if (typeof morningEndTime === 'string' && morningEndTime) {
      this.morningEndTime = morningEndTime
    }
    if (typeof afternoonStartTime === 'string' && afternoonStartTime) {
      this.afternoonStartTime = afternoonStartTime
    }
    if (typeof afternoonCheckinEndTime === 'string' && afternoonCheckinEndTime) {
      this.afternoonCheckinEndTime = afternoonCheckinEndTime
    }
    const segments = []
    if (allowMorning) segments.push(`${startTime}-${this.morningEndTime}`)
    if (allowAfternoon) segments.push(`${this.afternoonStartTime}-${endTime}`)
    console.log(`GPS追踪时间段已更新: ${segments.join(', ') || 'none'}`)
  }

  _parseTimeToMinutes(timeStr, fallback = 0) {
    if (!timeStr) return fallback
    const parts = String(timeStr).split(':')
    const h = Number.parseInt(parts[0], 10)
    const m = Number.parseInt(parts[1] || '0', 10)
    if (Number.isNaN(h) || Number.isNaN(m)) return fallback
    return h * 60 + m
  }

  _getTodayDateKey() {
    const now = new Date()
    const year = now.getFullYear()
    const month = String(now.getMonth() + 1).padStart(2, '0')
    const date = String(now.getDate()).padStart(2, '0')
    return `${year}-${month}-${date}`
  }

  _resolveAttendanceTrackingSegments(records) {
    if (!records || records.length === 0) {
      return { allowMorning: false, allowAfternoon: false, hasRecords: false }
    }
    const isOffRecord = (record) => {
      const status = Number(record?.status)
      const attendanceType = Number(record?.attendanceType)
      const isPaidLeave = status === 0 && attendanceType === 3
      return status === 4 || status === 5 || status === 6 || isPaidLeave
    }
    const hasOffOnlyRecord = (slotRecords) => {
      if (!slotRecords.length) return false
      return slotRecords.some(isOffRecord) && !slotRecords.some(item => !isOffRecord(item))
    }

    const clockInRecords = records.filter(item => Number(item?.clockType) === 1)
    const morningRecords = clockInRecords.filter(item => Number(item?.isHalfDay) !== 1)
    const clockOutRecords = records.filter(item => Number(item?.clockType) === 2)

    const morningOff = hasOffOnlyRecord(morningRecords)
    const hasValidClockInRecord = clockInRecords.some(item => !isOffRecord(item))
    const hasValidClockOutRecord = clockOutRecords.some(item => !isOffRecord(item))
    const afternoonOff = hasOffOnlyRecord(clockOutRecords)
    const allowAfternoon = hasValidClockInRecord && !hasValidClockOutRecord && !afternoonOff

    return { allowMorning: hasValidClockInRecord && !morningOff, allowAfternoon, hasRecords: true }
  }

  _shouldRefreshAfternoonAttendancePermission() {
    if (!this.isTracking || !this._usingXtfProvider) return false
    if (!this.allowAfternoon) return false
    const now = new Date()
    const currentMinutes = now.getHours() * 60 + now.getMinutes()
    const afternoonStartMinutes = this._parseTimeToMinutes(this.afternoonStartTime, 13 * 60 + 30)
    const workEndMinutes = this._parseTimeToMinutes(this.workEndTime, 17 * 60 + 30)
    if (currentMinutes < afternoonStartMinutes || currentMinutes > workEndMinutes) return false
    const todayKey = this._getTodayDateKey()
    if (this._afternoonAttendanceConfirmedDate === todayKey) return false
    if (this._attendancePermissionRefreshInFlight) return true
    return Date.now() - this._lastAttendancePermissionRefreshAt >= 15000
  }

  async _refreshAfternoonAttendancePermission() {
    if (this._attendancePermissionRefreshInFlight) return
    this._attendancePermissionRefreshInFlight = true
    this._lastAttendancePermissionRefreshAt = Date.now()
    try {
      const response = await getMyTodayRecord()
      const records = response?.rows || response?.data || []
      const { allowMorning, allowAfternoon, hasRecords } = this._resolveAttendanceTrackingSegments(records)
      this.allowMorning = allowMorning
      this.allowAfternoon = allowAfternoon
      if (!hasRecords || !allowAfternoon) {
        console.warn('[GPS][iOS] 下午打卡截止后复核为缺勤/请假/调休，停止轨迹追踪')
        this.stopTracking()
        return
      }
      this._afternoonAttendanceConfirmedDate = this._getTodayDateKey()
      console.log('[GPS][iOS] 下午打卡截止后复核通过，继续保留轨迹追踪')
    } catch (e) {
      console.warn('[GPS][iOS] 下午考勤复核失败，稍后重试:', e)
    } finally {
      this._attendancePermissionRefreshInFlight = false
    }
  }

  /**
   * 判断当前时间是否在允许的GPS追踪时间段内
   * 隐私保护：只在工作时段追踪
   *   - workStart ~ morningEnd
   *   - afternoonStart ~ workEnd
   */
  isInAllowedTrackingTime() {
    const now = new Date()
    const currentTime = now.getHours() * 60 + now.getMinutes()

    const [startH, startM] = this.workStartTime.split(':').map(Number)
    const [endH, endM] = this.workEndTime.split(':').map(Number)
    const [morningEndH, morningEndM] = this.morningEndTime.split(':').map(Number)
    const [afternoonStartH, afternoonStartM] = this.afternoonStartTime.split(':').map(Number)

    const morningStart = startH * 60 + startM
    const morningEnd = morningEndH * 60 + morningEndM
    const afternoonStart = afternoonStartH * 60 + afternoonStartM
    const afternoonEnd = endH * 60 + endM

    const inMorning = this.allowMorning &&
      (currentTime >= morningStart && currentTime <= morningEnd)
    const inAfternoon = this.allowAfternoon &&
      (currentTime >= afternoonStart && currentTime <= afternoonEnd)
    return inMorning || inAfternoon
  }

  // ==================== 核心追踪控制 ====================

  /**
   * 开始GPS追踪
   * @param {number} interval 定位间隔（毫秒）
   * @param {Function} callback 位置回调
   * @param {number} trackMode 追踪模式 1=正常 2=外勤
   */
  startTracking(interval = 15000, callback, trackMode = 1) {
    if (this.isTracking) {
      console.log('GPS追踪已在运行中')
      return
    }
    this.lastStartFailureReason = ''

    const platform = uni.getSystemInfoSync().platform

    if (platform === 'ios' && !USE_IOS_UTS_GPS && !USE_IOS_XTF_GPS) {
      this.isTracking = false
      this.locationCallback = null
      this.trackingEmployeeId = null
      console.warn('[GPS][iOS] 稳定模式已启用，当前版本已关闭轨迹追踪')
      return
    }

    this.isTracking = true
    this.locationCallback = callback
    this.trackMode = trackMode
    this.recordInterval = interval
    this._attendancePermissionRefreshInFlight = false
    this._lastAttendancePermissionRefreshAt = 0
    this._afternoonAttendanceConfirmedDate = ''

    try {
      const userStore = useUserStore()
      this.trackingEmployeeId =
        userStore.id != null && userStore.id !== '' ? String(userStore.id) : null
    } catch (e) {
      this.trackingEmployeeId = null
    }

    this.restoreFromLocalStorage()
    try { this._requestLocationPermission() } catch (e) { /* ignore */ }

    if (this._isHarmonyPlatform(platform) && (USE_HARMONY_FOREGROUND_GPS || USE_HARMONY_NATIVE_GPS) && isHarmonyFeatureEnabled('foregroundLocation')) {
      console.log(`[GPS][Harmony] native branch selected platform=${platform || 'unknown'} foreground=${USE_HARMONY_FOREGROUND_GPS} native=${USE_HARMONY_NATIVE_GPS}`)
      if (this._startHarmonyNativeTracking(interval)) {
        return
      }
      this.isTracking = false
      this.trackingEmployeeId = null
      this.locationCallback = null
      console.error('[GPS][Harmony] QCY native GPS start failed:', this.lastStartFailureReason)
      try {
        uni.showToast({
          title: '鸿蒙GPS原生服务启动失败',
          icon: 'none',
          duration: 2500
        })
      } catch (e) { /* ignore */ }
      return
    }

    if ((platform === 'ios' && USE_IOS_XTF_GPS) ||
        (platform === 'android' && USE_ANDROID_XTF_GPS) ||
        (this._isHarmonyPlatform(platform) && USE_HARMONY_XTF_GPS)) {
      this._startXtfTracking(interval)
      return
    }

    const useNativeUts = (platform === 'android' && USE_ANDROID_UTS_GPS) || (platform === 'ios' && USE_IOS_UTS_GPS)
    // Android 默认走 xtf-gpslocation；仅显式开启 USE_ANDROID_UTS_GPS 时回到自研 UTS 链路。
    if (useNativeUts) {
      if (platform === 'ios') {
        this._prepareIOSNativeTracking(interval)
        return
      }
      if (this._startNativePluginTracking(interval)) {
        if (platform === 'ios') {
          this._iosNativePermissionReady = true
          this._iosNativePermissionPreparing = false
          this._iosNativeBootstrapStartedAt = Date.now()
        }
        this.locationCache = []
        this.saveToLocalStorage()
        const h = new Date().getHours()
        const m = new Date().getMinutes()
        console.log(`GPS追踪已启动(UTS原生服务模式) interval=${interval}ms trackMode=${trackMode} 当前时间=${h}:${m < 10 ? '0' + m : m}`)
        return
      }
      if (platform === 'android') {
        this.isTracking = false
        this.trackingEmployeeId = null
        this.locationCallback = null
        console.error('[GPS门禁] UTS 原生定位启动失败（Android），业务流已停止')
        try {
          uni.showToast({
            title: 'GPS原生服务启动失败',
            icon: 'none',
            duration: 2500
          })
        } catch (e) { /* ignore */ }
        return
      }
      // iOS：不再自动回退 JS 链路，避免再次触发不稳定的 startLocationUpdate 分支
      this.isTracking = false
      this.trackingEmployeeId = null
      this.locationCallback = null
      console.error('[GPS门禁] iOS 原生 UTS 未就绪，已停止自动回退 JS 定位链路')
      try {
        uni.showToast({
          title: 'iOS原生GPS未就绪',
          icon: 'none',
          duration: 2500
        })
      } catch (e) { /* ignore */ }
      return
    }

    // 非 UTS 原生或 iOS 已回退：走 JS 链路（含 iOS 原逻辑）
    // 保活层失败绝不能阻断核心GPS定位
    try {
      this._startBackgroundKeepAlive()
    } catch (e) {
      console.error('后台保活启动失败（不影响前台GPS）:', e)
    }

    this._startLocationTracking()

    this.uploadTimer = setInterval(() => {
      this.uploadCachedLocations()
    }, 60000)

    const h = new Date().getHours()
    const m = new Date().getMinutes()
    console.log(`GPS追踪已启动 interval=${interval}ms trackMode=${trackMode} 当前时间=${h}:${m < 10 ? '0' + m : m} 允许时段=${this.workStartTime}~${this.morningEndTime}/${this.afternoonStartTime}~${this.workEndTime} 当前是否允许=${this.isInAllowedTrackingTime()}`)
  }

  /**
   * 停止GPS追踪
   */
  stopTracking() {
    if (!this.isTracking) return

    this.isTracking = false
    this.trackingEmployeeId = null
    this.locationCallback = null
    this._iosNativePermissionPreparing = false
    this._attendancePermissionRefreshInFlight = false
    this._lastAttendancePermissionRefreshAt = 0
    this._afternoonAttendanceConfirmedDate = ''

    if (this._usingHarmonyNativeProvider) {
      this._stopHarmonyNativeTracking()
      console.log('GPS tracking stopped (Harmony QCY native mode)')
      return
    }

    if (this._usingXtfProvider || this._usingIosXtfProvider) {
      this._stopIosKeepAlive()
      this._usingXtfProvider = false
      this._usingIosXtfProvider = false
      XtfGpsProvider.stopTracking(true)
      if (this.uploadTimer) {
        clearInterval(this.uploadTimer)
        this.uploadTimer = null
      }
      this.uploadCachedLocations()
      console.log('GPS追踪已停止(XTF定位模式)')
      return
    }

    if (this._usingNativePlugin) {
      this._stopNativePluginTracking()
      console.log('GPS追踪已停止(原生服务模式)')
      return
    }

    if (this.trackingTimer) {
      clearInterval(this.trackingTimer)
      this.trackingTimer = null
    }
    if (this.uploadTimer) {
      clearInterval(this.uploadTimer)
      this.uploadTimer = null
    }

    try { uni.offLocationChange() } catch (e) { /* ignore */ }
    try { uni.stopLocationUpdate() } catch (e) { /* ignore */ }

    this._stopBackgroundKeepAlive()
    this.uploadCachedLocations()

    console.log('GPS追踪已停止')
  }

  _startNativePluginTracking(interval) {
    try {
      if (typeof plus === 'undefined') return false
      const platform = uni.getSystemInfoSync().platform
      if (platform !== 'android' && !(platform === 'ios' && USE_IOS_UTS_GPS)) return false
      // #ifdef APP-PLUS
      const utsGpsTracker = getUtsGpsTrackerModule()
      if (typeof utsGpsTracker?.startForegroundTracking !== 'function' ||
          typeof utsGpsTracker?.stopForegroundTracking !== 'function' ||
          typeof utsGpsTracker?.getPluginVersion !== 'function') {
        console.error('[GPS门禁][G1] UTS插件未识别，请检查uni_modules/uts-gps-tracker与自定义基座')
        return false
      }
      // #endif

      const pluginVersion = this._safeGetUtsPluginVersion()
      const hasValidPluginVersion = !!pluginVersion && pluginVersion !== 'unknown' && pluginVersion !== 'unsupported'

      const userStore = useUserStore()
      const token = getToken()
      if (!userStore.id || !token) {
        console.warn('[原生服务] 用户信息不完整，原生服务不启动')
        return false
      }

      this._locationPlugin = true
      this._usingNativePlugin = true
      this._nativePluginModuleName = 'uts-gps-tracker'
      this._nativePluginEventCount = 0
      this._nativePluginStartSuccess = false
      this._nativePluginLocationCount = 0
      this._nativePluginUploadSuccessCount = 0
      this._nativePluginGateFailed = false
      this._nativePluginLastError = ''

      this._clearNativePluginGateTimers()
      if (hasValidPluginVersion) {
        console.log(`[GPS门禁][G1] 识别成功 pluginVersion=${pluginVersion}`)
      } else {
        console.warn(`[GPS门禁][G1] pluginVersion=${pluginVersion || 'empty'}，继续尝试启动并等待start回执`)
      }

      let startRes = null
      // #ifdef APP-PLUS
      const nativeEventHandler = platform === 'ios'
        ? (() => {})
        : ((event) => {
          if (!event) return

          this._nativePluginEventCount++
          const eventType = event.type || 'unknown'

          if (eventType === 'start') {
            if (!event.success) {
              this._failNativePluginGate('G2', `start failed: ${event.message || 'unknown'}`)
            } else {
              this._nativePluginStartSuccess = true
              console.log(`[GPS门禁][G2] 启动成功 pluginVersion=${event.pluginVersion || pluginVersion}`)
            }
            return
          }
          if (eventType === 'upload') {
            if (event.success) {
              this._nativePluginUploadSuccessCount++
              if (this._nativePluginUploadSuccessCount === 1) {
                console.log(`[GPS门禁][G4] 上传成功 count=${event.count} queue=${event.queueSize}`)
              } else {
                console.log(`[原生上传] success=true count=${event.count} queue=${event.queueSize}`)
              }
            } else {
              console.warn(`[原生上传] success=false message=${event.message || ''}`)
            }
            return
          }
          if (eventType === 'location') {
            this._nativePluginLocationCount++
            if (this._nativePluginLocationCount === 1) {
              console.log(`[GPS门禁][G3] 首条定位到达 lat=${event.latitude} lng=${event.longitude}`)
            }
            if (this.locationCallback) {
              this.locationCallback({
                latitude: event.latitude,
                longitude: event.longitude,
                accuracy: event.accuracy || 0,
                speed: event.speed || 0,
                altitude: event.altitude || 0
              })
            }
            return
          }
          if (eventType === 'error') {
            this._nativePluginLastError = event.message || ''
            console.warn('[原生服务] 错误:', this._nativePluginLastError)
          }
        })

      startRes = utsGpsTracker.startForegroundTracking({
        title: 'GPS追踪中',
        content: '正在后台记录位置信息（UTS原生服务）',
        interval,
        baseUrl: config.baseUrl,
        token,
        employeeId: Number(userStore.id),
        trackMode: this.trackMode,
        workStartTime: this.workStartTime,
        workEndTime: this.workEndTime,
        morningEndTime: this.morningEndTime,
        afternoonStartTime: this.afternoonStartTime,
        allowMorning: this.allowMorning,
        allowAfternoon: this.allowAfternoon
      }, nativeEventHandler)
      // #endif

      if (startRes && startRes.success === false) {
        const reason = startRes.message || 'unknown'
        console.error(`[GPS门禁][G2] start返回失败: ${reason}`)
        if ((`${reason}`).toLowerCase().includes('unsupported')) {
          console.error('[GPS门禁][G2] 当前基座可能未包含最新UTS原生插件，请重新制作自定义基座并重装APP')
        }
        this._stopNativePluginTracking()
        return false
      }
      if (startRes && startRes.success) {
        this._nativePluginStartSuccess = true
      }
      if (platform === 'ios') {
        console.log('[GPS门禁][iOS] 原生事件桥已静音，跳过 JS 门禁校验，交由原生独立上传轨迹')
      } else {
        this._armNativePluginGates()
      }
      return true
    } catch (e) {
      this._usingNativePlugin = false
      this._locationPlugin = null
      console.error('[原生服务] 初始化失败:', e)
      return false
    }
  }

  async _prepareIOSNativeTracking(interval) {
    this._iosNativePermissionPreparing = true
    this._iosNativeBootstrapStartedAt = Date.now()
    console.log('[GPS门禁][iOS] 先通过 JS 单次定位申请权限，再启动原生定位服务')
    try {
      if (!this.isTracking) return
      const permissionState = await this._ensureIOSNativePermissionReady()
      if (!permissionState.authorized) {
        throw new Error(permissionState.message || 'iOS 定位权限未开启')
      }
      if (this._startNativePluginTracking(interval)) {
        this._iosNativePermissionReady = true
        this.locationCache = []
        this.saveToLocalStorage()
        console.log('[GPS门禁][iOS] UTS 原生定位启动成功')
        return
      }
      throw new Error('iOS 原生定位服务启动失败')
    } catch (err) {
      console.error('[GPS门禁][iOS] 原生定位启动失败:', err)
      this.isTracking = false
      this.trackingEmployeeId = null
      this.locationCallback = null
      try {
        uni.showToast({
          title: 'iOS原生GPS启动失败',
          icon: 'none',
          duration: 2500
        })
      } catch (e) { /* ignore */ }
    } finally {
      this._iosNativePermissionPreparing = false
    }
  }

  _getIOSNativePermissionState() {
    const state = {
      raw: -1,
      name: 'unknown',
      authorized: false,
      denied: false,
      promptable: false,
      message: '定位权限状态未知'
    }
    try {
      // #ifdef APP-PLUS
      const utsGpsTracker = getUtsGpsTrackerModule()
      if (typeof utsGpsTracker?.getRuntimeState === 'function') {
        const runtimeState = utsGpsTracker.getRuntimeState() || {}
        const raw = Number(runtimeState.authorizationStatusRaw)
        const name = `${runtimeState.authorizationStatusName || ''}`.trim()
        if (Number.isFinite(raw)) {
          state.raw = raw
        }
        if (name) {
          state.name = name
        }
      }
      // #endif
    } catch (e) {
      console.warn('[GPS门禁][iOS] 获取原生权限状态失败:', e)
    }

    switch (state.raw) {
      case 3:
        state.name = state.name === 'unknown' ? 'authorizedAlways' : state.name
        state.authorized = true
        state.message = '定位权限已开启(始终允许)'
        break
      case 4:
        state.name = state.name === 'unknown' ? 'authorizedWhenInUse' : state.name
        state.authorized = true
        state.message = '定位权限已开启(使用App期间)'
        break
      case 2:
        state.name = state.name === 'unknown' ? 'denied' : state.name
        state.denied = true
        state.message = '定位权限已拒绝'
        break
      case 1:
        state.name = state.name === 'unknown' ? 'restricted' : state.name
        state.denied = true
        state.message = '定位权限受限'
        break
      case 0:
        state.name = state.name === 'unknown' ? 'notDetermined' : state.name
        state.promptable = true
        state.message = '等待系统定位授权'
        break
      default:
        state.message = state.name === 'unknown' ? '定位权限状态未知' : `定位权限状态: ${state.name}`
        break
    }
    return state
  }

  async _ensureIOSNativePermissionReady() {
    const warmupResult = await this._warmupIOSLocationBridge()
    let permissionState = this._getIOSNativePermissionState()
    if (permissionState.authorized || warmupResult.authorized) {
      return {
        ...permissionState,
        authorized: true,
        denied: false,
        promptable: false,
        message: permissionState.message || warmupResult.message
      }
    }

    return permissionState
  }

  _requestIOSLocationAuthorization() {
    return new Promise((resolve) => {
      this._getCurrentLocationWithFallback().then(() => resolve()).catch(() => resolve())
    })
  }

  async _warmupIOSLocationBridge(maxAttempts = 4) {
    let lastError = null
    for (let attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        await this._getCurrentLocationWithFallback()
        const currentState = this._getIOSNativePermissionState()
        return {
          ...currentState,
          authorized: true,
          denied: false,
          promptable: false,
          message: currentState.message || '定位权限已确认'
        }
      } catch (err) {
        lastError = err
        console.warn(`[GPS门禁][iOS] 定位探测失败 attempt=${attempt}/${maxAttempts}:`, err)
      }

      const currentState = this._getIOSNativePermissionState()
      if (currentState.denied) {
        return currentState
      }
      if (this._isIOSLocationTemporarilyUnavailable(lastError)) {
        return {
          ...currentState,
          authorized: true,
          denied: false,
          promptable: false,
          message: '定位权限已确认，等待首个可用坐标'
        }
      }
      if (currentState.authorized) {
        return {
          ...currentState,
          authorized: true,
          denied: false,
          promptable: false,
          message: currentState.message || '定位权限已确认'
        }
      }
      if (attempt < maxAttempts) {
        await this._sleep(1200)
      }
    }

    const finalState = this._getIOSNativePermissionState()
    if (finalState.authorized) {
      return {
        ...finalState,
        authorized: true,
        denied: false,
        promptable: false,
        message: finalState.message || '定位权限已确认'
      }
    }
    return {
      ...finalState,
      message: finalState.message || (lastError ? '定位探测失败' : '定位权限未开启')
    }
  }

  _getCurrentLocationWithFallback() {
    return new Promise((resolve, reject) => {
      uni.getLocation({
        type: 'gcj02',
        geocode: false,
        highAccuracyExpireTime: 10000,
        isHighAccuracy: true,
        success: (res) => {
          resolve({
            latitude: res.latitude,
            longitude: res.longitude,
            accuracy: res.accuracy || 0,
            speed: res.speed || 0,
            altitude: res.altitude || 0,
            timestamp: Date.now()
          })
        },
        fail: (firstError) => {
          uni.getLocation({
            type: 'gcj02',
            success: (res) => {
              resolve({
                latitude: res.latitude,
                longitude: res.longitude,
                accuracy: res.accuracy || 0,
                speed: res.speed || 0,
                altitude: res.altitude || 0,
                timestamp: Date.now()
              })
            },
            fail: (secondError) => {
              reject(secondError || firstError)
            }
          })
        }
      })
    })
  }

  _isIOSLocationTemporarilyUnavailable(error) {
    const message = String(error?.errMsg || error?.message || error || '')
    return /PGLocation Code=2|不能获取到位置|getLocation:fail/i.test(message)
  }

  _showIOSLocationPermissionGuide(permissionState = null) {
    const state = permissionState || this._getIOSNativePermissionState()
    if (state.authorized || this._iosPermissionGuideShown) return Promise.resolve()
    this._iosPermissionGuideShown = true
    return Promise.resolve()
  }

  _sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms))
  }

  _startIosKeepAlive(interval) {
    try {
      const platform = uni.getSystemInfoSync().platform
      const isHarmony = this._isHarmonyPlatform(platform)
      if (platform !== 'ios' && !isHarmony) return false
      if (platform === 'ios' && (!USE_IOS_KEEP_LIVE || typeof plus === 'undefined')) return false
      if (isHarmony && !USE_HARMONY_KEEP_LIVE) return false
      const KeepLiveClass = getKeepLiveClass()
      if (typeof KeepLiveClass !== 'function') return false

      if (!this._iosKeepLive) {
        this._iosKeepLive = new KeepLiveClass()
      }

      const timerSeconds = Math.max(15, Math.ceil((Number(interval) || 15000) / 1000))
      this._iosKeepLiveTimerSeconds = timerSeconds

      try {
        if (typeof this._iosKeepLive.register === 'function') {
          this._iosKeepLive.register()
        }
      } catch (e) {
        console.warn('[GPS][iOS][KeepLive] register failed:', e)
      }

      try {
        if (typeof this._iosKeepLive.clearAllCTimer === 'function') {
          this._iosKeepLive.clearAllCTimer()
        } else if (typeof this._iosKeepLive.cancelCSystemTimer === 'function') {
          this._iosKeepLive.cancelCSystemTimer()
        }
      } catch (e) { /* ignore */ }

      if (typeof this._iosKeepLive.onStartCSystemTimer === 'function') {
        this._iosKeepLive.onStartCSystemTimer(timerSeconds, () => {
          this._onXtfKeepAliveTick()
        })
      }

      console.log(`[GPS][${isHarmony ? 'harmony' : 'ios'}][KeepLive] started timer=${timerSeconds}s`)
      return true
    } catch (e) {
      console.warn('[GPS][KeepLive] start failed:', e)
      return false
    }
  }

  _stopIosKeepAlive() {
    try {
      if (!this._iosKeepLive) return
      if (typeof this._iosKeepLive.clearAllCTimer === 'function') {
        this._iosKeepLive.clearAllCTimer()
      } else if (typeof this._iosKeepLive.cancelCSystemTimer === 'function') {
        this._iosKeepLive.cancelCSystemTimer()
      }
      if (typeof this._iosKeepLive.unregister === 'function') {
        this._iosKeepLive.unregister()
      }
      console.log('[GPS][iOS][KeepLive] stopped')
    } catch (e) {
      console.warn('[GPS][iOS][KeepLive] stop failed:', e)
    }
  }

  _onXtfKeepAliveTick() {
    if (!this.isTracking || !this._usingXtfProvider) return
    XtfGpsProvider.getLastLocation()
      .then((location) => {
        if (!location) return
        this.addToCache(location)
        if (this.locationCallback) {
          this.locationCallback(location)
        }
      })
      .catch((error) => {
        console.warn('[GPS][XTF][KeepLive] last location unavailable:', error)
      })
      .finally(() => {
        this.uploadCachedLocations()
      })
  }

  _startXtfTracking(interval) {
    const platform = uni.getSystemInfoSync().platform
    this._iosNativePermissionPreparing = true
    this._iosNativePermissionReady = false
    this._iosNativeBootstrapStartedAt = Date.now()
    this._usingXtfProvider = false
    this._usingIosXtfProvider = false
    this._usingNativePlugin = false

    try {
      XtfGpsProvider.requestPermission()

      const startResult = XtfGpsProvider.startTracking({
        interval,
        title: 'GPS追踪中',
        content: '正在后台记录位置信息',
        callback: (location) => {
          if (!this.isTracking) return
          this._iosNativePermissionPreparing = false
          this._iosNativePermissionReady = true
          this._iosNativeBootstrapStartedAt = Date.now()
          this._usingXtfProvider = true
          this._usingIosXtfProvider = true
          this.addToCache(location)
          if (this.locationCallback) {
            this.locationCallback(location)
          }
        },
        errorCallback: (error) => {
          console.warn(`[GPS][${platform}][XTF] 定位回调异常:`, error)
        }
      })

      if (!startResult || startResult.started !== true) {
        throw new Error(startResult?.reason || `XTF ${platform} GPS start failed`)
      }

      this._usingXtfProvider = true
      this._usingIosXtfProvider = true
      if (platform === 'ios' || this._isHarmonyPlatform(platform)) {
        this._startIosKeepAlive(interval)
      }
      if (this.trackingTimer) {
        clearInterval(this.trackingTimer)
        this.trackingTimer = null
      }
      if (!this.uploadTimer) {
        this.uploadTimer = setInterval(() => {
          this.uploadCachedLocations()
        }, 60000)
      }

      XtfGpsProvider.getLastLocation()
        .then((location) => {
          if (!this.isTracking || !location) return
          this._iosNativePermissionPreparing = false
          this._iosNativePermissionReady = true
          this.addToCache(location)
          if (this.locationCallback) {
            this.locationCallback(location)
          }
        })
        .catch(() => {})

      console.log(`[GPS][${platform}][XTF] tracking started interval=${interval}ms`)
      return true
    } catch (error) {
      this._iosNativePermissionPreparing = false
      this._iosNativePermissionReady = false
      this._usingXtfProvider = false
      this._usingIosXtfProvider = false
      this.isTracking = false
      this.trackingEmployeeId = null
      this.locationCallback = null
      if (this.uploadTimer) {
        clearInterval(this.uploadTimer)
        this.uploadTimer = null
      }
      this._stopIosKeepAlive()
      try {
        XtfGpsProvider.stopTracking(true)
      } catch (e) { /* ignore */ }
      this.lastStartFailureReason = error?.message || 'XTF GPS start failed'
      console.error(`[GPS][${platform}][XTF] start failed:`, error)
      try {
        uni.showToast({
          title: error?.message || '定位启动失败',
          icon: 'none',
          duration: 2500
        })
      } catch (e) { /* ignore */ }
      return false
    }
  }

  isIOSGpsBootstrapBusy() {
    const platform = uni.getSystemInfoSync().platform
    if (platform !== 'ios') return false
    if (this._iosNativePermissionPreparing) return true
    if (!USE_IOS_UTS_GPS && !USE_IOS_XTF_GPS) return false
    const elapsed = Date.now() - (this._iosNativeBootstrapStartedAt || 0)
    return !!this.isTracking && !this._usingNativePlugin && !this._usingXtfProvider && elapsed >= 0 && elapsed < 20000
  }

  _isHarmonyPlatform(platform = '') {
    const value = String(platform || '').toLowerCase()
    return isHarmonyRuntime() || value === 'harmony' || value === 'harmonyos' || value === 'ohos'
  }

  _startHarmonyNativeTracking(interval) {
    try {
      const userStore = useUserStore()
      const token = getToken()
      if (!userStore.id || !token) {
        this.lastStartFailureReason = 'missing user id or token'
        return false
      }
      const harmonyAmapLocationKey = String(config?.harmonyAmapLocationKey || '').trim()
      if (!harmonyAmapLocationKey) {
        this.lastStartFailureReason = 'missing Harmony AMap location key'
        return false
      }

      const startResult = QcyHarmonyGpsProvider.startTracking({
        interval,
        baseUrl: config.baseUrl,
        token,
        employeeId: userStore.id,
        trackMode: this.trackMode,
        locationEngine: 'amap',
        amapKey: harmonyAmapLocationKey,
        workStartTime: this.workStartTime,
        morningEndTime: this.morningEndTime,
        afternoonStartTime: this.afternoonStartTime,
        workEndTime: this.workEndTime,
        title: 'GPS追踪中',
        content: '正在记录前台位置信息',
        enableBackground: config?.harmonyFeatures?.backgroundGps === true,
        enableNativeQueue: config?.harmonyFeatures?.backgroundGps === true,
        uploadInNative: config?.harmonyFeatures?.backgroundGps === true
      }, (event) => {
        if (!event) return
        this._harmonyNativeEventCount += 1
        this._lastHarmonyNativeEventAt = Date.now()
        this._harmonyNativeQueueSize = Number(event.queueSize || this._harmonyNativeQueueSize || 0)
        if (typeof event.backgroundTaskActive === 'boolean') {
          this._harmonyBackgroundTaskActive = event.backgroundTaskActive
        }
        if (typeof event.backgroundTaskStarting === 'boolean') {
          this._harmonyBackgroundTaskStarting = event.backgroundTaskStarting
        }
        this._harmonyBackgroundTaskStartCount = Number(event.backgroundTaskStartCount || this._harmonyBackgroundTaskStartCount || 0)
        this._harmonyBackgroundTaskStopCount = Number(event.backgroundTaskStopCount || this._harmonyBackgroundTaskStopCount || 0)
        this._harmonyBackgroundTaskLastError = event.backgroundTaskLastError || this._harmonyBackgroundTaskLastError || ''
        this._harmonyNativePollEnabled = event.nativePollEnabled === true || this._harmonyNativePollEnabled
        this._harmonyNativePollInFlight = event.nativePollInFlight === true
        this._harmonyNativePollCount = Number(event.nativePollCount || this._harmonyNativePollCount || 0)
        this._harmonyNativePollLastAt = Number(event.nativePollLastAt || this._harmonyNativePollLastAt || 0)
        this._harmonyNativePollStartedAt = Number(event.nativePollStartedAt || this._harmonyNativePollStartedAt || 0)
        this._harmonyNativePollLastError = event.nativePollLastError || this._harmonyNativePollLastError || ''
        this._harmonyNativeUploadEnabled = event.nativeUploadEnabled === true || this._harmonyNativeUploadEnabled
        this._harmonyNativeUploadInFlight = event.nativeUploadInFlight === true
        this._harmonyNativeUploadSuccessCount = Number(event.nativeUploadSuccessCount || this._harmonyNativeUploadSuccessCount || 0)
        this._harmonyNativeUploadFailureCount = Number(event.nativeUploadFailureCount || this._harmonyNativeUploadFailureCount || 0)
        this._harmonyNativeUploadLastAttemptAt = Number(event.nativeUploadLastAttemptAt || this._harmonyNativeUploadLastAttemptAt || 0)
        this._harmonyNativeUploadLastAt = Number(event.nativeUploadLastAt || this._harmonyNativeUploadLastAt || 0)
        this._harmonyNativeUploadLastError = event.nativeUploadLastError || this._harmonyNativeUploadLastError || ''
        this._harmonyNativeDedupSkipCount = Number(event.nativeDedupSkipCount || this._harmonyNativeDedupSkipCount || 0)
        this._harmonyNativeStaleSkipCount = Number(event.nativeStaleSkipCount || this._harmonyNativeStaleSkipCount || 0)
        this._harmonyNativeBackgroundTaskSkipCount = Number(event.nativeBackgroundTaskSkipCount || this._harmonyNativeBackgroundTaskSkipCount || 0)
        this._harmonyNativePollUploadSkipCount = Number(event.nativePollUploadSkipCount || this._harmonyNativePollUploadSkipCount || 0)
        this._harmonyLastNativeBackgroundTaskSkipReason = event.lastNativeBackgroundTaskSkipReason || this._harmonyLastNativeBackgroundTaskSkipReason || ''
        this._harmonyLastLocationCallbackAt = Number(event.lastLocationCallbackAt || this._harmonyLastLocationCallbackAt || 0)
        this._harmonyLastContinuousLocationAt = Number(event.lastContinuousLocationAt || this._harmonyLastContinuousLocationAt || 0)
        this._harmonyLastPollSuccessAt = Number(event.lastPollSuccessAt || this._harmonyLastPollSuccessAt || 0)
        this._harmonyLastFreshLocationAt = Number(event.lastFreshLocationAt || this._harmonyLastFreshLocationAt || 0)
        this._harmonyLastNativeQueuedAt = Number(event.lastNativeQueuedAt || this._harmonyLastNativeQueuedAt || 0)
        this._harmonyFreshnessWatchdogRestartCount = Number(event.freshnessWatchdogRestartCount || this._harmonyFreshnessWatchdogRestartCount || 0)
        this._harmonyFreshnessWatchdogLastReason = event.freshnessWatchdogLastReason || this._harmonyFreshnessWatchdogLastReason || ''
        if (typeof event.backgroundTaskHasLocation === 'boolean') {
          this._harmonyBackgroundTaskHasLocation = event.backgroundTaskHasLocation
        }
        if (typeof event.backgroundTaskHasDataTransfer === 'boolean') {
          this._harmonyBackgroundTaskHasDataTransfer = event.backgroundTaskHasDataTransfer
        }
        if (typeof event.backgroundTaskUseStructuredRequest === 'boolean') {
          this._harmonyBackgroundTaskUseStructuredRequest = event.backgroundTaskUseStructuredRequest
        }
        if (typeof event.backgroundTaskModeSupported === 'boolean') {
          this._harmonyBackgroundTaskModeSupported = event.backgroundTaskModeSupported
        }
        if (typeof event.backgroundTaskReportedSuspendState === 'boolean') {
          this._harmonyBackgroundTaskReportedSuspendState = event.backgroundTaskReportedSuspendState
        }
        this._harmonyBackgroundTaskRequestLastResult = event.backgroundTaskRequestLastResult || this._harmonyBackgroundTaskRequestLastResult || ''
        if (typeof event.locationSubscriptionActive === 'boolean') {
          this._harmonyLocationSubscriptionActive = event.locationSubscriptionActive
        }
        this._harmonyLocationEngine = event.locationEngine || this._harmonyLocationEngine || 'amap'
        if (typeof event.amapLocationActive === 'boolean') {
          this._harmonyAmapLocationActive = event.amapLocationActive
        }
        this._harmonyAmapLocationStartCount = Number(event.amapLocationStartCount || this._harmonyAmapLocationStartCount || 0)
        this._harmonyAmapLocationStopCount = Number(event.amapLocationStopCount || this._harmonyAmapLocationStopCount || 0)
        this._harmonyAmapLocationRestartCount = Number(event.amapLocationRestartCount || this._harmonyAmapLocationRestartCount || 0)
        this._harmonyAmapLocationLastAt = Number(event.amapLocationLastAt || this._harmonyAmapLocationLastAt || 0)
        this._harmonyAmapLocationLastError = event.amapLocationLastError || this._harmonyAmapLocationLastError || ''
        if (typeof event.amapAllowsBackgroundLocationUpdates === 'boolean') {
          this._harmonyAmapAllowsBackgroundLocationUpdates = event.amapAllowsBackgroundLocationUpdates
        }
        if (typeof event.amapContinuousTaskActive === 'boolean') {
          this._harmonyAmapContinuousTaskActive = event.amapContinuousTaskActive
        }
        this._harmonyAmapContinuousTaskStartCount = Number(event.amapContinuousTaskStartCount || this._harmonyAmapContinuousTaskStartCount || 0)
        this._harmonyAmapContinuousTaskStopCount = Number(event.amapContinuousTaskStopCount || this._harmonyAmapContinuousTaskStopCount || 0)
        this._harmonyAmapContinuousTaskLastError = event.amapContinuousTaskLastError || this._harmonyAmapContinuousTaskLastError || ''
        this._harmonyLocationSubscriptionStartCount = Number(event.locationSubscriptionStartCount || this._harmonyLocationSubscriptionStartCount || 0)
        this._harmonyLocationSubscriptionRestartCount = Number(event.locationSubscriptionRestartCount || this._harmonyLocationSubscriptionRestartCount || 0)
        this._harmonyLocationSubscriptionLastAt = Number(event.locationSubscriptionLastAt || this._harmonyLocationSubscriptionLastAt || 0)
        this._harmonyLocationSubscriptionLastError = event.locationSubscriptionLastError || this._harmonyLocationSubscriptionLastError || ''
        this._harmonyPermissionRequestInFlight = event.permissionRequestInFlight === true
        this._harmonyPermissionRequestCount = Number(event.permissionRequestCount || this._harmonyPermissionRequestCount || 0)
        this._harmonyPermissionRequestLastAt = Number(event.permissionRequestLastAt || this._harmonyPermissionRequestLastAt || 0)
        this._harmonyPermissionRequestLastError = event.permissionRequestLastError || this._harmonyPermissionRequestLastError || ''
        this._harmonyPermissionRequestLastResult = event.permissionRequestLastResult || this._harmonyPermissionRequestLastResult || ''
        if (event.type === 'location' && event.success === true) {
          const location = {
            latitude: Number(event.latitude),
            longitude: Number(event.longitude),
            accuracy: Number(event.accuracy || 0),
            speed: Number(event.speed || 0),
            altitude: Number(event.altitude || 0),
            timestamp: event.timestamp || Date.now(),
            provider: event.provider || 'qcy-harmony-location',
            coordinateType: event.coordinateType || 'wgs84'
          }
          this._lastHarmonyLocation = location
          if (!this._harmonyStrictNativeTracking && !this._harmonyNativeQueueEnabled) {
            this.addToCache(location)
          }
          if (!this._harmonyStrictNativeTracking && this._harmonyNativeQueueEnabled && !this._harmonyNativeUploadEnabled && this._harmonyNativeQueueSize > 0) {
            this.uploadCachedLocations()
          }
          if (this.locationCallback) this.locationCallback(location)
          return
        }
        if (event.type === 'error' || event.success === false) {
          this.lastStartFailureReason = event.message || event.reason || this.lastStartFailureReason
        }
      })

      if (!startResult?.started) {
        this.lastStartFailureReason = startResult?.reason || 'qcy harmony gps start failed'
        this._usingHarmonyNativeProvider = false
        return false
      }

      this._usingHarmonyNativeProvider = true
      this._harmonyStrictNativeTracking = config?.harmonyFeatures?.backgroundGps === true
      this._harmonyNativeEventCount = 0
      this._lastHarmonyLocation = null
      this._harmonyNativeQueueEnabled = startResult?.result?.nativeQueueEnabled === true
      this._harmonyNativeQueueSize = Number(startResult?.result?.queueSize || 0)
      this._harmonyNativeFlushCount = 0
      this._harmonyNativeUploadEnabled = startResult?.result?.nativeUploadEnabled === true
      this._harmonyNativeUploadInFlight = startResult?.result?.nativeUploadInFlight === true
      this._harmonyNativeUploadSuccessCount = Number(startResult?.result?.nativeUploadSuccessCount || 0)
      this._harmonyNativeUploadFailureCount = Number(startResult?.result?.nativeUploadFailureCount || 0)
      this._harmonyNativeUploadLastAttemptAt = Number(startResult?.result?.nativeUploadLastAttemptAt || 0)
      this._harmonyNativeUploadLastAt = Number(startResult?.result?.nativeUploadLastAt || 0)
      this._harmonyNativeUploadLastError = startResult?.result?.nativeUploadLastError || ''
      this._harmonyNativeDedupSkipCount = Number(startResult?.result?.nativeDedupSkipCount || 0)
      this._harmonyNativeStaleSkipCount = Number(startResult?.result?.nativeStaleSkipCount || 0)
      this._harmonyNativeBackgroundTaskSkipCount = Number(startResult?.result?.nativeBackgroundTaskSkipCount || 0)
      this._harmonyNativePollUploadSkipCount = Number(startResult?.result?.nativePollUploadSkipCount || 0)
      this._harmonyLastNativeBackgroundTaskSkipReason = startResult?.result?.lastNativeBackgroundTaskSkipReason || ''
      this._harmonyLastLocationCallbackAt = Number(startResult?.result?.lastLocationCallbackAt || 0)
      this._harmonyLastContinuousLocationAt = Number(startResult?.result?.lastContinuousLocationAt || 0)
      this._harmonyLastPollSuccessAt = Number(startResult?.result?.lastPollSuccessAt || 0)
      this._harmonyLastFreshLocationAt = Number(startResult?.result?.lastFreshLocationAt || 0)
      this._harmonyLastNativeQueuedAt = Number(startResult?.result?.lastNativeQueuedAt || 0)
      this._harmonyFreshnessWatchdogRestartCount = Number(startResult?.result?.freshnessWatchdogRestartCount || 0)
      this._harmonyFreshnessWatchdogLastReason = startResult?.result?.freshnessWatchdogLastReason || ''
      this._harmonyBackgroundTaskActive = startResult?.result?.backgroundTaskActive === true
      this._harmonyBackgroundTaskStarting = startResult?.result?.backgroundTaskStarting === true
      this._harmonyBackgroundTaskHasLocation = startResult?.result?.backgroundTaskHasLocation === true
      this._harmonyBackgroundTaskHasDataTransfer = startResult?.result?.backgroundTaskHasDataTransfer === true
      this._harmonyBackgroundTaskUseStructuredRequest = startResult?.result?.backgroundTaskUseStructuredRequest === true
      this._harmonyBackgroundTaskModeSupported = startResult?.result?.backgroundTaskModeSupported === true
      this._harmonyBackgroundTaskReportedSuspendState = startResult?.result?.backgroundTaskReportedSuspendState === true
      this._harmonyBackgroundTaskRequestLastResult = startResult?.result?.backgroundTaskRequestLastResult || ''
      this._harmonyBackgroundTaskLastError = startResult?.result?.backgroundTaskLastError || ''
      this._harmonyLocationEngine = startResult?.result?.locationEngine || 'amap'
      this._harmonyAmapLocationActive = startResult?.result?.amapLocationActive === true
      this._harmonyAmapLocationStartCount = Number(startResult?.result?.amapLocationStartCount || 0)
      this._harmonyAmapLocationStopCount = Number(startResult?.result?.amapLocationStopCount || 0)
      this._harmonyAmapLocationRestartCount = Number(startResult?.result?.amapLocationRestartCount || 0)
      this._harmonyAmapLocationLastAt = Number(startResult?.result?.amapLocationLastAt || 0)
      this._harmonyAmapLocationLastError = startResult?.result?.amapLocationLastError || ''
      this._harmonyAmapAllowsBackgroundLocationUpdates = startResult?.result?.amapAllowsBackgroundLocationUpdates === true
      this._harmonyAmapContinuousTaskActive = startResult?.result?.amapContinuousTaskActive === true
      this._harmonyAmapContinuousTaskStartCount = Number(startResult?.result?.amapContinuousTaskStartCount || 0)
      this._harmonyAmapContinuousTaskStopCount = Number(startResult?.result?.amapContinuousTaskStopCount || 0)
      this._harmonyAmapContinuousTaskLastError = startResult?.result?.amapContinuousTaskLastError || ''
      this._harmonyLocationSubscriptionActive = startResult?.result?.locationSubscriptionActive === true
      this._harmonyLocationSubscriptionStartCount = Number(startResult?.result?.locationSubscriptionStartCount || 0)
      this._harmonyLocationSubscriptionRestartCount = Number(startResult?.result?.locationSubscriptionRestartCount || 0)
      this._harmonyLocationSubscriptionLastAt = Number(startResult?.result?.locationSubscriptionLastAt || 0)
      this._harmonyLocationSubscriptionLastError = startResult?.result?.locationSubscriptionLastError || ''
      this._harmonyNativePollEnabled = startResult?.result?.nativePollEnabled === true
      this._harmonyNativePollInFlight = startResult?.result?.nativePollInFlight === true
      this._harmonyNativePollCount = Number(startResult?.result?.nativePollCount || 0)
      this._harmonyNativePollLastAt = Number(startResult?.result?.nativePollLastAt || 0)
      this._harmonyNativePollStartedAt = Number(startResult?.result?.nativePollStartedAt || 0)
      this._harmonyNativePollLastError = startResult?.result?.nativePollLastError || ''
      this._harmonyNativePollInterval = Number(startResult?.result?.nativePollInterval || 0)
      this._lastHarmonyNativeEventAt = Date.now()
      if (this._harmonyStrictNativeTracking || this._harmonyNativeUploadEnabled) {
        this.locationCache = []
        this.saveToLocalStorage()
      }
      if (!this._harmonyStrictNativeTracking && !this._harmonyNativeUploadEnabled && !this.uploadTimer) {
        this.uploadTimer = setInterval(() => {
          this.uploadCachedLocations()
        }, 60000)
      }
      this._startHarmonyKeepAliveMonitor(interval)
      console.log(`[GPS][Harmony] QCY native tracking started interval=${interval}ms trackMode=${this.trackMode}`)
      return true
    } catch (e) {
      this.lastStartFailureReason = e?.message || 'qcy harmony gps start exception'
      this._usingHarmonyNativeProvider = false
      return false
    }
  }

  _stopHarmonyNativeTracking() {
    try {
      this._stopHarmonyKeepAliveMonitor()
      if (this._harmonyNativeQueueEnabled) {
        this._flushHarmonyNativeQueue()
      }
      QcyHarmonyGpsProvider.stopTracking()
    } catch (e) {
      console.warn('[GPS][Harmony] stop QCY native tracking failed:', e)
    }
    this._usingHarmonyNativeProvider = false
    this._harmonyNativeEventCount = 0
    this._harmonyStrictNativeTracking = false
    this._harmonyNativeQueueEnabled = false
    this._harmonyNativeQueueSize = 0
    this._harmonyNativeUploadEnabled = false
    this._harmonyNativeUploadInFlight = false
    this._harmonyNativeUploadLastAttemptAt = 0
    this._harmonyNativeDedupSkipCount = 0
    this._harmonyNativeStaleSkipCount = 0
    this._harmonyNativeBackgroundTaskSkipCount = 0
    this._harmonyNativePollUploadSkipCount = 0
    this._harmonyLastNativeBackgroundTaskSkipReason = ''
    this._harmonyLastLocationCallbackAt = 0
    this._harmonyLastContinuousLocationAt = 0
    this._harmonyLastPollSuccessAt = 0
    this._harmonyLastFreshLocationAt = 0
    this._harmonyLastNativeQueuedAt = 0
    this._harmonyFreshnessWatchdogRestartCount = 0
    this._harmonyFreshnessWatchdogLastReason = ''
    this._harmonyBackgroundTaskActive = false
    this._harmonyBackgroundTaskStarting = false
    this._harmonyBackgroundTaskHasLocation = false
    this._harmonyBackgroundTaskHasDataTransfer = false
    this._harmonyBackgroundTaskUseStructuredRequest = false
    this._harmonyBackgroundTaskModeSupported = false
    this._harmonyBackgroundTaskReportedSuspendState = false
    this._harmonyBackgroundTaskRequestLastResult = ''
    this._harmonyLocationEngine = 'amap'
    this._harmonyAmapLocationActive = false
    this._harmonyAmapLocationStartCount = 0
    this._harmonyAmapLocationStopCount = 0
    this._harmonyAmapLocationRestartCount = 0
    this._harmonyAmapLocationLastAt = 0
    this._harmonyAmapLocationLastError = ''
    this._harmonyAmapAllowsBackgroundLocationUpdates = false
    this._harmonyAmapContinuousTaskActive = false
    this._harmonyAmapContinuousTaskStartCount = 0
    this._harmonyAmapContinuousTaskStopCount = 0
    this._harmonyAmapContinuousTaskLastError = ''
    this._harmonyLocationSubscriptionActive = false
    this._harmonyLocationSubscriptionLastError = ''
    this._harmonyNativePollEnabled = false
    this._harmonyNativePollInFlight = false
    this._harmonyNativePollStartedAt = 0
    this._harmonyNativePollLastError = ''
    if (this.uploadTimer) {
      clearInterval(this.uploadTimer)
      this.uploadTimer = null
    }
    this.uploadCachedLocations()
  }

  _startHarmonyKeepAliveMonitor(interval) {
    if (!USE_HARMONY_KEEP_LIVE || !this._usingHarmonyNativeProvider) return false
    if (this._harmonyKeepAliveTimer) return true
    const configuredInterval = Number(config?.harmonyRuntime?.keepAliveCheckIntervalMs || 0)
    const checkInterval = Math.max(
      20000,
      configuredInterval > 0 ? configuredInterval : 0,
      Math.ceil((Number(interval) || this.recordInterval || 15000) * 2)
    )
    this._harmonyKeepAliveRunning = true
    this._harmonyKeepAliveLastError = ''
    this._harmonyKeepAliveTimer = setInterval(() => {
      this._checkHarmonyNativeProvider('timer')
    }, checkInterval)
    this._checkHarmonyNativeProvider('start')
    return true
  }

  _stopHarmonyKeepAliveMonitor() {
    if (this._harmonyKeepAliveTimer) {
      clearInterval(this._harmonyKeepAliveTimer)
      this._harmonyKeepAliveTimer = null
    }
    this._harmonyKeepAliveRunning = false
  }

  _checkHarmonyNativeProvider(reason = 'manual') {
    if (!USE_HARMONY_KEEP_LIVE || !this.isTracking || !this._usingHarmonyNativeProvider) return
    this._harmonyKeepAliveLastCheckAt = Date.now()
    try {
      const state = QcyHarmonyGpsProvider.getState()
      this._harmonyNativeQueueEnabled = state.nativeQueueEnabled === true || this._harmonyNativeQueueEnabled
      this._harmonyNativeQueueSize = Number(state.queueSize || this._harmonyNativeQueueSize || 0)
      this._harmonyNativeUploadEnabled = state.nativeUploadEnabled === true || this._harmonyNativeUploadEnabled
      this._harmonyNativeUploadInFlight = state.nativeUploadInFlight === true
      this._harmonyNativeUploadSuccessCount = Number(state.nativeUploadSuccessCount || this._harmonyNativeUploadSuccessCount || 0)
      this._harmonyNativeUploadFailureCount = Number(state.nativeUploadFailureCount || this._harmonyNativeUploadFailureCount || 0)
      this._harmonyNativeUploadLastAttemptAt = Number(state.nativeUploadLastAttemptAt || this._harmonyNativeUploadLastAttemptAt || 0)
      this._harmonyNativeUploadLastAt = Number(state.nativeUploadLastAt || this._harmonyNativeUploadLastAt || 0)
      this._harmonyNativeUploadLastError = state.nativeUploadLastError || ''
      this._harmonyNativeDedupSkipCount = Number(state.nativeDedupSkipCount || this._harmonyNativeDedupSkipCount || 0)
      this._harmonyNativeStaleSkipCount = Number(state.nativeStaleSkipCount || this._harmonyNativeStaleSkipCount || 0)
      this._harmonyNativeBackgroundTaskSkipCount = Number(state.nativeBackgroundTaskSkipCount || this._harmonyNativeBackgroundTaskSkipCount || 0)
      this._harmonyNativePollUploadSkipCount = Number(state.nativePollUploadSkipCount || this._harmonyNativePollUploadSkipCount || 0)
      this._harmonyLastNativeBackgroundTaskSkipReason = state.lastNativeBackgroundTaskSkipReason || ''
      this._harmonyLastLocationCallbackAt = Number(state.lastLocationCallbackAt || this._harmonyLastLocationCallbackAt || 0)
      this._harmonyLastContinuousLocationAt = Number(state.lastContinuousLocationAt || this._harmonyLastContinuousLocationAt || 0)
      this._harmonyLastPollSuccessAt = Number(state.lastPollSuccessAt || this._harmonyLastPollSuccessAt || 0)
      this._harmonyLastFreshLocationAt = Number(state.lastFreshLocationAt || this._harmonyLastFreshLocationAt || 0)
      this._harmonyLastNativeQueuedAt = Number(state.lastNativeQueuedAt || this._harmonyLastNativeQueuedAt || 0)
      this._harmonyFreshnessWatchdogRestartCount = Number(state.freshnessWatchdogRestartCount || this._harmonyFreshnessWatchdogRestartCount || 0)
      this._harmonyFreshnessWatchdogLastReason = state.freshnessWatchdogLastReason || ''
      this._harmonyPermissionRequestInFlight = state.permissionRequestInFlight === true
      this._harmonyPermissionRequestCount = Number(state.permissionRequestCount || this._harmonyPermissionRequestCount || 0)
      this._harmonyPermissionRequestLastAt = Number(state.permissionRequestLastAt || this._harmonyPermissionRequestLastAt || 0)
      this._harmonyPermissionRequestLastError = state.permissionRequestLastError || ''
      this._harmonyPermissionRequestLastResult = state.permissionRequestLastResult || ''
      this._harmonyBackgroundTaskActive = state.backgroundTaskActive === true
      this._harmonyBackgroundTaskStarting = state.backgroundTaskStarting === true
      this._harmonyBackgroundTaskStartCount = Number(state.backgroundTaskStartCount || this._harmonyBackgroundTaskStartCount || 0)
      this._harmonyBackgroundTaskStopCount = Number(state.backgroundTaskStopCount || this._harmonyBackgroundTaskStopCount || 0)
      this._harmonyBackgroundTaskHasLocation = state.backgroundTaskHasLocation === true
      this._harmonyBackgroundTaskHasDataTransfer = state.backgroundTaskHasDataTransfer === true
      this._harmonyBackgroundTaskUseStructuredRequest = state.backgroundTaskUseStructuredRequest === true
      this._harmonyBackgroundTaskModeSupported = state.backgroundTaskModeSupported === true
      this._harmonyBackgroundTaskReportedSuspendState = state.backgroundTaskReportedSuspendState === true
      this._harmonyBackgroundTaskRequestLastResult = state.backgroundTaskRequestLastResult || ''
      this._harmonyBackgroundTaskLastError = state.backgroundTaskLastError || ''
      this._harmonyLocationEngine = state.locationEngine || this._harmonyLocationEngine || 'amap'
      this._harmonyAmapLocationActive = state.amapLocationActive === true
      this._harmonyAmapLocationStartCount = Number(state.amapLocationStartCount || this._harmonyAmapLocationStartCount || 0)
      this._harmonyAmapLocationStopCount = Number(state.amapLocationStopCount || this._harmonyAmapLocationStopCount || 0)
      this._harmonyAmapLocationRestartCount = Number(state.amapLocationRestartCount || this._harmonyAmapLocationRestartCount || 0)
      this._harmonyAmapLocationLastAt = Number(state.amapLocationLastAt || this._harmonyAmapLocationLastAt || 0)
      this._harmonyAmapLocationLastError = state.amapLocationLastError || ''
      this._harmonyAmapAllowsBackgroundLocationUpdates = state.amapAllowsBackgroundLocationUpdates === true
      this._harmonyAmapContinuousTaskActive = state.amapContinuousTaskActive === true
      this._harmonyAmapContinuousTaskStartCount = Number(state.amapContinuousTaskStartCount || this._harmonyAmapContinuousTaskStartCount || 0)
      this._harmonyAmapContinuousTaskStopCount = Number(state.amapContinuousTaskStopCount || this._harmonyAmapContinuousTaskStopCount || 0)
      this._harmonyAmapContinuousTaskLastError = state.amapContinuousTaskLastError || ''
      this._harmonyLocationSubscriptionActive = state.locationSubscriptionActive === true
      this._harmonyLocationSubscriptionStartCount = Number(state.locationSubscriptionStartCount || this._harmonyLocationSubscriptionStartCount || 0)
      this._harmonyLocationSubscriptionRestartCount = Number(state.locationSubscriptionRestartCount || this._harmonyLocationSubscriptionRestartCount || 0)
      this._harmonyLocationSubscriptionLastAt = Number(state.locationSubscriptionLastAt || this._harmonyLocationSubscriptionLastAt || 0)
      this._harmonyLocationSubscriptionLastError = state.locationSubscriptionLastError || ''
      this._harmonyNativePollEnabled = state.nativePollEnabled === true
      this._harmonyNativePollInFlight = state.nativePollInFlight === true
      this._harmonyNativePollCount = Number(state.nativePollCount || this._harmonyNativePollCount || 0)
      this._harmonyNativePollLastAt = Number(state.nativePollLastAt || this._harmonyNativePollLastAt || 0)
      this._harmonyNativePollStartedAt = Number(state.nativePollStartedAt || this._harmonyNativePollStartedAt || 0)
      this._harmonyNativePollLastError = state.nativePollLastError || ''
      this._harmonyNativePollInterval = Number(state.nativePollInterval || this._harmonyNativePollInterval || 0)
      if (!this._harmonyStrictNativeTracking && this._harmonyNativeQueueEnabled && !this._harmonyNativeUploadEnabled && this._harmonyNativeQueueSize > 0) {
        this.uploadCachedLocations()
      }
      if (state.running === true) {
        this._harmonyKeepAliveLastError = ''
        return
      }
      const now = Date.now()
      if (now - this._harmonyKeepAliveLastRestartAt < 15000) return
      this._harmonyKeepAliveLastRestartAt = now
      this._harmonyKeepAliveRestartCount += 1
      console.warn(`[GPS][Harmony][KeepAlive] provider stopped, restart reason=${reason}`)
      try { QcyHarmonyGpsProvider.stopTracking() } catch (e) { /* ignore */ }
      if (!this._startHarmonyNativeTracking(this.recordInterval)) {
        this._harmonyKeepAliveLastError = this.lastStartFailureReason || 'harmony provider restart failed'
      }
    } catch (e) {
      this._harmonyKeepAliveLastError = e?.message || 'harmony keepalive check failed'
      console.warn('[GPS][Harmony][KeepAlive] check failed:', e)
    }
  }

  ensureHarmonyTrackingAlive(reason = 'manual') {
    if (!this.isTracking) return false
    if (!this._usingHarmonyNativeProvider) return false
    this._checkHarmonyNativeProvider(reason)
    return true
  }

  getDebugState() {
    const unsyncedSize = this.locationCache.filter(item => item?.isSynced === 0).length
    return {
      isTracking: this.isTracking,
      trackingEmployeeId: this.trackingEmployeeId,
      trackMode: this.trackMode,
      recordInterval: this.recordInterval,
      cacheSize: this.locationCache.length,
      unsyncedSize,
      uploadInProgress: this._uploading === true,
      usingNativePlugin: this._usingNativePlugin,
      usingXtfProvider: this._usingXtfProvider,
      usingIosXtfProvider: this._usingIosXtfProvider,
      usingHarmonyNativeProvider: this._usingHarmonyNativeProvider,
      harmonyNativeEventCount: this._harmonyNativeEventCount,
      harmonyStrictNativeTracking: this._harmonyStrictNativeTracking,
      harmonyNativeQueueEnabled: this._harmonyNativeQueueEnabled,
      harmonyNativeQueueSize: this._harmonyNativeQueueSize,
      harmonyNativeFlushCount: this._harmonyNativeFlushCount,
      harmonyNativeUploadEnabled: this._harmonyNativeUploadEnabled,
      harmonyNativeUploadInFlight: this._harmonyNativeUploadInFlight,
      harmonyNativeUploadSuccessCount: this._harmonyNativeUploadSuccessCount,
      harmonyNativeUploadFailureCount: this._harmonyNativeUploadFailureCount,
      harmonyNativeUploadLastAttemptAt: this._harmonyNativeUploadLastAttemptAt,
      harmonyNativeUploadLastAt: this._harmonyNativeUploadLastAt,
      harmonyNativeUploadLastError: this._harmonyNativeUploadLastError,
      harmonyNativeDedupSkipCount: this._harmonyNativeDedupSkipCount,
      harmonyNativeStaleSkipCount: this._harmonyNativeStaleSkipCount,
      harmonyNativeBackgroundTaskSkipCount: this._harmonyNativeBackgroundTaskSkipCount,
      harmonyNativePollUploadSkipCount: this._harmonyNativePollUploadSkipCount,
      harmonyLastNativeBackgroundTaskSkipReason: this._harmonyLastNativeBackgroundTaskSkipReason,
      harmonyLastLocationCallbackAt: this._harmonyLastLocationCallbackAt,
      harmonyLastContinuousLocationAt: this._harmonyLastContinuousLocationAt,
      harmonyLastPollSuccessAt: this._harmonyLastPollSuccessAt,
      harmonyLastFreshLocationAt: this._harmonyLastFreshLocationAt,
      harmonyLastNativeQueuedAt: this._harmonyLastNativeQueuedAt,
      harmonyFreshnessWatchdogRestartCount: this._harmonyFreshnessWatchdogRestartCount,
      harmonyFreshnessWatchdogLastReason: this._harmonyFreshnessWatchdogLastReason,
      harmonyPermissionRequestInFlight: this._harmonyPermissionRequestInFlight,
      harmonyPermissionRequestCount: this._harmonyPermissionRequestCount,
      harmonyPermissionRequestLastAt: this._harmonyPermissionRequestLastAt,
      harmonyPermissionRequestLastError: this._harmonyPermissionRequestLastError,
      harmonyPermissionRequestLastResult: this._harmonyPermissionRequestLastResult,
      harmonyBackgroundTaskActive: this._harmonyBackgroundTaskActive,
      harmonyBackgroundTaskStarting: this._harmonyBackgroundTaskStarting,
      harmonyBackgroundTaskStartCount: this._harmonyBackgroundTaskStartCount,
      harmonyBackgroundTaskStopCount: this._harmonyBackgroundTaskStopCount,
      harmonyBackgroundTaskHasLocation: this._harmonyBackgroundTaskHasLocation,
      harmonyBackgroundTaskHasDataTransfer: this._harmonyBackgroundTaskHasDataTransfer,
      harmonyBackgroundTaskUseStructuredRequest: this._harmonyBackgroundTaskUseStructuredRequest,
      harmonyBackgroundTaskModeSupported: this._harmonyBackgroundTaskModeSupported,
      harmonyBackgroundTaskReportedSuspendState: this._harmonyBackgroundTaskReportedSuspendState,
      harmonyBackgroundTaskRequestLastResult: this._harmonyBackgroundTaskRequestLastResult,
      harmonyBackgroundTaskLastError: this._harmonyBackgroundTaskLastError,
      harmonyLocationEngine: this._harmonyLocationEngine,
      harmonyAmapLocationActive: this._harmonyAmapLocationActive,
      harmonyAmapLocationStartCount: this._harmonyAmapLocationStartCount,
      harmonyAmapLocationStopCount: this._harmonyAmapLocationStopCount,
      harmonyAmapLocationRestartCount: this._harmonyAmapLocationRestartCount,
      harmonyAmapLocationLastAt: this._harmonyAmapLocationLastAt,
      harmonyAmapLocationLastError: this._harmonyAmapLocationLastError,
      harmonyAmapAllowsBackgroundLocationUpdates: this._harmonyAmapAllowsBackgroundLocationUpdates,
      harmonyAmapContinuousTaskActive: this._harmonyAmapContinuousTaskActive,
      harmonyAmapContinuousTaskStartCount: this._harmonyAmapContinuousTaskStartCount,
      harmonyAmapContinuousTaskStopCount: this._harmonyAmapContinuousTaskStopCount,
      harmonyAmapContinuousTaskLastError: this._harmonyAmapContinuousTaskLastError,
      harmonyLocationSubscriptionActive: this._harmonyLocationSubscriptionActive,
      harmonyLocationSubscriptionStartCount: this._harmonyLocationSubscriptionStartCount,
      harmonyLocationSubscriptionRestartCount: this._harmonyLocationSubscriptionRestartCount,
      harmonyLocationSubscriptionLastAt: this._harmonyLocationSubscriptionLastAt,
      harmonyLocationSubscriptionLastError: this._harmonyLocationSubscriptionLastError,
      harmonyNativePollEnabled: this._harmonyNativePollEnabled,
      harmonyNativePollInFlight: this._harmonyNativePollInFlight,
      harmonyNativePollCount: this._harmonyNativePollCount,
      harmonyNativePollLastAt: this._harmonyNativePollLastAt,
      harmonyNativePollStartedAt: this._harmonyNativePollStartedAt,
      harmonyNativePollLastError: this._harmonyNativePollLastError,
      harmonyNativePollInterval: this._harmonyNativePollInterval,
      harmonyLastNativeEventAt: this._lastHarmonyNativeEventAt,
      harmonyKeepAliveRunning: this._harmonyKeepAliveRunning,
      harmonyKeepAliveLastCheckAt: this._harmonyKeepAliveLastCheckAt,
      harmonyKeepAliveRestartCount: this._harmonyKeepAliveRestartCount,
      harmonyKeepAliveLastRestartAt: this._harmonyKeepAliveLastRestartAt,
      harmonyKeepAliveLastError: this._harmonyKeepAliveLastError,
      lastLocation: this._lastHarmonyLocation,
      lastStartFailureReason: this.lastStartFailureReason,
      allowedTrackingTime: this.isInAllowedTrackingTime(),
      workStartTime: this.workStartTime,
      morningEndTime: this.morningEndTime,
      afternoonStartTime: this.afternoonStartTime,
      workEndTime: this.workEndTime
    }
  }

  _stopNativePluginTracking() {
    this._clearNativePluginGateTimers()
    try {
      // #ifdef APP-PLUS
      const utsGpsTracker = getUtsGpsTrackerModule()
      if (typeof utsGpsTracker?.stopForegroundTracking === 'function') {
        utsGpsTracker.stopForegroundTracking()
      }
      // #endif
    } catch (e) {
      console.warn('[原生服务] 停止失败:', e)
    }
    this._locationPlugin = null
    this._nativePluginModuleName = ''
    this._usingNativePlugin = false
    this._nativePluginStartSuccess = false
    this._nativePluginLocationCount = 0
    this._nativePluginUploadSuccessCount = 0
    this._nativePluginLastError = ''
    this._nativePluginGateFailed = false
  }

  _safeGetUtsPluginVersion() {
    try {
      // #ifdef APP-PLUS
      const utsGpsTracker = getUtsGpsTrackerModule()
      if (typeof utsGpsTracker?.getPluginVersion === 'function') {
        const version = utsGpsTracker.getPluginVersion()
        const text = `${version || ''}`.trim()
        return text || 'unknown'
      }
      // #endif
      return 'unknown'
    } catch (e) {
      return 'unknown'
    }
  }

  _clearNativePluginGateTimers() {
    if (!Array.isArray(this._nativePluginGateTimers)) {
      this._nativePluginGateTimers = []
      return
    }
    this._nativePluginGateTimers.forEach(timer => clearTimeout(timer))
    this._nativePluginGateTimers = []
  }

  _armNativePluginGates() {
    this._clearNativePluginGateTimers()
    if (!this._usingNativePlugin) return
    const platform = uni.getSystemInfoSync().platform

    const g2 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (!this._nativePluginStartSuccess) {
        this._failNativePluginGate('G2', 'startTracking后未收到start success')
      }
    }, platform === 'ios' ? 8000 : 2000)

    const g3 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (this._nativePluginLocationCount < 1) {
        if (platform === 'ios') {
          console.warn('[GPS门禁][G3] iOS 原生定位尚未拿到首个坐标，继续保持原生链路等待系统返回位置')
          return
        }
        const lastError = this._nativePluginLastError ? `；最后原生错误: ${this._nativePluginLastError}` : ''
        this._failNativePluginGate('G3', `45秒内未收到location事件${lastError}`)
      }
    }, platform === 'ios' ? 90000 : 45000)

    const g4 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (this._nativePluginUploadSuccessCount < 1) {
        if (platform === 'ios') {
          console.warn('[GPS门禁][G4] iOS 原生定位尚未完成首包上传，继续等待原生队列刷盘与上传')
          return
        }
        this._failNativePluginGate('G4', '60秒内未收到upload success')
      }
    }, platform === 'ios' ? 240000 : 60000)

    this._nativePluginGateTimers.push(g2, g3, g4)
  }

  _failNativePluginGate(gateId, reason) {
    if (this._nativePluginGateFailed) return
    this._nativePluginGateFailed = true
    console.error(`[GPS门禁][${gateId}] 失败: ${reason}`)

    const platform = uni.getSystemInfoSync().platform
    if (platform === 'ios' && USE_IOS_UTS_GPS) {
      try {
        this._stopNativePluginTracking()
        console.error(`[GPS门禁][${gateId}] iOS 原生 UTS 失败，已禁止自动回退 JS 定位链路`)
        this.isTracking = false
        this.trackingEmployeeId = null
        this.locationCallback = null
        if (this.trackingTimer) {
          clearInterval(this.trackingTimer)
          this.trackingTimer = null
        }
        if (this.uploadTimer) {
          clearInterval(this.uploadTimer)
          this.uploadTimer = null
        }
        try {
          uni.showToast({
            title: `iOS原生GPS失败(${gateId})`,
            icon: 'none',
            duration: 2500
          })
        } catch (e) { /* ignore */ }
        return
      } catch (fallbackError) {
        console.error('[GPS门禁] iOS 回退 JS 定位失败:', fallbackError)
      }
    }

    try {
      this._stopNativePluginTracking()
    } catch (e) { /* ignore */ }

    this.isTracking = false
    this.trackingEmployeeId = null
    this.locationCallback = null
    if (this.trackingTimer) {
      clearInterval(this.trackingTimer)
      this.trackingTimer = null
    }
    if (this.uploadTimer) {
      clearInterval(this.uploadTimer)
      this.uploadTimer = null
    }
    try {
      uni.showToast({
        title: `GPS启动失败(${gateId})`,
        icon: 'none',
        duration: 2500
      })
    } catch (e) { /* ignore */ }
  }

  _startJsTrackingFallback() {
    const platform = uni.getSystemInfoSync().platform
    if (platform === 'ios' && (USE_IOS_UTS_GPS || USE_IOS_XTF_GPS)) {
      console.warn('[GPS门禁][iOS] 当前版本已禁用 JS 定位回退，避免再次触发不稳定链路')
      return
    }
    if (!this.isTracking || this._usingNativePlugin) return
    if (!this.uploadTimer) {
      this.uploadTimer = setInterval(() => {
        this.uploadCachedLocations()
      }, 60000)
    }
    try {
      this._startBackgroundKeepAlive()
    } catch (e) {
      console.error('后台保活启动失败（不影响前台GPS）:', e)
    }
    if (!this.trackingTimer) {
      this._startLocationTracking()
    }
  }

  /**
   * 息屏唤醒后主动恢复定位
   * 息屏时 JS 定时器和 uni.onLocationChange 被系统冻结，
   * 亮屏后不会自动补发，需要主动"踢一脚"重建定位链路
   */
  resumeAfterWake() {
    if (!this.isTracking) return
    if (this._usingXtfProvider || this._usingIosXtfProvider) {
      console.log('[GPS恢复] XTF 模式运行中，无需重启 JS 定位链路')
      return
    }
    if (this._usingNativePlugin) {
      console.log('[GPS恢复] 原生服务模式，无需重启JS定位引擎')
      return
    }
    if (this._usingHarmonyNativeProvider) {
      this._checkHarmonyNativeProvider('foreground')
      this.uploadCachedLocations()
      console.log('[GPS恢复] 鸿蒙原生定位状态已检查')
      return
    }

    // 防重入：SCREEN_ON广播和onShow可能短时间内连续触发
    const now = Date.now()
    if (now - this._lastResumeTime < 3000) return
    this._lastResumeTime = now

    console.log('[GPS恢复] 主动恢复定位...')

    // (a) 立即获取一次位置，不等 15 秒定时器
    this.getCurrentLocation()
      .then(loc => {
        this.addToCache(loc)
        if (this.locationCallback) this.locationCallback(loc)
        console.log('[GPS恢复] 即时定位成功:', loc.latitude, loc.longitude)
      })
      .catch(err => {
        if (this._isIOSLocationTemporarilyUnavailable(err)) {
          console.warn('[GPS恢复] 即时定位暂无可用坐标，等待持续定位回调:', err)
          return
        }
        console.warn('[GPS恢复] 即时定位失败:', err)
      })

    // (b) 重启 uni.startLocationUpdate（息屏后旧监听可能已失效）
    try { uni.offLocationChange() } catch (e) { /* ignore */ }
    try { uni.stopLocationUpdate({ success() {}, fail() {} }) } catch (e) { /* ignore */ }

    setTimeout(() => {
      if (!this.isTracking) return
      this._startLocationUpdateWithRetry('GPS恢复', () => {
        this._registerLocationChangeListener('GPS恢复')
      }).catch((err) => {
        if (this._isIOSLocationTemporarilyUnavailable(err)) {
          console.warn('[GPS恢复] 持续定位暂不可用，等待系统恢复可定位状态:', err)
          return
        }
        console.warn('[GPS恢复] uni.startLocationUpdate 重启失败:', err)
      })
    }, 500)

    // (c) 立即上传缓存
    this.uploadCachedLocations()

    // (d) 刷新原生定时器：清除旧消息并重新预调度4小时
    // #ifdef APP-PLUS
    try {
      if (this._nativeHandler) {
        this._nativeHandler.removeCallbacksAndMessages(null)
        const locCount = Math.ceil(4 * 3600 * 1000 / this.recordInterval)
        for (let i = 1; i <= locCount; i++) {
          this._nativeHandler.postDelayed(this._nativeBackupRunnable, this.recordInterval * i)
        }
        const uploadCount = Math.ceil(4 * 3600 * 1000 / 60000)
        for (let i = 1; i <= uploadCount; i++) {
          this._nativeHandler.postDelayed(this._nativeUploadRunnable, 60000 * i)
        }
        console.log('[GPS恢复] 原生定时器已刷新（重新预调度4小时）')
      }
    } catch (e) { /* ignore */ }
    // #endif
  }

  /**
   * 获取单次位置
   */
  getCurrentLocation() {
    const platform = uni.getSystemInfoSync().platform
    if (this._isHarmonyPlatform(platform) && (USE_HARMONY_FOREGROUND_GPS || USE_HARMONY_NATIVE_GPS) && isHarmonyFeatureEnabled('foregroundLocation')) {
      return QcyHarmonyGpsProvider.getCurrentLocation()
        .catch(() => this._getCurrentLocationWithFallback())
    }
    if ((platform === 'ios' && USE_IOS_XTF_GPS) ||
        (platform === 'android' && USE_ANDROID_XTF_GPS) ||
        (this._isHarmonyPlatform(platform) && USE_HARMONY_XTF_GPS)) {
      return XtfGpsProvider.getLastLocation()
        .catch(() => {
          if (platform === 'ios') return this._getIOSCurrentLocationWithRetry()
          return this._getCurrentLocationWithFallback()
        })
    }
    if (platform === 'ios') {
      return this._getIOSCurrentLocationWithRetry()
    }
    return new Promise((resolve, reject) => {
      uni.getLocation({
        type: 'gcj02',
        geocode: false,
        highAccuracyExpireTime: 10000,
        isHighAccuracy: true,
        success: (res) => {
          resolve({
            latitude: res.latitude,
            longitude: res.longitude,
            accuracy: res.accuracy || 0,
            speed: res.speed || 0,
            altitude: res.altitude || 0,
            timestamp: Date.now()
          })
        },
        fail: (err) => reject(err)
      })
    })
  }

  _getIOSCurrentLocationWithRetry(maxAttempts = 3, delayMs = 1200) {
    return new Promise((resolve, reject) => {
      let lastError = null

      const attemptGet = (attempt) => {
        this._getCurrentLocationWithFallback()
          .then(resolve)
          .catch(async (err) => {
            lastError = err
            if (attempt < maxAttempts && this._isIOSLocationTemporarilyUnavailable(err)) {
              console.warn(`[GPS][iOS] 单次定位暂不可用，准备重试 ${attempt}/${maxAttempts}:`, err)
              await this._sleep(delayMs)
              attemptGet(attempt + 1)
              return
            }
            reject(lastError || err)
          })
      }

      attemptGet(1)
    })
  }

  _registerLocationChangeListener(tag = 'GPS') {
    try { uni.offLocationChange() } catch (e) { /* ignore */ }
    uni.onLocationChange((location) => {
      const formatted = {
        latitude: location.latitude,
        longitude: location.longitude,
        accuracy: location.accuracy || 0,
        speed: location.speed || 0,
        altitude: location.altitude || 0
      }
      this.addToCache(formatted)
      if (this.locationCallback) this.locationCallback(formatted)
    })
    console.log(`[${tag}] onLocationChange 已绑定`)
  }

  _startLocationUpdateWithRetry(tag = 'GPS', onSuccess, maxAttempts = 3, delayMs = 1500) {
    return new Promise((resolve, reject) => {
      let lastError = null
      const platform = uni.getSystemInfoSync().platform

      const attemptStart = (attempt) => {
        if (!this.isTracking) {
          resolve(false)
          return
        }

        uni.startLocationUpdate({
          type: 'gcj02',
          success: () => {
            console.log(`[${tag}] uni.startLocationUpdate 已启动`)
            if (typeof onSuccess === 'function') {
              try {
                onSuccess()
              } catch (callbackError) {
                console.warn(`[${tag}] 定位监听绑定异常:`, callbackError)
              }
            }
            resolve(true)
          },
          fail: async (err) => {
            lastError = err
            const canRetry =
              platform === 'ios' &&
              attempt < maxAttempts &&
              this._isIOSLocationTemporarilyUnavailable(err)

            if (canRetry) {
              console.warn(`[${tag}] uni.startLocationUpdate 暂不可用，准备重试 ${attempt}/${maxAttempts}:`, err)
              await this._sleep(delayMs)
              attemptStart(attempt + 1)
              return
            }

            reject(lastError || err)
          }
        })
      }

      attemptStart(1)
    })
  }

  // ==================== 定位引擎 ====================

  _startLocationTracking() {
    console.log('[GPS引擎] _startLocationTracking() 开始执行')

    this.getCurrentLocation()
      .then(location => {
        console.log('[GPS引擎] 首次定位成功:', location.latitude, location.longitude)
        this.addToCache(location)
        if (this.locationCallback) this.locationCallback(location)
      })
      .catch(err => {
        if (this._isIOSLocationTemporarilyUnavailable(err)) {
          console.warn('[GPS引擎] 首次定位暂无可用坐标，改由持续定位链路接管:', err)
          return
        }
        console.error('[GPS引擎] 首次定位失败:', err)
      })

    this._startLocationUpdateWithRetry('GPS引擎', () => {
      this._registerLocationChangeListener('GPS引擎')
    }).catch((err) => {
      if (this._isIOSLocationTemporarilyUnavailable(err)) {
        console.warn('[GPS引擎] uni.startLocationUpdate 暂不可用，等待后续恢复:', err)
        return
      }
      console.error('[GPS引擎] uni.startLocationUpdate 失败:', err)
    })

    // 定时器备份：防止 onLocationChange 在某些ROM上不触发
    this.trackingTimer = setInterval(() => {
      if (!this.isTracking) return
      this.getCurrentLocation()
        .then(location => {
          this.addToCache(location)
          if (this.locationCallback) this.locationCallback(location)
        })
        .catch(() => {})
    }, this.recordInterval)
  }

  // ==================== 后台保活（多层策略）====================

  _startBackgroundKeepAlive() {
    // #ifdef APP-PLUS
    this._requestLocationPermission()

    const platform = uni.getSystemInfoSync().platform
    if (platform === 'android') {
      this._startAndroidKeepAlive()
    } else if (platform === 'ios') {
      if (USE_IOS_XTF_GPS) return
      this._startIOSBackgroundLocation()
    }
    // #endif
  }

  _stopBackgroundKeepAlive() {
    // #ifdef APP-PLUS
    const platform = uni.getSystemInfoSync().platform
    if (platform === 'android') {
      this._stopAndroidKeepAlive()
    } else if (platform === 'ios') {
      if (USE_IOS_XTF_GPS) return
      this._stopIOSBackgroundLocation()
    }
    // #endif
  }

  // ---------- Android 保活 ----------

  _startAndroidKeepAlive() {
    // 每一层独立 try-catch，任何层失败不影响其他层
    try {
      this._startSilentAudioKeepAlive()
    } catch (e) {
      console.error('[保活] Layer0 音频启动异常:', e)
    }

    try {
      plus.device.setWakelock(true)
      this.wakeLockAcquired = true
      console.log('[保活] Layer1 WakeLock已获取')
    } catch (e) {
      console.error('[保活] Layer1 WakeLock获取失败:', e)
    }

    try {
      const Context = plus.android.importClass('android.content.Context')
      const PowerManager = plus.android.importClass('android.os.PowerManager')
      const main = plus.android.runtimeMainActivity()
      const pm = main.getSystemService(Context.POWER_SERVICE)
      this._wakeLock = pm.newWakeLock(
        PowerManager.PARTIAL_WAKE_LOCK,
        'QiChuYun:GpsTracking'
      )
      this._wakeLock.acquire()
      console.log('[保活] Layer2 PowerManager WakeLock已获取')
    } catch (e) {
      console.error('[保活] Layer2 PowerManager WakeLock获取失败:', e)
    }

    try {
      this._showPersistentNotification()
    } catch (e) {
      console.error('[保活] Layer3 通知显示失败:', e)
    }

    try {
      this._startNativeLocationTracking()
    } catch (e) {
      console.error('[保活] Layer4 原生定位启动失败:', e)
    }

    try {
      this._startNativeTimers()
    } catch (e) {
      console.error('[保活] Layer5 原生定时器启动失败:', e)
    }

    try {
      this._registerScreenReceiver()
    } catch (e) {
      console.error('[保活] Layer6 亮屏广播注册失败:', e)
    }

    try {
      this._startAlarmTimer()
    } catch (e) {
      console.error('[保活] Layer7 AlarmManager启动失败:', e)
    }
  }

  _stopAndroidKeepAlive() {
    this._stopAlarmTimer()
    this._unregisterScreenReceiver()
    this._stopSilentAudioKeepAlive()
    this._stopNativeLocationTracking()
    this._stopNativeTimers()

    if (this.wakeLockAcquired) {
      try {
        plus.device.setWakelock(false)
        this.wakeLockAcquired = false
      } catch (e) { /* ignore */ }
    }

    if (this._wakeLock) {
      try {
        if (this._wakeLock.isHeld()) this._wakeLock.release()
        this._wakeLock = null
      } catch (e) { /* ignore */ }
    }

    this._hidePersistentNotification()
  }

  // ---------- AlarmManager 定时唤醒（核心：用getActivity拉起Activity解冻JS） ----------
  //
  // Android后台会暂停WebView的JS执行（Activity.onPause → WebView.onPause）。
  // 所有 plus.android.implements 回调都走JS桥，JS冻结就全部失效。
  // 唯一突破口：AlarmManager + PendingIntent.getActivity 周期性将Activity拉回前台，
  // 触发 Activity.onResume → WebView.resumeTimers → JS解冻 → 排队的回调全部执行。
  // 处理完GPS后立即 moveTaskToBack 回到后台，用户几乎无感知。

  _startAlarmTimer() {
    try {
      const AlarmManager = plus.android.importClass('android.app.AlarmManager')
      const Context = plus.android.importClass('android.content.Context')
      const SystemClock = plus.android.importClass('android.os.SystemClock')
      const Intent = plus.android.importClass('android.content.Intent')
      const PendingIntent = plus.android.importClass('android.app.PendingIntent')

      const main = plus.android.runtimeMainActivity()
      this._alarmManager = main.getSystemService(Context.ALARM_SERVICE)

      const intent = new Intent(main, main.getClass())
      intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
      intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
      intent.putExtra('gps_bg_wake', true)

      this._alarmPendingIntent = PendingIntent.getActivity(
        main, 2002, intent,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
      )

      this._alarmManager.setRepeating(
        AlarmManager.ELAPSED_REALTIME_WAKEUP,
        SystemClock.elapsedRealtime() + 30000,
        30000,
        this._alarmPendingIntent
      )
      console.log('[保活] Layer7 AlarmManager已启动（每30秒唤醒Activity解冻JS）')
    } catch (e) {
      console.error('[保活] AlarmManager启动失败:', e)
    }
  }

  _stopAlarmTimer() {
    try {
      if (this._alarmManager && this._alarmPendingIntent) {
        this._alarmManager.cancel(this._alarmPendingIntent)
      }
      console.log('[保活] AlarmManager已停止')
    } catch (e) { /* ignore */ }
    this._alarmManager = null
    this._alarmPendingIntent = null
  }

  // ---------- 亮屏广播接收器（息屏亮屏时立即触发GPS恢复） ----------

  _registerScreenReceiver() {
    try {
      const IntentFilter = plus.android.importClass('android.content.IntentFilter')
      const Intent = plus.android.importClass('android.content.Intent')
      const main = plus.android.runtimeMainActivity()

      const filter = new IntentFilter()
      filter.addAction(Intent.ACTION_SCREEN_ON)

      this._screenReceiver = plus.android.implements(
        'android.content.BroadcastReceiver', {
          onReceive: (context, intent) => {
            console.log('[亮屏] 收到 SCREEN_ON 广播，执行GPS恢复')
            this.resumeAfterWake()
          }
        }
      )
      main.registerReceiver(this._screenReceiver, filter)
      console.log('[保活] Layer6 亮屏广播接收器已注册')
    } catch (e) {
      console.error('[保活] 注册亮屏广播失败:', e)
    }
  }

  _unregisterScreenReceiver() {
    if (!this._screenReceiver) return
    try {
      const main = plus.android.runtimeMainActivity()
      main.unregisterReceiver(this._screenReceiver)
      console.log('[保活] 亮屏广播接收器已注销')
    } catch (e) {
      console.error('[保活] 注销亮屏广播失败:', e)
    }
    this._screenReceiver = null
  }

  // ---------- 静音音频保活（核心：防止系统冻结WebView JS） ----------

  /**
   * 启动静音音频保活
   * 使用系统自带通知铃声（任何Android设备都有），不需要生成文件
   * MediaPlayer + PARTIAL_WAKE_LOCK = Android媒体级保活
   */
  _startSilentAudioKeepAlive() {
    console.log('[保活] 启动静音音频...')
    this._playWithSystemSound()
  }

  /**
   * 使用手动MediaPlayer（完全控制初始化顺序）
   * STREAM_MUSIC 让系统认为APP正在播放音乐 → 最高进程优先级 → WebView JS不会被冻结
   */
  _playWithSystemSound() {
    try {
      const MediaPlayer = plus.android.importClass('android.media.MediaPlayer')
      const PowerManager = plus.android.importClass('android.os.PowerManager')
      const AudioManager = plus.android.importClass('android.media.AudioManager')
      const RingtoneManager = plus.android.importClass('android.media.RingtoneManager')
      const main = plus.android.runtimeMainActivity()

      let uri = RingtoneManager.getActualDefaultRingtoneUri(main, RingtoneManager.TYPE_NOTIFICATION)
      if (!uri) {
        uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      }
      if (!uri) {
        const Uri = plus.android.importClass('android.net.Uri')
        uri = Uri.parse('content://settings/system/notification_sound')
      }
      console.log('[保活] 音频URI:', uri)

      this._silentPlayer = new MediaPlayer()
      this._silentPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC)
      this._silentPlayer.setWakeMode(main, PowerManager.PARTIAL_WAKE_LOCK)
      plus.android.invoke(this._silentPlayer, 'setDataSource', main, uri)
      this._silentPlayer.setVolume(0.01, 0.01)
      this._silentPlayer.setLooping(true)
      this._silentPlayer.prepare()
      this._silentPlayer.start()
      console.log('[保活] MediaPlayer已启动（STREAM_MUSIC+WakeLock+循环）')
    } catch (e) {
      console.error('[保活] MediaPlayer启动失败:', e.message || e)
    }
  }

  _stopSilentAudioKeepAlive() {
    if (this._silentPlayer) {
      try {
        this._silentPlayer.stop()
        this._silentPlayer.release()
      } catch (e) { /* ignore */ }
      this._silentPlayer = null
    }
    console.log('[保活] 音频已停止')
  }

  // ---------- 持久通知 ----------

  _showPersistentNotification() {
    if (this.notificationShowing) return

    try {
      const Context = plus.android.importClass('android.content.Context')
      const Intent = plus.android.importClass('android.content.Intent')
      const PendingIntent = plus.android.importClass('android.app.PendingIntent')
      const NotificationManager = plus.android.importClass('android.app.NotificationManager')
      const NotificationChannel = plus.android.importClass('android.app.NotificationChannel')
      const NotificationCompat = plus.android.importClass('androidx.core.app.NotificationCompat')
      const Build = plus.android.importClass('android.os.Build')

      const main = plus.android.runtimeMainActivity()
      const channelId = 'gps_tracking_channel'

      if (Build.VERSION.SDK_INT >= 26) {
        const channel = new NotificationChannel(
          channelId,
          'GPS追踪服务',
          NotificationManager.IMPORTANCE_LOW
        )
        channel.setDescription('考勤GPS位置追踪')
        const nm = main.getSystemService(Context.NOTIFICATION_SERVICE)
        nm.createNotificationChannel(channel)
      }

      const intent = new Intent(main, main.getClass())
      intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
      const pendingIntent = PendingIntent.getActivity(
        main, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
      )

      // plus.android中Java Builder链式调用返回null，必须逐步调用
      const builder = new NotificationCompat.Builder(main, channelId)
      builder.setContentTitle('GPS追踪中')
      builder.setContentText('正在记录位置信息（仅工作时段）')
      builder.setSmallIcon(main.getApplicationInfo().icon)
      builder.setContentIntent(pendingIntent)
      builder.setOngoing(true)
      builder.setPriority(NotificationCompat.PRIORITY_LOW)
      const notification = builder.build()

      const nm = main.getSystemService(Context.NOTIFICATION_SERVICE)
      nm.notify(1001, notification)
      this.notificationShowing = true
      console.log('持久通知已显示')
    } catch (e) {
      console.error('显示持久通知失败:', e)
    }
  }

  _hidePersistentNotification() {
    if (!this.notificationShowing) return

    try {
      const Context = plus.android.importClass('android.content.Context')
      plus.android.importClass('android.app.NotificationManager')
      const main = plus.android.runtimeMainActivity()
      const nm = main.getSystemService(Context.NOTIFICATION_SERVICE)
      nm.cancel(1001)
      this.notificationShowing = false
      console.log('持久通知已移除')
    } catch (e) {
      console.error('移除持久通知失败:', e)
    }
  }

  // ---------- Android 原生定位（Java层，后台核心） ----------

  /**
   * 启动Android原生LocationManager定位
   * 通过plus.android.implements创建Java LocationListener代理
   * 回调在Android主线程触发，不受WebView JS冻结影响
   */
  _startNativeLocationTracking() {
    try {
      const Context = plus.android.importClass('android.content.Context')
      const LocationManager = plus.android.importClass('android.location.LocationManager')
      const Looper = plus.android.importClass('android.os.Looper')

      const main = plus.android.runtimeMainActivity()
      this._nativeLocationManager = main.getSystemService(Context.LOCATION_SERVICE)

      this._nativeLocationListener = plus.android.implements(
        'android.location.LocationListener',
        {
          onLocationChanged: (location) => {
            this._handleNativeLocation(location)
          },
          onStatusChanged: () => {},
          onProviderEnabled: () => {},
          onProviderDisabled: () => {}
        }
      )

      this._nativeLocationManager.requestLocationUpdates(
        LocationManager.GPS_PROVIDER,
        this.recordInterval,
        0,
        this._nativeLocationListener,
        Looper.getMainLooper()
      )

      try {
        this._nativeLocationManager.requestLocationUpdates(
          LocationManager.NETWORK_PROVIDER,
          this.recordInterval * 2,
          0,
          this._nativeLocationListener,
          Looper.getMainLooper()
        )
      } catch (e) { /* NETWORK_PROVIDER 可能不可用 */ }

      console.log('原生LocationManager已启动（后台层）')
    } catch (e) {
      console.error('原生LocationManager启动失败:', e)
    }
  }

  _stopNativeLocationTracking() {
    try {
      if (this._nativeLocationManager && this._nativeLocationListener) {
        this._nativeLocationManager.removeUpdates(this._nativeLocationListener)
        console.log('原生LocationManager已停止')
      }
    } catch (e) { /* ignore */ }
    this._nativeLocationListener = null
    this._nativeLocationManager = null
  }

  /**
   * 处理原生LocationManager回调的位置数据
   * 原生返回WGS-84坐标，需转换为GCJ-02（国内地图坐标系）
   */
  _handleNativeLocation(nativeLocation) {
    try {
      const rawLat = plus.android.invoke(nativeLocation, 'getLatitude')
      const rawLng = plus.android.invoke(nativeLocation, 'getLongitude')
      const accuracy = plus.android.invoke(nativeLocation, 'getAccuracy')
      const speed = plus.android.invoke(nativeLocation, 'getSpeed')
      const altitude = plus.android.invoke(nativeLocation, 'getAltitude')

      const gcj02 = this._wgs84ToGcj02(rawLat, rawLng)

      const location = {
        latitude: gcj02.lat,
        longitude: gcj02.lng,
        accuracy: accuracy || 0,
        speed: speed || 0,
        altitude: altitude || 0
      }
      this.addToCache(location)
      if (this.locationCallback) this.locationCallback(location)
    } catch (e) {
      // 传入的Location对象可能因JS延迟执行而失效，回退到getLastKnownLocation
      try {
        if (this._nativeLocationManager) {
          const lastLoc = this._nativeLocationManager.getLastKnownLocation('gps')
          if (lastLoc) {
            const lat = plus.android.invoke(lastLoc, 'getLatitude')
            const lng = plus.android.invoke(lastLoc, 'getLongitude')
            const gcj02 = this._wgs84ToGcj02(lat, lng)
            this.addToCache({
              latitude: gcj02.lat,
              longitude: gcj02.lng,
              accuracy: plus.android.invoke(lastLoc, 'getAccuracy') || 0,
              speed: plus.android.invoke(lastLoc, 'getSpeed') || 0,
              altitude: plus.android.invoke(lastLoc, 'getAltitude') || 0
            })
          }
        }
      } catch (e2) {
        console.error('[原生定位] getLastKnownLocation也失败:', e2)
      }
    }
  }

  // ---------- Android 原生定时器（Java层 Handler） ----------

  /**
   * 启动原生Handler定时器（预调度模式）
   *
   * 关键改进：一次性预调度4小时的所有定时消息到Handler队列。
   * 旧方案在JS回调中调用postDelayed重新调度下一次——当Android冻结WebView JS后，
   * 重新调度的代码无法执行，定时器就永远停了。
   * 新方案所有消息已在队列中，Handler按时触发，不依赖JS来调度下一次。
   */
  _startNativeTimers() {
    try {
      const Handler = plus.android.importClass('android.os.Handler')
      const Looper = plus.android.importClass('android.os.Looper')

      this._nativeHandler = new Handler(Looper.getMainLooper())

      this._nativeBackupRunnable = plus.android.implements('java.lang.Runnable', {
        run: () => {
          if (!this.isTracking) return
          try {
            if (this._nativeLocationManager) {
              const lastLoc = this._nativeLocationManager.getLastKnownLocation('gps')
              if (lastLoc) this._handleNativeLocation(lastLoc)
            }
          } catch (e) { /* ignore */ }
          this.getCurrentLocation()
            .then(loc => this.addToCache(loc))
            .catch(() => {})
        }
      })

      this._nativeUploadRunnable = plus.android.implements('java.lang.Runnable', {
        run: () => {
          if (!this.isTracking) return
          this.uploadCachedLocations()
        }
      })

      // 预调度4小时的定位tick（每recordInterval一次）
      const locCount = Math.ceil(4 * 3600 * 1000 / this.recordInterval)
      for (let i = 1; i <= locCount; i++) {
        this._nativeHandler.postDelayed(this._nativeBackupRunnable, this.recordInterval * i)
      }

      // 预调度4小时的上传tick（每60秒一次）
      const uploadCount = Math.ceil(4 * 3600 * 1000 / 60000)
      for (let i = 1; i <= uploadCount; i++) {
        this._nativeHandler.postDelayed(this._nativeUploadRunnable, 60000 * i)
      }

      console.log(`[保活] 原生定时器已启动（预调度${locCount}次定位+${uploadCount}次上传，覆盖4小时）`)
    } catch (e) {
      console.error('[保活] 原生定时器启动失败:', e)
    }
  }

  _stopNativeTimers() {
    try {
      if (this._nativeHandler) {
        this._nativeHandler.removeCallbacksAndMessages(null)
        console.log('[保活] 原生定时器已停止（清除所有预调度消息）')
      }
    } catch (e) { /* ignore */ }
    this._nativeHandler = null
    this._nativeUploadRunnable = null
    this._nativeBackupRunnable = null
  }

  // ---------- WGS-84 → GCJ-02 坐标转换 ----------

  _wgs84ToGcj02(lat, lng) {
    if (lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271) {
      return { lat, lng }
    }
    const a = 6378245.0
    const ee = 0.00669342162296594323
    let dLat = this._transformLat(lng - 105.0, lat - 35.0)
    let dLng = this._transformLng(lng - 105.0, lat - 35.0)
    const radLat = (lat / 180.0) * Math.PI
    let magic = Math.sin(radLat)
    magic = 1 - ee * magic * magic
    const sqrtMagic = Math.sqrt(magic)
    dLat = (dLat * 180.0) / (((a * (1 - ee)) / (magic * sqrtMagic)) * Math.PI)
    dLng = (dLng * 180.0) / ((a / sqrtMagic) * Math.cos(radLat) * Math.PI)
    return { lat: lat + dLat, lng: lng + dLng }
  }

  _transformLat(x, y) {
    let r = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y +
            0.2 * Math.sqrt(Math.abs(x))
    r += ((20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0) / 3.0
    r += ((20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin((y / 3.0) * Math.PI)) * 2.0) / 3.0
    r += ((160.0 * Math.sin((y / 12.0) * Math.PI) + 320.0 * Math.sin((y * Math.PI) / 30.0)) * 2.0) / 3.0
    return r
  }

  _transformLng(x, y) {
    let r = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y +
            0.1 * Math.sqrt(Math.abs(x))
    r += ((20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0) / 3.0
    r += ((20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin((x / 3.0) * Math.PI)) * 2.0) / 3.0
    r += ((150.0 * Math.sin((x / 12.0) * Math.PI) + 300.0 * Math.sin((x / 30.0) * Math.PI)) * 2.0) / 3.0
    return r
  }

  // ---------- Android 权限请求 ----------

  _requestLocationPermission() {
    try {
      if (typeof plus === 'undefined') return

      const platform = uni.getSystemInfoSync().platform
      if (platform === 'android' && plus.android) {
        const main = plus.android.runtimeMainActivity()
        const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
        const Build = plus.android.importClass('android.os.Build')

        const permissions = [
          'android.permission.ACCESS_FINE_LOCATION',
          'android.permission.ACCESS_COARSE_LOCATION'
        ]
        if (Build.VERSION.SDK_INT >= 29) {
          permissions.push('android.permission.ACCESS_BACKGROUND_LOCATION')
        }

        let needRequest = false
        for (const perm of permissions) {
          if (main.checkSelfPermission(perm) !== PackageManager.PERMISSION_GRANTED) {
            needRequest = true
            break
          }
        }

        if (needRequest) {
          console.log('请求位置权限...')
          main.requestPermissions(permissions, 1001)
        }
      }
    } catch (e) {
      console.error('请求位置权限失败:', e)
    }
  }

  // ---------- iOS 后台定位 ----------

  _startIOSBackgroundLocation() {
    try {
      if (config?.iosRuntime?.enableJsBackgroundLocationBridge === false) {
        console.log('iOS JS 后台定位桥已关闭，使用 uni.startLocationUpdate / UTS 原生链路')
        return
      }
      const CLLocationManager = plus.ios.importClass('CLLocationManager')
      if (!CLLocationManager) return

      this._iosLocationManager = new CLLocationManager()
      this._iosLocationManager.plusCallMethod({
        setAllowsBackgroundLocationUpdates: true
      })
      this._iosLocationManager.plusCallMethod({
        setPausesLocationUpdatesAutomatically: false
      })
      this._iosLocationManager.plusCallMethod({
        setDesiredAccuracy: 10 // kCLLocationAccuracyBest = 10m
      })
      console.log('iOS后台定位已配置')
    } catch (e) {
      console.error('iOS后台定位配置失败:', e)
    }
  }

  _stopIOSBackgroundLocation() {
    try {
      if (config?.iosRuntime?.enableJsBackgroundLocationBridge === false) {
        this._iosLocationManager = null
        return
      }
      if (this._iosLocationManager) {
        this._iosLocationManager.plusCallMethod({
          setAllowsBackgroundLocationUpdates: false
        })
        this._iosLocationManager = null
      }
    } catch (e) { /* ignore */ }
  }

  // ==================== GPS数据缓存与上传 ====================

  formatDateTime(date) {
    const pad = (n) => String(n).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
           `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
  }

  addToCache(location) {
    const now = Date.now()
    const elapsed = now - this.lastRecordTime
    if (elapsed < this.recordInterval) return
    this.lastRecordTime = now

    // 坐标有效性检查：null/undefined/0/NaN 全部拒绝
    if (!location || !location.latitude || !location.longitude ||
        !Number.isFinite(location.latitude) || !Number.isFinite(location.longitude)) {
      console.warn('[GPS] 坐标无效，跳过:', location?.latitude, location?.longitude)
      return
    }

    if (this._shouldRefreshAfternoonAttendancePermission()) {
      this._refreshAfternoonAttendancePermission()
      console.log('[GPS][iOS] 下午打卡截止后等待考勤复核，本条轨迹暂不入库')
      return
    }

    if (!this.isInAllowedTrackingTime()) {
      const h = new Date().getHours()
      const m = new Date().getMinutes()
      console.log(`[GPS] 不在追踪时段，当前${h}:${m < 10 ? '0' + m : m}，时段: ${this.workStartTime}~${this.morningEndTime} / ${this.afternoonStartTime}~${this.workEndTime}`)
      return
    }

    const userStore = useUserStore()
    if (!userStore.id) {
      console.error('[GPS] 员工ID为空，无法记录')
      return
    }

    const gpsData = {
      employeeId: userStore.id,
      gpsLat: location.latitude,
      gpsLng: location.longitude,
      address: '',
      accuracy: location.accuracy || 0,
      speed: location.speed ? Number((location.speed * 3.6).toFixed(2)) : 0,
      recordTime: this.formatDateTime(new Date()),
      trackMode: this.trackMode,
      isSynced: 0
    }
    if (location.deviceInfo) {
      gpsData.deviceInfo = location.deviceInfo
    }
    if (location.provider) {
      gpsData.provider = location.provider
    }
    if (location.coordinateType) {
      gpsData.coordinateType = location.coordinateType
    }

    this.locationCache.push(gpsData)

    if (this.locationCache.length > 200) {
      this.locationCache.shift()
    }

    this.saveToLocalStorage()
    console.log(`GPS缓存+1，当前: ${this.locationCache.length}条`)
  }

  async uploadCachedLocations() {
    if (this._usingNativePlugin) return
    if (this._usingHarmonyNativeProvider && this._harmonyStrictNativeTracking) return
    if (this._usingHarmonyNativeProvider && this._harmonyNativeUploadEnabled) return
    if (this._usingHarmonyNativeProvider && this._harmonyNativeQueueEnabled && !this._harmonyNativeUploadEnabled) {
      await this._flushHarmonyNativeQueue()
    }
    if (this._uploading || this.locationCache.length === 0) return

    // 先清除脏数据（lat/lng为空的记录永远上传不了，直接丢弃）
    const beforeClean = this.locationCache.length
    this.locationCache = this.locationCache.filter(
      item => item.gpsLat && item.gpsLng && item.employeeId && item.recordTime
    )
    if (this.locationCache.length < beforeClean) {
      console.warn(`[GPS上传] 清除${beforeClean - this.locationCache.length}条无效数据`)
      this.saveToLocalStorage()
    }

    const unsyncedData = this.locationCache.filter(item => item.isSynced === 0)
    if (unsyncedData.length === 0) return

    this._uploading = true
    try {
      const batchSize = 20
      for (let i = 0; i < unsyncedData.length; i += batchSize) {
        const batch = unsyncedData.slice(i, i + batchSize)
        const cleanBatch = batch.map(item => ({
          employeeId: item.employeeId,
          gpsLat: item.gpsLat,
          gpsLng: item.gpsLng,
          address: item.address || '',
          accuracy: item.accuracy || 0,
          speed: Number.isNaN(Number(item.speed)) ? 0 : Number(item.speed),
          recordTime: item.recordTime,
          trackMode: item.trackMode || 1,
          isSynced: 0,
          deviceInfo: item.deviceInfo || null
        }))
        try {
          const res = await batchUploadGps(cleanBatch)
          if (res.code === 200) {
            batch.forEach(item => { item.isSynced = 1 })
            console.log(`GPS上传成功: ${cleanBatch.length}条`)
          } else {
            console.warn(`GPS上传返回异常 code=${res.code}，尝试逐条上传`)
            await this._uploadOneByOne(batch)
            break
          }
        } catch (e) {
          console.warn('GPS批量上传失败，尝试逐条上传:', e)
          await this._uploadOneByOne(batch)
          break
        }
      }
      this.locationCache = this.locationCache.filter(item => item.isSynced === 0)
      this.saveToLocalStorage()
    } catch (e) {
      console.error('GPS上传异常:', e)
    } finally {
      this._uploading = false
    }
  }

  async _flushHarmonyNativeQueue() {
    if (this._uploading) return
    if (this._harmonyStrictNativeTracking) return
    const flushResult = QcyHarmonyGpsProvider.flushQueue()
    const records = Array.isArray(flushResult?.records) ? flushResult.records : []
    this._harmonyNativeQueueSize = Number(flushResult?.queueSize || 0)
    if (!flushResult?.success || records.length === 0) {
      if (flushResult?.reason) {
        this.lastStartFailureReason = flushResult.reason
      }
      return
    }
    records.forEach(record => {
      if (record?.employeeId && record?.gpsLat && record?.gpsLng && record?.recordTime) {
        this.locationCache.push(record)
      }
    })
    this._harmonyNativeFlushCount += records.length
    if (this.locationCache.length > 200) {
      this.locationCache = this.locationCache.slice(-200)
    }
    this.saveToLocalStorage()
  }

  async _uploadOneByOne(batch) {
    for (const item of batch) {
      try {
        const clean = {
          employeeId: item.employeeId,
          gpsLat: item.gpsLat,
          gpsLng: item.gpsLng,
          address: item.address || '',
          accuracy: item.accuracy || 0,
          speed: Number.isNaN(Number(item.speed)) ? 0 : Number(item.speed),
          recordTime: item.recordTime,
          trackMode: item.trackMode || 1,
          isSynced: 0,
          deviceInfo: item.deviceInfo || null
        }
        const res = await batchUploadGps([clean])
        if (res.code === 200) {
          item.isSynced = 1
        } else {
          console.warn('[GPS逐条] 跳过异常记录 id=' + item.employeeId + ' time=' + item.recordTime)
          item.isSynced = 1
        }
      } catch (e) {
        console.warn('[GPS逐条] 跳过失败记录:', item.recordTime)
        item.isSynced = 1
      }
    }
  }

  saveToLocalStorage() {
    try {
      uni.setStorageSync('gps_cache', JSON.stringify(this.locationCache))
    } catch (e) {
      console.error('保存GPS缓存失败:', e)
    }
  }

  restoreFromLocalStorage() {
    try {
      const cache = uni.getStorageSync('gps_cache')
      if (cache) {
        const raw = JSON.parse(cache)
        // 清洗旧数据：过滤无效条目，移除多余字段
        this.locationCache = raw.filter(item =>
          item.employeeId && item.gpsLat && item.gpsLng && item.recordTime &&
          Number.isFinite(Number(item.gpsLat)) && Number.isFinite(Number(item.gpsLng))
        )
          .map(item => ({
            employeeId: item.employeeId,
            gpsLat: item.gpsLat,
            gpsLng: item.gpsLng,
            address: item.address || '',
            accuracy: item.accuracy || 0,
            speed: Number.isNaN(Number(item.speed)) ? 0 : Number(item.speed),
            recordTime: item.recordTime,
            trackMode: item.trackMode || 1,
            isSynced: item.isSynced || 0,
            deviceInfo: item.deviceInfo || null
          }))
        if (raw.length !== this.locationCache.length) {
          console.log(`清理无效缓存: ${raw.length - this.locationCache.length}条`)
          this.saveToLocalStorage()
        }
        console.log(`从本地恢复 ${this.locationCache.length} 条GPS数据`)
      }
    } catch (e) {
      console.error('恢复GPS缓存失败:', e)
      this.locationCache = []
      this.saveToLocalStorage()
    }
  }
}

export default new LocationServiceV2()
