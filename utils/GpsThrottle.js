/**
 * GPS智能节流管理器
 * 根据设备移动状态动态调整定位频率
 *
 * 使用方式:
 * import GpsThrottle from '@/utils/GpsThrottle.js'
 * GpsThrottle.init(5000, 15000, 30000) // 设置三个档位
 * GpsThrottle.onMovement(() => getLocation())
 * GpsThrottle.start()
 */
import { calcDistance } from './CoordinateConverter.js'

const DEFAULT_FAST = 5000      // 快速轮询：5秒（移动中）
const DEFAULT_NORMAL = 15000   // 普通轮询：15秒（稳定）
const DEFAULT_SLOW = 30000     // 慢速轮询：30秒（静止）
const MOVEMENT_THRESHOLD = 10  // 移动判定阈值：10米
const STATIONARY_THRESHOLD_1 = 2  // 切换到普通频率的静止次数
const STATIONARY_THRESHOLD_2 = 5  // 切换到慢速频率的静止次数

class GpsThrottle {
  constructor() {
    this.lastLat = 0
    this.lastLng = 0
    this.stationaryCount = 0
    this.currentInterval = DEFAULT_FAST
    this.fastInterval = DEFAULT_FAST
    this.normalInterval = DEFAULT_NORMAL
    this.slowInterval = DEFAULT_SLOW
    this.timer = null
    this.callback = null
    this.isRunning = false
  }

  /**
   * 初始化节流器
   * @param {number} fast 快速轮询间隔（毫秒）
   * @param {number} normal 普通轮询间隔
   * @param {number} slow 慢速轮询间隔
   */
  init(fast = DEFAULT_FAST, normal = DEFAULT_NORMAL, slow = DEFAULT_SLOW) {
    this.fastInterval = fast
    this.normalInterval = normal
    this.slowInterval = slow
    this.currentInterval = fast
  }

  /**
   * 设置位置变化回调
   * @param {Function} callback 每次定位更新时调用
   */
  onMovement(callback) {
    this.callback = callback
  }

  /**
   * 处理新的位置数据
   * @param {Object} location 位置数据 { latitude, longitude, accuracy, speed }
   * @returns {Object} 调整后的状态 { interval, isMoving }
   */
  processLocation(location) {
    if (!location || !location.latitude || !location.longitude) {
      return { interval: this.currentInterval, isMoving: false }
    }

    // 计算移动距离
    let moveDist = -1
    if (this.lastLat && this.lastLng) {
      moveDist = calcDistance(this.lastLat, this.lastLng, location.latitude, location.longitude)
    }

    // 智能判断移动状态
    if (moveDist >= 0 && moveDist < MOVEMENT_THRESHOLD) {
      this.stationaryCount++
    } else {
      this.stationaryCount = 0
    }

    // 动态调整间隔
    if (this.stationaryCount >= STATIONARY_THRESHOLD_2) {
      this.currentInterval = this.slowInterval
    } else if (this.stationaryCount >= STATIONARY_THRESHOLD_1) {
      this.currentInterval = this.normalInterval
    } else {
      this.currentInterval = this.fastInterval
    }

    // 更新最后位置
    this.lastLat = location.latitude
    this.lastLng = location.longitude

    const isMoving = moveDist < 0 || moveDist >= MOVEMENT_THRESHOLD

    return { interval: this.currentInterval, isMoving, moveDist }
  }

  /**
   * 获取当前配置信息
   */
  getConfig() {
    return {
      currentInterval: this.currentInterval,
      fastInterval: this.fastInterval,
      normalInterval: this.normalInterval,
      slowInterval: this.slowInterval,
      stationaryCount: this.stationaryCount,
      isRunning: this.isRunning
    }
  }

  /**
   * 重置状态
   */
  reset() {
    this.lastLat = 0
    this.lastLng = 0
    this.stationaryCount = 0
    this.currentInterval = this.fastInterval
  }

  /**
   * 启动定时器
   * @param {Function} getLocationFunc 获取位置的函数
   */
  start(getLocationFunc) {
    if (this.isRunning) {
      this.stop()
    }

    this.isRunning = true
    this.reset()

    const tick = () => {
      if (!this.isRunning) return

      getLocationFunc()

      // 根据当前间隔重新设置定时器
      this.timer = setTimeout(tick, this.currentInterval)
    }

    // 立即执行一次
    tick()
  }

  /**
   * 停止定时器
   */
  stop() {
    this.isRunning = false
    if (this.timer) {
      clearTimeout(this.timer)
      this.timer = null
    }
  }
}

export default new GpsThrottle()
