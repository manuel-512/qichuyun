<script>
  // 普通 script 块 — 声明 globalData（uni-app 要求）
  export default {
    globalData: {
      _splashShown: false  // 登录前欢迎流程是否已走过（APP 生命周期内首次进登录页见欢迎，再次直达表单）
    }
  }
</script>

<script setup>
  import config from './config'
  import { getToken } from '@/utils/auth'
  import { useConfigStore } from '@/store'
  import { useThemeStore } from '@/store/modules/theme'
  import { useUserStore } from '@/store/modules/user'
  import { useNotificationStore } from '@/store/modules/notification'
  import { getCurrentInstance } from "vue"
  import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
  import LocationService from '@/utils/LocationServiceV2.js'
  import { getGpsPlatformPolicy, isGpsAutoStartEnabled, shouldSkipForegroundLocationUpload } from '@/utils/GpsPlatformPolicy'
  import { startUnifiedGpsTracking, stopUnifiedGpsTracking } from '@/utils/GpsTrackingAdapter'
  import TimerManager from '@/utils/TimerManager.js'
  import { getMyTodayRecord } from '@/api/attendance'
  import { getWorkTime } from '@/api/gps'
  import { uploadLocation } from './api/userLocation'
  import { registerCid, unregisterCid } from './api/push'
  import { getPendingCount, getPendingCountByType, getDashboardData } from '@/api/dashboard'
  import { hasApproveRole } from '@/constants/roles'
  import { ensureTrustedDeviceRegistered } from '@/utils/TrustedDeviceService'
  import { rememberClockLocation, warmClockLocation } from '@/utils/ClockLocationWarmup'
  import { isHarmonyRuntime } from '@/utils/platform/runtime.js'
  import HarmonyPermissionGuide from '@/utils/platform/permission/HarmonyPermissionGuide.js'
  import { getNativeNotificationModule } from '@/platform-native/notification'

  const { proxy } = getCurrentInstance()
  const appPlatform = (() => {
    try {
      return uni.getSystemInfoSync().platform || ''
    } catch (e) {
      return ''
    }
  })()
  const isIOSApp = appPlatform === 'ios'
  const isHarmonyApp = isHarmonyRuntime()
  const useNativeApprovalNotifications = isHarmonyApp || appPlatform === 'android' || appPlatform === 'ios'
  const iosStartupDiagnostics = config.diagnostics?.iosStartup || {}
  let trustedDeviceEnsureInFlight = false
  let lastTrustedDeviceEnsureAt = 0
  const runtimeScope = typeof globalThis !== 'undefined' ? globalThis : {}
  const runtimeBootstrapState = runtimeScope.__QICHU_APP_BOOTSTRAP__ || {
    launchCount: 0,
    listenersRegistered: false,
    pushInitialized: false,
    pushListenerRegistered: false,
    pushRetryCount: 0,
    pushInitTimer: null,
    servicesInitialized: false,
    serviceInitTimer: null,
    launchStartedAt: 0
  }
  runtimeScope.__QICHU_APP_BOOTSTRAP__ = runtimeBootstrapState

  function isIosDiagnosticEnabled(key) {
    return !!(isIOSApp && iosStartupDiagnostics.enabled && iosStartupDiagnostics[key])
  }

  function diagnosticLog(...args) {
    if (!isIOSApp || !iosStartupDiagnostics.enabled || !iosStartupDiagnostics.enableVerboseLogging) {
      return
    }
    console.log('[iOSStartupDiag]', ...args)
  }

  function getIosRuntimeNumber(key, fallback) {
    const raw = Number(config.iosRuntime?.[key])
    return Number.isFinite(raw) && raw >= 0 ? raw : fallback
  }

  function ensureTrustedDeviceAfterSession(reason = 'foreground') {
    if (!isIOSApp && !isHarmonyApp) return
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) return
    const now = Date.now()
    if (trustedDeviceEnsureInFlight || now - lastTrustedDeviceEnsureAt < 45000) {
      return
    }
    trustedDeviceEnsureInFlight = true
    lastTrustedDeviceEnsureAt = now
    diagnosticLog('ensure trusted device', { reason })
    ensureTrustedDeviceRegistered({ silent: true })
      .catch(error => {
        console.warn(`[trusted-device][${isHarmonyApp ? 'harmony' : 'ios'}] foreground register skipped:`, error)
      })
      .finally(() => {
        trustedDeviceEnsureInFlight = false
      })
  }

  function runForegroundRuntimeServices() {
    if (LocationService.isTracking) {
      LocationService.resumeAfterWake()
      TimerManager.addTimeout('wakeUpload', () => LocationService.uploadCachedLocations(), 5000)
    }
    const userStore = useUserStore()
    if (userStore.id && getToken()) {
      ensureTrustedDeviceAfterSession('foreground')
      syncUnreadBadgeForCurrentSession('foreground')
      uploadStoredCid()
    } else {
      clearSessionBadgeState('foreground-no-session')
    }
    uploadCurrentLocationForWeb()
    const locationBootstrapBusy = isIOSApp &&
      typeof LocationService.isIOSGpsBootstrapBusy === 'function' &&
      LocationService.isIOSGpsBootstrapBusy()
    if (shouldSkipForegroundLocationUpload() && !locationBootstrapBusy) {
      warmClockLocation({ reason: 'foreground' })
    }
    waitForUserThenCheck(3)
  }

  function scheduleForegroundRuntimeServices(forceImmediate = false) {
    if (isHarmonyApp) {
      runtimeBootstrapState.servicesInitialized = true
      runForegroundRuntimeServices()
      return
    }
    //#ifdef APP-PLUS
    if (!isIOSApp || forceImmediate) {
      runtimeBootstrapState.servicesInitialized = true
      runForegroundRuntimeServices()
      return
    }
    if (runtimeBootstrapState.serviceInitTimer) {
      return
    }
    const targetDelayMs = getIosRuntimeNumber('serviceInitDelayMs', 3500)
    const elapsedMs = Math.max(0, Date.now() - (runtimeBootstrapState.launchStartedAt || Date.now()))
    const delayMs = Math.max(0, targetDelayMs - elapsedMs)
    diagnosticLog('schedule foreground services', { delayMs })
    runtimeBootstrapState.serviceInitTimer = setTimeout(() => {
      runtimeBootstrapState.serviceInitTimer = null
      runtimeBootstrapState.servicesInitialized = true
      runForegroundRuntimeServices()
    }, delayMs)
    //#endif
  }

  function schedulePushBootstrap(delayMs = (isIOSApp ? getIosRuntimeNumber('pushInitDelayMs', 1200) : 0)) {
    //#ifdef APP-PLUS
    schedulePushBootstrapInternal(delayMs)
    //#endif
    //#ifdef APP-HARMONY
    schedulePushBootstrapInternal(delayMs)
    //#endif
  }

  function schedulePushBootstrapInternal(delayMs) {
    if (runtimeBootstrapState.pushInitTimer) {
      clearTimeout(runtimeBootstrapState.pushInitTimer)
      runtimeBootstrapState.pushInitTimer = null
    }
    runtimeBootstrapState.pushInitTimer = setTimeout(() => {
      runtimeBootstrapState.pushInitTimer = null
      initPush()
    }, delayMs)
  }

  function retryPushBootstrap(reason) {
    //#ifdef APP-PLUS
    retryPushBootstrapInternal(reason)
    //#endif
    //#ifdef APP-HARMONY
    retryPushBootstrapInternal(reason)
    //#endif
  }

  function retryPushBootstrapInternal(reason) {
    const maxRetryCount = getIosRuntimeNumber('pushMaxRetryCount', 3)
    if (runtimeBootstrapState.pushRetryCount >= maxRetryCount) {
      diagnosticLog('push bootstrap retries exhausted', { reason, retryCount: runtimeBootstrapState.pushRetryCount })
      if (isHarmonyApp) {
        HarmonyPermissionGuide.remindNotification()
      }
      return
    }
    runtimeBootstrapState.pushInitialized = false
    runtimeBootstrapState.pushRetryCount += 1
    const retryDelayMs = isIOSApp ? getIosRuntimeNumber('pushRetryDelayMs', 1500) : 600
    diagnosticLog('schedule push bootstrap retry', {
      reason,
      retryCount: runtimeBootstrapState.pushRetryCount,
      retryDelayMs
    })
    schedulePushBootstrap(retryDelayMs)
  }

  function registerPushMessageListener() {
    //#ifdef APP-PLUS
    registerPushMessageListenerInternal()
    //#endif
    //#ifdef APP-HARMONY
    registerPushMessageListenerInternal()
    //#endif
  }

  function registerPushMessageListenerInternal() {
    if (runtimeBootstrapState.pushListenerRegistered) {
      return
    }
    if (typeof uni.onPushMessage !== 'function') {
      diagnosticLog('push listener unsupported')
      return
    }
    runtimeBootstrapState.pushListenerRegistered = true
    uni.onPushMessage((res) => {
      diagnosticLog('push callback', { type: res?.type })
      console.log('[Push] 收到推送消息:', res)
      if (res.type === 'receive') {
        const data = res.data
        handlePushMessage(data)
      } else if (res.type === 'click') {
        const data = res.data
        handlePushClick(data)
      }
    })
  }

  let gpsCheckInProgress = false
  let lastPendingCount = 0
  let notificationPermissionAsked = false
  let appVisible = false
  let bannerView = null
  let bannerTimer = null
  let nativeNotificationModuleLogged = false
  const HARMONY_GPS_DECISION_STORAGE_KEY = 'harmony_gps_last_decision_v1'
  const BUSINESS_NOTIFICATION_STORAGE_KEY = 'customer_business_notification_signature_v2'
  const BUSINESS_NOTIFICATION_TYPES = [
    'customer_next_follow',
    'customer_pool_entered',
    'customer_pool_warning',
    'customer_assigned',
    'customer_overdue_follow',
    'agent_follow_todo'
  ]

  function recordHarmonyGpsDecision(stage, payload = {}) {
    if (!isHarmonyApp) return
    try {
      const debugState = typeof LocationService.getDebugState === 'function'
        ? LocationService.getDebugState()
        : {}
      uni.setStorageSync(HARMONY_GPS_DECISION_STORAGE_KEY, {
        stage,
        at: new Date().toISOString(),
        payload,
        debugState
      })
    } catch (e) {
      console.warn('[GPS][Harmony] decision record failed:', e)
    }
  }
  const BUSINESS_NOTIFICATION_PRIORITY = {
    customer_pool_entered: 1,
    customer_pool_warning: 2,
    customer_assigned: 3,
    customer_overdue_follow: 4,
    customer_next_follow: 5,
    agent_follow_todo: 6
  }
  /**
   * 轮询检查待审批数量和审批结果未读数量，显示系统通知
   */
  async function checkPendingApprovals() {
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) return
    
    try {
      const res = await getPendingCountByType()
      const data = res.data || { pending: { leave: 0, makeup: 0, dayoff: 0 }, approved: 0 }
      console.log('[审批通知] 检查结果:', JSON.stringify(data))
      
      const isApprover = hasApproveRole(userStore.roles)
      
      if (isApprover) {
        // 审批人：显示待审批通知
        const pending = data.pending || { leave: 0, makeup: 0, dayoff: 0 }
        const totalPending = (pending.leave || 0) + (pending.makeup || 0) + (pending.dayoff || 0)
        
        if (totalPending > 0) {
          showPendingNotification(totalPending)
        } else {
          hidePendingNotification()
        }
        // 审批人的已审批通知不显示在系统通知栏
        if (useNativeApprovalNotifications) {
          hideApprovalResultNotification({ businessType: 'approval_result' })
        }
      } else {
        // 被审批人：显示审批结果通知
        const approvedCount = data.approved || 0
        
        if (approvedCount > 0) {
          showApprovalResultNotif(approvedCount)
        } else {
          if (useNativeApprovalNotifications) {
            hideApprovalResultNotification({ businessType: 'approval_result' })
          }
        }
        // 被审批人的待审批通知不显示（因为没有待审批）
        hidePendingNotification()
      }
    } catch (e) {
      console.error('[审批通知] 检查失败:', e)
    }
  }

  /**
   * 自动上传精准位置供Web端使用
   * App打开时自动获取原生GPS并上传到服务器
   */
  let lastUploadTime = 0
  const UPLOAD_INTERVAL = 60000 // 60秒内不重复上传

  async function uploadCurrentLocationForWeb() {
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) return
    if (shouldSkipForegroundLocationUpload()) {
      console.log('[位置上传] iOS 稳定模式下跳过前台单次定位上传')
      return
    }
    if (isIOSApp && typeof LocationService.isIOSGpsBootstrapBusy === 'function' && LocationService.isIOSGpsBootstrapBusy()) {
      console.warn('[位置上传] iOS GPS 正在启动，跳过本轮前台定位上传')
      return
    }

    // 60秒内不重复上传
    const now = Date.now()
    if (now - lastUploadTime < UPLOAD_INTERVAL) {
      console.log('[位置上传] 60秒内已上传，跳过')
      return
    }

    try {
      // 获取原生GPS位置（精度10-50米）
      const location = await LocationService.getCurrentLocation()
      rememberClockLocation(location, 'foreground-upload')
      console.log('[位置上传] 获取到位置:', location.latitude, location.longitude, '精度:', location.accuracy)

      // 上传到服务器
      await uploadLocation({
        latitude: location.latitude,
        longitude: location.longitude,
        accuracy: location.accuracy || 0
      })

      lastUploadTime = now
      console.log('[位置上传] 成功上传到服务器')
    } catch (e) {
      const message = String(e?.errMsg || e?.message || e || '')
      if (/PGLocation Code=2|不能获取到位置|getLocation:fail/i.test(message)) {
        console.warn('[位置上传] 当前暂无可用坐标，等待 GPS 首次定位完成后再上传')
        return
      }
      console.error('[位置上传] 失败:', e.message || e)
    }
  }

  function isBusinessNotificationType(type) {
    return BUSINESS_NOTIFICATION_TYPES.includes(type)
  }

  function isUnreadMessage(item) {
    const isRead = item?.isRead
    if (isRead === undefined || isRead === null) return true
    if (isRead === false) return true
    if (typeof isRead === 'number') return isRead === 0
    if (typeof isRead === 'string') return isRead === '0' || isRead.toLowerCase() === 'false'
    return false
  }

  function getBusinessGroupUnreadCount(group) {
    const explicit = Number(group?.unreadCount)
    if (Number.isFinite(explicit) && explicit > 0) return Math.floor(explicit)
    const items = Array.isArray(group?.items) ? group.items : []
    return items.filter(isUnreadMessage).length
  }

  function normalizeNotificationCount(count) {
    const value = Math.floor(Number(count) || 0)
    return Math.max(0, value)
  }

  function formatNotificationCount(count) {
    const value = normalizeNotificationCount(count)
    return value > 99 ? '99+' : String(value)
  }

  function capNativeNotificationCount(count) {
    return Math.min(99, normalizeNotificationCount(count))
  }

  function getTodoUnreadTotal(todoList) {
    return (Array.isArray(todoList) ? todoList : [])
      .reduce((sum, group) => {
        const explicit = Number(group?.unreadCount)
        if (Number.isFinite(explicit)) {
          return sum + normalizeNotificationCount(explicit)
        }
        const items = Array.isArray(group?.items) ? group.items : []
        return sum + items.filter(isUnreadMessage).length
      }, 0)
  }

  function setAppIconBadgeNumber(count, reason = 'sync') {
    if (!isIOSApp) return
    const badgeCount = capNativeNotificationCount(count)
    try {
      callNativeNotification('setAppBadgeNumber', [badgeCount], { success: false, message: 'not supported' })
      diagnosticLog('sync app badge', { reason, badgeCount })
    } catch (e) {
      console.warn('[iOSBadge] set badge failed:', e.message || e)
    }
  }

  function syncUnreadBadgeFromCount(count, reason = 'sync') {
    if (!isIOSApp) return
    setAppIconBadgeNumber(count, reason)
  }

  async function syncUnreadBadgeForCurrentSession(reason = 'sync') {
    if (!isIOSApp) return 0
    const userStore = useUserStore()
    const notificationStore = useNotificationStore()
    if (!userStore.id || !getToken()) {
      clearSessionBadgeState(reason + '-missing-session')
      return 0
    }
    const total = await notificationStore.fetchUnreadCount()
    setAppIconBadgeNumber(total, reason)
    return total
  }

  function clearSessionBadgeState(reason = 'clear') {
    const notificationStore = useNotificationStore()
    if (typeof notificationStore.resetUnreadCount === 'function') {
      notificationStore.resetUnreadCount()
    } else {
      notificationStore.setUnreadCount(0)
    }
    if (!isIOSApp) return
    try {
      hideAllNotifications()
    } catch (e) {
      console.warn('[iOSBadge] clear notifications failed:', e.message || e)
    }
    setAppIconBadgeNumber(0, reason)
  }

  function getLatestBusinessItem(group) {
    const items = Array.isArray(group?.items) ? group.items : []
    const unreadItems = items.filter(isUnreadMessage)
    const source = unreadItems.length > 0 ? unreadItems : items
    if (source.length === 0) return group
    return source.slice().sort((a, b) => {
      const ta = String(a?.time || '')
      const tb = String(b?.time || '')
      return tb.localeCompare(ta)
    })[0]
  }

  function buildBusinessNotificationCandidate(todoList) {
    const groups = (Array.isArray(todoList) ? todoList : [])
      .filter(item => isBusinessNotificationType(item?.type))
      .map(group => ({
        group,
        unreadCount: getBusinessGroupUnreadCount(group),
        latest: getLatestBusinessItem(group)
      }))
      .filter(item => item.unreadCount > 0)

    if (groups.length === 0) return null

    const totalCount = groups.reduce((sum, item) => sum + item.unreadCount, 0)
    groups.sort((a, b) => {
      const pa = BUSINESS_NOTIFICATION_PRIORITY[a.group.type] || 99
      const pb = BUSINESS_NOTIFICATION_PRIORITY[b.group.type] || 99
      if (pa !== pb) return pa - pb
      return String(b.latest?.time || '').localeCompare(String(a.latest?.time || ''))
    })

    const primary = groups[0]
    const type = primary.group.type
    const latest = primary.latest || primary.group
    const businessId = latest.customerId || latest.businessId || latest.id || primary.group.customerId || primary.group.businessId || primary.group.id || 0
    const baseTitle = primary.group.title || latest.title || '客户业务提醒'
    const detail = latest.detail || latest.content || primary.group.detail || primary.group.content || ''
    const displayCount = formatNotificationCount(totalCount)
    const title = totalCount > 1 ? `客户业务提醒（${displayCount}条）` : baseTitle
    const content = totalCount > 1
      ? `${baseTitle}，还有${displayCount}条客户事项待处理`
      : (detail || '您有客户业务待处理，请及时查看')
    const signature = groups.map(item => {
      const latestItem = item.latest || item.group
      const id = latestItem.todoId || latestItem.customerId || latestItem.businessId || latestItem.id || ''
      return [item.group.type, item.unreadCount, id, latestItem.time || ''].join(':')
    }).join('|')

    return {
      businessType: type,
      businessId,
      customerId: businessId,
      title,
      content,
      count: totalCount,
      nativeCount: capNativeNotificationCount(totalCount),
      displayCount,
      signature
    }
  }

  async function checkBusinessNotifications() {
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) {
      clearSessionBadgeState('business-no-session')
      return
    }

    try {
      const res = await getDashboardData()
      const todoList = res?.data?.todoList || []
      const unreadTotal = getTodoUnreadTotal(todoList)
      useNotificationStore().setUnreadCount(unreadTotal)
      syncUnreadBadgeFromCount(unreadTotal, 'business-dashboard')
      const candidate = buildBusinessNotificationCandidate(todoList)
      if (candidate) {
        candidate.badgeCount = capNativeNotificationCount(unreadTotal)
      }
      const lastSignature = uni.getStorageSync(BUSINESS_NOTIFICATION_STORAGE_KEY) || ''

      if (!candidate) {
        if (lastSignature) {
          hideCustomerBusinessNotification()
          uni.removeStorageSync(BUSINESS_NOTIFICATION_STORAGE_KEY)
        }
        return
      }

      if (candidate.signature === lastSignature) {
        return
      }

      const shown = showCustomerBusinessNotification(candidate)
      if (shown) {
        uni.setStorageSync(BUSINESS_NOTIFICATION_STORAGE_KEY, candidate.signature)
      } else {
        console.warn('[业务通知] 客户业务通知未显示，暂不记录签名，等待下次重试')
      }
    } catch (e) {
      console.error('[业务通知] 检查失败:', e)
    }
  }

  function showCustomerBusinessNotification(candidate) {
    if (!useNativeApprovalNotifications) return false
    if (!ensureNotificationPermission()) return false
    try {
      showBusinessNotification({
        businessType: candidate.businessType,
        businessId: candidate.businessId,
        customerId: candidate.customerId,
        title: candidate.title,
        content: candidate.content,
        count: candidate.badgeCount ?? candidate.nativeCount,
        rawCount: candidate.count,
        displayCount: candidate.displayCount
      })
      console.log('[业务通知] 客户业务通知显示, type=' + candidate.businessType + ', count=' + candidate.displayCount)
      return true
    } catch (e) {
      console.error('[业务通知] 显示客户业务通知失败:', e.message || e)
      return false
    }
  }

  function hideCustomerBusinessNotification() {
    if (!useNativeApprovalNotifications) return
    try {
      hideBusinessNotification({ businessType: 'customer_business' })
      console.log('[业务通知] 客户业务通知已隐藏')
    } catch (e) {
      console.error('[业务通知] 隐藏客户业务通知失败:', e.message || e)
    }
  }

  /**
   * 检查并请求通知权限
   */
  function ensureNotificationPermission() {
    if (!useNativeApprovalNotifications) {
      return false
    }
    if (isIOSApp) {
      if (typeof LocationService.isIOSGpsBootstrapBusy === 'function' && LocationService.isIOSGpsBootstrapBusy()) {
        console.warn('[审批通知] iOS GPS 正在启动，延后通知权限申请')
        return false
      }
      if (!notificationPermissionAsked) {
        notificationPermissionAsked = true
        console.warn('[审批通知] iOS 请求通知权限')
        try {
          requestNotificationPermission()
        } catch (e) {
          console.error('[审批通知] iOS 请求通知权限失败:', e.message || e)
          return false
        }
      }
      return true
    }
    if (!checkNotificationPermission()) {
      if (!notificationPermissionAsked) {
        notificationPermissionAsked = true
        console.warn('[审批通知] 通知权限未开启，请求授权')
        try {
          requestNotificationPermission()
        } catch (e) {
          console.error('[审批通知] 请求通知权限失败:', e.message || e)
          return false
        }
      } else {
        console.warn('[审批通知] 通知权限未开启，已请求过，不再打扰')
      }
      return false
    }
    return true
  }

  function callNativeNotification(method, args = [], fallback) {
    const mod = useNativeApprovalNotifications ? getNativeNotificationModule() : null
    if (mod && !nativeNotificationModuleLogged) {
      nativeNotificationModuleLogged = true
      try {
        const version = typeof mod.getPluginVersion === 'function' ? mod.getPluginVersion() : 'unknown'
        console.log('[审批通知] 原生通知模块已加载, version=' + version)
      } catch (e) {
        console.warn('[审批通知] 原生通知模块已加载，版本读取失败:', e.message || e)
      }
    }
    const fn = mod && mod[method]
    if (typeof fn !== 'function') {
      if (fallback !== undefined) return fallback
      throw new Error(`原生通知能力不可用: ${method}`)
    }
    return fn(...args)
  }

  function showPendingApprovalNotification(options) {
    return callNativeNotification('showPendingApprovalNotification', [options])
  }

  function hidePendingApprovalNotification(options) {
    return callNativeNotification('hidePendingApprovalNotification', [options], { success: false, message: 'not supported' })
  }

  function showApprovalResultNotification(options) {
    return callNativeNotification('showApprovalResultNotification', [options])
  }

  function hideApprovalResultNotification(options) {
    return callNativeNotification('hideApprovalResultNotification', [options], { success: false, message: 'not supported' })
  }

  function hideAllNotifications() {
    return callNativeNotification('hideAllNotifications', [], { success: false, message: 'not supported' })
  }

  function showBusinessNotification(options) {
    return callNativeNotification('showBusinessNotification', [options])
  }

  function hideBusinessNotification(options) {
    return callNativeNotification('hideBusinessNotification', [options], { success: false, message: 'not supported' })
  }

  function checkNotificationPermission() {
    return !!callNativeNotification('checkNotificationPermission', [], false)
  }

  function requestNotificationPermission() {
    return callNativeNotification('requestNotificationPermission')
  }

  let harmonyNotificationUnsupportedLogged = false

  function setHarmonyBadgeNumber(count) {
    if (!isHarmonyApp || typeof uni.setAppBadgeNumber !== 'function') return
    try {
      uni.setAppBadgeNumber(Math.max(0, Number(count) || 0))
    } catch (e) {
      console.warn('[审批通知][Harmony] 设置角标失败:', e.message || e)
    }
  }

  function showHarmonyApprovalNotification(type, count) {
    if (!isHarmonyApp) return false
    if (typeof uni.createPushMessage !== 'function') {
      if (!harmonyNotificationUnsupportedLogged) {
        harmonyNotificationUnsupportedLogged = true
        console.warn('[审批通知][Harmony] createPushMessage 不可用，已降级为应用内提醒')
      }
      return false
    }
    const isPending = type === 'pending'
    const safeCount = Math.max(1, Number(count) || 1)
    const title = isPending ? '待审批提醒' : '审批结果提醒'
    const content = isPending
      ? `您有${safeCount}条待审批申请，请及时处理`
      : `您有${safeCount}条审批结果未读`
    try {
      uni.createPushMessage({
        title,
        content,
        payload: {
          type: isPending ? 'pending_approval' : 'approval_result',
          businessType: type,
          count: safeCount
        },
        success() {
          console.log('[审批通知][Harmony] 本地通知已创建, type=' + type + ', count=' + safeCount)
        },
        fail(error) {
          console.warn('[审批通知][Harmony] 本地通知创建失败:', error?.errMsg || error)
        }
      })
      setHarmonyBadgeNumber(safeCount)
      return true
    } catch (e) {
      console.warn('[审批通知][Harmony] 本地通知异常:', e.message || e)
      return false
    }
  }

  function clearHarmonyApprovalNotification() {
    if (!isHarmonyApp) return
    setHarmonyBadgeNumber(0)
  }

  function initInAppBanner() {
    // #ifdef APP-PLUS
    if (isIosDiagnosticEnabled('disableInAppBanner')) return
    if (bannerView) return
    const sys = uni.getSystemInfoSync()
    const width = Math.max(0, (sys.windowWidth || 0) - 24)
    const height = 64
    const top = (sys.statusBarHeight || 0) + 8
    bannerView = new plus.nativeObj.View('approval-banner', {
      top: top + 'px',
      left: '12px',
      width: width + 'px',
      height: height + 'px',
      backgroundColor: 'transparent'
    })
    bannerView.addEventListener('click', () => handleInAppBannerClick())
    bannerView.hide()
    // #endif
  }

  function renderBanner(text) {
    // #ifdef APP-PLUS
    if (!bannerView) return
    const sys = uni.getSystemInfoSync()
    const width = Math.max(0, (sys.windowWidth || 0) - 24)
    const height = 64
    bannerView.clear()
    bannerView.drawRect(
      { color: 'rgba(255,255,255,0.96)', radius: '16px' },
      { left: '0px', top: '0px', width: width + 'px', height: height + 'px' }
    )
    bannerView.drawText(
      text,
      { left: '16px', top: '14px', width: (width - 32) + 'px', height: '36px' },
      { size: '16px', color: '#2D2438', align: 'left', verticalAlign: 'middle', weight: 'bold' }
    )
    bannerView.show()
    // #endif
  }

  function getBannerText(type, count) {
    if (type === 'pending') return `您有 ${count} 条待审批`
    return `您有 ${count} 条审批结果待查看`
  }

  function showInAppBanner(type, count) {
    if (isIOSApp) {
      diagnosticLog('skip iOS in-app banner', { type, count })
      return
    }
    if (isIosDiagnosticEnabled('disableInAppBanner')) {
      diagnosticLog('skip banner', { type, count })
      return
    }
    if (!appVisible) return
    initInAppBanner()
    // #ifdef APP-PLUS
    const currentWebview = plus.webview.currentWebview()
    if (currentWebview) {
      currentWebview.append(bannerView)
    }
    // #endif
    renderBanner(getBannerText(type, count))
    if (bannerTimer) {
      clearTimeout(bannerTimer)
    }
    bannerTimer = setTimeout(() => {
      hideInAppBanner()
    }, 5000)
  }

  function hideInAppBanner() {
    if (bannerTimer) {
      clearTimeout(bannerTimer)
      bannerTimer = null
    }
    if (bannerView) {
      bannerView.hide()
    }
  }

  function handleInAppBannerClick() {
    hideInAppBanner()
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) return
    uni.switchTab({ url: '/pages/messages/index' })
  }

  /**
   * 显示待审批通知（审批人）
   */
  function showPendingNotification(totalCount) {
    showInAppBanner('pending', totalCount)
    if (!useNativeApprovalNotifications) return
    if (!ensureNotificationPermission()) return
    try {
      showPendingApprovalNotification({
        businessType: 'pending',
        employeeName: '员工',
        count: totalCount
      })
      console.log('[审批通知] 待审批通知显示, count=' + totalCount)
    } catch (e) {
      console.error('[审批通知] 显示待审批通知失败:', e.message || e)
    }
  }

  /**
   * 隐藏待审批通知
   */
  function hidePendingNotification() {
    clearHarmonyApprovalNotification()
    if (!useNativeApprovalNotifications) return
    try {
      hidePendingApprovalNotification({ businessType: 'pending' })
      console.log('[审批通知] 待审批通知已隐藏')
    } catch (e) {
      console.error('[审批通知] 隐藏待审批通知失败:', e.message || e)
    }
  }

  /**
   * 显示审批结果通知（被审批人）
   */
  function showApprovalResultNotif(count) {
    showInAppBanner('approval_result', count)
    if (!useNativeApprovalNotifications) return
    if (!ensureNotificationPermission()) return
    try {
      showApprovalResultNotification({
        businessType: 'approval_result',
        result: 'approved',
        approverName: '审批人',
        count: count
      })
      console.log('[审批通知] 审批结果通知显示, count=' + count)
    } catch (e) {
      console.error('[审批通知] 显示审批结果通知失败:', e.message || e)
    }
  }

  /**
   * 隐藏所有通知
   */
  function hideAllPendingNotifications() {
    clearHarmonyApprovalNotification()
    if (!useNativeApprovalNotifications) return
    try {
      hideAllNotifications()
      console.log('[审批通知] 已隐藏所有通知')
    } catch (e) {
      console.error('[审批通知] 隐藏所有通知失败:', e.message || e)
    }
  }

  /**
   * 隐藏指定类型的通知
   */
  function hideNotification(businessType) {
    clearHarmonyApprovalNotification()
    if (!useNativeApprovalNotifications) return
    try {
      hidePendingApprovalNotification({ businessType: businessType })
      console.log('[审批通知] 隐藏通知, type=' + businessType)
    } catch (e) {
      console.error('[审批通知] 隐藏通知失败:', e.message || e)
    }
  }

  /**
   * 启动待审批轮询（每60秒检查一次）
   */
  function startPendingCountPolling() {
    if (isIOSApp) {
      if (typeof LocationService.isIOSGpsBootstrapBusy === 'function' && LocationService.isIOSGpsBootstrapBusy()) {
        console.warn('[审批通知] iOS 启动阶段暂缓待审批轮询')
        TimerManager.remove('pendingCount')
        TimerManager.addTimeout('pendingCountBootstrap', startPendingCountPolling, 4000)
        return
      }
    }
    TimerManager.remove('pendingCount')
    checkPendingApprovals()
    TimerManager.add('pendingCount', checkPendingApprovals, 60000)
    console.log('[审批通知] 轮询已启动，每60秒检查一次')
  }

  function startBusinessNotificationPolling() {
    TimerManager.remove('businessNotification')
    checkBusinessNotifications()
    TimerManager.add('businessNotification', checkBusinessNotifications, 120000)
    console.log('[业务通知] 客户业务通知轮询已启动，每120秒检查一次')
  }

  function parseTimeToMinutes(timeStr, fallback = 0) {
    if (!timeStr) return fallback
    const parts = String(timeStr).split(':')
    const h = Number.parseInt(parts[0], 10)
    const m = Number.parseInt(parts[1] || '0', 10)
    if (Number.isNaN(h) || Number.isNaN(m)) return fallback
    return h * 60 + m
  }

  function resolveOffSegments(records) {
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
      return slotRecords.some(isOffRecord) && !slotRecords.some(r => !isOffRecord(r))
    }

    const clockInRecords = records.filter(r => Number(r?.clockType) === 1)
    const morningRecords = clockInRecords.filter(r => Number(r?.isHalfDay) !== 1)
    const clockOutRecords = records.filter(r => Number(r?.clockType) === 2)

    const morningOff = hasOffOnlyRecord(morningRecords)

    const hasValidClockInRecord = clockInRecords.some(r => !isOffRecord(r))
    const hasValidClockOutRecord = clockOutRecords.some(r => !isOffRecord(r))
    const afternoonOff = hasOffOnlyRecord(clockOutRecords)
    const allowAfternoon = hasValidClockInRecord && !hasValidClockOutRecord && !afternoonOff

    return { allowMorning: hasValidClockInRecord && !morningOff, allowAfternoon, hasRecords: true }
  }

  function resolveAfternoonCheckinEnd(timeData) {
    return timeData?.pmCheckinLatest || timeData?.pm_checkin_latest || '14:00'
  }

  function scheduleNextGpsCheck(workStart, morningEnd, afternoonStart, workEnd, afternoonCheckinEnd = '') {
    TimerManager.remove('gpsSchedule')
    const now = new Date()
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
    const boundaryMinutes = [
      parseTimeToMinutes(workStart, parseTimeToMinutes(LocationService.workStartTime, 0)),
      parseTimeToMinutes(morningEnd, parseTimeToMinutes(LocationService.morningEndTime, 0)),
      parseTimeToMinutes(afternoonStart, parseTimeToMinutes(LocationService.afternoonStartTime, 0)),
      parseTimeToMinutes(afternoonCheckinEnd, 14 * 60),
      parseTimeToMinutes(workEnd, parseTimeToMinutes(LocationService.workEndTime, 0))
    ]
    const boundaries = boundaryMinutes
      .map(min => new Date(today.getTime() + min * 60000))
      .sort((a, b) => a - b)
    const next = boundaries.find(d => d.getTime() > now.getTime())
    if (!next) {
      const tomorrow = new Date(today.getTime() + 24 * 60 * 60 * 1000)
      const first = parseTimeToMinutes(workStart, parseTimeToMinutes(LocationService.workStartTime, 0))
      const delay = tomorrow.getTime() + first * 60000 - now.getTime()
      if (delay > 0) {
        TimerManager.addTimeout('gpsSchedule', checkAndStartGpsTracking, delay)
      }
      return
    }
    const delay = Math.max(1000, next.getTime() - now.getTime() + 500)
    TimerManager.addTimeout('gpsSchedule', checkAndStartGpsTracking, delay)
  }

  function scheduleGpsStartRetry(reason = '', delayMs = 15000) {
    TimerManager.remove('gpsStartRetry')
    TimerManager.addTimeout('gpsStartRetry', checkAndStartGpsTracking, delayMs)
    console.warn(`[GPS] Tracking will retry in ${delayMs}ms: ${reason || 'unknown reason'}`)
  }

  onLaunch(() => {
    runtimeBootstrapState.launchCount += 1
    runtimeBootstrapState.launchStartedAt = Date.now()
    runtimeBootstrapState.servicesInitialized = false
    if (runtimeBootstrapState.serviceInitTimer) {
      clearTimeout(runtimeBootstrapState.serviceInitTimer)
      runtimeBootstrapState.serviceInitTimer = null
    }
    diagnosticLog('launch', { launchCount: runtimeBootstrapState.launchCount, platform: appPlatform })
    // 初始化 uni-push 推送（仅 APP 端）
    schedulePushBootstrap()
    registerRuntimeListeners()
    initApp()
    remindHarmonyNotificationPermission()
  })

  function remindHarmonyNotificationPermission() {
    if (!isHarmonyApp || !getToken()) return
    setTimeout(() => {
      HarmonyPermissionGuide.remindNotification()
    }, 1200)
  }

  /**
   * 初始化 uni-push 推送（仅 APP 端生效）
   */
  function initPush() {
    //#ifdef APP-PLUS
    initPushInternal()
    //#endif
    //#ifdef APP-HARMONY
    initPushInternal()
    //#endif
  }

  function initPushInternal() {
    if (isIosDiagnosticEnabled('disablePushBootstrap')) {
      diagnosticLog('skip push bootstrap')
      return
    }
    registerPushMessageListener()
    if (typeof uni.getPushClientId !== 'function') {
      diagnosticLog('push cid unsupported')
      if (isHarmonyApp) {
        HarmonyPermissionGuide.remindNotification()
      }
      return
    }
    if (iosStartupDiagnostics.guardBootstrapRegistration !== false && runtimeBootstrapState.pushInitialized) {
      diagnosticLog('skip duplicate push bootstrap')
      return
    }
    runtimeBootstrapState.pushInitialized = true
    // 获取推送客户端标识CID
    uni.getPushClientId({
      success: (res) => {
        const cid = `${res?.cid || ''}`.trim()
        if (!cid) {
          console.warn('[Push] 获取CID为空，稍后重试')
          retryPushBootstrap('empty-cid')
          return
        }
        runtimeBootstrapState.pushRetryCount = 0
        console.log('[Push] 获取到CID:', cid)
        // 保存CID，待登录后上传到服务器
        uni.setStorageSync('push_cid', cid)
        // 如果已登录，立即上传
        if (getToken()) {
          uploadPushCid(cid)
        }
      },
      fail: (err) => {
        console.error('[Push] 获取CID失败:', err)
        if (isHarmonyApp) {
          HarmonyPermissionGuide.remindNotification()
        }
        retryPushBootstrap(err?.errMsg || 'getPushClientId-failed')
      }
    })
  }

  function registerRuntimeListeners() {
    if (iosStartupDiagnostics.guardBootstrapRegistration !== false && runtimeBootstrapState.listenersRegistered) {
      diagnosticLog('skip duplicate runtime listeners')
      return
    }
    runtimeBootstrapState.listenersRegistered = true

    uni.$on('userLoggedOut', () => {
      try {
        LocationService.stopTracking()
        TimerManager.remove('gpsSchedule')
        TimerManager.remove('pendingCount')
        TimerManager.remove('businessNotification')
        hideCustomerBusinessNotification()
        clearSessionBadgeState('logout')
        notificationPermissionAsked = false
        uni.removeStorageSync(BUSINESS_NOTIFICATION_STORAGE_KEY)
        unbindPushCid()
      } catch (e) {
        console.warn('[GPS] 登出停止追踪', e)
      }
    })
    uni.$on('sessionReadyForGps', () => {
      remindHarmonyNotificationPermission()
      if (isIOSApp || isHarmonyApp) {
        ensureTrustedDeviceAfterSession('sessionReadyForGps')
        scheduleForegroundRuntimeServices()
      } else {
        setTimeout(() => {
          checkAndStartGpsTracking()
        }, 250)
      }
    })
    uni.$on('userLoginSuccess', () => {
      if (isIOSApp || isHarmonyApp) {
        ensureTrustedDeviceAfterSession('userLoginSuccess')
        scheduleForegroundRuntimeServices()
      } else {
        uploadStoredCid()
      }
      startPendingCountPolling()
      startBusinessNotificationPolling()
    })
    uni.$on('refreshApprovalNotification', () => {
      checkPendingApprovals()
    })
    uni.$on('refreshBusinessNotification', () => {
      checkBusinessNotifications()
    })
    uni.$on('notificationUnreadChanged', (count) => {
      syncUnreadBadgeFromCount(count, 'store-event')
    })
    uni.$on('harmonyGpsEnsureTracking', () => {
      if (!isHarmonyApp) return
      recordHarmonyGpsDecision('event:ensureTracking')
      checkAndStartGpsTracking()
    })
  }

  /**
   * 处理收到的推送消息（在线时）
   */
  function handlePushMessage(data) {
    console.log('[Push] 处理推送消息:', data)
    // 可以更新消息角标或本地存储
  }

  /**
   * 处理用户点击通知栏
   */
  function handlePushClick(data) {
    console.log('[Push] 用户点击推送:', data)
    // 根据 payload 跳转页面
    if (data.payload) {
      try {
        const payload = typeof data.payload === 'string' ? JSON.parse(data.payload) : data.payload
        if (payload.type === 'approval') {
          // 跳转审批详情
          uni.navigateTo({
            url: `/pages/approval/detail?id=${payload.id}&type=${payload.businessType}`
          })
        } else if (payload.type === 'customer') {
          const customerId = payload.customerId || payload.businessId || payload.id
          if (customerId) {
            uni.navigateTo({
              url: `/pages/customer/detail?id=${customerId}`
            })
          } else {
            uni.switchTab({
              url: '/pages/messages/index'
            })
          }
        } else if (payload.type === 'attendance_risk') {
          uni.switchTab({
            url: '/pages/messages/index'
          })
        } else if (payload.type === 'message') {
          // 跳转消息中心
          uni.switchTab({
            url: '/pages/messages/index'
          })
        }
      } catch (e) {
        console.warn('[Push] 解析payload失败:', e)
      }
    }
  }

  /**
   * 上传推送CID到服务器
   */
  async function uploadPushCid(cid) {
    if (!cid) return
    try {
      await registerCid({ cid, platform: isHarmonyApp ? 'harmony' : isIOSApp ? 'ios' : 'android' })
      console.log('[Push] CID上传成功')
    } catch (e) {
      console.error('[Push] CID上传失败:', e)
    }
  }

  /**
   * 上传本地存储的CID
   */
  function uploadStoredCid() {
    const cid = uni.getStorageSync('push_cid')
    if (cid && getToken()) {
      uploadPushCid(cid)
    }
  }

  /**
   * 解绑推送CID
   */
  async function unbindPushCid() {
    try {
      await unregisterCid()
      console.log('[Push] CID解绑成功')
      uni.removeStorageSync('push_cid')
    } catch (e) {
      console.error('[Push] CID解绑失败:', e)
    }
  }

  onShow(() => {
    diagnosticLog('show', { isTracking: LocationService.isTracking, hasBannerView: !!bannerView })
    appVisible = true
    //#ifdef APP-PLUS
    schedulePushBootstrapIfMissing()
    //#endif
    //#ifdef APP-HARMONY
    schedulePushBootstrapIfMissing()
    //#endif
    scheduleForegroundRuntimeServices()
    const userStore = useUserStore()
    if (userStore.id && getToken() && !LocationService.isTracking) {
      TimerManager.addTimeout('gpsShowCheck', checkAndStartGpsTracking, 1200)
    }
  })

  function schedulePushBootstrapIfMissing() {
    if (!isIosDiagnosticEnabled('disablePushBootstrap')) {
      const cachedCid = `${uni.getStorageSync('push_cid') || ''}`.trim()
      if (!cachedCid && !runtimeBootstrapState.pushInitialized) {
        diagnosticLog('onShow schedule push bootstrap due to missing cid')
        schedulePushBootstrap(isIOSApp ? 800 : 200)
      }
    }
  }

  onHide(() => {
    diagnosticLog('hide', { isTracking: LocationService.isTracking, hasBannerView: !!bannerView })
    appVisible = false
    hideInAppBanner()
    // APP进入后台，GPS追踪+保活机制继续运行
    console.log('APP进入后台, GPS追踪状态:', LocationService.isTracking)
  })

  function initApp() {
    useConfigStore().setConfig(config)
    useThemeStore().init()
    //#ifdef H5
    checkLogin()
    //#endif

    waitForUserThenCheck(5)
  }

  function checkLogin() {
    if (!getToken()) {
      proxy.$tab.reLaunch('/pages/login')
    }
  }

  /**
   * 等待用户登录数据就绪后执行GPS检查
   * @param {number} maxRetries 最大重试次数
   */
  function waitForUserThenCheck(maxRetries) {
    let retryCount = 0
    const tryCheck = () => {
      const userStore = useUserStore()
      if (userStore.id && getToken()) {
        console.log('[GPS启动] 用户已登录 id=' + userStore.id + '，开始检查打卡状态')
        ensureTrustedDeviceAfterSession('waitForUserThenCheck')
        if ((isIOSApp || isHarmonyApp) && !runtimeBootstrapState.servicesInitialized) {
          console.log('[GPS启动] APP 前台服务尚未稳定，延后GPS检查')
          scheduleForegroundRuntimeServices()
        } else {
          checkAndStartGpsTracking()
          startPendingCountPolling()
          startBusinessNotificationPolling()
        }
        // 获取消息未读数，用于TabBar红点显示
        syncUnreadBadgeForCurrentSession('waitForUserThenCheck')
      } else if (retryCount < maxRetries) {
        retryCount++
        console.log('[GPS启动] 等待用户登录... 重试' + retryCount + '/' + maxRetries)
        setTimeout(tryCheck, 1000)
      } else {
        console.warn('[GPS启动] 用户未登录，放弃GPS检查')
      }
    }
    setTimeout(tryCheck, isIOSApp ? 1600 : 800)
  }

  /**
   * Core: check attendance and decide GPS tracking.
   * Logic: track only within allowed work segments (respect day-off/leave).
   */
  async function checkAndStartGpsTracking() {
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) {
      recordHarmonyGpsDecision('skip-missing-session', { hasUserId: !!userStore.id, hasToken: !!getToken() })
      return
    }
    if (gpsCheckInProgress) {
      setTimeout(() => checkAndStartGpsTracking(), 700)
      return
    }
    gpsCheckInProgress = true

    try {
      const uid = String(userStore.id)
      if (
        LocationService.isTracking &&
        LocationService.trackingEmployeeId &&
        LocationService.trackingEmployeeId !== uid
      ) {
        console.warn('[GPS] Account mismatch; stopping current tracking.')
        stopUnifiedGpsTracking()
      }

      const timeRes = await getWorkTime()
      const timeData = timeRes?.data || timeRes || {}
      const workStartTime = timeData.workStart || LocationService.workStartTime
      const workEndTime = timeData.workEnd || LocationService.workEndTime
      const morningEnd = timeData.morningEnd || LocationService.morningEndTime
      const afternoonStart = timeData.afternoonStart || LocationService.afternoonStartTime
      const afternoonCheckinEnd = resolveAfternoonCheckinEnd(timeData)

      const recordRes = await getMyTodayRecord()
      const records = recordRes.data || recordRes.rows || []
      const { allowMorning, allowAfternoon, hasRecords } = resolveOffSegments(records)
      LocationService.setWorkingHours(
        workStartTime,
        workEndTime,
        allowMorning,
        allowAfternoon,
        morningEnd,
        afternoonStart,
        afternoonCheckinEnd
      )
      if (!hasRecords) {
        if (LocationService.isTracking) {
          LocationService.stopTracking()
        }
        console.log('[GPS] No attendance record today; tracking disabled')
        recordHarmonyGpsDecision('skip-no-attendance-record', { userId: uid, recordCount: records.length })
        scheduleNextGpsCheck(workStartTime, morningEnd, afternoonStart, workEndTime, afternoonCheckinEnd)
        return
      }

      const now = new Date()
      const nowMinutes = now.getHours() * 60 + now.getMinutes()
      const startMinutes = parseTimeToMinutes(workStartTime, parseTimeToMinutes(LocationService.workStartTime, 0))
      const morningEndMinutes = parseTimeToMinutes(morningEnd, parseTimeToMinutes(LocationService.morningEndTime, 0))
      const afternoonStartMinutes = parseTimeToMinutes(afternoonStart, parseTimeToMinutes(LocationService.afternoonStartTime, 0))
      const endMinutes = parseTimeToMinutes(workEndTime, parseTimeToMinutes(LocationService.workEndTime, 0))
      const inMorningWindow = allowMorning &&
        nowMinutes >= startMinutes &&
        nowMinutes <= morningEndMinutes
      const inAfternoonWindow = allowAfternoon &&
        nowMinutes >= afternoonStartMinutes &&
        nowMinutes <= endMinutes
      const shouldTrackNow = inMorningWindow || inAfternoonWindow
      const trackMode = records.some(r => Number(r.isFieldWork) === 1) ? 2 : 1
      const gpsPolicy = getGpsPlatformPolicy()
      recordHarmonyGpsDecision('check', {
        userId: uid,
        hasRecords,
        recordCount: records.length,
        allowMorning,
        allowAfternoon,
        nowMinutes,
        startMinutes,
        morningEndMinutes,
        afternoonStartMinutes,
        endMinutes,
        inMorningWindow,
        inAfternoonWindow,
        shouldTrackNow,
        trackMode,
        gpsAutoStartEnabled: gpsPolicy.gpsAutoStartEnabled,
        harmonyTrackingMode: gpsPolicy.harmonyTrackingMode || ''
      })

      if (gpsPolicy.isIOS && gpsPolicy.iosNativeTrackingEnabled) {
        const launchElapsed = Math.max(0, Date.now() - (runtimeBootstrapState.launchStartedAt || Date.now()))
        if (!runtimeBootstrapState.servicesInitialized || launchElapsed < gpsPolicy.bootstrapDelayMs) {
          const waitMs = Math.max(1500, gpsPolicy.bootstrapDelayMs - launchElapsed)
          console.warn(`[GPS][iOS] 启动保护期内，延后 ${waitMs}ms 再尝试原生GPS`) 
          scheduleForegroundRuntimeServices()
          TimerManager.addTimeout('gpsSafeBootstrap', checkAndStartGpsTracking, waitMs)
          scheduleNextGpsCheck(workStartTime, morningEnd, afternoonStart, workEndTime, afternoonCheckinEnd)
          return
        }
      }

      console.log('[GPS] Work hours:', workStartTime, '-', workEndTime,
        'Allow morning:', allowMorning, 'Allow afternoon:', allowAfternoon)
      console.log('[GPS] Records:', records.length, 'Should track now:', shouldTrackNow)

      if (!isGpsAutoStartEnabled()) {
        if (LocationService.isTracking) {
          stopUnifiedGpsTracking()
        }
        console.warn('[GPS][iOS] ' + gpsPolicy.stableModeMessage)
        recordHarmonyGpsDecision('skip-policy-disabled', { harmonyTrackingMode: gpsPolicy.harmonyTrackingMode || '' })
        scheduleNextGpsCheck(workStartTime, morningEnd, afternoonStart, workEndTime, afternoonCheckinEnd)
        return
      }

      if (shouldTrackNow) {
        if (!LocationService.isTracking) {
          const startResult = startUnifiedGpsTracking({ interval: 15000, callback: null, trackMode, source: 'App.vue:auto-check' })
          if (LocationService.isTracking) {
            console.log('[GPS] Tracking started')
            recordHarmonyGpsDecision('started', { trackMode })
          } else {
            console.warn('[GPS] Tracking start failed:', startResult?.reason || 'unknown')
            recordHarmonyGpsDecision('start-failed', { reason: startResult?.reason || 'unknown' })
            scheduleGpsStartRetry(startResult?.reason || 'start failed')
          }
        } else {
          if (isHarmonyApp && typeof LocationService.ensureHarmonyTrackingAlive === 'function') {
            LocationService.ensureHarmonyTrackingAlive('app-auto-check')
            recordHarmonyGpsDecision('already-running-ensure')
          }
          console.log('[GPS] Tracking already running')
        }
      } else {
        if (LocationService.isTracking) {
          stopUnifiedGpsTracking()
          console.log('[GPS] Not in tracking window; stopped')
          recordHarmonyGpsDecision('stopped-outside-window')
        } else {
          console.log('[GPS] Not in tracking window; keep stopped')
          recordHarmonyGpsDecision('keep-stopped-outside-window')
        }
      }

      scheduleNextGpsCheck(workStartTime, morningEnd, afternoonStart, workEndTime, afternoonCheckinEnd)
    } catch (e) {
      console.error('[GPS] Check failed:', e.errMsg || e.message || e)
    } finally {
      gpsCheckInProgress = false
    }
  }

  // Clock success event (from clock.vue)
  uni.$on('clockSuccess', (data) => {
    console.log('Clock success event, clockType:', data.clockType)
    setTimeout(() => {
      checkAndStartGpsTracking()
    }, 300)
  })
</script>

<style lang="scss">
  @import '@/static/scss/index.scss';

  page, :root {
    --brand: #BFA2DB;
    --brand-light: #E0CBEB;
    --brand-bg: rgba(191,162,219,0.08);
    --brand-border: rgba(191,162,219,0.2);

    --success: #10B981;
    --success-bg: rgba(16,185,129,0.08);
    --warning: #F59E0B;
    --warning-bg: rgba(245,158,11,0.08);
    --error: #EF4444;
    --error-bg: rgba(239,68,68,0.08);
    --info: #BFA2DB;
    --info-bg: rgba(191,162,219,0.08);

    --indigo: #BFA2DB;
    --indigo-bg: rgba(191,162,219,0.08);
    --emerald: #10B981;
    --emerald-bg: rgba(16,185,129,0.08);
    --amber: #F59E0B;
    --amber-bg: rgba(245,158,11,0.08);
    --purple: #BFA2DB;
    --purple-bg: rgba(191,162,219,0.08);
    --cyan: #9AD1E0;
    --cyan-bg: rgba(154,209,224,0.08);
    --rose: #EFA6AD;
    --rose-bg: rgba(239,166,173,0.08);

    --status-pending-bg: #FFF3E0;
    --status-pending: #EF6C00;
    --status-approved-bg: #E8F5E9;
    --status-approved: #43A047;
    --status-rejected-bg: #FCE4EC;
    --status-rejected: #E53935;

    --bg-base: #FCFAFB;
    --bg-card: #FFFFFF;
    --bg-elevated: #FFFFFF;
    --bg-inset: #F8F6F8;
    --bg-overlay: rgba(191,162,219,0.15);
    --bg-input: #FDFBFC;

    --text-title: #2D2438;
    --text-body: #4A3E54;
    --text-secondary: #70637A;
    --text-muted: #A197A8;
    --text-label: #70637A;
    --text-disabled: #D4CEDA;
    --text-inverse: #FFFFFF;

    --border: #F0E8F5;
    --border-light: #F8F4FA;
    --border-subtle: rgba(191,162,219,0.08);

    --shadow-sm: 0 4px 16px rgba(191, 162, 219, 0.08);
    --shadow-md: 0 8px 24px rgba(191, 162, 219, 0.12);
    --shadow-lg: 0 16px 48px rgba(191, 162, 219, 0.15);
    --shadow-btn: 0 6px 20px rgba(191, 162, 219, 0.2);

    --r-sm: 12px;
    --r-md: 16px;
    --r-lg: 24px;
    --r-xl: 32px;
    --r-full: 999px;

    --font: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
    --font-mono: 'JetBrains Mono', 'SF Mono', 'Roboto Mono', Consolas, Menlo, monospace;

    /* ====== 行政模块暖色设计系统 ====== */
    /* 主色调：暖橙 */
    --coral: #FF8A65;
    --coral-light: #FFAB91;
    --coral-dark: #E57350;
    --coral-bg: rgba(255, 138, 101, 0.08);
    --coral-border: rgba(255, 138, 101, 0.2);
    --coral-glow: rgba(255, 138, 101, 0.15);

    /* 辅助色：薄荷青 */
    --mint: #26C6DA;
    --mint-light: #4DD0E1;
    --mint-bg: rgba(38, 198, 218, 0.08);

    /* 强调色：琥珀金 */
    --amber: #FFB74D;
    --amber-light: #FFD54F;
    --amber-bg: rgba(255, 183, 77, 0.12);

    /* 成功色（温暖化） */
    --success-warm: #66BB6A;
    --success-warm-bg: rgba(102, 187, 106, 0.1);

    /* 状态色（柔和化） */
    --status-pending-bg: #FFF8F0;
    --status-pending: #FF8A65;
    --status-pending-border: rgba(255, 138, 101, 0.2);
    --status-approved-bg: #F1F8F0;
    --status-approved: #66BB6A;
    --status-rejected-bg: #FEF2F0;
    --status-rejected: #FF7043;

    /* 卡片背景（暖白） */
    --bg-warm: #FFFBF9;
    --bg-warm-card: #FFFFFF;

    /* 暖色阴影 */
    --shadow-warm-sm: 0 4px 16px rgba(255, 138, 101, 0.06);
    --shadow-warm-md: 0 8rpx 32rpx rgba(255, 138, 101, 0.08);
    --shadow-warm-lg: 0 16rpx 48rpx rgba(255, 138, 101, 0.1);
    --shadow-warm-btn: 0 8rpx 24rpx rgba(255, 138, 101, 0.2);

    /* 圆角（更柔和） */
    --r-warm-sm: 16rpx;
    --r-warm-md: 24rpx;
    --r-warm-lg: 32rpx;
    --r-warm-xl: 48rpx;
  }

  page {
    background-color: var(--bg-base, #F5F5F7);
  }

  /* ====== 暗色模式变量 ====== */
  page[data-theme="dark"], :root[data-theme="dark"], .dark-mode {
    --bg-base: #141118;
    --bg-card: #1A1620;
    --bg-elevated: #221C29;
    --bg-inset: #16121B;
    --bg-overlay: rgba(201,178,230,0.2);
    --bg-input: #16121B;

    --text-title: #EBE5F0;
    --text-body: #CDC4D6;
    --text-secondary: #9B90A6;
    --text-muted: #6C6278;
    --text-label: #9B90A6;
    --text-disabled: #4D4457;
    --text-inverse: #141118;

    --brand: #C9B2E6;
    --brand-light: #E0CBEB;
    --brand-bg: rgba(201,178,230,0.12);
    --brand-border: rgba(201,178,230,0.25);

    --border: #2E2538;
    --border-light: #251D2E;
    --border-subtle: rgba(201,178,230,0.1);

    --shadow-sm: 0 4px 16px rgba(0,0,0,0.25);
    --shadow-md: 0 8px 24px rgba(0,0,0,0.35);
    --shadow-lg: 0 16px 48px rgba(0,0,0,0.45);
    --shadow-btn: 0 6px 20px rgba(201,178,230,0.15);

    --indigo: #C9B2E6;
    --indigo-bg: rgba(201,178,230,0.15);
    --emerald: #34D399;
    --emerald-bg: rgba(52,211,153,0.15);
    --amber: #FBBF24;
    --amber-bg: rgba(251,191,36,0.15);
    --purple: #C9B2E6;
    --purple-bg: rgba(201,178,230,0.15);
    --cyan: #8FD4E6;
    --cyan-bg: rgba(143,212,230,0.15);
    --rose: #F0A3AB;
    --rose-bg: rgba(240,163,171,0.15);

    --status-pending-bg: rgba(251,191,36,0.15);
    --status-pending: #FBBF24;
    --status-approved-bg: rgba(52,211,153,0.15);
    --status-approved: #34D399;
    --status-rejected-bg: rgba(251,113,133,0.15);
    --status-rejected: #FB7185;

    --success: #34D399;
    --success-bg: rgba(52,211,153,0.12);
    --warning: #FBBF24;
    --warning-bg: rgba(251,191,36,0.12);
    --error: #FB7185;
    --error-bg: rgba(251,113,133,0.12);
    --info: #C9B2E6;
    --info-bg: rgba(201,178,230,0.12);
  }

  /* ====== uni-组件暗色模式全局覆盖 ====== */
  .dark-mode {
    /* uni-list / uni-list-item */
    .uni-list,
    .uni-list-item {
      background-color: var(--bg-card) !important;
    }
    .uni-list-item__container {
      border-color: var(--border) !important;
    }
    .uni-list-item__content-title {
      color: var(--text-body) !important;
    }
    .uni-list-item__extra-text {
      color: var(--text-secondary) !important;
    }
    .uni-list-item__icon {
      color: var(--text-secondary) !important;
    }
    .uni-list--border::after,
    .uni-list--border::before,
    .uni-list-item--border::after {
      border-color: var(--border) !important;
    }

    /* uni-forms / uni-forms-item */
    .uni-forms-item__label {
      color: var(--text-body) !important;
    }
    .uni-forms-item__error {
      color: var(--error) !important;
    }

    /* uni-easyinput */
    .uni-easyinput__content {
      background-color: var(--bg-input) !important;
      border-color: var(--border) !important;
    }
    .uni-easyinput__content-input {
      color: var(--text-title) !important;
    }
    .uni-easyinput__placeholder-class {
      color: var(--text-muted) !important;
    }
    .uni-easyinput__content-textarea {
      color: var(--text-title) !important;
    }
    .is-input-border {
      border-color: var(--border) !important;
    }
    .is-focused {
      border-color: var(--info) !important;
    }

    /* uni-data-checkbox */
    .uni-data-checklist .checklist-group .checklist-box {
      color: var(--text-body) !important;
    }
    .uni-data-checklist .checklist-group .checklist-box.is--checked .radio__inner,
    .uni-data-checklist .checklist-group .checklist-box.is--checked .checkbox__inner {
      background-color: var(--info) !important;
      border-color: var(--info) !important;
    }
    .checklist-text {
      color: var(--text-body) !important;
    }

    /* uni-card */
    .uni-card {
      background-color: var(--bg-card) !important;
      border-color: var(--border) !important;
      box-shadow: var(--shadow-sm) !important;
    }
    .uni-card__title-text {
      color: var(--text-title) !important;
    }
    .uni-card__content {
      color: var(--text-body) !important;
    }

    /* uni-title */
    .uni-title__box .uni-title--h2 {
      color: var(--text-title) !important;
    }

    /* uni-link */
    .uni-link {
      color: var(--info) !important;
    }

    /* uni-popup / uni-modal */
    .uni-popup__wrapper {
      background-color: var(--bg-card) !important;
    }
    .uni-popup__wrapper-title {
      color: var(--text-title) !important;
    }
    .uni-popup__wrapper-msg {
      color: var(--text-body) !important;
    }

    /* uni-section */
    .uni-section {
      background-color: var(--bg-card) !important;
    }
    .uni-section__content-title {
      color: var(--text-title) !important;
    }

    /* button 覆盖 */
    button[type="default"],
    .uni-button-default {
      background-color: var(--bg-elevated) !important;
      color: var(--text-body) !important;
    }

    /* picker 覆盖 */
    .uni-picker-container {
      background-color: var(--bg-card) !important;
    }
    .uni-picker-header {
      background-color: var(--bg-elevated) !important;
      border-color: var(--border) !important;
    }
    .uni-picker-action {
      color: var(--info) !important;
    }

    /* colorui 工具类暗色覆盖 */
    .text-black,
    .line-black,
    .lines-black {
      color: var(--text-body) !important;
    }
    .cu-list .cu-item {
      background-color: var(--bg-card) !important;
      color: var(--text-body) !important;
    }
    .cu-list::after {
      border-color: var(--border) !important;
    }
    .cu-list .cu-item::after {
      border-color: var(--border) !important;
    }
    .cu-card {
      background-color: var(--bg-card) !important;
    }

    /* 通用浅色背景覆盖 - 强制所有浅灰色卡片使用深色背景 */
    view[style*="background:#f"],
    view[style*="background: #f"],
    view[style*="background-color:#f"],
    view[style*="background-color: #f"],
    view[style*="background:#e"],
    view[style*="background: #e"],
    view[style*="background-color:#e"],
    view[style*="background-color: #e"],
    view[style*="background:#d"],
    view[style*="background: #d"],
    view[style*="background-color:#d"],
    view[style*="background-color: #d"] {
      background-color: var(--bg-card) !important;
    }

    /* 所有白色和浅灰色背景的view */
    view[style*="background:#fff"],
    view[style*="background:#FFF"],
    view[style*="background:#ffffff"],
    view[style*="background:#FFFFFF"] {
      background-color: var(--bg-card) !important;
    }

    /* ====== 行政模块暖色设计系统（暗色模式） ====== */
    --coral: #FF8A65;
    --coral-light: #FFAB91;
    --coral-dark: #E57350;
    --coral-bg: rgba(255, 138, 101, 0.12);
    --coral-border: rgba(255, 138, 101, 0.3);
    --coral-glow: rgba(255, 138, 101, 0.2);

    --mint: #4DD0E1;
    --mint-light: #80DEEA;
    --mint-bg: rgba(77, 208, 225, 0.12);

    --amber: #FFD54F;
    --amber-light: #FFE082;
    --amber-bg: rgba(255, 213, 79, 0.15);

    --success-warm: #81C784;
    --success-warm-bg: rgba(129, 199, 132, 0.12);

    --status-pending-bg: rgba(255, 138, 101, 0.15);
    --status-pending: #FFAB91;
    --status-pending-border: rgba(255, 138, 101, 0.3);
    --status-approved-bg: rgba(102, 187, 106, 0.15);
    --status-approved: #81C784;
    --status-rejected-bg: rgba(255, 112, 67, 0.15);
    --status-rejected: #FF8A65;

    --bg-warm: #141118;
    --bg-warm-card: #1A1620;

    --shadow-warm-sm: 0 4rpx 16rpx rgba(255, 138, 101, 0.1);
    --shadow-warm-md: 0 8rpx 32rpx rgba(255, 138, 101, 0.15);
    --shadow-warm-lg: 0 16rpx 48rpx rgba(255, 138, 101, 0.2);
    --shadow-warm-btn: 0 8rpx 24rpx rgba(255, 138, 101, 0.25);
  }

  /* ====== 主题过渡：仅在切换瞬间临时启用，日常零开销 ====== */
  .theme-transitioning view,
  .theme-transitioning text,
  .theme-transitioning button,
  .theme-transitioning image {
    transition: background-color 0.3s ease,
                color 0.3s ease,
                border-color 0.3s ease,
                box-shadow 0.3s ease !important;
  }
  
  view, text, input, textarea, button, navigator {
    font-family: var(--font);
  }
</style>

