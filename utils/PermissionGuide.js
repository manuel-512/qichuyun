/**
 * 权限引导工具
 * 检测手机品牌，引导用户开启后台定位所需的各项系统权限
 * 支持：小米/红米(MIUI)、华为/荣耀(EMUI/HarmonyOS)、OPPO(ColorOS)、
 *       vivo(FuntouchOS/OriginOS)、三星(OneUI)、通用Android
 */

const STORAGE_KEY = 'permission_guide_state_v2'
const LEGACY_DONE_KEY = 'permission_guide_done'
const SKIP_COOLDOWN_MS = 6 * 60 * 60 * 1000

// 品牌→自启动管理页面的 Intent 映射
const BRAND_AUTOSTART_INTENTS = {
  xiaomi: [
    { pkg: 'com.miui.securitycenter', cls: 'com.miui.permcenter.autostart.AutoStartManagementActivity' }
  ],
  redmi: [
    { pkg: 'com.miui.securitycenter', cls: 'com.miui.permcenter.autostart.AutoStartManagementActivity' }
  ],
  huawei: [
    { pkg: 'com.huawei.systemmanager', cls: 'com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity' },
    { pkg: 'com.huawei.systemmanager', cls: 'com.huawei.systemmanager.optimize.process.ProtectActivity' }
  ],
  honor: [
    { pkg: 'com.huawei.systemmanager', cls: 'com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity' }
  ],
  oppo: [
    { pkg: 'com.coloros.safecenter', cls: 'com.coloros.safecenter.startupapp.StartupAppListActivity' },
    { pkg: 'com.oppo.safe', cls: 'com.oppo.safe.permission.startup.StartupAppListActivity' }
  ],
  realme: [
    { pkg: 'com.coloros.safecenter', cls: 'com.coloros.safecenter.startupapp.StartupAppListActivity' }
  ],
  vivo: [
    { pkg: 'com.vivo.permissionmanager', cls: 'com.vivo.permissionmanager.activity.BgStartUpManagerActivity' },
    { pkg: 'com.iqoo.secure', cls: 'com.iqoo.secure.ui.phoneoptimize.BgStartUpManager' }
  ],
  iqoo: [
    { pkg: 'com.iqoo.secure', cls: 'com.iqoo.secure.ui.phoneoptimize.BgStartUpManager' }
  ],
  samsung: [
    { pkg: 'com.samsung.android.lool', cls: 'com.samsung.android.sm.battery.ui.BatteryActivity' }
  ],
  oneplus: [
    { pkg: 'com.oneplus.security', cls: 'com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity' }
  ]
}

class PermissionGuide {

  /**
   * 检测当前手机品牌（小写）
   */
  detectBrand() {
    try {
      // #ifdef APP-PLUS
      const info = uni.getSystemInfoSync()
      const brand = (info.deviceBrand || info.brand || '').toLowerCase()
      const model = (info.deviceModel || info.model || '').toLowerCase()

      if (brand.includes('xiaomi') || brand.includes('redmi') || model.includes('mi ')) return 'xiaomi'
      if (brand.includes('huawei')) return 'huawei'
      if (brand.includes('honor')) return 'honor'
      if (brand.includes('oppo')) return 'oppo'
      if (brand.includes('realme')) return 'realme'
      if (brand.includes('vivo')) return 'vivo'
      if (brand.includes('iqoo')) return 'iqoo'
      if (brand.includes('samsung')) return 'samsung'
      if (brand.includes('oneplus')) return 'oneplus'
      return brand || 'unknown'
      // #endif
      return 'unknown'
    } catch (e) {
      return 'unknown'
    }
  }

  /**
   * 获取品牌中文名
   */
  getBrandName(brand) {
    const map = {
      xiaomi: '小米/红米', redmi: '小米/红米',
      huawei: '华为', honor: '荣耀',
      oppo: 'OPPO', realme: 'realme',
      vivo: 'vivo', iqoo: 'iQOO',
      samsung: '三星', oneplus: '一加'
    }
    return map[brand] || '您的手机'
  }

  _defaultState() {
    return {
      location: false,
      backgroundLocation: false,
      notification: false,
      battery: false,
      autostart: false,
      completed: false,
      lastSkipAt: 0,
      updatedAt: 0
    }
  }

  _readState() {
    try {
      const raw = uni.getStorageSync(STORAGE_KEY)
      if (raw) {
        const parsed = JSON.parse(raw)
        return { ...this._defaultState(), ...parsed }
      }
      // 兼容旧版本“只记录完成态”的存储
      const legacyDone = uni.getStorageSync(LEGACY_DONE_KEY) === 'true'
      if (legacyDone) {
        return {
          ...this._defaultState(),
          location: true,
          backgroundLocation: true,
          notification: true,
          battery: true,
          autostart: true,
          completed: true,
          updatedAt: Date.now()
        }
      }
      return this._defaultState()
    } catch (e) {
      return this._defaultState()
    }
  }

  _writeState(patch = {}) {
    try {
      const next = {
        ...this._readState(),
        ...patch,
        updatedAt: Date.now()
      }
      uni.setStorageSync(STORAGE_KEY, JSON.stringify(next))
      return next
    } catch (e) {
      return this._defaultState()
    }
  }

  /**
   * 是否已经完成过引导（本地标记）
   */
  hasCompleted() {
    return this._readState().completed === true
  }

  /**
   * 标记引导已完成
   */
  markCompleted() {
    this._writeState({
      completed: true,
      location: true,
      backgroundLocation: true,
      notification: true,
      battery: true,
      autostart: true
    })
  }

  /**
   * 标记本次先跳过，避免频繁打扰
   */
  markSkipped() {
    this._writeState({ lastSkipAt: Date.now() })
  }

  /**
   * 用户已手动处理自启动（系统无法可靠读取，只能回写）
   */
  markAutoStartConfigured() {
    this._writeState({ autostart: true })
  }

  /**
   * 重置引导状态（用于测试或设置页面中"重新引导"）
   */
  reset() {
    try {
      uni.removeStorageSync(STORAGE_KEY)
      uni.removeStorageSync(LEGACY_DONE_KEY)
    } catch (e) { /* ignore */ }
  }

  /**
   * 是否需要显示引导（仅APP-PLUS Android平台 + 未完成过引导）
   */
  shouldShow(healthReport = null) {
    // #ifdef APP-PLUS
    const platform = uni.getSystemInfoSync().platform
    if (platform !== 'android') return false
    const health = healthReport || this.getPermissionHealthReport()
    if (health.allGranted) return false
    const state = this._readState()
    if (state.lastSkipAt && (Date.now() - state.lastSkipAt) < SKIP_COOLDOWN_MS) {
      return false
    }
    return true
    // #endif
    return false
  }

  // ==================== 权限操作 ====================

  /**
   * 请求定位权限（前台+后台）
   * @returns {Promise<boolean>} 是否获得权限
   */
  requestLocationPermission() {
    return new Promise((resolve) => {
      // #ifdef APP-PLUS
      try {
        const main = plus.android.runtimeMainActivity()
        const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
        const Build = plus.android.importClass('android.os.Build')
        const sdkInt = Build.VERSION.SDK_INT
        const hasFine = main.checkSelfPermission('android.permission.ACCESS_FINE_LOCATION') === PackageManager.PERMISSION_GRANTED
        const hasBg = sdkInt < 29 ||
          main.checkSelfPermission('android.permission.ACCESS_BACKGROUND_LOCATION') === PackageManager.PERMISSION_GRANTED

        // 1) 先拿前台定位（Android 11+ 同时请求后台通常无效）
        if (!hasFine) {
          main.requestPermissions([
            'android.permission.ACCESS_FINE_LOCATION',
            'android.permission.ACCESS_COARSE_LOCATION'
          ], 2001)
          setTimeout(async () => {
            if (!this.checkLocationPermission()) {
              resolve(false)
              return
            }
            if (sdkInt < 29 || this.checkBackgroundLocationPermission()) {
              resolve(true)
              return
            }
            const bgOk = await this._requestBackgroundLocationPermissionIfNeeded(sdkInt)
            resolve(bgOk)
          }, 2600)
          return
        }

        // 2) 前台已有权限，再补后台定位
        if (!hasBg) {
          this._requestBackgroundLocationPermissionIfNeeded(sdkInt).then(resolve)
          return
        }

        resolve(true)
      } catch (e) {
        console.error('请求定位权限失败:', e)
        resolve(false)
      }
      // #endif
      // #ifndef APP-PLUS
      resolve(true)
      // #endif
    })
  }

  _requestBackgroundLocationPermissionIfNeeded(sdkInt) {
    return new Promise((resolve) => {
      // #ifdef APP-PLUS
      try {
        if (sdkInt < 29) {
          resolve(true)
          return
        }
        if (this.checkBackgroundLocationPermission()) {
          resolve(true)
          return
        }

        const main = plus.android.runtimeMainActivity()

        // Android 10 可直接弹窗申请后台权限
        if (sdkInt === 29) {
          main.requestPermissions(['android.permission.ACCESS_BACKGROUND_LOCATION'], 2001)
          setTimeout(() => resolve(this.checkLocationPermission() && this.checkBackgroundLocationPermission()), 2600)
          return
        }

        // Android 11+ 需要引导到系统详情页手动改为“始终允许”
        this.openAppDetailSettings()
        try {
          uni.showToast({
            title: '请将位置权限改为“始终允许”',
            icon: 'none',
            duration: 2600
          })
        } catch (e) { /* ignore */ }

        this._waitPermissionGranted(
          () => this.checkLocationPermission() && this.checkBackgroundLocationPermission(),
          45000,
          1000
        ).then(resolve)
      } catch (e) {
        console.error('请求后台定位权限失败:', e)
        resolve(false)
      }
      // #endif
      // #ifndef APP-PLUS
      resolve(true)
      // #endif
    })
  }

  _waitPermissionGranted(checkFn, timeoutMs = 45000, intervalMs = 1000) {
    return new Promise((resolve) => {
      const startedAt = Date.now()
      const timer = setInterval(() => {
        try {
          if (checkFn()) {
            clearInterval(timer)
            resolve(true)
            return
          }
        } catch (e) {
          // ignore check errors, continue until timeout
        }

        if (Date.now() - startedAt >= timeoutMs) {
          clearInterval(timer)
          resolve(false)
        }
      }, intervalMs)
    })
  }

  /**
   * 检查定位权限状态
   */
  checkLocationPermission() {
    // #ifdef APP-PLUS
    try {
      const main = plus.android.runtimeMainActivity()
      const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
      return main.checkSelfPermission('android.permission.ACCESS_FINE_LOCATION') === PackageManager.PERMISSION_GRANTED
    } catch (e) {
      return false
    }
    // #endif
    return true
  }

  checkBackgroundLocationPermission() {
    // #ifdef APP-PLUS
    try {
      const main = plus.android.runtimeMainActivity()
      const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
      const Build = plus.android.importClass('android.os.Build')
      if (Build.VERSION.SDK_INT < 29) return true
      return main.checkSelfPermission('android.permission.ACCESS_BACKGROUND_LOCATION') === PackageManager.PERMISSION_GRANTED
    } catch (e) {
      return false
    }
    // #endif
    return true
  }

  requestNotificationPermission() {
    return new Promise((resolve) => {
      // #ifdef APP-PLUS
      try {
        const main = plus.android.runtimeMainActivity()
        const Build = plus.android.importClass('android.os.Build')
        const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
        const sdkInt = Build.VERSION.SDK_INT

        if (this.checkNotificationPermission()) {
          resolve(true)
          return
        }

        // Android 13+ 先尝试运行时弹窗；失败后回退到系统通知设置页
        if (sdkInt >= 33) {
          main.requestPermissions(['android.permission.POST_NOTIFICATIONS'], 2002)
          setTimeout(() => {
            if (main.checkSelfPermission('android.permission.POST_NOTIFICATIONS') === PackageManager.PERMISSION_GRANTED) {
              resolve(true)
              return
            }
            this.openNotificationSettings()
            try {
              uni.showToast({
                title: '请在通知设置中允许通知',
                icon: 'none',
                duration: 2600
              })
            } catch (e) { /* ignore */ }
            this._waitPermissionGranted(
              () => this.checkNotificationPermission(),
              30000,
              1000
            ).then(resolve)
          }, 2200)
          return
        }

        // Android 12 及以下无运行时通知弹窗，直接打开系统通知设置
        this.openNotificationSettings()
        try {
          uni.showToast({
            title: '请在通知设置中打开通知开关',
            icon: 'none',
            duration: 2600
          })
        } catch (e) { /* ignore */ }
        this._waitPermissionGranted(
          () => this.checkNotificationPermission(),
          30000,
          1000
        ).then(resolve)
      } catch (e) {
        console.error('请求通知权限失败:', e)
        resolve(false)
      }
      // #endif
      // #ifndef APP-PLUS
      resolve(true)
      // #endif
    })
  }

  checkNotificationPermission() {
    // #ifdef APP-PLUS
    try {
      const main = plus.android.runtimeMainActivity()
      const Build = plus.android.importClass('android.os.Build')
      const PackageManager = plus.android.importClass('android.content.pm.PackageManager')
      if (Build.VERSION.SDK_INT >= 33) {
        return main.checkSelfPermission('android.permission.POST_NOTIFICATIONS') === PackageManager.PERMISSION_GRANTED
      }
      const NotificationManagerCompat = plus.android.importClass('androidx.core.app.NotificationManagerCompat')
      const manager = NotificationManagerCompat.from(main)
      return manager.areNotificationsEnabled()
    } catch (e) {
      return false
    }
    // #endif
    return true
  }

  openNotificationSettings() {
    // #ifdef APP-PLUS
    try {
      const main = plus.android.runtimeMainActivity()
      const Intent = plus.android.importClass('android.content.Intent')
      const Settings = plus.android.importClass('android.provider.Settings')
      const Build = plus.android.importClass('android.os.Build')

      const intent = new Intent()
      if (Build.VERSION.SDK_INT >= 26) {
        intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, main.getPackageName())
      } else {
        intent.setAction('android.settings.APP_NOTIFICATION_SETTINGS')
        intent.putExtra('app_package', main.getPackageName())
        intent.putExtra('app_uid', main.getApplicationInfo().uid)
      }
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      main.startActivity(intent)
    } catch (e) {
      console.error('打开通知设置失败:', e)
      this.openAppDetailSettings()
    }
    // #endif
  }

  checkIgnoreBatteryOptimization() {
    // #ifdef APP-PLUS
    try {
      const Build = plus.android.importClass('android.os.Build')
      if (Build.VERSION.SDK_INT < 23) return true
      const Context = plus.android.importClass('android.content.Context')
      plus.android.importClass('android.os.PowerManager')
      const main = plus.android.runtimeMainActivity()
      const pm = main.getSystemService(Context.POWER_SERVICE)
      return pm.isIgnoringBatteryOptimizations(main.getPackageName())
    } catch (e) {
      return false
    }
    // #endif
    return true
  }

  getPermissionHealthReport() {
    const location = this.checkLocationPermission()
    const backgroundLocation = this.checkBackgroundLocationPermission()
    const notification = this.checkNotificationPermission()
    const battery = this.checkIgnoreBatteryOptimization()
    const state = this._readState()
    const autostart = state.autostart === true
    return {
      location,
      backgroundLocation,
      notification,
      battery,
      autostart,
      allGranted: location && backgroundLocation && notification && battery && autostart
    }
  }

  refreshGuideStatus(extraPatch = {}) {
    const health = this.getPermissionHealthReport()
    const steps = {
      location: health.location && health.backgroundLocation,
      notification: health.notification,
      battery: health.battery,
      autostart: health.autostart
    }
    const completed = steps.location && steps.notification && steps.battery && steps.autostart
    const state = this._writeState({
      ...steps,
      completed,
      ...extraPatch
    })
    return {
      steps,
      completed,
      health,
      state
    }
  }

  /**
   * 跳转到系统电池优化白名单设置
   * 请求忽略电池优化（系统弹窗）
   */
  requestIgnoreBatteryOptimization() {
    return new Promise((resolve) => {
      // #ifdef APP-PLUS
      try {
        const Build = plus.android.importClass('android.os.Build')
        if (Build.VERSION.SDK_INT < 23) {
          resolve(true)
          return
        }
        if (this.checkIgnoreBatteryOptimization()) {
          resolve(true)
          return
        }

        this.openBatteryOptimizationSettings()
        try {
          uni.showToast({
            title: '请将电池策略设为“不限制”',
            icon: 'none',
            duration: 2600
          })
        } catch (e) { /* ignore */ }

        this._waitPermissionGranted(
          () => this.checkIgnoreBatteryOptimization(),
          30000,
          1000
        ).then(resolve)
      } catch (e) {
        console.error('电池优化白名单跳转失败:', e)
        this.openAppDetailSettings()
        resolve(false)
      }
      // #endif
      // #ifndef APP-PLUS
      resolve(true)
      // #endif
    })
  }

  openBatteryOptimizationSettings() {
    // #ifdef APP-PLUS
    try {
      const main = plus.android.runtimeMainActivity()
      const Intent = plus.android.importClass('android.content.Intent')
      const Settings = plus.android.importClass('android.provider.Settings')
      const Uri = plus.android.importClass('android.net.Uri')
      const packageName = main.getPackageName()

      let opened = false
      try {
        const reqIntent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        reqIntent.setData(Uri.parse('package:' + packageName))
        reqIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        main.startActivity(reqIntent)
        opened = true
      } catch (e) {
        console.warn('打开忽略电池优化授权弹窗失败:', e)
      }

      if (!opened) {
        try {
          const listIntent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
          listIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          main.startActivity(listIntent)
          opened = true
        } catch (e) {
          console.warn('打开电池优化设置页失败:', e)
        }
      }

      if (!opened) {
        this.openAppDetailSettings()
      }
    } catch (e) {
      console.error('打开电池优化设置失败:', e)
      this.openAppDetailSettings()
    }
    // #endif
  }

  /**
   * 跳转到品牌自启动管理页面
   */
  openAutoStartSettings() {
    // #ifdef APP-PLUS
    const brand = this.detectBrand()
    const intents = BRAND_AUTOSTART_INTENTS[brand]

    if (intents && intents.length > 0) {
      for (const item of intents) {
        try {
          const Intent = plus.android.importClass('android.content.Intent')
          const ComponentName = plus.android.importClass('android.content.ComponentName')
          const intent = new Intent()
          intent.setComponent(new ComponentName(item.pkg, item.cls))
          intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          plus.android.runtimeMainActivity().startActivity(intent)
          return
        } catch (e) {
          console.log(`尝试打开 ${item.pkg} 失败，尝试下一个`)
        }
      }
    }

    // 所有品牌特定页面都失败，打开应用详情页
    this.openAppDetailSettings()
    // #endif
  }

  /**
   * 跳转到应用详情设置页（通用兜底）
   */
  openAppDetailSettings() {
    // #ifdef APP-PLUS
    try {
      const Intent = plus.android.importClass('android.content.Intent')
      const Settings = plus.android.importClass('android.provider.Settings')
      const Uri = plus.android.importClass('android.net.Uri')
      const main = plus.android.runtimeMainActivity()
      const intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
      intent.setData(Uri.parse('package:' + main.getPackageName()))
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      main.startActivity(intent)
    } catch (e) {
      console.error('打开应用详情失败:', e)
    }
    // #endif
  }

  /**
   * 获取品牌特定的手动设置指引文字
   */
  getManualGuideText(brand) {
    const guides = {
      xiaomi: '设置 → 应用设置 → 应用管理 → 找到「起初云」→ 省电策略选"无限制"，并开启"自启动"',
      redmi: '设置 → 应用设置 → 应用管理 → 找到「起初云」→ 省电策略选"无限制"，并开启"自启动"',
      huawei: '设置 → 应用和服务 → 应用启动管理 → 找到「起初云」→ 关闭"自动管理"，手动开启全部选项',
      honor: '设置 → 应用和服务 → 应用启动管理 → 找到「起初云」→ 关闭"自动管理"，手动开启全部选项',
      oppo: '设置 → 电池 → 更多电池设置 → 找到「起初云」→ 允许后台运行；设置 → 权限隐私 → 自启动管理 → 开启',
      realme: '设置 → 电池 → 更多电池设置 → 找到「起初云」→ 允许后台运行',
      vivo: '设置 → 电池 → 后台高耗电 → 允许「起初云」；i管家 → 应用管理 → 权限管理 → 自启动 → 开启',
      iqoo: '设置 → 电池 → 后台高耗电 → 允许「起初云」',
      samsung: '设置 → 电池和设备维护 → 电池 → 后台使用限制 → 将「起初云」移出限制列表',
      oneplus: '设置 → 电池 → 电池优化 → 找到「起初云」→ 选择"不优化"'
    }
    return guides[brand] || '设置 → 应用管理 → 找到「起初云」→ 允许后台运行和自启动'
  }
}

export default new PermissionGuide()
