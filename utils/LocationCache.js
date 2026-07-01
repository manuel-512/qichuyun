/**
 * 位置缓存管理
 * 负责GPS数据的本地缓存、上传、去重
 */
import { batchUploadGps } from '@/api/gps.js'
import { useUserStore } from '@/store/modules/user'
import { isValidCoordinate } from './CoordinateConverter.js'

const STORAGE_KEY = 'gps_cache'
const MAX_CACHE_SIZE = 200
const BATCH_SIZE = 20

class LocationCache {
  constructor() {
    this.cache = []
    this.uploading = false
  }

  /**
   * 从本地存储恢复缓存
   */
  restore() {
    try {
      const cache = uni.getStorageSync(STORAGE_KEY)
      if (cache) {
        const raw = JSON.parse(cache)
        this.cache = raw.filter(item =>
          item.employeeId && item.gpsLat && item.gpsLng && item.recordTime &&
          isValidCoordinate(Number(item.gpsLat), Number(item.gpsLng))
        ).map(item => ({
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
        console.log(`[GPS缓存] 从本地恢复 ${this.cache.length} 条数据`)
      }
    } catch (e) {
      console.error('[GPS缓存] 恢复失败:', e)
      this.cache = []
    }
  }

  /**
   * 保存缓存到本地
   */
  save() {
    try {
      uni.setStorageSync(STORAGE_KEY, JSON.stringify(this.cache))
    } catch (e) {
      console.error('[GPS缓存] 保存失败:', e)
    }
  }

  /**
   * 添加位置到缓存
   */
  add(location, trackMode = 1) {
    const userStore = useUserStore()
    if (!userStore.id) {
      console.error('[GPS缓存] 员工ID为空，无法记录')
      return false
    }

    if (!isValidCoordinate(location.latitude, location.longitude)) {
      console.warn('[GPS缓存] 坐标无效，跳过')
      return false
    }

    const gpsData = {
      employeeId: userStore.id,
      gpsLat: location.latitude,
      gpsLng: location.longitude,
      address: '',
      accuracy: location.accuracy || 0,
      speed: location.speed ? Number((location.speed * 3.6).toFixed(2)) : 0,
      recordTime: this.formatDateTime(new Date()),
      trackMode,
      isSynced: 0
    }
    if (location.deviceInfo) {
      gpsData.deviceInfo = location.deviceInfo
    }

    this.cache.push(gpsData)

    // 限制缓存大小
    if (this.cache.length > MAX_CACHE_SIZE) {
      this.cache.shift()
    }

    this.save()
    console.log(`[GPS缓存] 添加1条，当前: ${this.cache.length}条`)
    return true
  }

  /**
   * 格式化日期时间
   */
  formatDateTime(date) {
    const pad = n => String(n).padStart(2, '0')
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
           `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
  }

  /**
   * 上传缓存的位置数据
   */
  async upload() {
    if (this.uploading || this.cache.length === 0) return

    // 清除无效数据
    const beforeClean = this.cache.length
    this.cache = this.cache.filter(
      item => item.gpsLat && item.gpsLng && item.employeeId && item.recordTime
    )
    if (this.cache.length < beforeClean) {
      console.warn(`[GPS缓存] 清除${beforeClean - this.cache.length}条无效数据`)
      this.save()
    }

    const unsyncedData = this.cache.filter(item => item.isSynced === 0)
    if (unsyncedData.length === 0) return

    this.uploading = true
    try {
      for (let i = 0; i < unsyncedData.length; i += BATCH_SIZE) {
        const batch = unsyncedData.slice(i, i + BATCH_SIZE)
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
            console.log(`[GPS缓存] 上传成功: ${cleanBatch.length}条`)
          } else {
            await this.uploadOneByOne(batch)
            break
          }
        } catch (e) {
          console.warn('[GPS缓存] 批量上传失败，逐条尝试:', e)
          await this.uploadOneByOne(batch)
          break
        }
      }

      // 移除已同步的数据
      this.cache = this.cache.filter(item => item.isSynced === 0)
      this.save()
    } catch (e) {
      console.error('[GPS缓存] 上传异常:', e)
    } finally {
      this.uploading = false
    }
  }

  /**
   * 逐条上传
   */
  async uploadOneByOne(batch) {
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
        item.isSynced = res.code === 200 ? 1 : 1 // 失败也标记为已处理，避免无限重试
      } catch (e) {
        console.warn('[GPS缓存] 逐条上传失败:', item.recordTime)
        item.isSynced = 1
      }
    }
  }

  /**
   * 获取缓存数量
   */
  getSize() {
    return this.cache.length
  }

  /**
   * 获取未同步数量
   */
  getUnsyncedCount() {
    return this.cache.filter(item => item.isSynced === 0).length
  }

  /**
   * 清空缓存
   */
  clear() {
    this.cache = []
    this.save()
    console.log('[GPS缓存] 已清空')
  }
}

export default new LocationCache()
