// #ifdef APP-PLUS
import {
  isProviderEnabled,
  openLocSetting,
  onStartLocs,
  stop,
  requestBackgroundLocPer,
  getLastLocations
} from '@/uni_modules/xtf-gpslocation'
// #endif
import { wgs84ToGcj02 } from '@/utils/CoordinateConverter.js'

class IosXtfGpsProvider {
  constructor() {
    this._running = false
    this._lastLocation = null
    this._locationCallback = null
    this._errorCallback = null
  }

  isSupported() {
    try {
      if (typeof plus === 'undefined') return false
      const platform = uni.getSystemInfoSync().platform
      return platform === 'ios' && typeof onStartLocs === 'function'
    } catch (e) {
      return false
    }
  }

  requestPermission() {
    if (!this.isSupported()) return false
    try {
      if (typeof requestBackgroundLocPer === 'function') {
        requestBackgroundLocPer()
      }
      return true
    } catch (e) {
      console.warn('[XTF-GPS][iOS] 请求后台定位权限失败:', e)
      return false
    }
  }

  ensureProviderEnabled() {
    if (!this.isSupported()) return false
    try {
      if (typeof isProviderEnabled === 'function' && !isProviderEnabled()) {
        if (typeof openLocSetting === 'function') {
          openLocSetting()
        }
        return false
      }
      return true
    } catch (e) {
      console.warn('[XTF-GPS][iOS] 检查系统定位开关失败，按已开启处理:', e)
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
      message: raw.msg || ''
    }
  }

  startTracking({ interval = 15000, title = 'GPS追踪中', content = '正在后台记录位置信息', callback = null, errorCallback = null } = {}) {
    if (!this.isSupported()) {
      return { started: false, reason: 'xtf-gpslocation not available on ios' }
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

      onStartLocs({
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
      return { started: true, reason: 'started' }
    } catch (e) {
      this._running = false
      console.error('[XTF-GPS][iOS] 启动定位失败:', e)
      return { started: false, reason: e?.message || e?.errMsg || 'start failed' }
    }
  }

  stopTracking(removeNotification = true) {
    try {
      if (typeof stop === 'function') {
        stop(removeNotification)
      }
    } catch (e) {
      console.warn('[XTF-GPS][iOS] 停止定位失败:', e)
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
        reject(new Error('xtf-gpslocation not available on ios'))
        return
      }
      try {
        getLastLocations((rawLocation) => {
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
      lastLocation: this._lastLocation
    }
  }
}

export default new IosXtfGpsProvider()
