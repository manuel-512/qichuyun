import { wgs84ToGcj02 } from '@/utils/CoordinateConverter.js'
import { getXtfGpsNativeModule } from '@/platform-native/gps'

function getXtfGpsModule() {
  try {
    const nativeModule = getXtfGpsNativeModule()
    if (nativeModule && typeof nativeModule === 'object') {
      return nativeModule
    }
  } catch (e) { /* fallback below */ }

  try {
    // #ifdef APP-PLUS
    // #ifndef APP-HARMONY
    const modulePath = '@/uni_modules/' + 'xtf-' + 'gpslocation'
    if (typeof require === 'function') {
      return require(modulePath) || null
    }
    // #endif
    // #endif
  } catch (e) {
    console.warn('[XTF-GPS] 定位模块加载失败:', e.message || e)
  }
  return null
}

class XtfGpsProvider {
  constructor() {
    this._running = false
    this._lastLocation = null
    this._locationCallback = null
    this._errorCallback = null
    this._platform = ''
  }

  getPlatform() {
    try {
      return uni.getSystemInfoSync().platform || ''
    } catch (e) {
      return ''
    }
  }

  isHarmonyPlatform(platform = this.getPlatform()) {
    const value = String(platform || '').toLowerCase()
    return value === 'harmony' || value === 'harmonyos' || value === 'ohos'
  }

  isSupported() {
    try {
      const platform = this.getPlatform()
      if (typeof plus === 'undefined' && !this.isHarmonyPlatform(platform)) return false
      const mod = getXtfGpsModule()
      return (platform === 'ios' || platform === 'android' || this.isHarmonyPlatform(platform)) &&
        typeof mod?.onStartLocs === 'function'
    } catch (e) {
      return false
    }
  }

  requestPermission() {
    if (!this.isSupported()) return false
    try {
      const mod = getXtfGpsModule()
      if (typeof mod?.requestBackgroundLocPer === 'function') {
        mod.requestBackgroundLocPer()
      }
      return true
    } catch (e) {
      console.warn(`[XTF-GPS][${this.getPlatform()}] 请求后台定位权限失败:`, e)
      return false
    }
  }

  _normalizeProviderEnabledResult(value) {
    if (typeof value === 'boolean') return value
    if (typeof value === 'number') return value > 0
    if (typeof value === 'string') {
      const text = value.trim().toLowerCase()
      if (['true', '1', 'yes', 'on', 'enabled'].includes(text)) return true
      if (['false', '0', 'no', 'off', 'disabled'].includes(text)) return false
    }
    return null
  }

  _isAndroidSystemLocationEnabled() {
    try {
      if (this.getPlatform() !== 'android' || typeof plus === 'undefined') return null
      const Context = plus.android.importClass('android.content.Context')
      const LocationManager = plus.android.importClass('android.location.LocationManager')
      const main = plus.android.runtimeMainActivity()
      const manager = main.getSystemService(Context.LOCATION_SERVICE)
      plus.android.importClass(manager)

      try {
        const Build = plus.android.importClass('android.os.Build')
        if (Number(Build.VERSION.SDK_INT) >= 28 && typeof manager.isLocationEnabled === 'function') {
          return !!manager.isLocationEnabled()
        }
      } catch (e) { /* provider fallback below */ }

      let gpsEnabled = false
      let networkEnabled = false
      try { gpsEnabled = !!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) } catch (e) { /* ignore */ }
      try { networkEnabled = !!manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) } catch (e) { /* ignore */ }
      return gpsEnabled || networkEnabled
    } catch (e) {
      console.warn('[XTF-GPS][android] Android系统定位开关检查失败:', e)
      return null
    }
  }

  openProviderSettings() {
    try {
      const mod = getXtfGpsModule()
      if (typeof mod?.openLocSetting === 'function') {
        mod.openLocSetting()
        return true
      }
    } catch (e) {
      console.warn(`[XTF-GPS][${this.getPlatform()}] 打开系统定位设置失败:`, e)
    }
    return false
  }

  ensureProviderEnabled({ openSettings = true } = {}) {
    if (!this.isSupported()) return false
    try {
      const mod = getXtfGpsModule()
      if (typeof mod?.isProviderEnabled === 'function') {
        const pluginEnabled = this._normalizeProviderEnabledResult(mod.isProviderEnabled())
        if (pluginEnabled === true) return true

        const androidEnabled = this._isAndroidSystemLocationEnabled()
        if (androidEnabled === true) {
          console.warn('[XTF-GPS][android] 插件定位开关返回关闭，但系统LocationManager确认已开启，继续启动定位')
          return true
        }

        if (pluginEnabled === false || androidEnabled === false) {
          if (openSettings) this.openProviderSettings()
          return false
        }
      }
      return true
    } catch (e) {
      console.warn(`[XTF-GPS][${this.getPlatform()}] 检查系统定位开关失败，按已开启处理:`, e)
      return true
    }
  }

  normalizeLocation(raw) {
    if (!raw) return null
    const type = Number(raw.type ?? 1)
    if (type === 2) return null

    const rawLatitude = Number(raw.lat)
    const rawLongitude = Number(raw.lng)
    if (!Number.isFinite(rawLatitude) || !Number.isFinite(rawLongitude) || !rawLatitude || !rawLongitude) {
      return null
    }

    const converted = wgs84ToGcj02(rawLatitude, rawLongitude)
    const latitude = Number(converted?.lat)
    const longitude = Number(converted?.lng)
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || !latitude || !longitude) {
      return null
    }

    return {
      latitude,
      longitude,
      rawLatitude,
      rawLongitude,
      accuracy: Number(raw.accuracy || 0),
      speed: Number(raw.speed || 0),
      altitude: Number(raw.altitude || 0),
      bearing: Number(raw.bearing || 0),
      timestamp: Date.now(),
      sourceType: type,
      coordinateSystem: 'gcj02',
      message: raw.msg || '',
      provider: 'xtf-gpslocation',
      platform: this._platform || this.getPlatform()
    }
  }

  startTracking({ interval = 15000, title = 'GPS追踪中', content = '正在后台记录位置信息', callback = null, errorCallback = null } = {}) {
    const platform = this.getPlatform()
    this._platform = platform

    if (!this.isSupported()) {
      return { started: false, reason: `xtf-gpslocation not available on ${platform || 'unknown'}` }
    }

    const safeInterval = Number(interval) > 0 ? Number(interval) : 15000

    this.requestPermission()
    if (!this.ensureProviderEnabled()) {
      return { started: false, reason: '系统定位服务未开启' }
    }

    this._locationCallback = callback
    this._errorCallback = errorCallback

    try {
      if (this._running) {
        this.stopTracking(false)
      }

      const mod = getXtfGpsModule()
      if (typeof mod?.onStartLocs !== 'function') {
        return { started: false, reason: 'xtf-gpslocation module unavailable' }
      }

      mod.onStartLocs({
        title,
        content,
        backgroud: true,
        time: safeInterval,
        distance: 0,
        getLastFast: true
      }, (rawLocation) => {
        const normalized = this.normalizeLocation(rawLocation)
        if (normalized) {
          this._lastLocation = normalized
          if (typeof this._locationCallback === 'function') {
            this._locationCallback(normalized, rawLocation)
          }
          return
        }
        if (Number(rawLocation?.type) === 2 && typeof this._errorCallback === 'function') {
          this._errorCallback(rawLocation)
        }
      })

      this._running = true
      return { started: true, reason: 'started', platform }
    } catch (e) {
      this._running = false
      console.error(`[XTF-GPS][${platform}] 启动定位失败:`, e)
      return { started: false, reason: e?.message || e?.errMsg || 'start failed' }
    }
  }

  stopTracking(removeNotification = true) {
    try {
      const mod = getXtfGpsModule()
      if (typeof mod?.stop === 'function') {
        mod.stop(removeNotification)
      }
    } catch (e) {
      console.warn(`[XTF-GPS][${this._platform || this.getPlatform()}] 停止定位失败:`, e)
    }
    this._running = false
    this._lastLocation = null
    this._locationCallback = null
    this._errorCallback = null
    return { stopped: true }
  }

  getLastLocation() {
    return new Promise((resolve, reject) => {
      if (!this.isSupported()) {
        reject(new Error(`xtf-gpslocation not available on ${this.getPlatform() || 'unknown'}`))
        return
      }
      try {
        const mod = getXtfGpsModule()
        if (typeof mod?.getLastLocations !== 'function') {
          reject(new Error('xtf-gpslocation getLastLocations unavailable'))
          return
        }
        mod.getLastLocations((rawLocation) => {
          const normalized = this.normalizeLocation(rawLocation)
          if (normalized) {
            this._lastLocation = normalized
            resolve(normalized)
            return
          }
          reject(rawLocation || new Error('last location unavailable'))
        })
      } catch (e) {
        reject(e)
      }
    })
  }

  getState() {
    return {
      running: this._running,
      lastLocation: this._lastLocation,
      platform: this._platform || this.getPlatform(),
      provider: 'xtf-gpslocation'
    }
  }
}

export default new XtfGpsProvider()
