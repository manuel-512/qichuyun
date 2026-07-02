# QCY Harmony Location API

This module is the self-owned HarmonyOS GPS provider for Qichuyun.

Version `0.3.0-harmony-background-queue` ships HarmonyOS location primitives with a native queue that can be flushed by the JS upload layer.

## Exports

- `requestPermission()`
- `openSettings()`
- `getCurrentLocation(callback)`
- `startTracking(options, callback)`
- `stopTracking()`
- `getState()`
- `flushQueue()`
- `getPluginVersion()`

## Current Contract

- Android and iOS are unsupported by design.
- `getCurrentLocation(callback)` starts a single high-accuracy location request and returns the result through `callback`.
- `startTracking(options, callback)` subscribes to HarmonyOS `locationChange` events and returns each location through `callback`.
- `stopTracking()` cancels the foreground location subscription.
- When `enableNativeQueue` is true, native location records are cached in memory and returned by `flushQueue()`.
- Native network upload is intentionally disabled; JS still uses the existing `batchUploadGps` API so Android/iOS and server contracts are not changed.
- System-level long-running background recovery is still handled in later phases.
