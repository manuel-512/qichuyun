import {
  hideOverlayLoading,
  hideOverlayToast,
  openOverlayDialog,
  showOverlayLoading,
  showOverlayToast
} from '@/utils/AppOverlayBus'

export default {
  // 消息提示
  msg(content) {
    if (showOverlayToast({ title: content, icon: 'none' })) return
    uni.showToast({
      title: content,
      icon: 'none'
    })
  },
  // 错误消息
  msgError(content) {
    if (showOverlayToast({ title: content, icon: 'error' })) return
    uni.showToast({
      title: content,
      icon: 'error'
    })
  },
  // 成功消息
  msgSuccess(content) {
    if (showOverlayToast({ title: content, icon: 'success' })) return
    uni.showToast({
      title: content,
      icon: 'success'
    })
  },
  // 隐藏消息
  hideMsg(content) {
    hideOverlayToast()
    uni.hideToast()
  },
  // 弹出提示
  alert(content, title) {
    const customDialog = openOverlayDialog({
      title: title || '系统提示',
      content,
      showCancel: false
    })
    if (customDialog) return customDialog
    uni.showModal({
      title: title || '系统提示',
      content: content,
      showCancel: false
    })
  },
  // 确认窗体
  confirm(content, title) {
    return new Promise((resolve, reject) => {
      const customDialog = openOverlayDialog({
        title: title || '系统提示',
        content,
        cancelText: '取消',
        confirmText: '确定'
      })
      if (customDialog) {
        customDialog.then(res => {
          if (res.confirm) resolve(res.confirm)
        })
        return
      }
      uni.showModal({
        title: title || '系统提示',
        content: content,
        cancelText: '取消',
        confirmText: '确定',
        success: function(res) {
          if (res.confirm) {
            resolve(res.confirm)
          }
        }
      })
    })
  },
  // 提示信息
  showToast(option) {
    if (typeof option === "object") {
      if (showOverlayToast(option)) return
      uni.showToast(option)
    } else {
      if (showOverlayToast({ title: option, icon: 'none', duration: 2500 })) return
      uni.showToast({
        title: option,
        icon: "none",
        duration: 2500
      })
    }
  },
  // 打开遮罩层
  loading(content) {
    if (showOverlayLoading(content)) return
    uni.showLoading({
      title: content,
      icon: 'none'
    })
  },
  // 关闭遮罩层
  closeLoading() {
    hideOverlayLoading()
    try {
        uni.hideLoading()
    } catch (e) {
        console.log(e)
    }
  }
}
