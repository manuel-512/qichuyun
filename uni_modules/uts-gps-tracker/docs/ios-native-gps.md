# iOS 原生 GPS（uts-gps-tracker / GpsTrackerIOS）

## 组成

- `utssdk/app-ios/index.uts`：UTS 桥接层  
- `utssdk/app-ios/GpsTrackerIOS.swift`：CoreLocation + `URLSession` 批量上传  
- `utssdk/app-ios/Info.plist`：定位与 `UIBackgroundModes: location` 说明  

行为与 Android `app-android/index.uts` 对齐：时段过滤、队列、`POST {baseUrl}/system/gps/batch-upload`、事件 `start` / `location` / `upload` / `error`。

## 启用方式（App 业务层）

`utils/LocationServiceV2.js` 顶部常量 **`USE_IOS_UTS_GPS`** 当前由 `config.js` 中 `iosRuntime.enableNativeGpsTracking` 控制（当前默认 **`true`**）：

- **`true`**：iOS **优先**走 UTS 原生（G1～G4）；若基座未含插件或门禁失败，**自动回退**原 JS 定位，避免无轨迹。
- **`false`**：iOS **始终**只走 JS 定位（与最早版本一致）。

**Android 始终走 Android UTS**，不受此项影响。

## 权限链路

当前版本采用“JS 授权桥接 + 原生持续定位”的组合：

1. 业务层 `LocationServiceV2` 先通过 `uni.getLocation` 触发 iOS 系统定位授权弹窗。  
2. 用户完成首次授权后，再启动 `GpsTrackerIOS.swift` 原生持续定位与批量上传。  
3. `GpsTrackerIOS.swift` 不再在原生侧主动弹出 `Always` 授权升级，以避免 iOS 权限切换阶段出现退后台/异常；当前以稳定启动与持续采点优先。  
4. 业务层不再弹自定义“知道了”模态框，也不再依赖 `uni.authorize`，以降低 iOS 端退后台/异常风险。  
5. 若原生链路门禁失败，业务层自动回退 JS 兼容链路，避免完全无轨迹。

这样 Android 逻辑保持不变，iOS 以原生 UTS 为主、JS 为兜底。

## 稳定性改造

- 原生状态通过串行队列维护，避免 `pendingRecords` 与上传线程并发修改。  
- 轨迹队列持久化到本地文件，避免 App 生命周期变化时丢轨迹。  
- 上传 worker 改为串行上传调度，并在停止追踪时主动 flush 最后一批轨迹。  
- 定位记录增加采样间隔节流，行为与 Android `interval` 更接近。  
- 原生侧增加 `auth` 事件，便于区分“未授权 / WhenInUse / Always / denied”。
- 原生侧移除高风险的 `requestAlwaysAuthorization` 主动调用，避免授权完成瞬间的异常退出风险。

## 调试要求

1. **重新制作 iOS 自定义调试基座**（插件内含 Swift，与 Android 基座分离）。  
2. 真机：**始终定位**、系统定位服务开启；本地 `http` 后端需在 iOS **ATS** 中放行（或改用 HTTPS）。  
3. **非工作时段**不会向 JS 发 `location` 事件，可能触发 G3——与 Android 一致；验收请在允许时段内测试。

## 版本号

- iOS 插件版本：`GpsTrackerIOS` 内 `PLUGIN_VERSION`（如 `2026.03.17-uts-ios-v3-permission-bridge`），会出现在 `getPluginVersion` 与事件的 `pluginVersion` 字段。
