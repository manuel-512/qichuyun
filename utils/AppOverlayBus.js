import { reactive, ref } from 'vue'

let requestSeq = 0
let hostCount = 0
let pendingResolver = null
let pendingDialogResolver = null
let toastTimer = null

export const overlayActive = ref(false)

export const overlayState = reactive({
  picker: {
    visible: false,
    requestId: 0,
    config: null
  },
  feedback: {
    toast: {
      visible: false,
      content: '',
      type: 'none'
    },
    dialog: {
      visible: false,
      title: '系统提示',
      content: '',
      showCancel: true,
      cancelText: '取消',
      confirmText: '确定'
    },
    loading: {
      visible: false,
      content: '加载中...'
    }
  }
})

export function registerOverlayHost() {
  hostCount += 1
  return () => {
    hostCount = Math.max(0, hostCount - 1)
  }
}

export function hasOverlayHost() {
  return hostCount > 0
}

export function openOverlayPicker(config = {}) {
  return new Promise((resolve) => {
    requestSeq += 1
    pendingResolver = resolve
    overlayState.picker.requestId = requestSeq
    overlayState.picker.config = { ...config }
    overlayState.picker.visible = true
    syncOverlayActive()
  })
}

export function resolveOverlayPicker(payload) {
  if (pendingResolver) {
    pendingResolver({ confirmed: true, ...payload })
    pendingResolver = null
  }
  closeOverlayPicker()
}

export function cancelOverlayPicker() {
  if (pendingResolver) {
    pendingResolver({ confirmed: false })
    pendingResolver = null
  }
  closeOverlayPicker()
}

export function closeOverlayPicker() {
  overlayState.picker.visible = false
  overlayState.picker.config = null
  syncOverlayActive()
}

export function showOverlayToast(option = {}) {
  if (!hasOverlayHost()) return false
  const content = typeof option === 'string' ? option : (option.title || option.content || '')
  const type = typeof option === 'string' ? 'none' : (option.icon || option.type || 'none')
  const duration = typeof option === 'string' ? 2500 : Number(option.duration || 2500)
  if (toastTimer) clearTimeout(toastTimer)
  overlayState.feedback.toast.content = content
  overlayState.feedback.toast.type = type
  overlayState.feedback.toast.visible = !!content
  syncOverlayActive()
  toastTimer = setTimeout(() => {
    hideOverlayToast()
  }, Math.max(1200, duration))
  return true
}

export function hideOverlayToast() {
  if (toastTimer) {
    clearTimeout(toastTimer)
    toastTimer = null
  }
  overlayState.feedback.toast.visible = false
  syncOverlayActive()
}

export function showOverlayLoading(content = '加载中...') {
  if (!hasOverlayHost()) return false
  overlayState.feedback.loading.content = content || '加载中...'
  overlayState.feedback.loading.visible = true
  syncOverlayActive()
  return true
}

export function hideOverlayLoading() {
  overlayState.feedback.loading.visible = false
  syncOverlayActive()
}

export function openOverlayDialog(option = {}) {
  if (!hasOverlayHost()) return null
  return new Promise((resolve) => {
    pendingDialogResolver = resolve
    overlayState.feedback.dialog.title = option.title || '系统提示'
    overlayState.feedback.dialog.content = option.content || ''
    overlayState.feedback.dialog.showCancel = option.showCancel !== false
    overlayState.feedback.dialog.cancelText = option.cancelText || '取消'
    overlayState.feedback.dialog.confirmText = option.confirmText || '确定'
    overlayState.feedback.dialog.visible = true
    syncOverlayActive()
  })
}

export function resolveOverlayDialog(confirm) {
  if (pendingDialogResolver) {
    pendingDialogResolver(confirm ? { confirm: true, cancel: false } : { confirm: false, cancel: true })
    pendingDialogResolver = null
  }
  overlayState.feedback.dialog.visible = false
  syncOverlayActive()
}

function syncOverlayActive() {
  overlayActive.value = !!(
    overlayState.picker.visible ||
    overlayState.feedback.toast.visible ||
    overlayState.feedback.dialog.visible ||
    overlayState.feedback.loading.visible
  )
}
