# GPS 后台定位：配置说明与能力边界

## 一、工程上能“确保”的

- **配置正确**：权限、高德 Key、UTS 插件、自定义基座/正式包包含原生编译产物。
- **链路可验证**：通过 `[GPS门禁][G1~G4]` 日志判断是否真的启动、采点、上传（见 `docs/android-gps-validation-matrix.md`）。
- **业务逻辑完整**：打卡触发、工作时段、上传协议由现有代码保证；Android 执行层为 UTS 原生（不依赖 WebView 定时器）。

## 二、无法向用户承诺的（重要）

- **“进程永远进行中”**：任何手机系统都可能因省电、冻结、用户划掉任务、厂商白名单策略而限制或杀死后台；**没有合法手段保证 100% 永久存活**。
- **“任意 ROM 息屏与杀进程后仍实时”**：依赖用户授权（含**始终定位**、**通知**、**忽略电池优化**、**自启动**等）与厂商策略；只能通过引导与验收尽量提高成功率。

## 三、本地调试 vs 正式上线（必查）

| 项目 | 本地真机 | 正式上架 |
|------|----------|----------|
| `config.js` 中 API 地址 | 局域网 `http://...` 可访问电脑后端 | **必须使用 HTTPS 正式域名**（应用商店与系统策略普遍限制明文 HTTP） |
| 自定义基座 | 原生/UTS 改动后必须**重新制作并安装** | 使用云打包/本地打包生成正式 APK/IPA |
| 高德 Key | 确认 Key 已绑定正确包名/SHA1（Android） | 同上，**生产包名与签名**需与控制台一致 |

## 四、manifest / 权限要点（Android）

- 定位：`ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION`、`ACCESS_BACKGROUND_LOCATION`
- 前台定位服务：`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_LOCATION`
- 网络：`INTERNET`、`ACCESS_NETWORK_STATE`
- **Android 13+ 通知**：`POST_NOTIFICATIONS`（前台常驻通知、部分机型后台策略相关）
- 每次修改 `manifest.json` 或 UTS 插件后：**清 `unpackage` → 卸旧 App → 重装基座/重装包**

## 五、iOS 说明

- 当前项目 iOS 侧已接入 `uni_modules/uts-gps-tracker` 原生链路，主流程为：
  - JS 业务层负责工作时段判断、启动/停止控制、门禁与兜底
  - UTS / Swift 原生层负责 `CLLocationManager` 持续采点、队列缓存与批量上传
- `config.js` 中 `iosRuntime.enableNativeGpsTracking` 为 iOS 原生主开关；若原生门禁失败，业务层仍会回退到 JS 兼容链路，避免完全无轨迹。
- iOS 与 Android 一样都支持实时定位与轨迹上传，但平台保活机制不同：
  - Android 依赖前台服务通知、原生定时器与系统保活能力
  - iOS 依赖 `UIBackgroundModes: location`、`CLLocationManager` 后台定位与原生上传链路
- iOS 真机验收必须重点关注：
  - 首次授权与授权升级是否成功
  - 锁屏/切后台后是否持续收到 `location` / `upload` 事件
  - 服务端 `/system/gps/batch-upload` 是否持续收到 200 成功记录

## 六、验收

按 `docs/android-gps-validation-matrix.md` 执行 A1～A4 与 G1～G4；未通过时不要假设“配置已够”，先对照本文与 `config.js` 注释逐项排查。
