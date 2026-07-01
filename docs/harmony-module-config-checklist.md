# 鸿蒙单独配置清单

本文档只约束鸿蒙端配置和适配，不改变 Android/iOS 现有业务逻辑。当前统一包名为 `cn.qichuyun.app`，已在 `manifest.json` 的 `app-harmony.distribute.bundleName` 和 `harmony-configs/AppScope/app.json5` 中保持一致。

## 结论先行

1. Android/iOS 现有高德配置不能直接用于鸿蒙原生地图。
2. uni-app 鸿蒙端 `<map>`、`uni.getLocation`、`uni.openLocation`、`uni.chooseLocation` 目前官方配置链路是腾讯地图和系统定位，不是高德地图。
3. 项目里的高德 Web API Key 仍可用于 HTTP 逆地理编码，但它只是 Web 服务 Key，不等于鸿蒙原生地图 SDK Key。
4. 鸿蒙端需要腾讯地图 Key。当前项目实测不建议手工写入 `app-harmony.distribute.modules.uni-location/uni-map/uni-push`，否则 HBuilderX 可能生成缺失 HAR 的 ohpm 依赖。
5. 文件选择、拍照上传、普通上传已有 uni API 可用方向，但第三方 UTS 插件仍要逐个验证。
6. 后台 GPS、保活、本地通知、可信设备不是简单 manifest 勾选能解决，必须有鸿蒙 provider 或可验证的 UTS `app-harmony` 实现。

## 官方支持边界

截至本次核对：

- DCloud 的鸿蒙模块配置文档说明，HBuilderX 4.63 之前鸿蒙平台不会按使用情况自动添加模块；4.63 之后支持部分自动添加，但 provider 机制模块仍需要自行添加 provider 对应模块。
- DCloud 的鸿蒙模块配置文档里，系统定位对应 `uni-location.system`，地图对应 `uni-map.tencent`，推送对应 `uni-push`，华为登录对应 `uni-oauth.huawei`。但当前项目在手工写入这些模块后，HBuilderX 生成工程会引用本地 HAR，例如 `libs/uni_modules__uni_location_system.har`，而实际文件未生成，导致 `ohpm install` 失败。
- DCloud 的 uni-app 鸿蒙内置模块文档说明，`map` 组件、`getLocation`、`openLocation`、`chooseLocation` 依赖地图厂商，目前仅支持腾讯地图，并且腾讯地图 Key 可在 HBuilderX manifest 可视化界面配置。
- DCloud 文档给出的传统 uni-app 配置示例是 `app-plus.distribute.sdkConfigs.maps.qqmap.key`。但本项目 Android/iOS 云打包会校验 `app-plus.distribute.sdkConfigs.maps`，不能同时存在 `amap` 和 `qqmap`，否则会报“不能同时选择多个地图SDK”。
- DCloud 文档说明，鸿蒙编译时 `plus` 对象不可用，所以 `plus.android`、`plus.ios`、`plus.net`、`plus.webview` 这些能力不能作为鸿蒙实现方案。

参考：

- https://doc.dcloud.net.cn/uni-app-x/collocation/manifest-harmony.html
- https://uniapp.dcloud.io/tutorial/harmony/built-in-module.html
- https://doc.dcloud.net.cn/uni-app-x/component/map.html
- https://uniapp.dcloud.net.cn/tutorial/harmony/runbuild.html

## 当前项目实际用到的能力

| 能力 | 实际位置 | Android/iOS 当前状态 | 鸿蒙是否要单独配置 | 鸿蒙处理结论 |
| --- | --- | --- | --- | --- |
| 包名 | `manifest.json`、`harmony-configs/AppScope/app.json5` | Android/iOS 不受此节点影响 | 是 | 已统一为 `cn.qichuyun.app` |
| 签名证书 | `manifest.json -> app-harmony.distribute.signingConfigs` | Android/iOS 独立签名 | 是 | 本地调试可用，发布证书不要提交真实密码 |
| 前台定位 | `ClockTab.vue`、`clock.vue`、`LocationServiceV2.js`、`LocationRiskCollector.js` | 当前可走高德/系统定位和插件 | 是 | 配 `uni-location.system`，并配置鸿蒙定位权限 |
| 地图显示 | `ClockTab.vue`、`clock.vue`、`my-track.vue` 的 `<map>` | Android/iOS 使用高德 | 是 | 鸿蒙改走腾讯地图，需要 `uni-map.tencent` 模块和腾讯地图 Key |
| 高德逆地理 | `ClockTab.vue` 调用 `https://restapi.amap.com/v3/geocode/regeo` | 当前 Web API 可用 | 否，但要校验 Key | 可继续保留，只是 HTTP 服务，不负责地图组件 |
| 后台 GPS | `LocationServiceV2.js`、`XtfGpsProvider.js`、`xtf-gpslocation` | Android/iOS 当前主链路 | 是 | 先黑盒验证 `xtf-gpslocation/app-harmony`，失败则自研 provider |
| 保活/后台运行 | `android-keeplive`、`LocationServiceV2.js` | Android/iOS 有历史链路 | 是 | 不能照搬 Android 保活语义，需鸿蒙后台任务和权限实测 |
| 推送 | `App.vue`、`api/push.js`、`uni.getPushClientId` | 当前 uni-push 2.0 | 是 | 配 `uni-push`，后端新增 `platform=harmony` |
| 本地通知 | `uts-native-notification` | Android/iOS UTS 插件 | 是 | 该插件无鸿蒙实现，需鸿蒙通知 provider 或推送替代 |
| 文件选择 | `customer-add.vue`、`detail.vue`、`import.vue` | `dh-choose-file` + `uni.chooseFile` | 视方案而定 | 优先用 `uni.chooseFile`，插件鸿蒙实现必须重新验证 |
| Excel 导入 | `pages/customer/import.vue` | 选择文件后上传后端 | 间接需要 | 核心是文件路径和上传兼容 |
| 音频上传分析 | `pages/customer/detail.vue` | 选择音频文件上传 | 间接需要 | 核心是文件选择、上传和扩展名过滤 |
| 拍照/相册 | `ClockTab.vue`、`clock.vue`、`DeviceRiskDialog.vue`、头像页 | `uni.chooseImage` | 通常不需要额外模块 | 鸿蒙支持 `uni.chooseImage`，但需真机/云真机验证路径和上传 |
| 上传 | `utils/upload.js` | `uni.uploadFile` | 通常不需要额外模块 | 鸿蒙支持 `uni.uploadFile`，需验证 multipart 和证书 |
| 微信登录 | `login.vue`、`mine/wechat/index.vue` | `uni.login({ provider:'weixin' })` | 待确认 | 官方鸿蒙模块清单列的是华为登录，不应默认承诺微信登录可用 |
| Apple 登录 | `login.vue` | iOS 专属 | 否 | 鸿蒙隐藏或禁用 |
| 华为登录 | 当前未接入 | 无 | 可选 | 如要鸿蒙三方登录，新增 `uni-oauth.huawei` 和后端登录接口 |
| 可信设备 | `TrustedDeviceCrypto.js`、`TrustedDeviceService.js` | Android KeyStore、iOS UTS/WebCrypto | 是 | 需鸿蒙密钥/签名 provider，不能复用 Android/iOS 原生代码 |
| 位置风险检测 | `LocationRiskCollector.js` | Android 读取开发者模式、模拟位置、Wi-Fi | 是 | 鸿蒙需重新定义风险指标 |
| SSE/流式请求 | `api/salesAgent.js` | App-Plus 可走 `plus.net.XMLHttpRequest` | 是 | 鸿蒙不能用 `plus.net`，需标准请求/鸿蒙 provider |
| 原生通话插件 | `nativeplugins/Netease-Call-Plugin` | 目录存在但未接入 | 暂不需要 | 当前不是运行时依赖，后续自动通话再单独立项 |
| 扫码/录音模块 | manifest 启用 `Barcode`、`Record` | 源码未发现主链路调用 | 暂不需要 | 不作为第一批鸿蒙阻塞项 |

## 鸿蒙 manifest 模块处理

当前 `manifest.json` 中 `app-harmony.distribute.modules` 保持空对象：

```json
"app-harmony": {
  "distribute": {
    "bundleName": "cn.qichuyun.app",
    "modules": {}
  }
}
```

不要在当前工具链下手工写成下面这种结构：

```json
"app-harmony": {
  "distribute": {
    "bundleName": "cn.qichuyun.app",
    "modules": {
      "uni-location": {
        "system": {}
      },
      "uni-map": {
        "tencent": {}
      },
      "uni-push": {}
    }
  }
}
```

因为项目已经实测会报：

```text
Fetch local file package error:
unpackage/dist/dev/app-harmony/libs/uni_modules__uni_location_system.har does not exist
```

后续如果升级 HBuilderX 或通过可视化配置能稳定生成对应 HAR，再恢复这些模块配置。

如果后续要接华为登录，再新增：

```json
"uni-oauth": {
  "huawei": {}
}
```

不建议现在加入支付、一键登录、实人认证等模块，因为当前业务没有对应主链路，加入只会扩大测试面。

## 腾讯地图 Key 配置

对当前传统 uni-app 项目，鸿蒙地图 Key 需要按 DCloud uni-app 鸿蒙文档配置到地图 SDK 配置里。但不要在 Android/iOS 云打包用的 `manifest.json` 中长期同时保留 `amap` 和 `qqmap`。

当前默认 `manifest.json` 是 Android/iOS 云打包安全态，只保留：

```json
"maps": {
  "amap": {
    "name": "amap_XBCms7OVzU",
    "appkey_ios": "Android/iOS现有Key",
    "appkey_android": "Android/iOS现有Key"
  }
}
```

如果后续要单独构建鸿蒙包，再在鸿蒙构建前临时切换为腾讯地图配置，或使用 HBuilderX 可视化配置/独立 Harmony 构建配置。临时源码配置形态如下：

```json
"app-plus": {
  "distribute": {
    "sdkConfigs": {
      "maps": {
        "qqmap": {
          "key": "替换为腾讯地图Key"
        }
      }
    }
  }
}
```

注意：这个节点虽然位于 `app-plus` 下，但它是 DCloud 文档给出的 uni-app 鸿蒙 map Key 配置方式。为了不影响 Android/iOS 云打包，本项目不能让 `maps.amap` 和 `maps.qqmap` 同时存在。Android/iOS 打包前必须恢复为只保留 `amap`。

## 鸿蒙 module.json5 配置项

地图和定位不只是在 `manifest.json` 勾模块，还需要在鸿蒙工程的 `module.json5` 配权限。腾讯地图 Key 优先走 HBuilderX/manifest 的地图 SDK 配置；如果后续官方或生成工程要求写 `metadata`，再同步到 `module.json5`，不要提前写无效占位 Key。

`harmony-configs/entry/src/main/module.json5`

至少包含：

```json5
{
  "module": {
    "requestPermissions": [
      {
        "name": "ohos.permission.INTERNET"
      },
      {
        "name": "ohos.permission.LOCATION",
        "usedScene": {},
        "reason": "$string:EntryAbility_label"
      },
      {
        "name": "ohos.permission.APPROXIMATELY_LOCATION",
        "usedScene": {},
        "reason": "$string:EntryAbility_label"
      }
    ]
  }
}
```

后台 GPS 若不用第三方插件提供的 `module.json5`，还要评估：

- `ohos.permission.LOCATION_IN_BACKGROUND`
- `ohos.permission.KEEP_BACKGROUND_RUNNING`
- 插件或自研后台任务需要的长时任务声明

注意：不要提交真实发布证书密码、正式腾讯地图 Key、正式推送密钥到仓库。

## 高德地图在鸿蒙上的处理方案

当前项目有两类高德能力：

1. 原生 App 地图/定位 SDK Key：配置在 `app-plus.modules.Geolocation.amap`、`app-plus.modules.Maps.amap` 和 `app-plus.distribute.sdkConfigs`，只覆盖 Android/iOS。
2. 高德 Web API Key：配置在 `config.js` 的 `AMAP_WEB_API_KEY`，用于 HTTP 逆地理编码。

鸿蒙端建议：

1. `<map>` 展示、`openLocation`、`chooseLocation`：走腾讯地图，单独申请腾讯地图 Key。
2. `uni.getLocation`：优先走 `uni-location.system`，返回坐标统一按 GCJ-02 处理。
3. 逆地理编码：可以继续走高德 Web API，也可以切换腾讯逆地理。若继续高德，需确认 Key 的 Web 服务配额、HTTPS、IP/域名限制。
4. 如果业务必须“鸿蒙也用高德原生地图”，则不能依赖 HBuilderX 内置 map，需要单独评估高德 HarmonyOS SDK 或用 web-view 嵌入高德 Web 地图。

## 插件风险清单

| 插件 | 当前结论 | 配置/开发动作 |
| --- | --- | --- |
| `xtf-gpslocation` | 有 `app-harmony` 目录，包描述也写了支持鸿蒙，但源码不可读，必须黑盒验证 | 先作为后台 GPS 候选；若构建或后台长测失败，改自研 provider |
| `android-keeplive` | 有 `app-harmony` 目录，但保活语义需实测 | 只作为候选，不能承诺等同 Android |
| `dh-choose-file` | 有 `app-harmony` 目录，但曾因 `module.har` 缺失导致 ohpm 失败 | 不静态 import；优先 `uni.chooseFile`；插件要重新下载/生成 HAR 后再试 |
| `uts-native-notification` | 无鸿蒙实现 | 写鸿蒙通知 provider 或改推送替代 |
| `uts-trusted-device` | 无鸿蒙实现 | 写鸿蒙可信设备 provider |
| `uts-gps-tracker` | 无鸿蒙实现且当前默认未启用 | 不作为第一阶段阻塞 |
| `uts-excel-file-picker` | 未发现业务直接使用 | 暂不迁移 |
| `Netease-Call-Plugin` | 未接入 manifest 和运行时代码 | 暂不迁移 |

## 不影响 Android/iOS 的执行规则

1. 只改 `app-harmony`、`harmony-configs`、`utils/platform` 或 `APP-HARMONY` 分支。
2. 不改 `app-plus.modules.Geolocation.amap`、`app-plus.modules.Maps.amap`、Android/iOS `sdkConfigs`。
3. 不把鸿蒙 mock 写进 Android/iOS 默认链路。
4. 不删除现有插件目录。
5. 所有新增鸿蒙 provider 遇到未支持能力时返回明确 unsupported，不让页面崩溃。
6. 每次鸿蒙配置变更后都跑单元测试，并做 Android/iOS 冒烟回归。

## 下一步建议

1. 先申请或准备腾讯地图 Key，用于鸿蒙 `<map>`。
2. 决定鸿蒙登录是否使用华为登录；如果继续微信登录，必须单独验证微信开放平台和 uni-app 鸿蒙支持情况。
3. Android/iOS 云打包时，`app-plus.distribute.sdkConfigs.maps` 只保留 `amap`；鸿蒙构建前再临时切换为 `qqmap` 或通过 HBuilderX 可视化配置。
4. 如果 HBuilderX 可视化界面能勾选鸿蒙地图模块并成功生成 HAR，再由工具链写入模块配置。
5. 清理 `unpackage/dist/dev/app-harmony` 后重新运行鸿蒙，避免旧的 `dh-choose-file` 依赖缓存继续报错。
6. 没有真机时先用 DevEco 模拟器验证启动、登录、地图渲染；后台 GPS、推送、相机文件路径必须用 AppGallery Connect 云真机或真实设备最终验收。
