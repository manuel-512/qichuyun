// 搴旂敤鍏ㄥ眬閰嶇疆
//
// ========== 绗笁鏂?API 閰嶇疆 ==========
// 楂樺痉鍦板浘 Web API Key锛堢敤浜庨€嗗湴鐞嗙紪鐮侊級
// 璇峰墠寰€ https://console.amap.com/dev/key/app 鐢宠锛岄噸瑕侊細鍔″繀鍦ㄥ悗绔厤缃?key绠＄悊涓坊鍔燱eb鏈嶅姟鍩熷悕鐨勭櫧鍚嶅崟
const AMAP_WEB_API_KEY = ''
// 楦胯挋楂樺痉瀹氫綅 SDK Key锛圚armonyOS NEXT 鍘熺敓瀹氫綅涓撶敤锛屼笉瑕佸鐢?Web/Android/iOS Key锛?const HARMONY_AMAP_LOCATION_KEY = ''
//
// ========== GPS / 鍚庡彴涓婁紶蹇呰 ==========
// 1) APP 绔紙鐪熸満/妯℃嫙鍣級涓嶄細璧?H5 鐨?devServer 浠ｇ悊锛宐aseUrl 蹇呴』鏄墜鏈鸿兘璁块棶鍒扮殑缁濆鍦板潃銆?
// 2) 鏈湴璋冭瘯锛氱敤鐢佃剳灞€鍩熺綉 IP锛堝 http://192.168.x.x:8080锛夛紝鎵嬫満涓庣數鑴戝悓涓€ WiFi銆?
// 3) 姝ｅ紡涓婄嚎锛氬姟蹇呮敼涓?HTTPS 鐢熶骇鍩熷悕锛涙槑鏂?HTTP 鍦ㄦ寮忓寘涓婂父琚郴缁熸垨搴旂敤鍟嗗簵绛栫暐鎷︽埅銆?
// 4) 鏀?baseUrl 鍚庡彧闇€閲嶆柊杩愯/閲嶆墦鍖?APP锛屾棤闇€鏀圭璺緞锛堜粛涓?/system/gps/batch-upload锛夈€?
// 5) 鏃犳硶淇濊瘉銆岃繘绋嬫案杩滀笉姝汇€嶁€斺€旇 docs/gps-config-and-limits.md銆?
//
// 鍙戝竷鍓嶅皢 USE_PRODUCTION_API 璁句负 true锛屽苟濉啓 PRODUCTION_BASE_URL銆?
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

// 鏈湴/娴嬭瘯鐜锛堢湡鏈鸿繛鏈満鍚庣鏃朵娇鐢ㄥ眬鍩熺綉 IP锛?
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
  /** 鏄惁浣跨敤鐢熶骇 API锛堜粎 APP 鎵撳寘鏃惰鍦ㄥ彂甯冨墠鏀逛负 true锛?*/
  useProductionApi: USE_PRODUCTION_API,
  /** 楂樺痉鍦板浘 Web API Key锛堢敤浜庨€嗗湴鐞嗙紪鐮侊級 */
  amapWebApiKey: AMAP_WEB_API_KEY,
  /** 楦胯挋楂樺痉瀹氫綅 SDK Key锛堢敤浜?APP-HARMONY 鍘熺敓瀹炴椂瀹氫綅锛?*/
  harmonyAmapLocationKey: HARMONY_AMAP_LOCATION_KEY,
  // 搴旂敤淇℃伅
  appInfo: {
    // 搴旂敤鍚嶇О
    name: '璧峰垵浜?,
    // 搴旂敤鐗堟湰
    version: '1.0.4',
    // 搴旂敤logo
    logo: '/static/logo.png',
    // 瀹樻柟缃戠珯
    site_url: 'https://www.qichucloud.cn',
    // 鏀跨瓥鍗忚
    agreements: [{
      title: '闅愮鏀跨瓥',
      url: 'https://www.qichucloud.cn/protocol.html'
    },
    {
      title: '鐢ㄦ埛鏈嶅姟鍗忚',
      url: 'https://www.qichucloud.cn/protocol.html'
    }
    ]
  }
}

