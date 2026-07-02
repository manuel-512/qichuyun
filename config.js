// 应用全局配置
//
// ========== 第三方 API 配置 ==========
// 高德地图 Web API Key（用于逆地理编码）
// 请前往 https://console.amap.com/dev/key/app 申请，重要：务必在后端配置-key管理中添加Web服务域名的白名单
const AMAP_WEB_API_KEY = '51f4a152d7d788c3a95f445422ceb84c'
// 鸿蒙高德定位 SDK Key（HarmonyOS NEXT 原生定位专用，不要复用 Web/Android/iOS Key）
const HARMONY_AMAP_LOCATION_KEY = '60847315697dbb5f82d03bccbe6c1568'
//
// ========== GPS / 后台上传必读 ==========
// 1) APP 端（真机/模拟器）不会走 H5 的 devServer 代理，baseUrl 必须是手机能访问到的绝对地址。
// 2) 本地调试：用电脑局域网 IP（如 http://192.168.x.x:8080），手机与电脑同一 WiFi。
// 3) 正式上线：务必改为 HTTPS 生产域名；明文 HTTP 在正式包上常被系统或应用商店策略拦截。
// 4) 改 baseUrl 后只需重新运行/重打包 APP，无需改端路径（仍为 /system/gps/batch-upload）。
// 5) 无法保证「进程永远不死」——见 docs/gps-config-and-limits.md。
//
// 发布前将 USE_PRODUCTION_API 设为 true，并填写 PRODUCTION_BASE_URL。
const USE_PRODUCTION_API = true
const PRODUCTION_BASE_URL = 'https://qichucloud.cn/prod-api'
const IOS_STARTUP_DIAGNOSTICS = {
  enabled: true,
  enableVerboseLogging: true,
  guardBootstrapRegistration: true,
  disablePushBootstrap: false,
  disableInAppBanner: false
}
const IOS_RUNTIME = {
  enableNativeGpsTracking: false,
  enableXtfGpsTracking: true,
  enableKeepAlivePlugin: true,
  enableJsBackgroundLocationBridge: false,
  serviceInitDelayMs: 3500,
  gpsBootstrapDelayMs: 8000,
  pushInitDelayMs: 1200,
  pushRetryDelayMs: 1500,
  pushMaxRetryCount: 3
}
const ANDROID_RUNTIME = {
  enableXtfGpsTracking: true,
  enableNativeGpsTracking: false
}
const HARMONY_RUNTIME = {
  enableXtfGpsTracking: false,
  enableNativeGpsTracking: false,
  enableKeepAlivePlugin: false
}
const HARMONY_FEATURES = {
  foregroundLocation: true,
  backgroundGps: true,
  keepAlive: true,
  wechatLogin: true,
  wechatBind: true,
  notification: false,
  trustedDevice: true
}

// 本地/测试环境（真机连本机后端时使用局域网 IP）
const DEVELOPMENT_BASE_URL = 'http://192.168.110.70:8080'

let baseUrl = USE_PRODUCTION_API ? PRODUCTION_BASE_URL : DEVELOPMENT_BASE_URL

// #ifdef H5
baseUrl = '/dev-api'
// #endif

export default {
  baseUrl,
  iosRuntime: IOS_RUNTIME,
  androidRuntime: ANDROID_RUNTIME,
  harmonyRuntime: HARMONY_RUNTIME,
  harmonyFeatures: HARMONY_FEATURES,
  diagnostics: {
    iosStartup: IOS_STARTUP_DIAGNOSTICS
  },
  /** 是否使用生产 API（仅 APP 打包时请在发布前改为 true） */
  useProductionApi: USE_PRODUCTION_API,
  /** 高德地图 Web API Key（用于逆地理编码） */
  amapWebApiKey: AMAP_WEB_API_KEY,
  /** 鸿蒙高德定位 SDK Key（用于 APP-HARMONY 原生实时定位） */
  harmonyAmapLocationKey: HARMONY_AMAP_LOCATION_KEY,
  // 应用信息
  appInfo: {
    // 应用名称
    name: '起初云',
    // 应用版本
    version: '1.0.4',
    // 应用logo
    logo: '/static/logo.png',
    // 官方网站
    site_url: 'https://www.qichucloud.cn',
    // 政策协议
    agreements: [{
      title: '隐私政策',
      url: 'https://www.qichucloud.cn/protocol.html'
    },
    {
      title: '用户服务协议',
      url: 'https://www.qichucloud.cn/protocol.html'
    }
    ]
  }
}
