// #ifdef APP-PLUS
import * as notificationAppPlus from '@/uni_modules/uts-native-notification'
// #endif

// #ifdef APP-HARMONY
import * as notificationHarmony from '@/uni_modules/uts-native-notification'
// #endif

export function getNativeNotificationModule() {
  // #ifdef APP-HARMONY
  return notificationHarmony
  // #endif

  // #ifdef APP-PLUS
  return notificationAppPlus
  // #endif

  return null
}
