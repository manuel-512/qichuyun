# iOS 原生 GPS 重构方案

## 现状结论
- 当前 `UTS iOS + CLLocationManager + 宿主桥接` 链路在自动启动定位时存在闪退风险。
- 为保证应用可用性，现阶段已关闭 iOS 自动 GPS 启动。
- Android 现有实现保持不变。

## 重构目标
- iOS 不闪退。
- 支持前台实时定位。
- 支持轨迹本地缓存。
- 支持原生批量上传服务器。
- 在用户手动开启“始终允许”后支持后台/息屏持续轨迹。

## 方案原则
- JS 不参与 iOS 核心定位链路。
- 原生层独立处理权限、定位、缓存、上传。
- JS 仅保留统一控制接口：`startTracking`、`stopTracking`、`getState`。

## 原生模块职责
- `LocationEngine`：管理 `CLLocationManager` 生命周期。
- `PermissionCoordinator`：管理 `WhenInUse` / `Always` 状态与引导。
- `TrackStore`：本地持久化轨迹队列。
- `UploadWorker`：定时批量上传与失败重试。
- `GpsServiceFacade`：向 uni-app 暴露极薄接口。

## 权限时序
- 首次仅请求 `WhenInUse`。
- 不在程序里连续弹第二次权限框。
- 需要后台轨迹时，在设置页或专门引导页提示用户去系统设置开启“始终允许”。
- 未获取 `Always` 时，后台轨迹能力降级，但应用不得闪退。

## 对接改造点
- `App.vue`：iOS 不再主动调用 `uni.getLocation` / `uni.startLocationUpdate`。
- `LocationServiceV2.js`：iOS 只调原生适配层，不再自行处理权限预热与回退。
- `config.js`：保留 iOS 总开关与保护期开关，用于灰度控制。

## 实施顺序
1. 保持当前稳定模式，防止 iOS 闪退。
2. 新建独立 iOS 原生 GPS 服务骨架。
3. 打通原生 `start/stop/getState`。
4. 接入本地轨迹缓存与批量上传。
5. 再恢复 iOS 自动轨迹功能灰度验证。

## 验收标准
- 打开 App 不白屏、不闪退。
- 登录后不因 GPS 自动启动崩溃。
- 手动启动后可持续记录前台轨迹。
- 上传接口收到批量 GPS 数据。
- 未授权 `Always` 时稳定降级；已授权后再验证后台轨迹。
