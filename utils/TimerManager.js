/**
 * 定时器统一管理器
 * 解决App.vue中定时器分散、难以统一管理的问题
 * 特性：
 * - 统一创建、清除、暂停、恢复
 * - 支持按名称精确控制
 * - 页面可见性自动管理（可选）
 */
class TimerManager {
  constructor() {
    this.timers = new Map()
    this.paused = new Set()
  }

  /**
   * 创建定时器
   * @param {string} name - 定时器名称（唯一标识）
   * @param {Function} callback - 回调函数
   * @param {number} interval - 间隔时间（毫秒）
   * @param {boolean} immediate - 是否立即执行一次
   * @returns {string} 定时器ID
   */
  add(name, callback, interval, immediate = false) {
    // 如果已存在，先清除
    if (this.timers.has(name)) {
      this.remove(name)
    }

    if (immediate) {
      try {
        callback()
      } catch (e) {
        console.error(`[TimerManager] Immediate execution failed for "${name}":`, e)
      }
    }

    const timerId = setInterval(() => {
      if (!this.paused.has(name)) {
        try {
          callback()
        } catch (e) {
          console.error(`[TimerManager] Callback failed for "${name}":`, e)
        }
      }
    }, interval)

    this.timers.set(name, {
      id: timerId,
      interval,
      callback,
      createdAt: Date.now()
    })

    console.log(`[TimerManager] Created: "${name}" (interval: ${interval}ms)`)
    return timerId
  }

  /**
   * 创建超时定时器（一次性）
   * @param {string} name - 定时器名称
   * @param {Function} callback - 回调函数
   * @param {number} delay - 延迟时间（毫秒）
   */
  addTimeout(name, callback, delay) {
    if (this.timers.has(name)) {
      this.remove(name)
    }

    const timerId = setTimeout(() => {
      if (!this.paused.has(name)) {
        try {
          callback()
        } catch (e) {
          console.error(`[TimerManager] Timeout callback failed for "${name}":`, e)
        }
      }
      this.timers.delete(name)
    }, delay)

    this.timers.set(name, {
      id: timerId,
      type: 'timeout',
      delay,
      callback,
      createdAt: Date.now()
    })

    console.log(`[TimerManager] Created timeout: "${name}" (delay: ${delay}ms)`)
    return timerId
  }

  /**
   * 移除定时器
   * @param {string} name - 定时器名称
   */
  remove(name) {
    const timer = this.timers.get(name)
    if (timer) {
      if (timer.type === 'timeout') {
        clearTimeout(timer.id)
      } else {
        clearInterval(timer.id)
      }
      this.timers.delete(name)
      this.paused.delete(name)
      console.log(`[TimerManager] Removed: "${name}"`)
    }
  }

  /**
   * 暂停定时器
   * @param {string} name - 定时器名称
   */
  pause(name) {
    if (this.timers.has(name)) {
      this.paused.add(name)
      console.log(`[TimerManager] Paused: "${name}"`)
    }
  }

  /**
   * 恢复定时器
   * @param {string} name - 定时器名称
   */
  resume(name) {
    if (this.timers.has(name) && this.paused.has(name)) {
      this.paused.delete(name)
      console.log(`[TimerManager] Resumed: "${name}"`)
    }
  }

  /**
   * 暂停所有定时器
   */
  pauseAll() {
    this.timers.forEach((_, name) => {
      this.paused.add(name)
    })
    console.log('[TimerManager] Paused all timers')
  }

  /**
   * 恢复所有定时器
   */
  resumeAll() {
    this.paused.clear()
    console.log('[TimerManager] Resumed all timers')
  }

  /**
   * 清除所有定时器
   */
  clearAll() {
    this.timers.forEach((timer, name) => {
      if (timer.type === 'timeout') {
        clearTimeout(timer.id)
      } else {
        clearInterval(timer.id)
      }
    })
    this.timers.clear()
    this.paused.clear()
    console.log('[TimerManager] Cleared all timers')
  }

  /**
   * 检查定时器是否存在
   * @param {string} name - 定时器名称
   */
  has(name) {
    return this.timers.has(name)
  }

  /**
   * 获取定时器信息
   * @param {string} name - 定时器名称
   */
  getInfo(name) {
    const timer = this.timers.get(name)
    if (!timer) return null
    return {
      name,
      interval: timer.interval,
      type: timer.type || 'interval',
      isPaused: this.paused.has(name),
      createdAt: timer.createdAt,
      runningTime: Date.now() - timer.createdAt
    }
  }

  /**
   * 获取所有定时器状态
   */
  getAllInfo() {
    const info = []
    this.timers.forEach((timer, name) => {
      info.push(this.getInfo(name))
    })
    return info
  }

  /**
   * 更新定时器间隔（仅对interval类型有效）
   * @param {string} name - 定时器名称
   * @param {number} newInterval - 新间隔（毫秒）
   */
  updateInterval(name, newInterval) {
    const timer = this.timers.get(name)
    if (timer && timer.type !== 'timeout') {
      // 清除旧定时器
      clearInterval(timer.id)

      // 创建新定时器（保持暂停状态）
      const wasPaused = this.paused.has(name)
      this.paused.add(name) // 先暂停

      const newTimerId = setInterval(() => {
        if (!this.paused.has(name)) {
          try {
            timer.callback()
          } catch (e) {
            console.error(`[TimerManager] Callback failed for "${name}":`, e)
          }
        }
      }, newInterval)

      this.timers.set(name, {
        ...timer,
        id: newTimerId,
        interval: newInterval
      })

      if (!wasPaused) {
        this.paused.delete(name)
      }

      console.log(`[TimerManager] Updated interval for "${name}": ${timer.interval}ms -> ${newInterval}ms`)
    }
  }
}

// 导出单例
export default new TimerManager()
