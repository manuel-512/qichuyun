<template>
  <view v-if="visible" class="device-risk-mask" @tap.self="handleCancel">
    <view class="device-risk-dialog" @tap.stop>
      <view class="device-risk-card">
        <view class="device-risk-grabber"></view>

        <scroll-view class="device-risk-scroll" scroll-y show-scrollbar="false">
          <view class="device-risk-hero">
            <view class="device-risk-topline">
              <view class="device-risk-badge">
                <text class="device-risk-badge-text">考勤手机确认</text>
              </view>
              <text class="device-risk-caption">请先确认再继续操作</text>
            </view>
            <text class="device-risk-title">当前设备存在考勤风险</text>
          </view>

          <view class="device-risk-message">
            <text class="device-risk-message-text">{{ message }}</text>
          </view>

          <view class="device-risk-tags">
            <view class="device-risk-tag">
              <text class="device-risk-tag-dot"></text>
              <text class="device-risk-tag-text">会记录异常</text>
            </view>
            <view class="device-risk-tag" v-if="requirePhoto">
              <text class="device-risk-tag-dot photo"></text>
              <text class="device-risk-tag-text">需现场照片</text>
            </view>
            <view class="device-risk-tag" v-if="requireRemark">
              <text class="device-risk-tag-dot remark"></text>
              <text class="device-risk-tag-text">需填写原因</text>
            </view>
          </view>

          <view v-if="requirePhoto" class="device-risk-photo">
            <view class="device-risk-section-head">
              <text class="device-risk-section-title">现场照片</text>
              <text class="device-risk-photo-status" :class="photoStatusClass">{{ photoStatusText }}</text>
            </view>

            <view
              v-if="!scenePhotoPreview"
              class="device-risk-photo-upload"
              :class="{ 'is-uploading': scenePhotoUploading }"
              @tap="handlePhotoTap"
            >
              <view class="device-risk-photo-icon"></view>
              <text class="device-risk-photo-upload-title">{{ scenePhotoUploading ? '照片上传中...' : '拍摄现场照片' }}</text>
              <text class="device-risk-photo-upload-desc">请拍摄当前实际打卡环境，照片会作为风险凭证保存</text>
            </view>

            <view v-else class="device-risk-photo-preview-wrap">
              <image class="device-risk-photo-preview" :src="scenePhotoPreview" mode="aspectFill" @tap="handlePreviewPhoto" />
              <view class="device-risk-photo-actions">
                <text class="device-risk-photo-link" @tap="handlePreviewPhoto">预览</text>
                <text class="device-risk-photo-link" @tap="handleRetakePhoto">{{ scenePhotoUploading ? '上传中' : '重拍' }}</text>
                <text v-if="scenePhotoUploadError" class="device-risk-photo-link danger" @tap="handleRetryPhoto">重试上传</text>
              </view>
              <text v-if="scenePhotoUploadError" class="device-risk-photo-error">{{ scenePhotoUploadError }}</text>
              <text v-else class="device-risk-photo-note">现场照片会在确认后与本次打卡一并提交。</text>
            </view>
          </view>

          <view v-if="requireLateReason" class="device-risk-remark">
            <view class="device-risk-remark-head">
              <text class="device-risk-remark-title">迟到原因</text>
              <text class="device-risk-remark-count">{{ lateReasonText.length }}/120</text>
            </view>
            <textarea
              class="device-risk-textarea"
              :value="lateReasonText"
              maxlength="120"
              cursor-spacing="120"
              placeholder="请填写迟到原因"
              @input="handleLateReasonInput"
            />
          </view>

          <view v-if="requireFieldReason" class="device-risk-remark">
            <view class="device-risk-remark-head">
              <text class="device-risk-remark-title">外勤说明</text>
              <text class="device-risk-remark-count">{{ fieldReasonText.length }}/120</text>
            </view>
            <textarea
              class="device-risk-textarea"
              :value="fieldReasonText"
              maxlength="120"
              cursor-spacing="120"
              placeholder="请填写外勤说明"
              @input="handleFieldReasonInput"
            />
          </view>

          <view v-if="requireRemark" class="device-risk-remark">
            <view class="device-risk-remark-head">
              <text class="device-risk-remark-title">继续打卡原因</text>
              <text class="device-risk-remark-count">{{ remarkText.length }}/120</text>
            </view>
            <textarea
              class="device-risk-textarea"
              :value="remarkText"
              maxlength="120"
              cursor-spacing="120"
              placeholder="例如：本人手机没电，临时借用同事设备"
              @input="handleRemarkInput"
            />
          </view>

          <view class="device-risk-scroll-spacer"></view>
        </scroll-view>

        <view class="device-risk-actions">
          <view class="device-risk-action-row">
            <button class="device-risk-btn secondary" hover-class="is-pressed" @tap="handleContact">
              联系管理员
            </button>
            <button class="device-risk-btn primary" hover-class="is-pressed" :disabled="!canConfirm" @tap="handleConfirm">
              继续打卡
            </button>
          </view>
          <text class="device-risk-cancel" hover-class="is-pressed" @tap="handleCancel">取消</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import upload from '@/utils/upload'
import HarmonyPermissionGuide from '@/utils/platform/permission/HarmonyPermissionGuide.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  message: { type: String, default: '' },
  requirePhoto: { type: Boolean, default: false },
  requireLateReason: { type: Boolean, default: false },
  requireFieldReason: { type: Boolean, default: false },
  requireRemark: { type: Boolean, default: false },
  remark: { type: String, default: '' },
  lateReason: { type: String, default: '' },
  fieldReason: { type: String, default: '' }
})

const emit = defineEmits([
  'confirm',
  'contact',
  'cancel',
  'update:remark',
  'update:lateReason',
  'update:fieldReason'
])

const remarkText = ref('')
const lateReasonText = ref('')
const fieldReasonText = ref('')
const scenePhotoPreview = ref('')
const scenePhotoUrl = ref('')
const scenePhotoUploading = ref(false)
const scenePhotoUploadError = ref('')

const photoStatusText = computed(() => {
  if (scenePhotoUploading.value) return '上传中'
  if (scenePhotoUploadError.value) return '上传失败'
  if (scenePhotoUrl.value) return '已上传'
  return '待拍摄'
})

const photoStatusClass = computed(() => {
  if (scenePhotoUploading.value) return 'is-uploading'
  if (scenePhotoUploadError.value) return 'is-error'
  if (scenePhotoUrl.value) return 'is-uploaded'
  return 'is-waiting'
})

const canConfirm = computed(() => {
  const remarkReady = !props.requireRemark || !!remarkText.value.trim()
  const lateReasonReady = !props.requireLateReason || !!lateReasonText.value.trim()
  const fieldReasonReady = !props.requireFieldReason || !!fieldReasonText.value.trim()
  const photoReady = !props.requirePhoto || !!scenePhotoUrl.value
  return remarkReady && lateReasonReady && fieldReasonReady && photoReady && !scenePhotoUploading.value
})

function resetPhotoState() {
  scenePhotoPreview.value = ''
  scenePhotoUrl.value = ''
  scenePhotoUploading.value = false
  scenePhotoUploadError.value = ''
}

watch(
  () => props.visible,
  (visible) => {
    if (visible) {
      remarkText.value = props.remark || ''
      lateReasonText.value = props.lateReason || ''
      fieldReasonText.value = props.fieldReason || ''
      resetPhotoState()
    }
  }
)

watch(
  () => props.remark,
  (value) => {
    if (!props.visible) {
      remarkText.value = value || ''
    }
  }
)

watch(
  () => props.lateReason,
  (value) => {
    if (!props.visible) {
      lateReasonText.value = value || ''
    }
  }
)

watch(
  () => props.fieldReason,
  (value) => {
    if (!props.visible) {
      fieldReasonText.value = value || ''
    }
  }
)

function handleRemarkInput(event) {
  const value = event?.detail?.value || ''
  remarkText.value = value
  emit('update:remark', value)
}

function handleLateReasonInput(event) {
  const value = event?.detail?.value || ''
  lateReasonText.value = value
  emit('update:lateReason', value)
}

function handleFieldReasonInput(event) {
  const value = event?.detail?.value || ''
  fieldReasonText.value = value
  emit('update:fieldReason', value)
}

function pickCameraImage() {
  return new Promise((resolve, reject) => {
    uni.chooseImage({
      count: 1,
      sourceType: ['camera'],
      sizeType: ['compressed'],
      success(res) {
        resolve((res?.tempFilePaths && res.tempFilePaths[0]) || '')
      },
      fail(err) {
        const message = String(err?.errMsg || err?.message || err || '')
        if (message.includes('cancel')) {
          resolve('')
          return
        }
        try {
          err.__cameraPickFailed = true
        } catch (e) {}
        reject(err)
      }
    })
  })
}

async function uploadScenePhoto(filePath) {
  scenePhotoUploading.value = true
  scenePhotoUploadError.value = ''
  try {
    const result = await upload({ url: '/common/upload', filePath, name: 'file' })
    const remoteUrl = result?.fileName || result?.url || ''
    if (!remoteUrl) {
      throw new Error('照片上传失败')
    }
    scenePhotoUrl.value = remoteUrl
    return remoteUrl
  } catch (error) {
    scenePhotoUrl.value = ''
    scenePhotoUploadError.value = '照片上传失败，请重试'
    throw error
  } finally {
    scenePhotoUploading.value = false
  }
}

async function handlePhotoTap() {
  if (scenePhotoUploading.value) return
  try {
    const filePath = await pickCameraImage()
    if (!filePath) return
    scenePhotoPreview.value = filePath
    await uploadScenePhoto(filePath)
    uni.showToast({ title: '照片已上传', icon: 'success' })
  } catch (error) {
    console.error('上传现场照片失败', error)
    if (error?.__cameraPickFailed) {
      const guided = HarmonyPermissionGuide.handleCameraFailure(error)
      if (guided) return
    }
    uni.showToast({ title: '照片上传失败，请重试', icon: 'none' })
  }
}

function handlePreviewPhoto() {
  const previewUrl = scenePhotoPreview.value || scenePhotoUrl.value
  if (!previewUrl) return
  uni.previewImage({ urls: [previewUrl], current: 0 })
}

async function handleRetakePhoto() {
  if (scenePhotoUploading.value) return
  await handlePhotoTap()
}

async function handleRetryPhoto() {
  if (scenePhotoUploading.value) return
  if (!scenePhotoPreview.value) {
    await handlePhotoTap()
    return
  }
  try {
    await uploadScenePhoto(scenePhotoPreview.value)
    uni.showToast({ title: '照片已重新上传', icon: 'success' })
  } catch (error) {
    console.error('重新上传现场照片失败', error)
    uni.showToast({ title: '照片上传失败，请重试', icon: 'none' })
  }
}

function handleConfirm() {
  const remark = remarkText.value.trim()
  const lateReason = lateReasonText.value.trim()
  const fieldReason = fieldReasonText.value.trim()
  if (scenePhotoUploading.value) {
    uni.showToast({ title: '照片上传中，请稍候', icon: 'none' })
    return
  }
  if (props.requirePhoto && !scenePhotoUrl.value) {
    uni.showToast({ title: '请先拍摄现场照片', icon: 'none' })
    return
  }
  if (props.requireLateReason && !lateReason) {
    uni.showToast({ title: '请填写迟到原因', icon: 'none' })
    return
  }
  if (props.requireFieldReason && !fieldReason) {
    uni.showToast({ title: '请填写外勤说明', icon: 'none' })
    return
  }
  if (props.requireRemark && !remark) {
    uni.showToast({ title: '请填写继续打卡原因', icon: 'none' })
    return
  }
  emit('update:remark', remark)
  emit('update:lateReason', lateReason)
  emit('update:fieldReason', fieldReason)
  emit('confirm', {
    remark,
    photo: scenePhotoUrl.value,
    lateReason,
    fieldReason
  })
}

function handleContact() {
  emit('contact')
}

function handleCancel() {
  emit('cancel')
}
</script>

<style scoped>
.device-risk-mask {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24rpx 20rpx calc(24rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: rgba(32, 26, 40, 0.42);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}

.device-risk-dialog {
  width: 100%;
  max-width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.device-risk-card {
  width: 100%;
  height: 84vh;
  min-height: 0;
  max-height: 84vh;
  max-width: 680rpx;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 16rpx 18rpx calc(18rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  border-radius: 30rpx;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.99), rgba(250, 247, 252, 0.98));
  border: 1rpx solid rgba(255, 255, 255, 0.74);
  box-shadow: 0 -10rpx 40rpx rgba(33, 22, 46, 0.16);
  animation: device-risk-rise 0.24s ease-out;
}

.device-risk-grabber {
  width: 68rpx;
  height: 8rpx;
  margin: 0 auto 16rpx;
  border-radius: 999rpx;
  background: rgba(161, 151, 168, 0.42);
}

.device-risk-scroll {
  flex: 1;
  height: 0;
  min-height: 0;
  padding: 0 8rpx 20rpx;
  box-sizing: border-box;
}

.device-risk-scroll-spacer {
  height: 170rpx;
  flex-shrink: 0;
}

.device-risk-hero {
  margin-bottom: 18rpx;
}

.device-risk-topline {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.device-risk-badge {
  display: inline-flex;
  align-items: center;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  background: rgba(191, 162, 219, 0.12);
  border: 1rpx solid rgba(191, 162, 219, 0.24);
}

.device-risk-badge-text {
  color: var(--brand, #BFA2DB);
  font-size: 20rpx;
  line-height: 28rpx;
  font-weight: 800;
  letter-spacing: 0;
}

.device-risk-caption {
  flex: 1;
  min-width: 0;
  text-align: right;
  color: var(--text-muted, #A197A8);
  font-size: 20rpx;
  line-height: 28rpx;
  font-weight: 600;
}

.device-risk-title {
  display: block;
  margin-top: 10rpx;
  color: var(--text-title, #2D2438);
  font-size: 30rpx;
  line-height: 40rpx;
  font-weight: 900;
}

.device-risk-message {
  margin-top: 2rpx;
  padding: 22rpx 20rpx;
  border-radius: 26rpx;
  background: rgba(248, 246, 248, 0.9);
  border: 1rpx solid rgba(230, 226, 235, 0.86);
}

.device-risk-message-text {
  color: var(--text-body, #4A3E54);
  font-size: 25rpx;
  line-height: 38rpx;
  font-weight: 700;
  letter-spacing: 0;
  word-break: break-all;
}

.device-risk-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 16rpx;
}

.device-risk-tag {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 14rpx;
  border-radius: 999rpx;
  background: rgba(255, 247, 237, 0.9);
  border: 1rpx solid rgba(245, 158, 11, 0.2);
}

.device-risk-tag-dot {
  width: 10rpx;
  height: 10rpx;
  border-radius: 50%;
  background: #f59e0b;
}

.device-risk-tag-dot.photo {
  background: #9AD1E0;
}

.device-risk-tag-dot.remark {
  background: var(--brand, #BFA2DB);
}

.device-risk-tag-text {
  color: #9a5b12;
  font-size: 21rpx;
  line-height: 28rpx;
  font-weight: 800;
}

.device-risk-photo {
  margin-top: 18rpx;
  padding: 20rpx;
  border-radius: 24rpx;
  background: #fff;
  border: 1rpx solid rgba(230, 226, 235, 0.9);
}

.device-risk-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 14rpx;
}

.device-risk-section-title {
  color: var(--text-title, #2D2438);
  font-size: 25rpx;
  line-height: 34rpx;
  font-weight: 850;
}

.device-risk-photo-status {
  flex-shrink: 0;
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  font-size: 20rpx;
  line-height: 28rpx;
  font-weight: 800;
  background: rgba(148, 163, 184, 0.12);
  color: #64748b;
}

.device-risk-photo-status.is-uploading {
  background: rgba(37, 99, 235, 0.12);
  color: #2563eb;
}

.device-risk-photo-status.is-uploaded {
  background: rgba(16, 185, 129, 0.14);
  color: #059669;
}

.device-risk-photo-status.is-error {
  background: rgba(239, 68, 68, 0.12);
  color: #dc2626;
}

.device-risk-photo-upload {
  min-height: 170rpx;
  padding: 20rpx 16rpx;
  border-radius: 20rpx;
  border: 2rpx dashed rgba(191, 162, 219, 0.3);
  background: linear-gradient(145deg, rgba(247, 242, 250, 0.96), rgba(255, 255, 255, 0.98));
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
}

.device-risk-photo-upload.is-uploading {
  opacity: 0.8;
}

.device-risk-photo-icon {
  width: 34rpx;
  height: 34rpx;
  position: relative;
}

.device-risk-photo-icon::before {
  content: '';
  position: absolute;
  left: 3rpx;
  top: 8rpx;
  width: 28rpx;
  height: 22rpx;
  border: 2rpx solid var(--brand, #BFA2DB);
  border-radius: 6rpx;
}

.device-risk-photo-icon::after {
  content: '';
  position: absolute;
  left: 12rpx;
  top: 6rpx;
  width: 10rpx;
  height: 4rpx;
  background: var(--brand, #BFA2DB);
  border-radius: 2rpx 2rpx 0 0;
}

.device-risk-photo-upload-title {
  font-size: 26rpx;
  line-height: 34rpx;
  color: var(--text-title, #2D2438);
  font-weight: 850;
}

.device-risk-photo-upload-desc {
  font-size: 20rpx;
  line-height: 28rpx;
  color: var(--text-muted, #A197A8);
  text-align: center;
}

.device-risk-photo-preview-wrap {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.device-risk-photo-preview {
  width: 100%;
  height: 220rpx;
  border-radius: 18rpx;
  background: rgba(226, 232, 240, 0.6);
}

.device-risk-photo-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.device-risk-photo-link {
  font-size: 22rpx;
  color: var(--brand, #BFA2DB);
  font-weight: 800;
}

.device-risk-photo-link.danger {
  color: var(--error, #EF4444);
}

.device-risk-photo-error {
  color: var(--error, #EF4444);
  font-size: 20rpx;
  line-height: 28rpx;
  font-weight: 700;
}

.device-risk-photo-note {
  color: var(--text-muted, #A197A8);
  font-size: 20rpx;
  line-height: 28rpx;
  font-weight: 600;
}

.device-risk-remark {
  margin-top: 18rpx;
  padding: 20rpx;
  border-radius: 24rpx;
  background: #fff;
  border: 1rpx solid rgba(230, 226, 235, 0.9);
}

.device-risk-remark-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 14rpx;
}

.device-risk-remark-title {
  color: var(--text-title, #2D2438);
  font-size: 25rpx;
  line-height: 34rpx;
  font-weight: 850;
}

.device-risk-remark-count {
  color: var(--text-muted, #A197A8);
  font-size: 21rpx;
  line-height: 28rpx;
  font-weight: 700;
}

.device-risk-textarea {
  width: 100%;
  height: 148rpx;
  min-height: 148rpx;
  padding: 18rpx;
  box-sizing: border-box;
  border-radius: 18rpx;
  background: rgba(248, 246, 248, 0.95);
  color: var(--text-body, #4A3E54);
  font-size: 26rpx;
  line-height: 38rpx;
}

.device-risk-actions {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  margin: 0 -18rpx calc(-18rpx - env(safe-area-inset-bottom));
  padding: 14rpx 20rpx calc(14rpx + env(safe-area-inset-bottom));
  flex-shrink: 0;
  border-top: 1rpx solid rgba(230, 226, 235, 0.82);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(250, 247, 252, 0.99));
  box-shadow: 0 -12rpx 28rpx rgba(33, 22, 46, 0.06);
}

.device-risk-action-row {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.device-risk-btn {
  flex: 1;
  min-width: 0;
  width: auto;
  height: 88rpx;
  margin: 0;
  padding: 0;
  border: none;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 27rpx;
  line-height: 88rpx;
  font-weight: 850;
}

.device-risk-btn::after {
  border: none;
}

.device-risk-btn[disabled] {
  opacity: 0.55;
}

.device-risk-btn.primary {
  color: #fff;
  background: linear-gradient(135deg, var(--brand, #BFA2DB), var(--brand-light, #E0CBEB));
  box-shadow: 0 12rpx 26rpx rgba(191, 162, 219, 0.34);
}

.device-risk-btn.secondary {
  color: var(--text-title, #2D2438);
  background: rgba(245, 243, 247, 0.96);
  border: 1rpx solid rgba(191, 162, 219, 0.16);
}

.device-risk-cancel {
  display: block;
  padding: 2rpx 0 0;
  text-align: center;
  color: var(--text-muted, #A197A8);
  font-size: 26rpx;
  line-height: 36rpx;
  font-weight: 700;
}

@media screen and (max-width: 375px) {
  .device-risk-mask {
    padding: 16rpx 14rpx calc(16rpx + env(safe-area-inset-bottom));
  }

  .device-risk-card {
    height: 88vh;
    max-height: 88vh;
    padding: 14rpx 14rpx calc(14rpx + env(safe-area-inset-bottom));
  }

  .device-risk-actions {
    margin: 0 -14rpx calc(-14rpx - env(safe-area-inset-bottom));
    padding: 14rpx 16rpx calc(14rpx + env(safe-area-inset-bottom));
  }

  .device-risk-btn {
    height: 84rpx;
    font-size: 26rpx;
    line-height: 84rpx;
  }
}

.device-risk-btn.is-pressed {
  opacity: 0.76;
  transform: scale(0.99);
}

@keyframes device-risk-rise {
  from {
    opacity: 0;
    transform: scale(0.96) translateY(18rpx);
  }
  to {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}

:global(.dark-mode) .device-risk-card {
  background: linear-gradient(180deg, rgba(28, 22, 34, 0.98), rgba(22, 18, 27, 0.98));
  border-color: rgba(255, 255, 255, 0.08);
}

:global(.dark-mode) .device-risk-message,
:global(.dark-mode) .device-risk-textarea {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}

:global(.dark-mode) .device-risk-photo,
:global(.dark-mode) .device-risk-remark,
:global(.dark-mode) .device-risk-btn.secondary {
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(255, 255, 255, 0.1);
}

:global(.dark-mode) .device-risk-actions {
  background: linear-gradient(180deg, rgba(28, 22, 34, 0.96), rgba(22, 18, 27, 0.99));
  border-color: rgba(255, 255, 255, 0.08);
}

:global(.dark-mode) .device-risk-photo-upload {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(191, 162, 219, 0.22);
}

:global(.dark-mode) .device-risk-photo-preview {
  background: rgba(255, 255, 255, 0.08);
}
</style>
