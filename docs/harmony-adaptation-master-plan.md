# 鸿蒙适配正式规划方案

本文档用于在正式进入鸿蒙代码开发前，固定适配范围、开发顺序、测试方法和回归保护策略。目标是在不影响现有 Android/iOS 业务逻辑的前提下，为鸿蒙系统补齐等价能力。

本次复核基于当前源码的真实引用关系，而不是仅看 `uni_modules` 目录里安装了什么。结论是：项目里确实装了很多 uni-ui 组件和 UTS 插件，但真正影响鸿蒙适配的运行时能力集中在 GPS、推送、本地通知、文件选择、可信设备、OAuth、拍照上传、地图定位和少量 `plus.*` 原生调用。

鸿蒙端需要单独配置的模块和高德/腾讯地图取舍，详见 `docs/harmony-module-config-checklist.md`。主结论是：Android/iOS 现有高德原生配置不能直接平移到鸿蒙内置 map；鸿蒙地图优先按 uni-app 官方腾讯地图链路配置，高德 Web API 仅作为逆地理 HTTP 服务继续评估。

官方能力边界也需要提前固定：鸿蒙端不能按 Android/iOS 的 App-Plus 模式理解，`plus.*` 不能作为鸿蒙可用 API 继续扩散。后续开发要把 `APP-PLUS` 代码保留给 Android/iOS，把鸿蒙能力新增到 `APP-HARMONY` 或 UTS `app-harmony` 实现中。

## 一、核心原则

1. Android/iOS 现有链路不替换、不重写、不默认切换。
2. 鸿蒙能力以新增平台分支为主，优先使用 `APP-HARMONY` 条件编译和独立 provider。
3. 业务页面不直接调用平台 API，统一通过平台适配层访问定位、推送、通知、文件、设备可信等能力。
4. 每个鸿蒙能力必须有降级策略、测试入口、日志和验收标准。
5. 没有鸿蒙真机时可以启动开发，但后台 GPS、推送、相机、保活、通话等最终验收必须使用云真机或真实设备。
6. 第一阶段只处理鸿蒙编译和启动，不顺手清理历史插件，不改 Android/iOS 现有业务分支。

## 二、本次复核后的关键结论

### 2.0 官方限制和项目现状校准

1. 当前项目是 uni-app + Vue3，具备启动鸿蒙适配的基础，但现有 APP 端大量代码属于 App-Plus 运行模型。
2. 鸿蒙端不应直接依赖 `plus.android`、`plus.ios`、`plus.nativeObj`、`plus.webview`、`plus.net.XMLHttpRequest` 等能力。
3. `#ifdef APP-PLUS` 在鸿蒙端不会等价命中，不能指望现有 Android/iOS 原生分支自动复用。
4. UTS 插件即使存在 `utssdk/app-harmony` 目录，也只能说明“有候选实现”，不能说明已经满足当前业务的后台 GPS、保活、文件选择、通知和权限体验。
5. 第一阶段目标不是直接“100% 鸿蒙完整功能”，而是先做到鸿蒙包可编译、可启动、可登录、普通页面可跑；随后逐项补齐真实硬件能力。

### 2.1 真正有源码引用的 UTS/原生插件

| 插件/模块 | 实际引用位置 | 当前用途 | 当前运行状态 | 鸿蒙影响 |
| --- | --- | --- | --- | --- |
| `xtf-gpslocation` | `utils/XtfGpsProvider.js` | Android/iOS 后台定位主链路 | 当前 Android/iOS 配置默认启用 | 高风险，鸿蒙需要改 wrapper，因为当前被 `APP-PLUS` 和 `typeof plus` 挡住 |
| `android-keeplive` | `utils/LocationServiceV2.js` | iOS 保活/定时器辅助，历史上也服务于后台定位稳定性 | iOS 配置中启用 | 高风险，鸿蒙等价性未知 |
| `uts-gps-tracker` | `utils/LocationServiceV2.js` | 原生 GPS 备用链路 | 当前 `enableNativeGpsTracking=false`，默认不走 | 中高风险，鸿蒙无实现，但不是当前默认主链路 |
| `uts-native-notification` | `App.vue` | 审批本地通知、通知权限、本地通知隐藏 | 当前 Android/iOS APP 端会使用 | 高风险，鸿蒙无实现 |
| `uts-trusted-device` | `utils/TrustedDeviceCrypto.js` | iOS 可信设备密钥能力 | iOS 优先尝试，失败有 WebCrypto 兜底 | 高风险，鸿蒙无实现 |
| `dh-choose-file` | `pages/customer/customer-add.vue`、`pages/customer/detail.vue`、`pages/customer/import.vue` | App 端选择 Excel、音频文件 | APP-PLUS 下优先使用 | 中风险，有 `app-harmony` 目录但需验证 |

### 2.2 安装了但当前未发现业务直接使用的 UTS/原生插件

| 插件/模块 | 状态判断 | 处理建议 |
| --- | --- | --- |
| `uts-excel-file-picker` | 目录存在，但当前 Excel 选择实际走 `dh-choose-file` 和 `uni.chooseFile` 兜底 | 鸿蒙第一阶段不作为阻塞项，不要迁移它 |
| `Netease-Call-Plugin` | `nativeplugins` 目录存在，但 `manifest.json` 的 `nativePlugins` 为空，源码未发现 `requireNativePlugin` 调用 | 当前不算运行时依赖。若后续要自动通话录音，再单独立项 |
| 多数 uni-ui 模块 | 目录存在，但页面未使用 | 不作为鸿蒙原生风险处理 |

### 2.2.1 带 `app-harmony` 目录的插件也必须黑盒验证

本次复核发现：

| 插件 | `utssdk/app-harmony` | 可读源码状态 | 初步判断 |
| --- | --- | --- | --- |
| `xtf-gpslocation` | 有 | `index.uts` 内容不可读，疑似加密/混淆；`module.json5` 申请了定位、后台定位和后台运行权限 | 可以作为鸿蒙后台 GPS 第一候选，但不能直接判定可用 |
| `android-keeplive` | 有 | `index.uts` 内容不可读，`module.json5` 申请 `KEEP_BACKGROUND_RUNNING` | 可以作为后台运行候选，但保活语义必须重新实测 |
| `dh-choose-file` | 有 | `index.uts` 内容不可读，`config.json` 无额外依赖 | 可以作为文件选择第一候选，但 Excel/音频路径和上传必须实测 |

因此方案里不能写成“这些插件已经支持鸿蒙”，只能写成“优先验证这些插件的鸿蒙实现”。如果编译失败、权限不通过、后台行为不稳定，必须切换到自研 Harmony provider 或降级方案。

### 2.3 实际用到的 uni-ui 组件

源码页面中实际出现的 uni-ui 标签统计：

| 组件 | 使用情况 | 鸿蒙影响 |
| --- | --- | --- |
| `uni-icons` | 大量使用，约 143 处 | UI 组件风险低，重点看编译和样式 |
| `uni-popup` | 客户筛选、我的页面、薪资弹层等 | UI 组件风险低到中 |
| `uni-drawer` | 销售 AI 页面抽屉 | UI 组件风险低到中 |
| `uni-grid` / `uni-grid-item` | 工作台网格 | UI 组件风险低 |
| `uni-section` | 工作台分区，项目也有本地 `components/uni-section` | 风险低 |
| `uni-card` | 文本查看页 | 风险低 |
| `uni-link` | 关于页链接 | 风险低 |
| `uni-swiper-dot` | 工作台轮播点 | 风险低 |

未在业务页面直接出现的组件，例如 `uni-calendar`、`uni-datetime-picker`、`uni-data-picker`、`uni-data-select`、`uni-forms`、`uni-table` 等，不能直接算作当前业务阻塞项。它们可以先保留，不要为了鸿蒙第一阶段去清理。

补充说明：`uni_modules` 里部分 uni-ui 组件内部有 `uni.requireNativePlugin('dom')`、`BindingX`、`animation` 等历史 nvue 相关调用。当前它们不是业务直接写的原生插件调用，第一阶段不主动改；如果鸿蒙编译因此报错，再按组件实际使用页面逐个处理。

## 三、当前 APP 实际技术链路

| 技术/能力 | 当前实现 | 鸿蒙适配判断 |
| --- | --- | --- |
| 基础框架 | uni-app + Vue3，`manifest.json` 中 `vueVersion` 为 `3` | 具备鸿蒙适配基础 |
| APP 容器 | App-Plus，存在大量 `APP-PLUS` 和 `plus.*` 逻辑 | 鸿蒙不会等价命中，需要新增 `APP-HARMONY` 分支 |
| GPS 实时轨迹 | `LocationServiceV2` + `XtfGpsProvider` + `xtf-gpslocation`，15 秒采集，60 秒上传，断网缓存 | 最大风险点，必须拆 provider |
| GPS 备用链路 | `uts-gps-tracker`，当前开关默认关闭 | 鸿蒙第一阶段可不迁移，后续作为候选 |
| 前台打卡定位 | 页面中 `uni.getLocation`，地图使用 `<map>` 组件，高德 Web API 做逆地理 | 需要验证鸿蒙定位、地图组件和坐标系 |
| 位置风险检测 | `LocationRiskCollector.js` 读取 Android 开发者模式、模拟定位、Wi-Fi 信息 | 鸿蒙要重新定义等价风险指标 |
| 推送 | `uni.getPushClientId`、`uni.onPushMessage`、`registerCid`，后端当前只区分 android/ios | 鸿蒙需新增 `platform=harmony` 和华为推送通道 |
| 本地通知 | `uts-native-notification`，审批提醒 60 秒轮询 | 鸿蒙需补本地通知或改为推送/应用内提醒 |
| 文件选择 | APP 端优先 `dh-choose-file`，H5/其他端兜底 `uni.chooseFile` | 鸿蒙优先验证 `dh-choose-file` 的 `app-harmony` |
| Excel 导入 | 选择 Excel 后走后端预览/导入接口 | 端侧只负责选文件和上传路径，风险主要是文件选择 |
| 录音上传 | 当前不是自动通话录音插件，主要是选择音频文件上传分析 | 鸿蒙需要保证音频文件选择和上传即可 |
| 通话功能 | 当前主要是手工新增通话、上传录音、AI 分析、拨打电话按钮 | `Netease-Call-Plugin` 当前未接入，不是第一阶段阻塞项 |
| 可信设备 | Android KeyStore + iOS UTS/ WebCrypto 兜底 + 后端注册/签名 | 鸿蒙需新增密钥和签名 provider |
| OAuth 登录 | 微信 `uni.login(provider:'weixin')`，Apple 仅 iOS 显示 | 鸿蒙需确认是否保留微信登录，Apple 不显示 |
| 图片/拍照 | `uni.chooseImage({ sourceType:['camera'] })` 用于打卡、补卡、设备风险凭证、头像 | 鸿蒙需验证相机权限和文件路径 |
| 上传 | `utils/upload.js` 使用 `uni.uploadFile` | 鸿蒙需要验证上传文件路径兼容 |
| SSE/流式请求 | `api/salesAgent.js` 在 APP 端可走 `plus.net.XMLHttpRequest` | 鸿蒙需补 HARMONY 或统一 fetch/request 兜底 |
| 权限引导 | `PermissionGuide.js` 大量 Android 设置页跳转 | 鸿蒙需新增权限引导，不影响 Android/iOS |

### 3.1 需要优先隔离的 `plus.*` 能力

这些调用不是“功能点小修”，而是鸿蒙编译和运行风险：

| 能力 | 位置 | 当前用途 | 鸿蒙处理 |
| --- | --- | --- | --- |
| `plus.android.*` | `LocationServiceV2.js`、`PermissionGuide.js`、`LocationRiskCollector.js`、考勤页面等 | Android 原生定位、权限、设置页、风险检测 | 保留 Android 分支；新增鸿蒙权限/风险 provider |
| `plus.nativeObj.View`、`plus.webview` | `App.vue` | 应用内审批横幅 | 鸿蒙改用普通页面组件或应用内通知组件 |
| `plus.net.XMLHttpRequest` | `api/salesAgent.js` | 销售 AI 流式请求 | 新增 Harmony/标准请求 fallback，不能直接复用 |
| `plus.ios.*` | `LocationServiceV2.js` 等 | iOS 定位权限、诊断 | 保留 iOS 分支；鸿蒙不进入 |

## 四、能力分级

### A 级：鸿蒙首批必须解决

这些能力会直接决定鸿蒙包是否可用：

1. 编译和启动：处理 `APP-PLUS`、`plus.*`、不可用原生 import。
2. 登录和接口请求。
3. 基础页面路由和 tab。
4. 前台定位和考勤打卡。
5. 文件上传、图片上传。
6. 推送 token 绑定的兼容设计。

### B 级：鸿蒙功能完整性必须补齐

这些能力决定能否“100% 跑通”：

1. 后台 GPS 轨迹。
2. 审批通知。
3. 可信设备注册和签名。
4. 位置风险检测。
5. 音频文件选择和通话记录分析。
6. 权限引导。

### C 级：存在但不作为第一阶段阻塞

这些能力当前不是主运行链路，先标记不动：

1. `uts-gps-tracker` 原生 GPS 备用链路。
2. `uts-excel-file-picker`。
3. `Netease-Call-Plugin`。
4. 未被业务页面直接使用的 uni-ui 组件。
5. `Barcode`、`Record` 等 manifest 中启用但源码未发现直接调用的模块。

## 五、插件鸿蒙支持情况

| 插件/模块 | Android | iOS | 鸿蒙目录 | 实际使用状态 | 处理方案 |
| --- | --- | --- | --- | --- | --- |
| `xtf-gpslocation` | 有 | 有 | 有 | 当前默认 GPS 主链路 | 必须黑盒验证。先改 wrapper，让鸿蒙能进入插件；若不稳定，改自研 `HarmonyGpsProvider` |
| `android-keeplive` | 有 | 有 | 有 | 当前 iOS 辅助保活链路 | 只能作为候选能力，不直接复用概念，鸿蒙用后台/长时任务模型重新评估 |
| `dh-choose-file` | 有 | 有 | 有 | Excel 和音频选择实际使用 | 优先黑盒验证。若不可用，再补 Harmony 文件 provider |
| `uts-gps-tracker` | 有 | 有 | 无 | 备用链路，当前开关关闭 | 首阶段不迁移，后续考虑补 `app-harmony` |
| `uts-native-notification` | 有 | 有 | 无 | 审批本地通知实际使用 | 必须补鸿蒙通知 provider 或改推送替代 |
| `uts-trusted-device` | 无 | 有 | 无 | iOS 可信设备实际使用 | 鸿蒙需新增独立可信设备 provider |
| `uts-excel-file-picker` | 有 | 有 | 无 | 未发现当前业务直接使用 | 暂不处理 |
| `Netease-Call-Plugin` | 有 | 无 | 无 | 存在但未接入运行链路 | 暂不处理；若产品要自动通话录音再立项 |

结论：目前真正可以优先试跑的鸿蒙插件只有 `xtf-gpslocation`、`android-keeplive`、`dh-choose-file`。但它们都必须以“编译通过 + 模拟器启动 + 云真机长测”三步验收，不能仅凭目录存在就宣布支持。

## 六、Android/iOS 不回归策略

所有鸿蒙改造必须遵守以下规则：

1. 不修改现有 Android/iOS provider 行为，除非发现明确缺陷并经过确认。
2. 鸿蒙实现新增文件，不覆盖现有文件，例如：
   - `utils/platform/location/HarmonyGpsProvider.uts`
   - `utils/platform/push/HarmonyPushProvider.uts`
   - `utils/platform/notification/HarmonyNotificationProvider.uts`
   - `utils/platform/device/HarmonyTrustedDeviceProvider.uts`
3. 保持现有 Android/iOS 默认路径：
   - Android 继续使用当前 `xtf-gpslocation` 默认链路。
   - iOS 继续使用当前 `xtf-gpslocation`、`android-keeplive` 和诊断开关。
   - `uts-gps-tracker` 仍由现有开关控制，不因鸿蒙适配改变。
4. 平台判断只能增量添加：
   - 原有 `platform === 'android'` 行为不变。
   - 原有 `platform === 'ios'` 行为不变。
   - 只新增 `platform === 'harmony'` 或 `APP-HARMONY` 分支。
5. 共享适配器遇到未支持能力时，返回明确的 unsupported 结果，不直接抛异常导致页面崩溃。
6. 每次合并鸿蒙改动前，Android/iOS 冒烟测试必须通过。
7. 不删除历史插件目录，不改 manifest 现有 Android/iOS 配置，不改后端接口字段语义；若要扩展，只新增字段。

## 七、目标架构

新增平台适配层，逐步把直接平台调用收敛到统一入口：

```text
utils/platform/
  index.js
  location/
    index.js
    AndroidGpsProvider.js
    IosGpsProvider.js
    HarmonyGpsProvider.uts
    MockGpsProvider.js
  push/
    index.js
    AndroidIosPushProvider.js
    HarmonyPushProvider.uts
    MockPushProvider.js
  notification/
    index.js
    AndroidIosNotificationProvider.js
    HarmonyNotificationProvider.uts
    InAppNotificationFallback.js
  permission/
    index.js
    AndroidIosPermissionProvider.js
    HarmonyPermissionProvider.uts
  device/
    index.js
    AndroidIosTrustedDeviceProvider.js
    HarmonyTrustedDeviceProvider.uts
  file/
    index.js
    AndroidIosFileProvider.js
    HarmonyFileProvider.uts
  network/
    index.js
    AppPlusStreamProvider.js
    HarmonyStreamProvider.uts
    StandardRequestFallback.js
```

第一阶段接入时要保持范围很窄：

1. 先新增适配器导出。
2. 仅让鸿蒙分支调用新 provider。
3. Android/iOS 继续走原有实现。
4. 等回归测试通过后，再考虑是否清理旧代码。

## 八、开发阶段规划

### 阶段 0：环境和基线

交付物：

- 安装并记录 HBuilderX、DevEco Studio 版本。
- 配置鸿蒙构建输出路径，例如 `D:/harmony-dev`，避免路径过长。
- 确定 `harmony-configs` 使用策略。
- 记录当前 Android/iOS 已知可用构建状态。
- 记录当前配置开关：Android/iOS 默认 `enableXtfGpsTracking=true`、`enableNativeGpsTracking=false`。

退出标准：

- Android/iOS 打包方式不变。
- 鸿蒙编译阻断项已列出。

### 阶段 1：鸿蒙基础包

范围：

- 让应用壳在 DevEco 模拟器中编译、安装、启动。
- 处理 `APP-PLUS`、`plus.*`、不可用原生插件导致的编译问题。
- 暂不启用后台 GPS、原生通知、可信设备、网易通话。
- 对不支持能力返回 unsupported 或使用 mock。

退出标准：

- 应用能在模拟器启动。
- 登录页能打开。
- 能完成登录和普通接口请求。
- Android/iOS 行为没有变化。

### 阶段 2：平台适配层

范围：

- 新增平台适配层目录。
- 增加 GPS、推送、权限、通知、文件、设备可信的 mock provider。
- 先只让鸿蒙入口走适配层。
- 把 `plus.net.XMLHttpRequest` 相关流式请求列入网络 provider。

退出标准：

- 鸿蒙端可调用 mock GPS、mock 推送、mock 文件选择。
- Android/iOS 仍继续使用原实现。

### 阶段 3：前台定位、地图和打卡

范围：

- 验证鸿蒙 `uni.getLocation` 或鸿蒙原生定位。
- 验证 `<map>` 组件和轨迹显示。
- 验证高德 Web API 逆地理请求。
- 验证打卡拍照和上传。

验收标准：

- 前台打卡能获取有效经纬度。
- 坐标按地图展示需要统一到 GCJ-02。
- 打卡照片路径可上传。
- Android/iOS 打卡行为不变。

### 阶段 4：后台 GPS 轨迹

范围：

- 优先验证 `xtf-gpslocation` 的 `app-harmony` 是否真实可用。
- 如果不可用或不稳定，新增自研 `HarmonyGpsProvider`。
- 保留现有缓存、批量上传、断网补传逻辑。
- 位置风险检测新增鸿蒙分支，不复用 Android 设置项读取逻辑。

GPS 验收标准：

- 15 秒采集一次。
- 60 秒批量上传一次。
- 离线时能缓存轨迹。
- 网络恢复后能批量补传。
- 云真机或真实设备后台连续测试至少 4 小时。

### 阶段 5：推送和通知

范围：

- 新增鸿蒙推送 token provider。
- 后端绑定接口支持 `platform=harmony`。
- 新增鸿蒙本地通知 provider，或采用“系统推送 + 应用内提醒”降级方案。
- 审批通知继续保持 60 秒轮询逻辑，但鸿蒙的展示层单独实现。

验收标准：

- token 绑定和解绑正常。
- 推送接收和点击跳转正常。
- 审批人和申请人的审批提醒正常。
- Android/iOS 推送绑定格式保持兼容。

### 阶段 6：文件、音频、Excel、相机

范围：

- 验证 `dh-choose-file` 在鸿蒙端是否可用。
- Excel 导入继续走当前后端预览接口。
- 通话录音分析继续走“选择音频文件 + 上传分析”模式。
- 验证头像、打卡、补卡、风险凭证拍照上传。

验收标准：

- Excel 文件能选择并上传预览。
- 音频文件能选择并上传分析。
- 图片能拍照、预览和上传。
- Android/iOS 文件选择逻辑不变。

### 阶段 7：可信设备

范围：

- 新增鸿蒙可信设备 provider。
- 实现设备标识、密钥生成、公钥注册、nonce 签名。
- 后端兼容 `platform=harmony`。

验收标准：

- 可信设备注册成功。
- 后端签名验证成功。
- 换设备、解绑、拒绝设备流程正常。
- Android/iOS 的设备拒绝、解绑、换设备逻辑不变。

### 阶段 8：通话能力确认

当前源码显示：`Netease-Call-Plugin` 目录存在，但未接入 manifest，业务里主要是手工通话记录、拨号、选择录音文件上传分析。  

因此第一阶段不按“网易云信原生插件迁移”处理。只有当产品目标明确要求“鸿蒙端自动通话录音/原生通话 SDK”时，才单独立项：

1. 确认网易云信是否提供满足当前需求的 HarmonyOS/NEXT SDK。
2. 若有，开发鸿蒙原生插件。
3. 若没有，保留当前“文件上传分析”模式，或更换厂商。

## 九、没有鸿蒙真机时的测试方案

### 9.1 本地单元测试和 Mock 测试

| 测试区域 | 方法 |
| --- | --- |
| GPS 上传 | 用固定轨迹回放到缓存/上传逻辑 |
| 推送 | 模拟 receive/click payload 和页面跳转 |
| 权限 | 模拟允许、拒绝、永久拒绝 |
| 可信设备 | 模拟密钥、nonce 签名、后端响应 |
| 弱网 | 模拟请求失败、重试、恢复 |
| 通知 | 验证 provider 收到正确标题、内容和跳转参数 |
| 文件选择 | 用 mock 文件路径验证 Excel/音频上传流程 |

### 9.2 DevEco 模拟器测试

可测试：

- 应用启动。
- 页面渲染。
- 登录和接口请求。
- tab 切换和路由跳转。
- 普通表单。
- 部分基础权限弹窗。
- mock GPS 和 mock 推送页面。

不能只靠模拟器验证：

- 后台 GPS。
- 锁屏行为。
- 推送到达率。
- 相机真实拍照。
- 厂商原生插件。
- 功耗和保活。

### 9.3 云真机测试

由于目前没有本地鸿蒙真机，最终硬件能力必须使用云真机或内测设备：

1. 使用 AppGallery Connect 云调试做手工验证。
2. 使用 AppGallery Connect 云测试做兼容性、稳定性、性能报告。
3. 找 1 到 3 名真实鸿蒙用户做长时间 GPS 内测。

必须上云真机或真实设备的场景：

- 前台运行 30 分钟。
- 后台 GPS 连续 4 小时。
- 锁屏 30 分钟继续轨迹。
- 弱网、断网、网络恢复。
- 前台、后台、杀进程状态下接收推送。
- 拍照上传。
- 文件选择上传。
- 通知权限拒绝和重新开启。
- 可信设备注册和换设备。

## 十、鸿蒙测试模式设计

后续开发时增加开发专用测试模式：

```text
HARMONY_TEST_MODE=true
```

能力：

- GPS 轨迹回放。
- 推送 payload 模拟器。
- 权限状态切换。
- 设备签名 mock。
- 网络失败开关。
- 文件选择 mock。
- 平台适配器健康检查页面。

该模式必须只在开发包或测试包开启，生产包隐藏。

## 十一、发布门禁

鸿蒙发布前必须全部通过：

- Android 冒烟测试通过。
- iOS 冒烟测试通过。
- 鸿蒙模拟器冒烟测试通过。
- 鸿蒙云真机/真实设备 GPS 测试通过。
- 鸿蒙推送测试通过。
- 拍照和文件上传通过。
- Excel 和音频文件选择通过。
- 可信设备通过。
- 通话能力是否需要原生 SDK 已确认。
- 隐私权限说明已审核。
- 后端支持 `platform=harmony`。

## 十二、下一步

正式写运行时代码前，建议按以下顺序执行：

1. 创建 `harmony-readiness` 分支。
2. 记录当前 Android/iOS 已知可用构建状态。
3. 新增平台适配层骨架和 no-op provider。
4. 尝试一次鸿蒙 compile-only 构建。
5. 只修复鸿蒙分支的编译阻断问题。
6. 每修一个鸿蒙编译阻断，都确认 Android/iOS 分支没有被改动。

第一个实现里程碑不应该改变 Android/iOS 行为。目标只是证明鸿蒙可以构建和启动，不支持的能力先禁用或 mock。

## 十三、正式开发前冻结清单

进入代码开发前，必须先确认以下内容已经冻结：

| 项目 | 冻结内容 | 目的 |
| --- | --- | --- |
| Android/iOS 基线 | 当前可用构建包、登录、GPS、推送、文件上传、可信设备流程 | 后续每次改动都有回归对照 |
| 鸿蒙目标版本 | HBuilderX、DevEco Studio、鸿蒙 SDK/API 版本 | 避免因为工具链变化反复返工 |
| 插件候选清单 | 只把 `xtf-gpslocation`、`android-keeplive`、`dh-choose-file` 作为首批黑盒验证插件 | 避免把历史插件误纳入开发范围 |
| Mock 模式 | `HARMONY_TEST_MODE` 的开关、入口页和测试数据 | 没有真机时保障页面和业务流先跑通 |
| 后端字段 | 新增 `platform=harmony`，不改变 android/ios 字段含义 | 避免影响现有 APP 用户 |
| 发布门禁 | Android/iOS 冒烟、鸿蒙模拟器、鸿蒙云真机 | 防止鸿蒙适配拖垮现有业务 |

第一轮代码开发建议只做三件事：

1. 新增平台识别和 no-op provider。
2. 让鸿蒙分支遇到不支持能力时返回 `unsupported`，页面不崩。
3. 让 Android/iOS 继续走原文件、原函数、原配置开关。

暂时不要做的事：

1. 不清理历史插件。
2. 不重构 `LocationServiceV2.js` 的 Android/iOS 主流程。
3. 不改现有 Android/iOS push CID 绑定语义。
4. 不把鸿蒙 mock 逻辑放进生产包。
5. 不承诺仅靠模拟器完成后台 GPS、推送到达率和保活验收。
