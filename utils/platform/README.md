# 平台适配层

本目录用于承载 Android、iOS、Harmony 三端差异能力的统一入口。

当前阶段只新增鸿蒙安全骨架，不替换现有 Android/iOS 业务逻辑：

- Android/iOS 继续走原来的 `APP-PLUS`、`plus.*`、现有插件和配置开关。
- Harmony 通过 `APP-HARMONY`、`isHarmonyRuntime()` 和独立 provider 渐进接入。
- 未接入的鸿蒙能力返回 `UNSUPPORTED_PLATFORM_FEATURE`，避免页面直接崩溃。
- 开发包可通过 `uni.setStorageSync('HARMONY_TEST_MODE', 'true')` 开启 mock provider。

后续接入顺序建议：

1. 先在鸿蒙分支接入 `getPlatformAdapters()`。
2. GPS、推送、通知、文件、可信设备逐个替换为真实 Harmony provider。
3. 每接入一个能力，都先确认 Android/iOS 仍走原逻辑。
