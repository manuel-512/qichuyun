# iOS 二次启动闪退排查

## 开关位置

- 文件：`config.js`
- 节点：`diagnostics.iosStartup`
- 运行配置：`iosRuntime`

## 开关说明

- `enabled`：总开关，控制是否输出 iOS 启动诊断日志。
- `enableVerboseLogging`：输出 `onLaunch`、`onShow`、推送初始化、横幅初始化等日志。
- `guardBootstrapRegistration`：防止 `App.vue` 全局监听和推送监听重复注册。
- `disablePushBootstrap`：临时关闭 iOS 启动时的推送初始化，用于判断是否由 `uni.getPushClientId` 或 `uni.onPushMessage` 引发。
- `disableInAppBanner`：临时关闭 iOS 的 `plus.nativeObj.View` 横幅，用于判断是否由原生视图挂载引发。

## 运行配置

- `enableNativeGpsTracking`：iOS 是否优先启用 `uts-gps-tracker`，门禁失败后自动回退 JS 定位链路。
- `enableJsBackgroundLocationBridge`：是否启用 JS 回退链路里的 `plus.ios CLLocationManager` 桥接；默认关闭以降低二次启动闪退风险。
- `serviceInitDelayMs`：iOS 前台业务服务延迟拉起时间，控制 GPS 检查、位置上传、待办轮询不要在冷启动瞬间执行。
- `pushInitDelayMs`：iOS 启动后延迟初始化 `uni-push` 的毫秒数，避免冷启动时过早抢占原生初始化。
- `pushRetryDelayMs`：`CID` 获取失败或为空时的重试间隔。
- `pushMaxRetryCount`：`CID` 获取最大重试次数。

## 推荐排查顺序

- 第 1 轮：仅开启日志，保持其他开关为 `false`。
- 第 2 轮：将 `disablePushBootstrap` 设为 `true`，重新制作基座或重打包后测试两次启动。
- 第 3 轮：恢复推送，改为 `disableInAppBanner=true`，重复测试。
- 第 4 轮：若仍闪退，继续查看 Xcode 设备日志，重点搜索 `SIGABRT`、`EXC_BAD_ACCESS`、`nativeObj.View`、`UNUserNotificationCenter`。

## 现阶段判断

- `uts-native-notification` 已改为仅 Android 编译进入安装包，避免 iOS 无效原生桥参与启动链路。
- `uts-gps-tracker` 在 iOS 仍保持关闭，当前不是首要怀疑对象。
