# Android 端 UTS 本地编译说明（uts-gps-tracker）

## 现象

修改本插件内任意源码（含根目录 `index.uts`）后，HBuilderX 会对插件**重新编译**。若控制台出现：

- `uni_module [uts-gps-tracker] (Android) 存在三方依赖或资源引用，请到【设置-运行配置】配置运行环境或者提交云端打自定义基座`
- `找不到名称 "amap"`（与 `com.amap.api.location.*` 相关）

说明**本地 UTS 编译环境**未能正确解析 `utssdk/app-android/config.json` 中的高德等 **Gradle 依赖**，与是否新增 `app-ios` 无必然关系；**任意**会触发重编插件的改动都可能暴露同一问题。

## 处理方式（二选一或同时做）

1. **配置运行环境**（官方文档）  
   [UTS Android 真机运行](https://uniapp.dcloud.net.cn/tutorial/run/uts-development-android.html)  
   在 HBuilderX：**设置 → 运行配置**，按说明配置 Android SDK / UTS 所需路径，使本地能拉取并编译三方依赖。

2. **云打包制作自定义调试基座**  
   在云端完整编译含高德依赖的原生插件后，安装该基座再运行；插件源码未再变更时，可能减少本地 UTS 重编压力（以当前 HBuilderX 行为为准）。

## 说明

- **旧自定义基座**内已包含**某次**编译好的原生能力；一旦**插件源码变化**触发重编，仍须依赖**本地环境**或**新基座**与源码一致。
- `app-ios` 仅在 `APP-IOS` 下参与编译，**不应**改变 Android 对 `app-android` 的依赖声明；根 `index.uts` 使用 `#ifdef APP-ANDROID` / `#ifdef APP-IOS` / `#ifndef APP-PLUS` 三分支。
