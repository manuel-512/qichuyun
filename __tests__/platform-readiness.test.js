const fs = require('fs')
const path = require('path')

const rootDir = path.resolve(__dirname, '..')
const platformDir = path.join(rootDir, 'utils', 'platform')
const manifestPath = path.join(rootDir, 'manifest.json')
const harmonyEntryModulePath = path.join(rootDir, 'harmony-configs', 'entry', 'src', 'main', 'module.json5')
const harmonyEntryStringPath = path.join(rootDir, 'harmony-configs', 'entry', 'src', 'main', 'resources', 'base', 'element', 'string.json')
const harmonyEntryAbilityPath = path.join(rootDir, 'harmony-configs', 'entry', 'src', 'main', 'ets', 'entryability', 'EntryAbility.ets')
const harmonyWechatModulePath = path.join(rootDir, 'uni_modules', 'uts-wechat-login', 'utssdk', 'app-harmony', 'module.json5')
const loginPagePath = path.join(rootDir, 'pages', 'login.vue')
const mineWechatPagePath = path.join(rootDir, 'pages', 'mine', 'wechat', 'index.vue')
const workPagePath = path.join(rootDir, 'pages', 'work', 'index.vue')
const adminPagePath = path.join(rootDir, 'pages', 'admin', 'index.vue')
const settingsTabPath = path.join(rootDir, 'pages', 'admin', 'tabs', 'SettingsTab.vue')
const notificationStorePath = path.join(rootDir, 'store', 'modules', 'notification.js')
const nativeNotificationEntryPath = path.join(rootDir, 'uni_modules', 'uts-native-notification', 'index.uts')
const nativeNotificationIosEntryPath = path.join(rootDir, 'uni_modules', 'uts-native-notification', 'utssdk', 'app-ios', 'index.uts')
const nativeNotificationIosSwiftPath = path.join(rootDir, 'uni_modules', 'uts-native-notification', 'utssdk', 'app-ios', 'NotificationManagerIOS.swift')
const backendRootDir = path.resolve(rootDir, '..', 'RuoYi-Vue')

const requiredFiles = [
  'index.js',
  'runtime.js',
  'result.js',
  'HarmonyFeatureFlags.js',
  'README.md',
  path.join('location', 'HarmonyGpsProvider.js'),
  path.join('location', 'QcyHarmonyGpsProvider.js'),
  path.join('location', 'HarmonyLocationDiagnostics.js'),
  path.join('map', 'HarmonyMapStyle.js'),
  path.join('push', 'HarmonyPushProvider.js'),
  path.join('notification', 'HarmonyNotificationProvider.js'),
  path.join('file', 'HarmonyFileProvider.js'),
  path.join('permission', 'HarmonyPermissionGuide.js'),
  path.join('permission', 'HarmonyPermissionProvider.js'),
  path.join('device', 'HarmonyTrustedDeviceProvider.js'),
  path.join('network', 'HarmonyStreamProvider.js')
]

const sourceRoots = [
  path.join(rootDir, 'App.vue'),
  path.join(rootDir, 'components'),
  path.join(rootDir, 'utils'),
  path.join(rootDir, 'pages')
]

const forbiddenNativeImportPatterns = [
  '@/uni_modules/uts-native-notification',
  '@/uni_modules/uts-trusted-device',
  '@/uni_modules/uts-gps-tracker'
]

function walkSourceFiles(target) {
  const stat = fs.statSync(target)
  if (stat.isFile()) {
    return /\.(js|vue)$/.test(target) ? [target] : []
  }
  return fs.readdirSync(target)
    .flatMap(name => {
      const file = path.join(target, name)
      if (/\\(node_modules|uni_modules|unpackage|nativeplugins)\\/.test(file)) return []
      if (/\.(bak|decoded|preview|snapshot)/.test(file)) return []
      return walkSourceFiles(file)
    })
}

describe('platform readiness files', () => {
  test('all first-stage platform adapter files exist', () => {
    requiredFiles.forEach(file => {
      expect(fs.existsSync(path.join(platformDir, file))).toBe(true)
    })
  })

  test('platform adapter files do not contain utf8 replacement characters', () => {
    requiredFiles.forEach(file => {
      const content = fs.readFileSync(path.join(platformDir, file), 'utf8')
      expect(content.includes('\uFFFD')).toBe(false)
    })
  })

  test('harmony adapters keep unsupported fallback for providers not wired yet', () => {
    const entry = fs.readFileSync(path.join(platformDir, 'index.js'), 'utf8')
    const result = fs.readFileSync(path.join(platformDir, 'result.js'), 'utf8')
    expect(entry).toContain('getPlatformAdapters')
    expect(result).toContain('UNSUPPORTED_PLATFORM_FEATURE')
  })

  test('native imports stay behind platform bridge modules', () => {
    const sourceFiles = sourceRoots.flatMap(walkSourceFiles)
    sourceFiles.forEach(file => {
      const content = fs.readFileSync(file, 'utf8')
      forbiddenNativeImportPatterns.forEach(pattern => {
        expect(content).not.toContain(pattern)
      })
    })

    const gpsBridge = fs.readFileSync(path.join(rootDir, 'platform-native', 'gps.js'), 'utf8')
    const harmonyGpsBridge = fs.readFileSync(path.join(rootDir, 'platform-native', 'qcyHarmonyLocation.js'), 'utf8')
    const wechatBridge = fs.readFileSync(path.join(rootDir, 'platform-native', 'wechat.js'), 'utf8')
    const trustedDeviceBridge = fs.readFileSync(path.join(rootDir, 'platform-native', 'trustedDevice.js'), 'utf8')
    const excelPicker = fs.readFileSync(path.join(rootDir, 'utils', 'ExcelFilePicker.js'), 'utf8')
    expect(gpsBridge).toContain('@/uni_modules/android-keeplive')
    expect(gpsBridge).toContain('@/uni_modules/xtf-gpslocation')
    expect(gpsBridge).toContain('APP-PLUS')
    expect(gpsBridge).not.toContain('APP-HARMONY')
    expect(harmonyGpsBridge).toContain('@/uni_modules/qcy-harmony-location')
    expect(harmonyGpsBridge).toContain('APP-HARMONY')
    expect(harmonyGpsBridge).not.toContain('APP-PLUS')
    expect(wechatBridge).toContain('APP-HARMONY')
    expect(wechatBridge).not.toContain('@/uni_modules/uts-wechat-login')
    expect(trustedDeviceBridge).toContain('@/uni_modules/uts-trusted-device')
    expect(trustedDeviceBridge).toContain('APP-HARMONY')
    expect(trustedDeviceBridge).toContain('getHarmonyTrustedDeviceNativeModule')
    expect(excelPicker).toContain('@/uni_modules/dh-choose-file')
    expect(excelPicker).toContain('APP-PLUS')
  })

  test('harmony feature flags expose enabled wechat oauth while keeping centralized guards', () => {
    const config = fs.readFileSync(path.join(rootDir, 'config.js'), 'utf8')
    const flags = fs.readFileSync(path.join(platformDir, 'HarmonyFeatureFlags.js'), 'utf8')
    const loginPage = fs.readFileSync(loginPagePath, 'utf8')
    const mineWechatPage = fs.readFileSync(mineWechatPagePath, 'utf8')
    const wechatBridge = fs.readFileSync(path.join(rootDir, 'platform-native', 'wechat.js'), 'utf8')

    ;[config, flags, loginPage, mineWechatPage, wechatBridge].forEach(content => {
      expect(content.includes('\uFFFD')).toBe(false)
    })

    expect(config).toContain('const HARMONY_FEATURES')
    expect(config).toContain('wechatLogin: true')
    expect(config).toContain('wechatBind: true')
    expect(flags).toContain('isHarmonyFeatureEnabled')
    expect(flags).toContain('getHarmonyFeatureDisabledMessage')
    expect(flags).toContain('if (!isHarmonyPlatform()) return true')

    expect(loginPage).toContain("isHarmonyFeatureEnabled('wechatLogin')")
    expect(loginPage).toContain("isHarmonyFeatureEnabled('wechatBind')")
    expect(loginPage).toContain('isWechatLoginEnabled')
    expect(loginPage).toContain('getHarmonyFeatureDisabledMessage')

    expect(mineWechatPage).toContain("isHarmonyFeatureEnabled('wechatBind')")
    expect(mineWechatPage).toContain('getWechatLoginProvider')
    expect(mineWechatPage).toContain("requestWechatCode('wechatBind')")
    expect(mineWechatPage).not.toContain('uni.login')

    expect(wechatBridge).toContain('HarmonyFeatureFlags')
    expect(wechatBridge).toContain("featureName = 'wechatLogin'")
    expect(wechatBridge).toContain("provider: 'weixin'")
    expect(wechatBridge).toContain('onlyAuthorize: true')
    expect(wechatBridge).toContain('requestUniWechatCode')
    expect(wechatBridge).not.toContain('Harmony WeChat SDK is not bundled')
    expect(wechatBridge).not.toContain('@/uni_modules/uts-wechat-login')
  })

  test('ios app store approved entries are visible again', () => {
    const loginPage = fs.readFileSync(loginPagePath, 'utf8')
    const minePage = fs.readFileSync(path.join(rootDir, 'pages', 'mine', 'index.vue'), 'utf8')
    const settingPage = fs.readFileSync(path.join(rootDir, 'pages', 'mine', 'setting', 'index.vue'), 'utf8')

    ;[loginPage, minePage, settingPage].forEach(content => {
      expect(content.includes('\uFFFD')).toBe(false)
      expect(content).not.toContain('#ifndef APP-IOS')
      expect(content).not.toContain('APP-IOS 条件即可恢复')
      expect(content).not.toContain('!isIOSPlatform')
    })

    expect(loginPage).toContain('v-if="isAppleLoginVisible"')
    expect(loginPage).toContain('provider: \'apple\'')
    expect(loginPage).toContain('v-if="isWechatLoginEnabled"')
    expect(loginPage).toContain("formMode === 'wechatBind'")
    expect(loginPage).toContain("formMode === 'appleBind'")
    expect(minePage).toContain('@click="handleToWechat"')
    expect(minePage).toContain("proxy.$tab.navigateTo('/pages/mine/wechat/index')")
    expect(settingPage).toContain('@click="handleToUpgrade"')
    expect(settingPage).toContain('@click="handleCleanTmp"')
    expect(settingPage).toContain('plus.runtime.getProperty')
    expect(settingPage).toContain('plus.cache.clear')
    expect(settingPage).not.toContain('模块建设中')
  })

  test('ios desktop badge follows current account unread state', () => {
    const app = fs.readFileSync(path.join(rootDir, 'App.vue'), 'utf8')
    const store = fs.readFileSync(notificationStorePath, 'utf8')
    const nativeEntry = fs.readFileSync(nativeNotificationEntryPath, 'utf8')
    const iosEntry = fs.readFileSync(nativeNotificationIosEntryPath, 'utf8')
    const iosSwift = fs.readFileSync(nativeNotificationIosSwiftPath, 'utf8')

    ;[app, store, nativeEntry, iosEntry, iosSwift].forEach(content => {
      expect(content.includes('\uFFFD')).toBe(false)
    })

    expect(store).toContain("uni.$emit('notificationUnreadChanged', count)")
    expect(store).toContain('function resetUnreadCount()')
    expect(store).toContain('return unreadCount.value')

    expect(app).toContain("syncUnreadBadgeForCurrentSession('foreground')")
    expect(app).toContain("clearSessionBadgeState('foreground-no-session')")
    expect(app).toContain("clearSessionBadgeState('logout')")
    expect(app).toContain("uni.$on('notificationUnreadChanged'")
    expect(app).toContain("callNativeNotification('setAppBadgeNumber'")
    expect(app).toContain("syncUnreadBadgeFromCount(unreadTotal, 'business-dashboard')")

    expect(nativeEntry).toContain('setAppBadgeNumber as setAppBadgeNumberIOS')
    expect(nativeEntry).toContain('export function setAppBadgeNumber(count: number)')
    expect(iosEntry).toContain('export function setAppBadgeNumber(count: number)')
    expect(iosSwift).toContain('@objc public func setBadgeNumber(_ count: NSNumber)')
    expect(iosSwift).toContain('count.intValue')
    expect(iosSwift).toContain('if let value = options[key] as? NSNumber')
    expect(iosSwift).toContain('UIApplication.shared.applicationIconBadgeNumber = badgeCount')
    expect(iosSwift).toContain('setBadgeNumber(0)')
    expect(iosSwift).not.toContain('content.badge')
  })

  test('manifest keeps harmony bundle and android ios map cloud-pack safe', () => {
    const content = fs.readFileSync(manifestPath, 'utf8')
    expect(content.includes('\uFFFD')).toBe(false)

    const manifest = JSON.parse(content)
    const harmonyDistribute = manifest['app-harmony']?.distribute || {}
    const harmonyModules = harmonyDistribute.modules || {}
    const mapConfigs = manifest['app-plus']?.distribute?.sdkConfigs?.maps || {}

    expect(harmonyDistribute.bundleName).toBe('cn.qichuyun.app')
    expect(harmonyModules['uni-oauth']?.weixin?.appid).toBe('wx930d29e04b30ada1')
    expect(harmonyModules['uni-location']).toBeUndefined()
    expect(harmonyModules['uni-map']).toBeUndefined()
    expect(harmonyModules['uni-push']).toBeUndefined()

    expect(Object.keys(mapConfigs)).toEqual(['amap'])
    expect(mapConfigs.amap?.appkey_ios).toBeTruthy()
    expect(mapConfigs.amap?.appkey_android).toBeTruthy()
    expect(mapConfigs.qqmap).toBeUndefined()
  })

  test('harmony entry config declares app background and location permissions', () => {
    const content = fs.readFileSync(harmonyEntryModulePath, 'utf8')
    const strings = fs.readFileSync(harmonyEntryStringPath, 'utf8')

    expect(content.includes('\uFFFD')).toBe(false)
    expect(strings.includes('\uFFFD')).toBe(false)
    expect(content).toContain('ohos.permission.APPROXIMATELY_LOCATION')
    expect(content).toContain('ohos.permission.LOCATION')
    expect(content).toContain('ohos.permission.CAMERA')
    expect(content).toContain('ohos.permission.GET_NETWORK_INFO')
    expect(content).toContain('ohos.permission.KEEP_BACKGROUND_RUNNING')
    expect(content).toContain('"backgroundModes"')
    expect(content).toContain('"location"')
    expect(content).not.toContain('"dataTransfer"')
    expect(content).toContain('"when": "inuse"')
    expect(content).toContain('"when": "always"')
    expect(content).toContain('TENCENT_MAP_KEY')
    expect(content).toContain('GETUI_APPID')
    expect(content).toContain('querySchemes')
    expect(content).toContain('weixin')
    expect(content).not.toContain('wxopensdk')
    expect(content).toContain('wxentity.action.open')
    expect(content).not.toContain('uni-location')
    expect(content).not.toContain('uni-map')
    expect(content).not.toContain('uni-push')
    expect(strings).toContain('location_permission_reason')
    expect(strings).toContain('background_running_permission_reason')
    expect(strings).toContain('camera_permission_reason')
  })

  test('harmony gps policy avoids encrypted uts plugins that miss harmony har output', () => {
    const config = fs.readFileSync(path.join(rootDir, 'config.js'), 'utf8')
    const policy = fs.readFileSync(path.join(rootDir, 'utils', 'GpsPlatformPolicy.js'), 'utf8')
    const adapter = fs.readFileSync(path.join(rootDir, 'utils', 'GpsTrackingAdapter.js'), 'utf8')
    const service = fs.readFileSync(path.join(rootDir, 'utils', 'LocationServiceV2.js'), 'utf8')
    const diagnostics = fs.readFileSync(path.join(rootDir, 'utils', 'platform', 'location', 'HarmonyLocationDiagnostics.js'), 'utf8')
    const gpsPage = fs.readFileSync(path.join(rootDir, 'pages', 'gps', 'index.vue'), 'utf8')

    expect(config).toContain('const HARMONY_RUNTIME')
    expect(config).toContain('const HARMONY_FEATURES')
    expect(config).toContain('enableXtfGpsTracking: false')
    expect(config).toContain('enableKeepAlivePlugin: false')
    expect(config).toContain('enableNativeGpsTracking: false')
    expect(config).toContain('foregroundLocation: true')
    expect(config).toContain('backgroundGps: true')
    expect(config).toContain('keepAlive: true')
    expect(policy).toContain('harmonyXtfTrackingEnabled')
    expect(policy).toContain('harmonyForegroundLocationEnabled')
    expect(policy).toContain('harmonyQcyNativeTrackingEnabled')
    expect(policy).toContain('harmonyNativeTrackingEnabled')
    expect(policy).toContain('harmony-qcy-foreground')
    expect(policy).toContain('harmony-qcy-native')
    expect(policy).toContain('harmony-stable')
    expect(adapter).toContain('harmonyTrackingMode')
    expect(service).toContain('USE_HARMONY_FOREGROUND_GPS')
    expect(service).toContain('USE_HARMONY_NATIVE_GPS')
    expect(service).toContain("isHarmonyFeatureEnabled('foregroundLocation')")
    expect(service).toContain('QcyHarmonyGpsProvider')
    expect(service).toContain('USE_HARMONY_KEEP_LIVE')
    expect(service).toContain('this._isHarmonyPlatform(platform)')
    expect(service).toContain('getDebugState()')
    expect(service).toContain('harmonyNativeEventCount')
    expect(service).toContain('enableNativeQueue')
    expect(service).toContain('_flushHarmonyNativeQueue')
    expect(service).toContain('harmonyNativeQueueEnabled')
    expect(service).toContain('USE_HARMONY_KEEP_LIVE')
    expect(service).toContain('_startHarmonyKeepAliveMonitor')
    expect(service).toContain('_checkHarmonyNativeProvider')
    expect(service).toContain('harmonyKeepAliveRunning')
    expect(diagnostics).toContain('getHarmonyLocationDiagnostics')
    expect(diagnostics).toContain('formatHarmonyLocationDiagnostics')
    expect(diagnostics).toContain('isHarmonyRuntime')
    expect(diagnostics).toContain('QcyHarmonyGpsProvider.getState')
    expect(diagnostics).toContain('coordinateOffsetMeters')
    expect(diagnostics).toContain('rawCoordinateType')
    expect(diagnostics).toContain('nativeQueueEnabled')
    expect(diagnostics).toContain('nativeQueueSize')
    expect(diagnostics).toContain('backgroundTaskActive')
    expect(diagnostics).toContain('backgroundTaskLastError')
    expect(diagnostics).toContain('backgroundTaskUseStructuredRequest')
    expect(diagnostics).toContain('backgroundTaskModeSupported')
    expect(diagnostics).toContain('backgroundTaskReportedSuspendState')
    expect(diagnostics).toContain('nativePollEnabled')
    expect(diagnostics).toContain('nativeUploadEnabled')
    expect(diagnostics).toContain('nativeUploadLastAttemptAt')
    expect(diagnostics).toContain('lastFreshLocationAt')
    expect(diagnostics).toContain('lastNativeQueuedAt')
    expect(diagnostics).toContain('backgroundTaskHasDataTransfer')
    expect(diagnostics).toContain('locationSubscriptionActive')
    expect(diagnostics).toContain('sourceType')
    expect(diagnostics).toContain('sourceTypeName')
    expect(diagnostics).toContain('freshnessWatchdogRestartCount')
    expect(diagnostics).toContain('permissionSettingCount')
    expect(diagnostics).toContain('keepAliveRunning')
    expect(diagnostics).toContain('keepAliveRestartCount')
    expect(diagnostics).not.toContain('@kit.LocationKit')
    expect(gpsPage).not.toContain('harmony-diagnostics-card')
    expect(gpsPage).not.toContain('鸿蒙定位诊断')
    expect(gpsPage).not.toContain('异常信息')
    expect(gpsPage).toContain('getHarmonyLocationDiagnostics')
    expect(gpsPage).toContain('formatHarmonyLocationDiagnostics')
    expect(policy).not.toContain('gpsAutoStartEnabled: !isIOS || iosNativeTrackingEnabled')
  })

  test('gps page is visible to every logged-in employee and data scope stays role-based', () => {
    const workPage = fs.readFileSync(workPagePath, 'utf8')
    const adminPage = fs.readFileSync(adminPagePath, 'utf8')
    const gpsPage = fs.readFileSync(path.join(rootDir, 'pages', 'gps', 'index.vue'), 'utf8')

    expect(workPage.includes('\uFFFD')).toBe(false)
    expect(adminPage.includes('\uFFFD')).toBe(false)
    expect(gpsPage.includes('\uFFFD')).toBe(false)
    expect(workPage).toContain("path: '/pages/gps/index'")
    expect(workPage).toContain('visible: () => hasGpsPagePermission()')
    expect(workPage).toContain('function hasGpsPagePermission()')
    expect(workPage).toContain('return true')
    expect(workPage).not.toContain('system:gps:realtime')
    expect(workPage).not.toContain('system:gps:track')
    expect(adminPage).toContain('const showGpsEntry = computed(() => !!userStore.id)')
    expect(adminPage).not.toContain("const gpsPermissions = ['system:gps:realtime', 'system:gps:track']")
    expect(gpsPage).toContain('const canViewAllGps = computed(() => hasGpsViewAllRole(userStore.roles || [], userStore.deptId))')
    expect(gpsPage).toContain('listGpsEmployees({ pageNum: 1, pageSize: 500, status: \'0\' })')
    expect(gpsPage).toContain('scopeGpsRows')
    expect(gpsPage).toContain('if (canViewAllGps.value) return rows || []')
  })

  test('backend gps endpoints allow self query while server-side scope stays enforced', () => {
    const controller = fs.readFileSync(path.join(backendRootDir, 'ruoyi-admin', 'src', 'main', 'java', 'com', 'ruoyi', 'web', 'controller', 'system', 'GpsTrackController.java'), 'utf8')
    const mapper = fs.readFileSync(path.join(backendRootDir, 'ruoyi-system', 'src', 'main', 'resources', 'mapper', 'system', 'GpsTrackMapper.xml'), 'utf8')

    expect(controller.includes('\uFFFD')).toBe(false)
    expect(mapper.includes('\uFFFD')).toBe(false)
    expect(controller).toMatch(/@Operation\(summary = "查询员工实时位置"\)\s+@GetMapping\("\/realtime"\)/)
    expect(controller).toMatch(/@Operation\(summary = "查询员工GPS轨迹"\)\s+@GetMapping\("\/track"\)/)
    expect(controller).toContain('gpsTrack.setEmployeeId(getUserId());')
    expect(controller).toContain('return getLoginUser().getUser().isAdmin()')
    expect(controller).toContain('isAdminDept()')
    expect(controller).toContain('SecurityUtils.hasRole("general_manager")')
    expect(controller).toContain('SecurityUtils.hasRole("admin_manager")')
    expect(mapper).toContain('<if test="employeeId != null"> and g.employee_id = #{employeeId}</if>')
  })

  test('harmony native gps converts system wgs84 coordinates to gcj02 before business use', () => {
    const provider = fs.readFileSync(path.join(rootDir, 'utils', 'platform', 'location', 'QcyHarmonyGpsProvider.js'), 'utf8')

    expect(provider.includes('\uFFFD')).toBe(false)
    expect(provider).toContain("import { isValidCoordinate, wgs84ToGcj02 } from '@/utils/CoordinateConverter.js'")
    expect(provider).toContain('function normalizeHarmonyLocationEvent(event)')
    expect(provider).toContain("const coordinateType = String(event.coordinateType || 'wgs84').toLowerCase()")
    expect(provider).toContain('const converted = wgs84ToGcj02(latitude, longitude)')
    expect(provider).toContain("coordinateType: 'gcj02'")
    expect(provider).toContain('rawCoordinateType')
  })

  test('harmony gps page can preview current self location without uploading it', () => {
    const gpsPage = fs.readFileSync(path.join(rootDir, 'pages', 'gps', 'index.vue'), 'utf8')

    expect(gpsPage.includes('\uFFFD')).toBe(false)
    expect(gpsPage).toContain("import { isHarmonyRuntime } from '@/utils/platform/runtime'")
    expect(gpsPage).toContain('function buildHarmonySelfRealtimeLocation(location)')
    expect(gpsPage).toContain('function getHarmonySelfLocationPreview(rows)')
    expect(gpsPage).toContain('!isHarmonyRuntime() || canViewAllGps.value || rows.length > 0')
    expect(gpsPage).toContain('address: \'本机当前定位\'')
    expect(gpsPage).toContain('isLocalPreview: true')
    expect(gpsPage).not.toContain('batchUploadGps')
  })

  test('harmony trusted device can register with real webcrypto evidence', () => {
    const config = fs.readFileSync(path.join(rootDir, 'config.js'), 'utf8')
    const crypto = fs.readFileSync(path.join(rootDir, 'utils', 'TrustedDeviceCrypto.js'), 'utf8')
    const service = fs.readFileSync(path.join(rootDir, 'utils', 'TrustedDeviceService.js'), 'utf8')
    const app = fs.readFileSync(path.join(rootDir, 'App.vue'), 'utf8')
    const settings = fs.readFileSync(settingsTabPath, 'utf8')
    const pluginEntry = fs.readFileSync(path.join(rootDir, 'uni_modules', 'uts-trusted-device', 'index.uts'), 'utf8')
    const harmonyNative = fs.readFileSync(path.join(rootDir, 'uni_modules', 'uts-trusted-device', 'utssdk', 'app-harmony', 'index.uts'), 'utf8')
    const trustedDeviceService = fs.readFileSync(path.join(backendRootDir, 'ruoyi-system', 'src', 'main', 'java', 'com', 'ruoyi', 'system', 'service', 'impl', 'TrustedDeviceServiceImpl.java'), 'utf8')
    const trustedDeviceMapper = fs.readFileSync(path.join(backendRootDir, 'ruoyi-system', 'src', 'main', 'resources', 'mapper', 'system', 'TrustedDeviceMapper.xml'), 'utf8')
    const trustedDeviceCandidate = fs.readFileSync(path.join(backendRootDir, 'ruoyi-common', 'src', 'main', 'java', 'com', 'ruoyi', 'common', 'core', 'domain', 'model', 'TrustedDeviceCandidateBody.java'), 'utf8')

    ;[config, crypto, service, app, settings, pluginEntry, harmonyNative, trustedDeviceService, trustedDeviceMapper, trustedDeviceCandidate].forEach(content => {
      expect(content.includes('\uFFFD')).toBe(false)
    })

    expect(config).toContain('trustedDevice: true')
    expect(crypto).toContain("import { getHarmonyTrustedDeviceNativeModule } from '@/platform-native/trustedDevice'")
    expect(crypto).toContain('HARMONY_WEBCRYPTO_PRIVATE_JWK')
    expect(crypto).toContain('HARMONY_WEBCRYPTO_DEVICE_ID')
    expect(crypto).toContain('getHarmonyTrustedDeviceModule')
    expect(crypto).toContain('hasHarmonyKeyPairSupport')
    expect(crypto).toContain('function isHarmonyApp()')
    expect(crypto).toContain('hasHarmonyWebCryptoSupport')
    expect(crypto).toContain('ensureHarmonyWebCryptoKeyPair')
    expect(crypto).toContain('getHarmonyWebCryptoPublicKey')
    expect(crypto).toContain('signHarmonyWebCryptoChallenge')
    expect(crypto).toContain('harmonyWebCryptoSupported')
    expect(crypto).toContain('harmonyCryptoMode')
    expect(crypto).not.toContain("require(modulePath) || null\n    // #endif\n  } catch (error) {\n    harmonyNativeLastError")
    expect(crypto).not.toContain('return true\n  // #endif\n  return false')

    expect(service).toContain('buildTrustedDeviceRegisterPayload')
    expect(service).toContain('registerTrustedDevice')
    expect(service).toContain('recoveryFingerprint: buildIOSRecoveryFingerprint(info, nativeDeviceId) || buildHarmonyRecoveryFingerprint(info)')
    expect(service).toContain('ios-profile-v1')
    expect(service).toContain('harmony-profile-v1')
    expect(app).toContain('if (!isIOSApp && !isHarmonyApp) return')
    expect(app).toContain('if (isHarmonyApp) {')
    expect(app).toContain("ensureTrustedDeviceAfterSession('userLoginSuccess')")
    expect(pluginEntry).toContain('#ifdef APP-HARMONY')
    expect(pluginEntry).toContain('ensureKeyPairHarmony')
    expect(harmonyNative).toContain("@ohos.security.cryptoFramework")
    expect(harmonyNative).toContain("cryptoFramework.createAsyKeyGenerator('ECC256')")
    expect(harmonyNative).toContain("cryptoFramework.createSign('ECC256|SHA256')")
    expect(harmonyNative).toContain('convertKeySync')
    expect(harmonyNative).toContain('signSync')
    expect(trustedDeviceCandidate).toContain('private String recoveryFingerprint')
    expect(trustedDeviceService).toContain('RECOVERY_TYPE_HARMONY_PROFILE_REINSTALL')
    expect(trustedDeviceService).toContain('selectHarmonyProfileRecoverCandidate')
    expect(trustedDeviceMapper).toContain('selectHarmonyProfileRecoverCandidate')
    expect(trustedDeviceMapper).toContain("lower(td.platform) in ('harmony', 'harmonyos', 'ohos')")
  })

  test('attendance phone view only shows active primary devices for all roles', () => {
    const settings = fs.readFileSync(settingsTabPath, 'utf8')

    expect(settings.includes('\uFFFD')).toBe(false)
    expect(settings).toContain('仅显示主设备可打卡设备')
    expect(settings).toContain("status: 'active'")
    expect(settings).toContain('isPrimary: 1')
    expect(settings).toContain('filter(isVisiblePunchDevice)')
    expect(settings).toContain("Number(item?.isPrimary || 0) === 1")
    expect(settings).toContain("normalizeDeviceStatus(item?.status) === 'active'")
    expect(settings).toContain("return '可打卡设备'")
    expect(settings).not.toContain('class="owner-sub"')
    expect(settings).not.toContain('class="device-model"')
    expect(settings).not.toContain('class="device-meta-grid"')
  })

  test('self-owned harmony gps skeleton is present and not encrypted', () => {
    const packageJsonPath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'package.json')
    const entryPath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'index.uts')
    const harmonyEntryPath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'utssdk', 'app-harmony', 'index.uts')
    const harmonyModulePath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'utssdk', 'app-harmony', 'module.json5')
    const harmonyStringPath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'utssdk', 'app-harmony', 'resources', 'base', 'element', 'string.json')
    const apiDocPath = path.join(rootDir, 'uni_modules', 'qcy-harmony-location', 'docs', 'api.md')

    ;[packageJsonPath, entryPath, harmonyEntryPath, harmonyModulePath, harmonyStringPath, apiDocPath].forEach(file => {
      expect(fs.existsSync(file)).toBe(true)
      const content = fs.readFileSync(file, 'utf8')
      expect(content.includes('\uFFFD')).toBe(false)
    })

    const pkg = JSON.parse(fs.readFileSync(packageJsonPath, 'utf8'))
    const entry = fs.readFileSync(entryPath, 'utf8')
    const harmonyEntry = fs.readFileSync(harmonyEntryPath, 'utf8')
    const harmonyModule = fs.readFileSync(harmonyModulePath, 'utf8')
    const harmonyStrings = fs.readFileSync(harmonyStringPath, 'utf8')

    expect(pkg.id).toBe('qcy-harmony-location')
    expect(pkg.uni_modules.encrypt).toEqual([])
    expect(entry).toContain('APP-HARMONY')
    expect(pkg.version).toBe('0.8.0')
    expect(harmonyEntry).toContain('0.8.0-harmony-amap-strict-background-location')
    expect(harmonyEntry).toContain('@kit.LocationKit')
    expect(harmonyEntry).toContain('@ohos.abilityAccessCtrl')
    expect(harmonyEntry).toContain('requestPermissionsFromUser')
    expect(harmonyEntry).toContain('requestPermissionOnSetting')
    expect(harmonyEntry).toContain('permissionRequestLastResult')
    expect(harmonyEntry).toContain('permissionSettingLastResult')
    expect(harmonyEntry).toContain('@ohos.resourceschedule.backgroundTaskManager')
    expect(harmonyEntry).toContain('source !== "amap location changed"')
    expect(harmonyEntry).toContain('allowsBackgroundLocationUpdates: backgroundEnabled')
    expect(harmonyEntry).toContain('provider=${provider}')
    expect(harmonyEntry).toContain('provider"] = "amap"')
    expect(harmonyEntry).toContain('backgroundTaskSkipped')
    expect(harmonyEntry).toContain('nativePollUploadSkipCount')
    expect(harmonyEntry).toContain('deviceInfo: buildDeviceInfo(event)')
    expect(harmonyEntry).toContain('startBackgroundRunning')
    expect(harmonyEntry).toContain('ContinuousTaskRequest')
    expect(harmonyEntry).toContain('MODE_LOCATION')
    expect(harmonyEntry).not.toContain('MODE_DATA_TRANSFER')
    expect(harmonyEntry).toContain('SUBMODE_NORMAL_NOTIFICATION')
    expect(harmonyEntry).toContain('isModeSupported')
    expect(harmonyEntry).toContain('backgroundTaskUseStructuredRequest')
    expect(harmonyEntry).toContain('backgroundTaskModeSupported')
    expect(harmonyEntry).toContain('backgroundTaskReportedSuspendState')
    expect(harmonyEntry).toContain('buildBackgroundModes')
    expect(harmonyEntry).toContain('modes=location;submode=normalNotification')
    expect(harmonyEntry).not.toContain('modes=location,dataTransfer')
    expect(harmonyEntry).toContain('stopBackgroundRunning')
    expect(harmonyEntry).toContain('backgroundTaskActive')
    expect(harmonyEntry).toContain('startNativePolling')
    expect(harmonyEntry).toContain('nativePollEnabled')
    expect(harmonyEntry).toContain('POLL_WATCHDOG_TIMEOUT_MS')
    expect(harmonyEntry).toContain('ContinuousLocationRequest')
    expect(harmonyEntry).toContain('locationScenario')
    expect(harmonyEntry).toContain('PowerConsumptionScenario.HIGH_POWER_CONSUMPTION')
    expect(harmonyEntry).toContain('LocationRequestScenario.NAVIGATION')
    expect(harmonyEntry).toContain('LocationSourceType.GNSS')
    expect(harmonyEntry).toContain('sourceTypeName')
    expect(harmonyEntry).toContain('interval')
    expect(harmonyEntry).toContain('nativeDedupSkipCount')
    expect(harmonyEntry).toContain('lastFreshLocationAt')
    expect(harmonyEntry).toContain('lastNativeQueuedAt')
    expect(harmonyEntry).toContain('checkTrackingFreshness')
    expect(harmonyEntry).toContain('restartContinuousLocationUpdates')
    expect(harmonyEntry).toContain('geoLocationManager.getLastLocation')
    expect(harmonyEntry).toContain('@ohos.net.http')
    expect(harmonyEntry).toContain('uploadNativeQueue')
    expect(harmonyEntry).toContain('nativeUploadEnabled')
    expect(harmonyEntry).toContain('wgs84ToGcj02')
    expect(harmonyEntry).toContain('geoLocationManager.getCurrentLocation')
    expect(harmonyEntry).toContain('geoLocationManager.on("locationChange"')
    expect(harmonyEntry).toContain('geoLocationManager.off("locationChange"')
    expect(harmonyEntry).toContain('backgroundEnabled')
    expect(harmonyEntry).toContain('nativeQueueEnabled')
    expect(harmonyEntry).toContain('flushQueue')
    expect(harmonyEntry).toContain('MAX_NATIVE_QUEUE_SIZE')
    expect(harmonyEntry).toContain('enableNativeQueue')
    expect(harmonyEntry).toContain('startTracking')
    expect(harmonyEntry).toContain('getPluginVersion')
    expect(harmonyModule).toContain('ohos.permission.LOCATION')
    expect(harmonyModule).toContain('ohos.permission.APPROXIMATELY_LOCATION')
    expect(harmonyModule).toContain('ohos.permission.LOCATION_IN_BACKGROUND')
    expect(harmonyModule).toContain('ohos.permission.KEEP_BACKGROUND_RUNNING')
    expect(harmonyModule).toContain('reason')
    expect(harmonyModule).toContain('usedScene')
    expect(harmonyStrings).toContain('qcy_location_permission_reason')
    expect(harmonyStrings).toContain('qcy_background_location_permission_reason')
    expect(harmonyStrings).toContain('qcy_background_running_permission_reason')
  })

  test('harmony har modules do not declare entry-only querySchemes', () => {
    const wechatModule = fs.readFileSync(harmonyWechatModulePath, 'utf8')
    const wechatEntry = fs.readFileSync(path.join(rootDir, 'uni_modules', 'uts-wechat-login', 'utssdk', 'app-harmony', 'index.uts'), 'utf8')
    const entryAbility = fs.readFileSync(harmonyEntryAbilityPath, 'utf8')
    expect(wechatModule.includes('\uFFFD')).toBe(false)
    expect(wechatEntry.includes('\uFFFD')).toBe(false)
    expect(entryAbility.includes('\uFFFD')).toBe(false)
    expect(wechatModule).toContain('uni_modules__uts_wechat_login')
    expect(wechatModule).toContain('"type": "har"')
    expect(wechatModule).not.toContain('querySchemes')
    expect(wechatEntry).toContain('Harmony WeChat SDK is not bundled')
    expect(wechatEntry).not.toContain('@tencent/wechat_open_sdk')
    expect(wechatEntry).not.toContain('@dcloudio/uni-app-framework')
    expect(entryAbility).not.toContain('handleWechatWant')
    expect(entryAbility).not.toContain('@uni_modules/uts-wechat-login')
  })
})
