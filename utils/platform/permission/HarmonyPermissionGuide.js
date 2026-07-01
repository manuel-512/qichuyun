import { isHarmonyRuntime } from '../runtime.js'

const STORAGE_PREFIX = 'harmony_permission_guide_'
const DEFAULT_COOLDOWN_MS = 6 * 60 * 60 * 1000

function getUniMethod(name) {
  try {
    return typeof uni?.[name] === 'function' ? uni[name].bind(uni) : null
  } catch (e) {
    return null
  }
}

function readLastShownAt(type) {
  try {
    return Number(uni.getStorageSync(STORAGE_PREFIX + type) || 0)
  } catch (e) {
    return 0
  }
}

function writeLastShownAt(type) {
  try {
    uni.setStorageSync(STORAGE_PREFIX + type, Date.now())
  } catch (e) {}
}

function canShow(type, cooldownMs = DEFAULT_COOLDOWN_MS) {
  const lastShownAt = readLastShownAt(type)
  return !lastShownAt || Date.now() - lastShownAt >= cooldownMs
}

function showToast(title) {
  try {
    uni.showToast({ title, icon: 'none', duration: 2600 })
  } catch (e) {}
}

function openPermissionSettings(type) {
  const openAppAuthorizeSetting = getUniMethod('openAppAuthorizeSetting')
  if (openAppAuthorizeSetting) {
    try {
      openAppAuthorizeSetting({
        fail() {
          showToast(getManualGuideText(type))
        }
      })
      return
    } catch (e) {}
  }

  const openSetting = getUniMethod('openSetting')
  if (openSetting) {
    try {
      openSetting({
        fail() {
          showToast(getManualGuideText(type))
        }
      })
      return
    } catch (e) {}
  }

  showToast(getManualGuideText(type))
}

function getManualGuideText(type) {
  if (type === 'notification') {
    return '请到系统设置中开启起初云通知权限'
  }
  if (type === 'camera') {
    return '请到系统设置中开启起初云相机权限'
  }
  if (type === 'media') {
    return '请到系统设置中开启起初云相机和相册权限'
  }
  return '请到系统设置中开启起初云定位权限'
}

function getGuideCopy(type) {
  if (type === 'notification') {
    return {
      title: '开启通知权限',
      content: '起初云需要通知权限，用于接收审批提醒和重要业务消息。请在系统设置中允许通知。',
      confirmText: '去设置'
    }
  }
  if (type === 'camera') {
    return {
      title: '开启相机权限',
      content: '起初云需要相机权限，用于外勤打卡、迟到打卡和异常打卡时拍摄现场照片。请在系统设置中允许相机。按需开启即可。',
      confirmText: '去设置'
    }
  }
  if (type === 'media') {
    return {
      title: '开启相机和相册权限',
      content: '起初云需要相机和相册权限，用于上传头像、补卡证明和业务图片。请在系统设置中按需允许。',
      confirmText: '去设置'
    }
  }
  return {
    title: '开启定位权限',
    content: '起初云需要定位权限，用于考勤打卡、外勤记录和轨迹展示。请在系统设置中允许定位。',
    confirmText: '去设置'
  }
}

function showGuide(type, options = {}) {
  if (!isHarmonyRuntime()) return false
  const cooldownMs = Number(options.cooldownMs ?? DEFAULT_COOLDOWN_MS)
  if (!options.force && !canShow(type, cooldownMs)) return false

  const copy = getGuideCopy(type)
  writeLastShownAt(type)

  try {
    uni.showModal({
      title: copy.title,
      content: options.content || copy.content,
      confirmText: copy.confirmText,
      cancelText: '稍后',
      success(res) {
        if (res.confirm) {
          openPermissionSettings(type)
        }
      }
    })
    return true
  } catch (e) {
    showToast(getManualGuideText(type))
    return true
  }
}

function normalizeErrorText(error) {
  if (!error) return ''
  if (typeof error === 'string') return error
  try {
    return error.errMsg || error.message || JSON.stringify(error)
  } catch (e) {
    return String(error)
  }
}

function handleLocationFailure(error, options = {}) {
  if (!isHarmonyRuntime()) return false
  const message = normalizeErrorText(error)
  const content = message
    ? `当前无法获取定位：${message}。请确认已允许起初云访问定位。`
    : '当前无法获取定位。请确认已允许起初云访问定位。'
  return showGuide('location', { ...options, content })
}

function handleCameraFailure(error, options = {}) {
  if (!isHarmonyRuntime()) return false
  const message = normalizeErrorText(error)
  const content = message
    ? `当前无法打开相机：${message}。请确认已允许起初云访问相机。`
    : '当前无法打开相机。请确认已允许起初云访问相机。'
  return showGuide('camera', { ...options, content })
}

function handleMediaFailure(error, options = {}) {
  if (!isHarmonyRuntime()) return false
  const message = normalizeErrorText(error)
  const content = message
    ? `当前无法选择图片：${message}。请确认已允许起初云访问相机和相册。`
    : '当前无法选择图片。请确认已允许起初云访问相机和相册。'
  return showGuide('media', { ...options, content })
}

function remindNotification(options = {}) {
  if (!isHarmonyRuntime()) return false
  return showGuide('notification', options)
}

export default {
  showGuide,
  handleLocationFailure,
  handleCameraFailure,
  handleMediaFailure,
  remindNotification,
  openPermissionSettings
}
