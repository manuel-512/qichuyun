## 1.6.1（2026-04-19）
### 新增功能
- **调试日志控制**
  - 新增 `setDebugLogEnabled(enabled)` 方法，控制是否输出调试日志
  - 新增 `isDebugLogEnabled()` 方法，获取调试日志开关状态
  - 默认关闭调试日志，仅输出错误日志

- **定位轮询间隔配置**
  - 新增 `setLocationPollingInterval(intervalMs)` 方法，自定义定位轮询间隔
  - 新增 `getLocationPollingInterval()` 方法，获取当前轮询间隔
  - 最小间隔限制为 1000ms，防止频繁定位消耗电量

### 问题修复
- **UTS 类型转换问题修复**
  - 修复 `java.lang.Integer cannot be cast to java.lang.Long` 类型转换错误
  - 修复 `java.lang.Float cannot be cast to java.lang.Integer` 类型转换错误
  - 使用 `.toLong()` 替代 `as Long` 进行类型转换
  - 使用 `java.lang.Math.round()` 进行 Float 到 Int 的安全转换

- **Map 类型兼容性问题修复**
  - 修复 `hasPermissions()` 返回的 Map 类型在 JS 端无法访问的问题
  - 将 `Map<string, boolean>` 改为 `UTSJSONObject`，支持 JS 端直接属性访问

- **调试日志开关失效问题修复**
  - 将定位模块中的调试日志从 `console.log` 改为 `debugLog` 函数
  - 确保调试日志开关能正确控制日志输出

### 技术优化
- 遵循 UTS 编译器已知问题规范，避免类型转换陷阱
- 优化日志输出，区分调试日志和错误日志
## 1.6.0（2026-04-19）
### 新增后台持续定位模块
- **新增定位相关API**
  - 新增 `setLocationConfig(config)` 方法，支持配置定位精度优先级、更新间隔、最小距离
  - 新增 `startLocationUpdates(callback, errorCallback)` 方法，开始持续定位
  - 新增 `stopLocationUpdates()` 方法，停止定位
  - 新增 `getLastKnownLocation()` 方法，获取最后已知位置
  - 新增 `isLocationEnabled()` 方法，检查定位服务是否开启
  - 新增 `requestLocationPermission()` 方法，请求定位权限
  - 新增 `onNetworkStatusChange(callback)` 方法，监听网络状态变化

- **新增定位相关类型**
  - 新增 `LocationInfo` 类型，包含经纬度、海拔、精度、速度、方向、时间戳、提供者
  - 新增 `LocationConfig` 类型，包含精度优先级、更新间隔、最小更新距离
  - 新增 `LocationCallback` 类型，定位结果回调
  - 新增 `LocationErrorCallback` 类型，定位错误回调
  - 新增 `NetworkStatusCallback` 类型，网络状态变化回调

- **新增定位模块文件**
  - 新增 `app-android/location.uts`，Android平台定位实现
  - 新增 `app-ios/location.uts`，iOS平台定位实现
  - 新增 `app-harmony/location.uts`，鸿蒙平台定位实现

- **智能定位策略**
  - Android：同时启用GPS和Network定位提供者，非优先级选择机制
  - Android：实时监测网络状态变化，动态调整定位策略
  - Android：智能位置选择算法，综合考虑精度和时间戳选择最佳位置
  - iOS：使用CLLocationManager实现后台持续定位
  - iOS：配置activityType为导航类型，提高GPS优先级
  - iOS：启用allowsBackgroundLocationUpdates，支持后台定位
  - 鸿蒙：使用geoLocationManager实现持续定位
  - 鸿蒙：支持定位场景配置（导航/自动导航/日常生活）
  - 三端统一：无论有网/无网环境，自动选择最佳定位方案

- **极限环境适应性**
  - 无网络环境下仍可获取GPS定位数据
  - 应用后台运行状态下稳定定位
  - 设备息屏状态下定位服务不中断
  - 智能电量优化：精度优先级可配置，低功耗模式降低电量消耗

- **新增定位相关权限配置**
  - Android: 新增 `ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION`、`ACCESS_BACKGROUND_LOCATION` 权限
  - iOS: 新增后台定位模式（`location`）及定位权限描述（`NSLocationWhenInUseUsageDescription`、`NSLocationAlwaysAndWhenInUseUsageDescription`、`NSLocationAlwaysUsageDescription`）
  - 鸿蒙: 新增 `APPROXIMATELY_LOCATION`、`LOCATION`、`LOCATION_IN_BACKGROUND` 权限

- **新增错误码**
  - 新增 `9010008` 错误码：定位服务未启用
  - 新增 `9010009` 错误码：定位权限未授予

- **网络状态监听增强**
  - Android：网络状态变化时同步通知定位模块，动态重启定位提供者
  - 新增 `onNetworkStatusChange` 回调，支持前端监听网络状态变化

## 1.5.0（2026-04-19）
### 移除定位模块
- **移除定位相关API**
  - 移除 `setLocationConfig(config)` 方法
  - 移除 `startLocationUpdates(callback, errorCallback)` 方法
  - 移除 `stopLocationUpdates()` 方法
  - 移除 `getLastKnownLocation()` 方法
  - 移除 `isLocationEnabled()` 方法
  - 移除 `requestLocationPermission()` 方法

- **移除定位相关类型**
  - 移除 `LocationInfo` 类型
  - 移除 `LocationConfig` 类型
  - 移除 `LocationCallback` 类型
  - 移除 `LocationErrorCallback` 类型

- **移除定位模块文件**
  - 移除 `app-android/location.uts`
  - 移除 `app-ios/location.uts`
  - 移除 `app-harmony/location.uts`

- **移除定位相关权限配置**
  - Android: 移除 `ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION`、`ACCESS_BACKGROUND_LOCATION` 权限
  - iOS: 移除后台定位模式（`location`）及定位权限描述（`NSLocationAlwaysUsageDescription`、`NSLocationAlwaysAndWhenInUseUsageDescription`、`NSLocationWhenInUseUsageDescription`）
  - 鸿蒙: 移除 `APPROXIMATELY_LOCATION`、`LOCATION`、`LOCATION_IN_BACKGROUND` 权限

- **保留权限管理中的定位权限类型**
  - `PermissionType` 中保留 `location`、`location_always`、`background_location` 类型
  - 权限检查和请求功能仍可通过权限管理模块使用

## 1.4.1（2026-04-18）
### UTS 编译器兼容性修复
- **修复 iOS 平台编译错误**
  - 修复 `performSelector` Swift 命名参数语法问题
  - 改用 UTS 兼容的 `perform(selector)` 调用

- **修复 Android 平台编译错误**
  - 修复匿名类构造函数问题（UTS 不支持匿名类构造函数）
  - 将 `LocationListener` 匿名类改为命名类 `LocationListenerImpl`
  - 将 `Runnable` 匿名类改为命名类 `TimerRunnableImpl`
  - 修复 `shouldShowRequestPermissionRationale` 方法调用问题
  - 修复数组类型转换问题，使用 `toTypedArray()` 转换

- **代码规范优化**
  - 遵循 UTS 编译器已知问题规范
  - 移除不支持的语法模式
  - 确保三端代码一致性
## 1.4.0（2026-04-18）

### 代码架构重构
- **模块化重构**
  - 将三个平台的代码按功能模块拆分
  - `index.uts` 现在仅作为入口文件
  - 新增模块：`types.uts`、`notification.uts`、`wakelock.uts`、`location.uts`、`permission.uts`、`timer.uts`
  - Android 平台额外新增：`music.uts`、`receiver.uts`
  - 提高代码可维护性和可读性

### 多端一致性改进
- **iOS 通知功能实现**
  - 实现本地通知发送功能（使用 UserNotifications 框架）
  - 支持通知标题、内容、声音设置
  - 支持通知更新和取消
  - 支持通知附属数据传递

- **iOS 唤醒锁功能实现**
  - 使用后台任务（beginBackgroundTask）实现唤醒锁
  - 支持超时自动释放
  - 与 Android 唤醒锁行为一致

- **iOS 其他功能改进**
  - `doStartApplicationWithPackageName` 支持打开 URL Scheme
  - `goAndroidSystemAppSetting` 支持打开应用设置
  - `toBackground` 实现应用切换到后台
  - 通知点击回调支持

- **鸿蒙平台完善**
  - 添加缺失的 14 个接口方法实现（定位、权限管理等）
  - 为所有回调方法添加 `@UTSJS.keepAlive` 装饰器
  - 完善接口实现，确保编译通过
  - 更新文档说明鸿蒙平台功能支持情况

- **鸿蒙平台定位功能实现**
  - 使用 `geoLocationManager` 实现后台持续定位
  - 支持 `isLocationEnabled()` 检查定位服务状态
  - 支持 `startLocationUpdates()` / `stopLocationUpdates()` 持续定位
  - 支持 `getLastKnownLocation()` 获取最后已知位置
  - 支持 `requestLocationPermission()` 请求定位权限

- **鸿蒙平台权限管理功能实现**
  - 使用 `abilityAccessCtrl` 实现权限检查和请求
  - 支持 `checkPermission()` 检查权限状态
  - 支持 `requestPermission()` 请求单个权限
  - 支持 `hasPermissions()` 批量检查权限
  - 支持 `requestPermissions()` 批量请求权限

- **版本号修复**
  - 修复 package.json 版本号与文档不一致问题

### 平台支持更新
| 功能 | Android | iOS | 鸿蒙 |
|------|:-------:|:---:|:----:|
| 通知相关 | ✅ | ✅ | ✅ |
| 唤醒锁 | ✅ | ✅ | ⚠️ |
| 通知点击回调 | ✅ | ✅ | ✅ |
| 打开应用设置 | ✅ | ✅ | ✅ |
| 切换到后台 | ✅ | ✅ | ⚠️ |
| 启动其他应用 | ✅ | ✅ | ⚠️ |
| 自启动 | ✅ | ⚠️ | ⚠️ |
| WiFi锁 | ✅ | ⚠️ | ⚠️ |
| 隐藏最近任务 | ✅ | ⚠️ | ⚠️ |
| 后台定位 | ✅ | ✅ | ✅ |
| 权限管理 | ✅ | ✅ | ✅ |

## 1.3.0（2026-04-18）

### 新增功能
- **权限管理模块**
  - 新增 `checkPermission(permission)` 方法，检查权限状态
  - 新增 `requestPermission(permission, callback)` 方法，请求单个权限
  - 新增 `hasPermissions(permissions)` 方法，批量检查权限
  - 新增 `requestPermissions(permissions, callback)` 方法，批量请求权限
  - 新增 `openPermissionSettings()` 方法，打开权限设置页面
  - 新增 `openBatteryOptimizationSettings()` 方法，打开电池优化设置页面
  - 新增 `openAppSettings()` 方法，打开应用设置页面
  - 新增 `openLocationSettings()` 方法，打开定位设置页面

- **支持的权限类型**
  - `location` - 定位权限（使用时）
  - `location_always` - 始终定位权限
  - `background_location` - 后台定位权限
  - `notification` - 通知权限
  - `battery_optimization` - 电池优化白名单（仅 Android）
  - `camera` - 相机权限
  - `microphone` - 麦克风权限
  - `storage` - 存储权限（仅 Android）
  - `phone` - 电话权限（仅 Android）
  - `contacts` - 通讯录权限

### 平台实现
- **Android**
  - 支持运行时权限请求
  - 支持通知权限检查（Android 7.0+）
  - 支持电池优化白名单检查和设置
  - 支持打开各种系统设置页面
  
- **iOS**
  - 支持定位权限检查和请求
  - 支持通知权限检查和请求
  - 支持相机、麦克风、通讯录权限
  - 支持打开系统设置页面

## 1.2.2（2026-04-18）

### 优化改进
- **智能定位策略**
  - Android：始终同时启用 GPS 和 Network 定位提供者，不再根据 priority 选择
  - Android：添加网络状态监听，实时感知网络连接变化
  - Android：智能位置选择算法，综合考虑精度和时间戳选择最佳位置
  - 无论有网/无网环境，自动选择最佳定位方案
  - 无需手动切换，系统自动适配

- **位置选择算法优化**
  - 优先选择精度更高的位置
  - 时间较新且精度相近时更新位置
  - 超过30秒自动更新位置
  - 超过60秒强制更新位置
  - 添加位置忽略日志，便于调试

### 技术实现
- 新增 `NetworkBroadcastReceiver` 类监听网络状态变化
- 新增 `onNetworkChanged` 方法处理网络状态变化
- 优化 `onLocationChanged` 方法的位置选择逻辑
- 移除 priority 对 Provider 选择的影响，始终启用所有可用 Provider

## 1.2.1（2026-04-18）

### 优化改进
- **离线定位支持**
  - Android：同时启用 GPS 和 Network 定位提供者，确保无网络环境下仍可定位
  - Android：GPS 定位不依赖网络，支持完全离线环境
  - iOS：添加 `activityType = CLActivityType.otherNavigation` 配置，优化 GPS 定位
  - iOS：GPS 卫星定位完全不依赖网络连接

- **多 Provider 并行定位**
  - Android 平台支持同时监听多个定位提供者
  - 自动选择最佳位置结果
  - 智能切换定位源

- **日志优化**
  - 添加详细的定位提供者状态日志
  - 位置更新时显示精度信息
  - Provider 状态变化时输出可读状态

### 技术实现
- Android：使用 Map 存储多个 LocationListener 实例
- Android：根据 priority 智能选择 Provider 启动顺序
- iOS：配置 activityType 为导航类型，提高 GPS 优先级

## 1.2.0（2026-04-18）

### 新增功能
- **后台持续定位功能**
  - 支持 Android/iOS 双平台后台持续定位
  - 新增 `setLocationConfig(config)` 方法，支持配置定位精度、更新间隔、最小距离
  - 新增 `startLocationUpdates(callback, errorCallback)` 方法，开始持续定位
  - 新增 `stopLocationUpdates()` 方法，停止定位
  - 新增 `getLastKnownLocation()` 方法，获取最后已知位置
  - 新增 `isLocationEnabled()` 方法，检查定位服务是否开启
  - 新增 `requestLocationPermission()` 方法，请求定位权限

- **定位配置支持**
  - 支持多种定位精度优先级（高精度、平衡、低功耗）
  - 支持自定义定位更新间隔（毫秒）
  - 支持最小更新距离配置（米）

- **权限配置**
  - Android: 新增 `ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION` 权限
  - iOS: 已内置后台定位权限描述和后台模式配置

### 技术实现
- Android 平台使用 `LocationManager` 实现定位功能
- iOS 平台使用 `CLLocationManager` 实现定位功能
- iOS 平台支持后台定位，配置 `allowsBackgroundLocationUpdates = true`

## 1.1.3（2026-03-17）

### 修复问题
- **iOS平台编译错误修复**
  - 移除 `AVAudioPlayer` 空构造函数调用，iOS不支持该构造方法
  - 修复 `AVAudioSession.Category.playback` 语法，改用字符串 `"AVAudioSessionCategoryPlayback"`
  - 移除 `NotificationCenter` 监听器注册（使用了不支持的 `NSSelectorFromString` 语法）
  - 简化后台音频实现，移除不支持的API调用

- **回调函数释放问题修复**
  - 为所有包含回调函数参数的方法添加 `@UTSJS.keepAlive` 装饰器
  - 修复的方法：
    - `onStartCSystemTimer` - 系统定时器回调
    - `startAleraTask` - Alarm定时器回调
    - `onAddBackgroundCallback` - 后台状态回调
    - `onAddScreenListenerCallback` - 屏幕状态回调
    - `onAddNotificationClickListener` - 通知点击回调
    - `onOpenNotificationSetting` - 通知设置回调

### 技术说明
- 根据 UTS 插件文档，HBuilderX 4.25+ 版本后，导出方法中的回调函数参数触发一次后会自动回收
- 使用 `@UTSJS.keepAlive` 装饰器可声明回调函数持续存活，支持多次触发

## 1.1.2（2026-03-16）

### 修复问题
- 修复iOS平台UTS语法兼容性问题
  - 移除Swift命名参数语法（如 `URL(string:)`、`Timer.scheduledTimer(withTimeInterval:)`）
  - 使用 `NSURL.URLWithString()` 替代 `URL(string:)`
  - 使用 ES6 标准 `setInterval`/`clearInterval` 实现定时器功能
- 修复Android平台UTS语法兼容性问题
  - 修复类名与导出函数冲突问题（`KeepLive` 类改名为 `KeepLiveImpl`）
  - 修复 `Icon.createWithResource` 参数类型问题
  - 修复 `List` 遍历问题，使用 `iterator()` 替代 `toArray()`
  - 修复 `CrashHandler` 接口实现，使用 `Throwable` 类型
  - 修复 `Notification.Builder` 链式调用问题
  - 修复多处 `number` 到 `Int`/`Long` 类型转换问题

### 优化改进
- iOS平台定时器使用标准ES6 API实现，提高兼容性
- Android平台前台服务通知使用 `Icon.createWithResource()` API
- 统一所有平台的定时器实现方式

## 1.1.1（2026-03-16）

### 修复问题
- 修复接口定义中方法名拼写错误：`onAddScrrenListenerCallback` → `onAddScreenListenerCallback`
- 修复Android平台Kotlin语法混用问题，移除`when`表达式改用标准`if-else`
- 修复Android平台字符串方法兼容性问题
- 修复Android平台匿名内部类this引用问题
- 修复iOS平台可选类型处理和时间戳计算问题
- 修复鸿蒙平台接口实现不完整问题

### 优化改进
- 统一所有平台接口实现，确保与`interface.uts`定义完全一致
- 优化Android平台BroadcastReceiver注册方式，兼容Android 13+
- 优化iOS平台后台任务管理逻辑
- 优化鸿蒙平台通知发布和后台任务管理

## 1.1.0（2026-03-15）

### 重大更新
- 完全重构插件架构，复刻自 android-keeplive 插件全部功能
- 新增鸿蒙(HarmonyOS)平台支持

### 新增功能
- **Android平台**
  - 前台服务通知保活 (ForegroundService)
  - 后台无声音乐保活
  - WakeLock 电源锁唤醒
  - WiFi锁保活
  - 系统定时器 (onStartCSystemTimer)
  - Alarm定时器 (startAleraTask)
  - 通知管理功能
  - 屏幕状态监听
  - 后台状态回调
  - 崩溃自动重启
  - 隐藏最近任务
  - 通过包名启动应用
  - 电池优化白名单引导
  - 自启动设置

- **iOS平台**
  - 后台音频保活
  - 后台任务管理
  - 系统定时器
  - 后台状态回调

- **鸿蒙平台**
  - 后台任务管理
  - 通知发布
  - 系统定时器

### 兼容性
- Android: API 21+ (Android 5.0+)
- iOS: iOS 12+
- HarmonyOS: API 10+
- HBuilderX: 3.6.8+
- uni-app x: 5.03+

## 1.0.0（2026-03-15）

### 新增功能
- 初始版本发布
- 支持 Android/iOS 双平台保活
- 实现前台服务通知、WakeLock电源锁等保活策略
