// 应用全局配置
//
// ========== GPS / 后台上传必读 ==========
// 1) APP 端（真机/模拟器）不会走 H5 的 devServer 代理，baseUrl 必须是手机能访问到的绝对地址。
// 2) 本地调试：用电脑局域网 IP（如 http://192.168.x.x:8080），手机与电脑同一 WiFi。
// 3) 正式上线：务必改为 HTTPS 生产域名；明文 HTTP 在正式包上常被系统或应用商店策略拦截。
// 4) 改 baseUrl 后只需重新运行/重打包 APP，无需改后端路径（仍为 /system/gps/batch-upload）。
// 5) 无法保证「进程永远不死」——见 docs/gps-config-and-limits.md。
//
// 发布前将 USE_PRODUCTION_API 设为 true，并填写 PRODUCTION_BASE_URL。
const USE_PRODUCTION_API = false
const PRODUCTION_BASE_URL = 'https://请替换为生产环境HTTPS域名'

// 本地/测试环境（真机连本机后端时使用局域网 IP）
const DEVELOPMENT_BASE_URL = 'http://192.168.2.121:8080'

let baseUrl = USE_PRODUCTION_API ? PRODUCTION_BASE_URL : DEVELOPMENT_BASE_URL

// #ifdef H5
baseUrl = '/dev-api'
// #endif

export default {
  baseUrl,
  /** 是否使用生产 API（仅 APP 打包时请在发布前改为 true） */
  useProductionApi: USE_PRODUCTION_API,
  // 应用信息
  appInfo: {
    // 应用名称
    name: '起初云',
    // 应用版本
    version: '1.0.0',
    // 应用logo
    logo: '/static/logo.png',
    // 官方网站
    site_url: 'https://www.qichuyun.com',
    // 政策协议
    agreements: [{
      title: '隐私政策',
      url: 'https://www.qichuyun.com/protocol.html'
    },
    {
      title: '用户服务协议',
      url: 'https://www.qichuyun.com/protocol.html'
    }
    ]
  }
}
