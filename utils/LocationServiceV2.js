/**
 * GPS定位服务 V2 (统一版)
 * 合并V1业务逻辑 + V2技术架构
 * 支持Android前台通知保活 + iOS后台定位
 * 时间段过滤：上班时间-11:30, 13:30-下班时间
 */
import { batchUploadGps } from '@/api/gps.js'
import { useUserStore } from '@/store/modules/user'
import { getToken } from '@/utils/auth'
import config from '@/config'
// #ifdef APP-PLUS
import {
  startForegroundTracking as startUtsGpsTracking,
  stopForegroundTracking as stopUtsGpsTracking,
  getPluginVersion as getUtsGpsPluginVersion
} from '@/uni_modules/uts-gps-tracker'
// #endif

class LocationServiceV2 {
  constructor() {
    this.isTracking = false
    this.trackingTimer = null
    this.uploadTimer = null
    this.locationCallback = null
    this.locationCache = []
    this.trackMode = 1            // 1=正常上班 2=外勤
    this.workStartTime = '09:00'  // 默认上班时间
    this.workEndTime = '17:30'    // 默认下班时间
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
  setWorkingHours(startTime, endTime) {
    this.workStartTime = startTime
    this.workEndTime = endTime
    console.log(`GPS追踪时间段已更新: ${startTime}-11:30, 13:30-${endTime}`)
  }

  /**
   * 判断当前时间是否在允许的GPS追踪时间段内
   * 隐私保护：只在工作时段追踪
   *   - 上班时间 ~ 11:30
   *   - 13:30 ~ 下班时间
   */
  isInAllowedTrackingTime() {
    const now = new Date()
    const currentTime = now.getHours() * 60 + now.getMinutes()

    const [startH, startM] = this.workStartTime.split(':').map(Number)
    const [endH, endM] = this.workEndTime.split(':').map(Number)

    const morningStart = startH * 60 + startM
    const morningEnd = 11 * 60 + 30      // 11:30
    const afternoonStart = 13 * 60 + 30  // 13:30
    const afternoonEnd = endH * 60 + endM

    return (currentTime >= morningStart && currentTime <= morningEnd) ||
           (currentTime >= afternoonStart && currentTime <= afternoonEnd)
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

    this.isTracking = true
    this.locationCallback = callback
    this.trackMode = trackMode
    this.recordInterval = interval

    this.restoreFromLocalStorage()
    try { this._requestLocationPermission() } catch (e) { /* ignore */ }

    const platform = uni.getSystemInfoSync().platform
    // Android 强制走 UTS 原生执行层，门禁失败直接停止，避免“假启动”
    if (platform === 'android') {
      if (this._startNativePluginTracking(interval)) {
        this.locationCache = []
        this.saveToLocalStorage()
        const h = new Date().getHours()
        const m = new Date().getMinutes()
        console.log(`GPS追踪已启动(UTS原生服务模式) interval=${interval}ms trackMode=${trackMode} 当前时间=${h}:${m < 10 ? '0' + m : m}`)
        return
      }
      this.isTracking = false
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

    // 非Android（如iOS）使用现有JS链路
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
    console.log(`GPS追踪已启动 interval=${interval}ms trackMode=${trackMode} 当前时间=${h}:${m < 10 ? '0' + m : m} 允许时段=${this.workStartTime}~11:30/13:30~${this.workEndTime} 当前是否允许=${this.isInAllowedTrackingTime()}`)
  }

  /**
   * 停止GPS追踪
   */
  stopTracking() {
    if (!this.isTracking) return

    this.isTracking = false
    this.locationCallback = null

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
      if (platform !== 'android') return false
      // #ifdef APP-PLUS
      if (typeof startUtsGpsTracking !== 'function' ||
          typeof stopUtsGpsTracking !== 'function' ||
          typeof getUtsGpsPluginVersion !== 'function') {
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

      this._clearNativePluginGateTimers()
      if (hasValidPluginVersion) {
        console.log(`[GPS门禁][G1] 识别成功 pluginVersion=${pluginVersion}`)
      } else {
        console.warn(`[GPS门禁][G1] pluginVersion=${pluginVersion || 'empty'}，继续尝试启动并等待start回执`)
      }

      let startRes = null
      // #ifdef APP-PLUS
      startRes = startUtsGpsTracking({
        title: 'GPS追踪中',
        content: '正在后台记录位置信息（UTS原生服务）',
        interval,
        baseUrl: config.baseUrl,
        token,
        employeeId: Number(userStore.id),
        trackMode: this.trackMode,
        workStartTime: this.workStartTime,
        workEndTime: this.workEndTime
      }, (event) => {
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
          console.warn('[原生服务] 错误:', event.message || '')
        }
      })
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
      this._armNativePluginGates()
      return true
    } catch (e) {
      this._usingNativePlugin = false
      this._locationPlugin = null
      console.error('[原生服务] 初始化失败:', e)
      return false
    }
  }

  _stopNativePluginTracking() {
    this._clearNativePluginGateTimers()
    try {
      // #ifdef APP-PLUS
      if (typeof stopUtsGpsTracking === 'function') {
        stopUtsGpsTracking()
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
    this._nativePluginGateFailed = false
  }

  _safeGetUtsPluginVersion() {
    try {
      // #ifdef APP-PLUS
      if (typeof getUtsGpsPluginVersion === 'function') {
        const version = getUtsGpsPluginVersion()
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

    const g2 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (!this._nativePluginStartSuccess) {
        this._failNativePluginGate('G2', 'startTracking后2秒未收到start success')
      }
    }, 2000)

    const g3 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (this._nativePluginLocationCount < 1) {
        this._failNativePluginGate('G3', '15秒内未收到location事件')
      }
    }, 15000)

    const g4 = setTimeout(() => {
      if (!this.isTracking || !this._usingNativePlugin || this._nativePluginGateFailed) return
      if (this._nativePluginUploadSuccessCount < 1) {
        this._failNativePluginGate('G4', '60秒内未收到upload success')
      }
    }, 60000)

    this._nativePluginGateTimers.push(g2, g3, g4)
  }

  _failNativePluginGate(gateId, reason) {
    if (this._nativePluginGateFailed) return
    this._nativePluginGateFailed = true
    console.error(`[GPS门禁][${gateId}] 失败: ${reason}`)

    try {
      this._stopNativePluginTracking()
    } catch (e) { /* ignore */ }

    this.isTracking = false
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
    if (this._usingNativePlugin) {
      console.log('[GPS恢复] 原生服务模式，无需重启JS定位引擎')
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
      .catch(err => console.warn('[GPS恢复] 即时定位失败:', err))

    // (b) 重启 uni.startLocationUpdate（息屏后旧监听可能已失效）
    try { uni.offLocationChange() } catch (e) { /* ignore */ }
    try { uni.stopLocationUpdate({ success() {}, fail() {} }) } catch (e) { /* ignore */ }

    setTimeout(() => {
      if (!this.isTracking) return
      uni.startLocationUpdate({
        type: 'gcj02',
        success: () => {
          console.log('[GPS恢复] uni.startLocationUpdate 已重启')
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
        },
        fail: (err) => console.warn('[GPS恢复] uni.startLocationUpdate 重启失败:', err)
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

  // ==================== 定位引擎 ====================

  _startLocationTracking() {
    console.log('[GPS引擎] _startLocationTracking() 开始执行')

    this.getCurrentLocation()
      .then(location => {
        console.log('[GPS引擎] 首次定位成功:', location.latitude, location.longitude)
        this.addToCache(location)
        if (this.locationCallback) this.locationCallback(location)
      })
      .catch(err => console.error('[GPS引擎] 首次定位失败:', err))

    uni.startLocationUpdate({
      type: 'gcj02',
      success: () => {
        console.log('[GPS引擎] uni.startLocationUpdate 已启动')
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
      },
      fail: (err) => console.error('[GPS引擎] uni.startLocationUpdate 失败:', err)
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

    if (!this.isInAllowedTrackingTime()) {
      const h = new Date().getHours()
      const m = new Date().getMinutes()
      console.log(`[GPS] 不在追踪时段，当前${h}:${m < 10 ? '0' + m : m}，时段: ${this.workStartTime}~11:30 / 13:30~${this.workEndTime}`)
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

    this.locationCache.push(gpsData)

    if (this.locationCache.length > 200) {
      this.locationCache.shift()
    }

    this.saveToLocalStorage()
    console.log(`GPS缓存+1，当前: ${this.locationCache.length}条`)
  }

  async uploadCachedLocations() {
    if (this._usingNativePlugin) return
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
          isSynced: 0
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
          isSynced: 0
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
            isSynced: item.isSynced || 0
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
