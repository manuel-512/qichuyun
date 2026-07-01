# 自研鸿蒙 GPS 原生链路规划方案

本文档用于在正式编写鸿蒙定位代码前，固定自研方案的架构边界、接口协议、实施顺序和验收标准。目标是在不影响现有 Android/iOS 功能架构的前提下，为鸿蒙端补齐前台定位、后台轨迹、本地缓存和批量上传能力。

## 1. 结论

自研鸿蒙定位能力应采用“新增平台能力层”的方式接入，而不是改写现有 Android/iOS 链路。

推荐方案：

```text
业务页面
  -> LocationServiceV2
    -> Android/iOS: 保持现有 XtfGpsProvider / uts-gps-tracker / keepalive 链路
    -> HarmonyOS: 新增 QcyHarmonyGpsProvider
      -> uni_modules/qcy-harmony-location
        -> utssdk/app-harmony 原生实现
          -> 定位权限
          -> 前台定位
          -> 后台任务
          -> 轨迹缓存
          -> 原生批量上传
```

核心判断：

1. Android/iOS 已有业务逻辑和原生插件链路不作为本次改造对象。
2. 鸿蒙端不能继续依赖普通授权或试用授权的加密插件作为核心后台 GPS 能力。
3. 后台轨迹不能依赖 JS 定时器，鸿蒙原生层必须能在 JS 暂停时继续采点、缓存和上传。
4. 鸿蒙能力必须通过条件编译和独立 provider 接入，防止污染 Android/iOS 构建路径。

## 2. 当前项目依据

当前项目中与本方案直接相关的文件：

| 文件 | 当前作用 | 本方案处理 |
| --- | --- | --- |
| `utils/LocationServiceV2.js` | GPS 业务主服务，含工作时段、本地缓存、上传逻辑 | 保留业务入口，新增鸿蒙 provider 分支 |
| `utils/XtfGpsProvider.js` | Android/iOS 当前 XTF 定位插件适配 | 不改默认行为 |
| `utils/platform/location/HarmonyGpsProvider.js` | 当前鸿蒙定位占位 provider | 后续替换为真实 provider 或保留为降级层 |
| `config.js` | 控制三端 GPS 和保活开关 | 新增/启用鸿蒙独立开关，不动 Android/iOS 默认值 |
| `harmony-configs/entry/src/main/module.json5` | 鸿蒙权限和后台模式配置 | 后续按自研插件所需权限补齐 |
| `uni_modules/xtf-gpslocation` | 第三方定位插件 | Android/iOS 保持现状，鸿蒙不再作为核心依赖 |
| `uni_modules/android-keeplive` | 第三方保活插件 | Android/iOS 保持现状，鸿蒙不再作为核心依赖 |

## 3. 不变更范围

本次自研鸿蒙 GPS 不能破坏以下内容：

1. Android/iOS 打卡、轨迹、后台定位、审批通知、文件上传等现有业务。
2. Android/iOS 的 `APP-PLUS` 分支和 `plus.android` / `plus.ios` 逻辑。
3. 现有后端 GPS 批量上传接口路径。
4. 现有页面结构和考勤业务流程。
5. 现有第三方插件目录，除非后续明确清理鸿蒙编译冲突。

## 4. 新增模块设计

### 4.1 JavaScript provider

新增：

```text
utils/platform/location/QcyHarmonyGpsProvider.js
```

职责：

1. 只负责 JS 层适配，不写业务判断。
2. 只在鸿蒙平台返回真实能力。
3. 将 `LocationServiceV2` 的启动参数转发给鸿蒙 UTS 插件。
4. 将原生回调标准化为现有业务可识别的位置对象。
5. 原生不可用时返回明确 unsupported，不让页面崩溃。

### 4.2 UTS 原生插件

新增：

```text
uni_modules/qcy-harmony-location/
  package.json
  index.uts
  utssdk/app-harmony/index.uts
  utssdk/app-harmony/module.json5
  docs/api.md
```

插件原则：

1. 必须是源码插件，不使用加密实现。
2. 只实现 `app-harmony`，Android/iOS 不从该插件取能力。
3. 插件内部用鸿蒙原生能力完成定位、后台任务、缓存和上传。
4. 所有对 JS 暴露的接口都保持薄封装。

## 5. 对外接口协议

建议导出以下函数：

```ts
requestPermission(): UTSJSONObject
openSettings(): UTSJSONObject
getCurrentLocation(callback: (event: UTSJSONObject) => void): UTSJSONObject
startTracking(options: UTSJSONObject, callback: (event: UTSJSONObject) => void): UTSJSONObject
stopTracking(): UTSJSONObject
getState(): UTSJSONObject
flushQueue(): UTSJSONObject
getPluginVersion(): string
```

### 5.1 startTracking options

```json
{
  "interval": 15000,
  "baseUrl": "https://qichucloud.cn/prod-api",
  "token": "Bearer xxx",
  "employeeId": "123",
  "trackMode": 1,
  "workStartTime": "09:00",
  "morningEndTime": "11:30",
  "afternoonStartTime": "13:30",
  "workEndTime": "17:30",
  "title": "GPS追踪中",
  "content": "正在后台记录位置信息"
}
```

### 5.2 原生回调事件

```json
{
  "type": "location",
  "success": true,
  "latitude": 30.123456,
  "longitude": 120.123456,
  "rawLatitude": 30.123456,
  "rawLongitude": 120.123456,
  "accuracy": 20,
  "speed": 0,
  "altitude": 0,
  "recordTime": "2026-06-07 09:30:15",
  "provider": "qcy-harmony-location",
  "coordinateSystem": "gcj02"
}
```

其他事件：

| type | 说明 |
| --- | --- |
| `start` | 原生追踪启动结果 |
| `permission` | 权限申请结果 |
| `location` | 定位点 |
| `cache` | 已写入本地队列 |
| `upload` | 批量上传结果 |
| `error` | 错误事件 |
| `stop` | 原生追踪停止 |

## 6. 原生层职责

鸿蒙原生插件必须承担以下能力：

1. 申请和检查定位权限。
2. 检查系统定位开关。
3. 前台单次定位。
4. 后台定时采集。
5. 按工作时段过滤轨迹。
6. 轨迹写入本地持久化队列。
7. 网络可用时批量上传。
8. 上传失败时保留队列并重试。
9. 向 JS 返回状态和关键日志。
10. 停止追踪时执行最后一次 flush。

重要约束：

1. JS 只作为启动器和 UI 反馈层。
2. 不依赖 `setInterval` 完成后台采点。
3. 不依赖页面存活完成上传。
4. 不把 token 长期明文暴露在日志中。
5. 不采集工作时段之外的位置。

## 7. 与 LocationServiceV2 的关系

`LocationServiceV2` 保留为业务总入口。

后续只新增鸿蒙判断：

```text
if HarmonyOS and harmonyRuntime.enableNativeGpsTracking:
  QcyHarmonyGpsProvider.startTracking(...)
else:
  保持现有 Android/iOS / JS 兼容链路
```

接入规则：

1. Android/iOS 原有开关不改。
2. 鸿蒙开关单独命名，例如 `harmonyRuntime.enableNativeGpsTracking`。
3. 鸿蒙启动失败只影响鸿蒙，不触发 Android/iOS 逻辑变更。
4. 鸿蒙 provider 输出的位置对象应兼容 `addToCache` 和页面回调格式。

## 8. 权限和后台能力规划

鸿蒙端至少需要评估以下权限和配置：

1. `ohos.permission.LOCATION`
2. `ohos.permission.APPROXIMATELY_LOCATION`
3. 后台定位相关权限和使用场景声明
4. `ohos.permission.KEEP_BACKGROUND_RUNNING`
5. 后台任务 `backgroundModes`
6. 网络权限 `ohos.permission.INTERNET`

注意：

1. 权限名称和后台模式以实际 DevEco/Harmony SDK 编译结果为准。
2. 不能把 Android 前台服务和鸿蒙后台任务简单等同。
3. 后台持续能力必须真机验证，模拟器只能做启动和基本接口验证。

## 9. 数据上传协议

继续使用现有接口：

```text
POST /system/gps/batch-upload
```

原生层上传的数据结构保持与现有前端一致：

```json
[
  {
    "employeeId": 123,
    "gpsLat": 30.123456,
    "gpsLng": 120.123456,
    "address": "",
    "accuracy": 20,
    "speed": 0,
    "recordTime": "2026-06-07 09:30:15",
    "trackMode": 1,
    "isSynced": 0
  }
]
```

建议后续后端可选增强：

| 字段 | 说明 |
| --- | --- |
| `platform` | `harmony` |
| `provider` | `qcy-harmony-location` |
| `coordinateSystem` | `gcj02` |
| `rawLat` / `rawLng` | 原始坐标，可选 |
| `deviceId` | 可信设备 ID，可选 |

后端增强不是第一阶段阻塞项，第一版应兼容现有接口。

## 10. UTF-8 和中文乱码治理

本项目已有部分文件在终端输出中出现中文乱码。后续必须按以下策略处理：

1. 新增文件统一使用 UTF-8 without BOM。
2. 不对全项目执行批量编码转换。
3. 修改已有中文文件前，先确认是“文件本身乱码”还是“终端解码乱码”。
4. 对 `manifest.json`、`config.js`、`.vue`、`.uts`、`.ets` 等文件禁止盲目重写。
5. 中文日志和中文提示只写入确认 UTF-8 的新增文件或已验证文件。
6. 对第三方插件目录中的加密/混淆文件不做编码修复。
7. 文档文件可以正常使用中文，但每次提交前检查读取结果。

建议验证方式：

```text
1. 用编辑器确认文件编码为 UTF-8。
2. 用 Node.js 或 PowerShell 读取目标文件，确认中文未变成问号或乱码。
3. 修改前后只比较目标文件，不让格式化工具批量改动无关文件。
```

## 11. 实施阶段

### 阶段 0：方案冻结

目标：

1. 固定本文档。
2. 明确不改 Android/iOS。
3. 明确鸿蒙 GPS 自研插件名称、接口和接入点。

验收：

1. 文档存在。
2. Android/iOS 改造范围为零。
3. 后续开发任务可以按阶段拆分。

### 阶段 1：无侵入骨架

目标：

1. 新增 `qcy-harmony-location` 插件骨架。
2. 新增 `QcyHarmonyGpsProvider`。
3. 只返回版本号、状态和 unsupported。
4. 不启用真实后台 GPS。

验收：

1. Android/iOS 单元测试和冒烟不受影响。
2. 鸿蒙构建不因新模块报错。
3. 鸿蒙页面不会因定位能力缺失崩溃。

### 阶段 2：鸿蒙前台定位

目标：

1. 实现权限申请。
2. 实现系统定位开关检查。
3. 实现单次前台定位。
4. 接入打卡定位。

验收：

1. 鸿蒙真机可授权。
2. 前台打卡能拿到经纬度和精度。
3. 权限拒绝时有明确降级提示。
4. Android/iOS 打卡结果不变。

### 阶段 3：本地轨迹队列

目标：

1. 原生层写入轨迹队列。
2. 支持查询队列长度。
3. 支持停止时 flush。
4. 支持异常重启后恢复未上传点。

验收：

1. 断网时轨迹不丢失。
2. 恢复网络后可继续上传。
3. 无效坐标不会入队。

### 阶段 4：后台采集和原生上传

目标：

1. 接入鸿蒙后台任务。
2. 按 `interval` 采集定位。
3. 按工作时段过滤。
4. 原生层批量上传。

验收：

1. 退后台 10 分钟后服务端能收到轨迹。
2. 锁屏 10 分钟后轨迹没有大面积断点。
3. 弱网/断网不会导致应用崩溃。
4. 停止追踪后不再采集。

### 阶段 5：灰度和验收

目标：

1. 增加鸿蒙 GPS 测试页。
2. 增加日志门禁。
3. 增加真机验收矩阵。
4. 小范围用户灰度。

验收：

1. G1 插件识别成功。
2. G2 原生服务启动成功。
3. G3 首条定位到达。
4. G4 上传成功。
5. G5 后台持续采点通过。

## 12. 测试矩阵

| 场景 | 验收目标 |
| --- | --- |
| 首次安装 | 权限申请流程正常 |
| 权限拒绝 | 不崩溃，有降级提示 |
| 前台打卡 | 经纬度、精度、地址链路正常 |
| 退后台 10 分钟 | 服务端有连续轨迹 |
| 锁屏 10 分钟 | 轨迹可持续或有明确系统限制日志 |
| 弱网 | 轨迹入队，上传稍后恢复 |
| 断网 | 不丢点，不崩溃 |
| 恢复网络 | 队列可批量上传 |
| 非工作时段 | 不采集或不入队 |
| 切换用户 | 旧用户轨迹停止，新用户重新启动 |
| 手动停止 | 停止定位并 flush |
| 应用重启 | 未上传队列可恢复 |
| Android/iOS 回归 | 原有定位业务不变 |

## 13. 风险和预案

| 风险 | 处理 |
| --- | --- |
| 鸿蒙后台任务不允许长时间持续 | 降低承诺，改为系统允许范围内的后台采集，并给业务降级提示 |
| 权限无法获得后台能力 | 前台打卡保底，后台轨迹显示未启用 |
| 原生上传 token 过期 | 上传失败入队，等待 JS 层刷新 token 后重启服务 |
| 坐标系不一致 | 原生层统一输出 `gcj02`，保留 raw 坐标可选 |
| 第三方加密插件冲突 | 鸿蒙构建路径不静态依赖第三方插件 |
| 中文乱码 | 只新增 UTF-8 文件，不批量转换旧文件 |
| Android/iOS 被误伤 | 所有接入使用 `APP-HARMONY` 和独立 provider |

## 14. 开发纪律

1. 每次只改一个平台能力点。
2. 每次修改后检查 Android/iOS 是否被触碰。
3. 鸿蒙代码只放在 `APP-HARMONY`、`app-harmony` 或 `utils/platform/location`。
4. 不在业务页面直接写鸿蒙原生调用。
5. 不在 `LocationServiceV2` 中扩散大量鸿蒙细节。
6. 不修改第三方插件加密文件。
7. 不用全局搜索替换处理编码问题。

## 15. 下一步任务

建议下一步先做阶段 1：

1. 新建 `uni_modules/qcy-harmony-location` 骨架。
2. 新建 `QcyHarmonyGpsProvider.js`。
3. 在 `LocationServiceV2` 中增加最小鸿蒙分支，但默认不开启真实 GPS。
4. 增加一个测试入口或日志，验证鸿蒙能识别插件版本。
5. 跑 Android/iOS 基础测试，确认没有回归。

阶段 1 完成后，再进入阶段 2 的前台定位实现。
