<template>
<view class="clock-page" :class="{'dark-mode': $isDark, 'device-risk-open': deviceRiskDialog.visible}">
    <!-- 总经理免打卡提示 -->
    <view v-if="isExemptFromClock" class="exempt-container">
      <view class="nav-bar" :style="{ paddingTop: statusBarH + 'px' }">
        <view class="nav-inner">
          <view class="nav-back" @click="goBack">
            <text class="nav-back-icon">‹</text>
          </view>
          <text class="nav-title">考勤打卡</text>
          <text @click="goToMyTrack" style="color: red; font-size: 30rpx;">【轨迹】</text>
        </view>
      </view>
      <view class="exempt-card">
        <text class="exempt-icon">👑</text>
        <text class="exempt-title">您无需打卡</text>
        <text class="exempt-desc">总经理岗位已免除考勤打卡要求</text>
      </view>
    </view>
    <!-- 正常打卡界面 -->
    <view v-else>
    <!-- 顶部导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarH + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="goBack">
          <text class="nav-back-icon">‹</text>
        </view>
        <text class="nav-title">考勤打卡</text>
        <view class="nav-placeholder"></view>
      </view></view>

    <!-- 安全警告条 -->
    <view class="security-warn" v-if="securityWarning">
      <text class="warn-text">{{ securityWarning }}</text></view>

    <scroll-view
      class="page-body"
      scroll-y
      :style="{ paddingTop: (statusBarH + 44) + 'px' }"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 地图区域 -->
      <view class="map-area" v-if="!showFieldModal && !showLateModal && !isModalOverlayActive">
        <map
          id="clockMap"
          class="clock-map"
          :latitude="mapLat"
          :longitude="mapLng"
          :scale="mapScale"
          :markers="markers"
          :circles="circles"
          :polyline="polylines"
          :include-points="includePoints"
          :show-location="showNativeMapLocation"
          :enable-zoom="true"
          :enable-scroll="true"
        >
          <cover-view class="map-provider-guard" @tap.stop="handleMapProviderTap"></cover-view>
        </map>
        <!-- 地图浮层信息 -->
        <view class="map-info-panel">
          <view class="map-info-row">
            <text class="map-info-addr">📍 {{ displayAddr }}</text>
          </view>
          <view class="map-info-row meta">
            <view class="map-meta-item" v-if="distance >= 0">
              <text class="meta-dot" :class="isInRange ? 'inrange' : 'outrange'"></text>
              <text class="meta-text" :class="isInRange ? 'text-ok' : ''">距离 {{ distanceDisplay }}</text>
            </view>
          </view>
        </view>
      </view>

      <view v-else class="map-area map-area-placeholder">
        <view class="map-placeholder-card">
          <text class="map-placeholder-title">异常打卡处理中</text>
          <text class="map-placeholder-desc">地图已暂时收起，避免干扰照片与原因填写</text>
          <text class="map-placeholder-meta">{{ displayAddr }}</text>
        </view>
      </view>

      <!-- 打卡按钮区 -->
      <view class="btn-area" style="display: flex; gap: 20rpx;">
        <!-- 非打卡时间 -->
        <view v-if="!clockWindow.show" class="clockin-btn off" style="flex: 1;">
          <text class="time-text">{{ timeStr }}</text>
          <text class="action-text">{{ clockWindow.text }}</text>
        </view>
        <!-- 定位中 -->
        <view v-else-if="!isLocated" class="clockin-btn locating" style="flex: 1;" @click="retryLocation">
          <text class="time-text">•••</text>
          <text class="action-text">{{ locationActionText }}</text>
        </view>
        <!-- 范围内打卡 -->
        <view v-else-if="isInRange" class="clockin-btn primary" :class="{ done: clockWindow.disabled || submitting || !canClock }" @click="handleClock" style="flex: 1;">
          <text class="time-text">{{ timeStr }}</text>
          <text class="action-text">{{ clockWindow.disabled ? '已打卡' : clockWindow.text }}</text>
        </view>
        <!-- 外勤打卡 -->
        <view v-else class="clockin-btn field" :class="{ done: clockWindow.disabled || submitting || !canClock }" @click="handleFieldClock" style="flex: 1;">
          <text class="time-text">{{ timeStr }}</text>
          <text class="action-text">外勤{{ clockWindow.text }}</text>
        </view>

        <!-- 轨迹按钮 -->
        <view @click="goToMyTrack" style="width: 160rpx; height: 160rpx; background: #f59e0b; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center;">
          <text style="font-size: 40rpx;">📍</text>
          <text style="color: #fff; font-size: 24rpx; margin-top: 8rpx;">轨迹</text>
        </view>
      </view>

      <!-- 提示信息 -->
      <text class="hint-text warn" v-if="clockWindow.statusHint">{{ clockWindow.statusHint }}</text>
      <text class="hint-text" v-else-if="clockWindow.nextHint">{{ clockWindow.nextHint }}</text>
      <text class="hint-text" v-else-if="!canClock && isLocated">{{ cannotClockReason }}</text>
      <text class="hint-text warn" v-else-if="locationFailed">定位失败，请开启定位权限后点击重试</text>
      <text class="hint-text warn" v-if="overrideHint">{{ overrideHint }}</text>

      <!-- 今日打卡记录 -->
      <view class="today-card">
        <view class="today-row">
          <view class="today-bar" :class="hasClockIn ? 'bar-ok' : 'bar-wait'"></view>
          <view class="today-info">
            <text class="today-label">上班</text>
            <text class="today-val absent" v-if="clockInStatus === 4 && clockInDisplayStatus !== 'makeup'">缺勤</text>
            <text class="today-val" :class="clockInTime ? getStatusCls(clockInDisplayStatus || clockInStatus) : 'muted'" v-else>
              {{ clockInTime || '--:--' }}
            </text>
          </view>
          <text class="today-tag" :class="clockInTime ? getStatusCls(clockInDisplayStatus || clockInStatus) : 'muted'" v-if="clockInTime && shouldShowStatusTag(clockInDisplayStatus, clockInStatus)">{{ getStatusName(clockInDisplayStatus || clockInStatus, clockInDisplayText) }}</text><text class="today-tag ok" v-else-if="clockInTime && clockInStatus === 0">正常</text>
        </view>
        <view class="today-divider"></view>
        <view class="today-row">
          <view class="today-bar" :class="hasClockOut ? 'bar-ok' : 'bar-wait'"></view>
          <view class="today-info">
            <text class="today-label">下班</text>
            <text class="today-val absent" v-if="clockOutStatus === 4 && clockOutDisplayStatus !== 'makeup'">缺勤</text>
            <text class="today-val" :class="clockOutTime ? getStatusCls(clockOutDisplayStatus || clockOutStatus) : 'muted'" v-else>
              {{ clockOutTime || '--:--' }}
            </text>
          </view>
          <text class="today-tag" :class="clockOutTime ? getStatusCls(clockOutDisplayStatus || clockOutStatus) : 'muted'" v-if="clockOutTime && shouldShowStatusTag(clockOutDisplayStatus, clockOutStatus)">{{ getStatusName(clockOutDisplayStatus || clockOutStatus, clockOutDisplayText) }}</text>
          <text class="today-tag ok" v-else-if="clockOutTime && clockOutStatus === 0">正常</text>
        </view>
        <view class="today-footer" v-if="attendanceConfig.workStartTime">
          <text class="today-footer-text">{{ attendanceConfig.workStartTime }} – {{ attendanceConfig.workEndTime }} · {{ attendanceConfig.isSummer ? '夏令时' : '冬令时' }}</text>
        </view>
      </view>

      <!-- 外勤打卡面板（钉钉风格，底部滑出） -->
      <view class="dd-field-mask" v-if="showFieldModal" @click.self="closeFieldModal"></view>
      <view class="dd-field-panel" :class="{ 'dd-panel-show': showFieldModal }">
        <!-- 拖拽条 -->
        <view class="dd-drag-bar"><view class="dd-drag-line"></view></view>
        <!-- 标题栏 -->
        <view class="dd-panel-header">
          <text class="dd-panel-cancel" @click="closeFieldModal">取消</text>
          <text class="dd-panel-title">外勤打卡</text>
          <view style="width: 80rpx;"></view>
        </view>
        <!-- 可滚动内容区 -->
        <scroll-view class="dd-panel-body" scroll-y>
          <!-- 位置卡片 -->
          <view class="dd-location-card">
            <view class="dd-location-icon-wrap">
              <text class="dd-location-icon">📍</text>
            </view>
            <view class="dd-location-info">
              <text class="dd-location-addr">{{ displayAddr }}</text>
              <text class="dd-location-sub" v-if="distance >= 0">距打卡地点 {{ distanceDisplay }}</text><text class="dd-location-sub out" v-else>超出打卡范围</text>
            </view>
          </view>
          <!-- 拍照区域 -->
          <view class="dd-section">
            <view class="dd-section-header">
              <text class="dd-section-title">现场照片</text>
              <text class="dd-section-required">必填</text>
            </view>
            <view class="dd-photo-area" @click="takeScenePhoto">
              <image v-if="scenePhotoUrl" :src="scenePhotoUrl" class="dd-photo-preview" mode="aspectFill" />
              <view v-else class="dd-photo-placeholder">
                <text class="dd-photo-plus">+</text>
                <text class="dd-photo-hint">拍摄现场照片</text>
              </view>
            </view>
          </view>
          <!-- 备注区域 -->
          <view class="dd-section">
            <view class="dd-section-header">
              <text class="dd-section-title">外勤说明</text>
              <text class="dd-section-required">必填</text>
            </view>
            <view class="dd-remark-wrap">
              <textarea
                class="dd-remark-input"
                v-model="fieldReason"
                placeholder="请填写外勤原因..."
                :maxlength="200"
                auto-height
              />
              <text class="dd-remark-counter">{{ fieldReason.length }}/200</text>
            </view>
          </view><view style="height: 160rpx;"></view>
        </scroll-view>
        <!-- 底部打卡按钮 -->
        <view class="dd-panel-footer">
          <button class="dd-clock-btn" @click="confirmFieldClock" :disabled="submitting">
            <text class="dd-clock-time">{{ timeStr }}</text>
            <text class="dd-clock-label">{{ submitting ? '提交中...' : '外勤打卡' }}</text>
          </button>
        </view>
      </view>

      <view class="dd-field-mask" v-if="showLateModal" @click.self="closeLateModal"></view>
      <view class="dd-field-panel" :class="{ 'dd-panel-show': showLateModal }">
        <view class="dd-drag-bar"><view class="dd-drag-line"></view></view>
        <view class="dd-panel-header">
          <text class="dd-panel-cancel" @click="closeLateModal">取消</text>
          <text class="dd-panel-title">{{ isFieldLateClock ? '外勤迟到打卡说明' : '迟到打卡说明' }}</text>
          <view style="width: 80rpx;"></view>
        </view>
        <scroll-view class="dd-panel-body" scroll-y>
          <view class="dd-location-card">
            <view class="dd-location-icon-wrap">
              <text class="dd-location-icon">📍</text>
            </view>
            <view class="dd-location-info">
              <text class="dd-location-addr">{{ displayAddr }}</text>
              <text class="dd-location-sub">{{ isFieldLateClock ? '当前为外勤迟到打卡，请补充迟到原因和外勤说明' : '请拍摄公司现场照片，证明已到达公司' }}</text>
            </view>
          </view>
          <view class="dd-section">
            <view class="dd-section-header">
              <text class="dd-section-title">现场照片</text>
              <text class="dd-section-required">必填</text>
            </view>
            <view class="dd-photo-area" @click="takeLateScenePhoto">
              <image v-if="lateScenePhotoUrl" :src="lateScenePhotoUrl" class="dd-photo-preview" mode="aspectFill" />
              <view v-else class="dd-photo-placeholder">
                <text class="dd-photo-plus">+</text>
                <text class="dd-photo-hint">拍摄现场照片</text>
              </view>
            </view>
          </view>
          <view class="dd-section">
            <view class="dd-section-header">
              <text class="dd-section-title">迟到原因</text>
              <text class="dd-section-required">必填</text>
            </view>
            <view class="dd-remark-wrap">
              <textarea
                class="dd-remark-input"
                v-model="lateReason"
                placeholder="请填写迟到原因..."
                :maxlength="200"
                auto-height
              />
              <text class="dd-remark-counter">{{ lateReason.length }}/200</text>
            </view>
          </view>
          <view class="dd-section" v-if="isFieldLateClock">
            <view class="dd-section-header">
              <text class="dd-section-title">外勤说明</text>
              <text class="dd-section-required">必填</text>
            </view>
            <view class="dd-remark-wrap">
              <textarea
                class="dd-remark-input"
                v-model="lateFieldReason"
                placeholder="请填写外勤原因..."
                :maxlength="200"
                auto-height
              />
              <text class="dd-remark-counter">{{ lateFieldReason.length }}/200</text>
            </view>
          </view><view style="height: 160rpx;"></view>
        </scroll-view>
        <view class="dd-panel-footer">
          <button class="dd-clock-btn late" @click="confirmLateClock" :disabled="submitting">
            <text class="dd-clock-time">{{ timeStr }}</text>
            <text class="dd-clock-label">{{ submitting ? '提交中...' : '确认迟到打卡' }}</text>
          </button>
        </view>
      </view>
    </scroll-view></view><!-- v-else end -->
    <DeviceRiskDialog
      :visible="deviceRiskDialog.visible"
      :message="deviceRiskDialog.message"
      :require-photo="deviceRiskDialog.requirePhoto"
      :require-remark="deviceRiskDialog.requireRemark"
      :require-late-reason="deviceRiskDialog.requireLateReason"
      :require-field-reason="deviceRiskDialog.requireFieldReason"
      :remark="deviceRiskDialog.remark"
      :late-reason="deviceRiskDialog.lateReason"
      :field-reason="deviceRiskDialog.fieldReason"
      @update:remark="updateDeviceRiskRemark"
      @update:lateReason="updateDeviceRiskLateReason"
      @update:fieldReason="updateDeviceRiskFieldReason"
      @confirm="confirmDeviceRiskDialog"
      @contact="contactDeviceRiskAdmin"
      @cancel="cancelDeviceRiskDialog"
    />
  </view>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import DeviceRiskDialog from '@/components/DeviceRiskDialog.vue'
import { getActiveLocation } from '@/api/location'
import { clockIn, precheckClock, getMyTodayRecord, getConfigForClock } from '@/api/attendance'
import { getWorkTime } from '@/api/gps'
import { getGpsTrack } from '@/api/gps'
import { useUserStore } from '@/store/modules/user'
import upload from '@/utils/upload'
import { isClockExempt } from '@/constants/roles'
import { attachTrustedDeviceSignature } from '@/utils/TrustedDeviceService'
import {
  collectLocationRiskEvidence,
  hasHardMockLocationEvidence,
  rememberLocationRiskSample,
  reportLocationRiskEvidence,
  reportPreparedLocationRiskEvidence
} from '@/utils/LocationRiskCollector'
import { buildClockDeviceRiskMessage, formatDeviceRisk, sanitizeBackendMessage } from '@/utils/attendanceRiskText'
import {
  getMapMarkerSize,
  getMapPolylineWidth,
  normalizeMapCircle,
  normalizeMapCallout,
  shouldShowNativeMapLocation
} from '@/utils/platform/map/HarmonyMapStyle.js'
import HarmonyPermissionGuide from '@/utils/platform/permission/HarmonyPermissionGuide.js'

const TEMP_ALLOW_ALL_DAY_CLOCK_FOR_TRUSTED_DEVICE_TEST = false

// ========== 角色检查 ==========
const userStore = useUserStore()
const isExemptFromClock = computed(() => isClockExempt(userStore.roles))

// ========== 系统 ==========
const statusBarH = ref(0)
// #ifdef APP-PLUS
statusBarH.value = plus.navigator.getStatusbarHeight()
// #endif
// #ifdef MP-WEIXIN
statusBarH.value = uni.getSystemInfoSync().statusBarHeight
// #endif

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/index' })
  }
}

function goToMyTrack() {
  uni.navigateTo({ url: '/pages/gps/index' })
}

function handleMapProviderTap() {
  uni.showToast({
    title: '已停留在考勤页，可继续打卡',
    icon: 'none'
  })
}

// ========== 安全检测 ==========
const securityWarning = ref('')
const isMockLocation = ref(false)
const gpsAccuracy = ref(0)
const offSegments = ref({ morning: false, afternoon: false })

function buildClockAuditRemark() {
  const parts = []
  if (gpsAccuracy.value > 0) {
    parts.push(`gpsAccuracy=${gpsAccuracy.value}m`)
  }
  try {
    const info = uni.getSystemInfoSync()
    if (info && info.platform) {
      parts.push(`platform=${info.platform}`)
    }
  } catch (e) {}
  return parts.join(', ')
}

function normalizeClockRiskFlags(risk) {
  if (Array.isArray(risk?.riskFlags)) {
    return risk.riskFlags.join(',')
  }
  return risk?.riskFlags || ''
}

function summarizeClockRiskEvidence(data = {}) {
  const risk = data.locationRisk || data
  return {
    riskFlags: normalizeClockRiskFlags(risk),
    clientMocked: !!risk.clientMocked,
    developerMode: risk.developerMode,
    mockLocationEnabled: risk.mockLocationEnabled,
    provider: risk.provider || '',
    appPlatform: risk.appPlatform || '',
    gpsAccuracy: risk.gpsAccuracy,
    sampleCount: risk.sampleCount,
    distanceToCompany: risk.distanceToCompany,
    networkType: risk.networkType || '',
    trustedDeviceId: data.trustedDeviceId || '',
    hasTrustedSignature: !!data.trustedSignature,
    deviceType: data.deviceType || '',
    deviceModel: data.deviceModel || '',
    clockRequestId: data.clockRequestId || ''
  }
}

function logClockRiskEvidence(stage, data = {}, extra = {}) {
  try {
    console.warn('[clock-risk]', stage, {
      ...summarizeClockRiskEvidence(data),
      ...extra
    })
  } catch (e) {}
}

function logClockSubmitError(stage, error, data = {}, extra = {}) {
  logClockRiskEvidence(stage, data, {
    error: error?.msg || error?.message || String(error || ''),
    code: error?.code || '',
    ...extra
  })
}

async function buildLocationRiskEvidence() {
  try {
    const evidence = await collectLocationRiskEvidence({
      currentLocation: {
        latitude: userLat.value,
        longitude: userLng.value,
        accuracy: gpsAccuracy.value
      },
      distanceToCompany: distance.value >= 0 ? distance.value : 0
    })
    logClockRiskEvidence('collected', evidence)
    return evidence
  } catch (e) {
    console.warn('[location-risk] collect failed:', e)
    const fallbackEvidence = {
      gpsAccuracy: gpsAccuracy.value || 0,
      sampleCount: 0,
      distanceToCompany: distance.value >= 0 ? distance.value : 0,
      riskFlags: ['CLIENT_COLLECT_FAILED']
    }
    logClockRiskEvidence('collect_failed', fallbackEvidence, {
      error: e?.message || String(e || '')
    })
    return fallbackEvidence
  }
}

function getClockDeviceInfo() {
  let token = uni.getStorageSync('clock_device_token')
  if (!token) {
    token = `app-${Date.now()}-${Math.random().toString(36).slice(2)}`
    uni.setStorageSync('clock_device_token', token)
  }
  let info = {}
  try {
    info = uni.getSystemInfoSync() || {}
  } catch (e) {}
  return {
    deviceToken: token,
    deviceType: info.platform || 'app',
    deviceModel: [info.brand, info.model].filter(Boolean).join(' ') || info.deviceModel || 'app'
  }
}

function createClockRequestId() {
  return `clock-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

function buildDeviceRiskMessage(check) {
  return buildClockDeviceRiskMessage(check)
}

const emptyDeviceRiskDialog = () => ({
  visible: false,
  message: '',
  requirePhoto: false,
  requireRemark: false,
  requireLateReason: false,
  requireFieldReason: false,
  remark: '',
  lateReason: '',
  fieldReason: '',
  resolver: null
})
const deviceRiskDialog = ref(emptyDeviceRiskDialog())

const isModalOverlayActive = computed(() => {
  return !!deviceRiskDialog.value.visible || showFieldModal.value || showLateModal.value
})

function normalizeDeviceRiskDialogContext(context = {}) {
  if (typeof context === 'string') {
    return { remark: context }
  }
  return context || {}
}

function openDeviceRiskDialog(check, context = {}) {
  const dialogContext = normalizeDeviceRiskDialogContext(context)
  return new Promise(resolve => {
    deviceRiskDialog.value = {
      visible: true,
      message: buildDeviceRiskMessage(check),
      requirePhoto: !!check.requirePhoto || !!dialogContext.requirePhoto,
      requireRemark: true,
      requireLateReason: !!dialogContext.requireLateReason,
      requireFieldReason: !!dialogContext.requireFieldReason,
      remark: dialogContext.remark || '',
      lateReason: dialogContext.lateReason || '',
      fieldReason: dialogContext.fieldReason || '',
      resolver: resolve
    }
  })
}

function finishDeviceRiskDialog(action, payload = {}) {
  const resolver = deviceRiskDialog.value.resolver
  deviceRiskDialog.value = emptyDeviceRiskDialog()
  if (resolver) {
    resolver({
      action,
      remark: (payload.remark || '').trim(),
      photo: payload.photo || '',
      lateReason: (payload.lateReason || '').trim(),
      fieldReason: (payload.fieldReason || '').trim()
    })
  }
}

function updateDeviceRiskRemark(value) {
  deviceRiskDialog.value.remark = value || ''
}

function updateDeviceRiskLateReason(value) {
  deviceRiskDialog.value.lateReason = value || ''
}

function updateDeviceRiskFieldReason(value) {
  deviceRiskDialog.value.fieldReason = value || ''
}

function confirmDeviceRiskDialog(payload = {}) {
  finishDeviceRiskDialog('continue', {
    remark: payload.remark || deviceRiskDialog.value.remark,
    photo: payload.photo || '',
    lateReason: payload.lateReason || deviceRiskDialog.value.lateReason,
    fieldReason: payload.fieldReason || deviceRiskDialog.value.fieldReason
  })
}

function contactDeviceRiskAdmin() {
  finishDeviceRiskDialog('contact')
}

function cancelDeviceRiskDialog() {
  finishDeviceRiskDialog('cancel')
}

async function applyDeviceApproval(data, context = {}) {
  const approvalContext = normalizeDeviceRiskDialogContext(context)
  Object.assign(data, getClockDeviceInfo())
  const res = await precheckClock(data)
  const check = res.data || {}
  if (!check.risk && !check.mismatch) return true
  if (check.allowContinue === false) {
    uni.showToast({ title: sanitizeBackendMessage(check.message || '当前手机暂不可继续打卡', '当前手机暂不可继续打卡'), icon: 'none' })
    return false
  }
  const action = await openDeviceRiskDialog(check, {
    remark: data.abnormalRemark || approvalContext.remark || '',
    lateReason: data.lateReason || approvalContext.lateReason || '',
    fieldReason: data.fieldReason || approvalContext.fieldReason || '',
    requireLateReason: !!approvalContext.requireLateReason,
    requireFieldReason: !!approvalContext.requireFieldReason,
    requirePhoto: !!approvalContext.requirePhoto
  })
  if (action.action === 'contact') {
    uni.showToast({ title: '请联系管理员处理设备绑定', icon: 'none' })
    return false
  }
  if (action.action !== 'continue') return false
  data.scenePhoto = action.photo || data.scenePhoto || ''
  const photoRequired = !!check.requirePhoto || !!approvalContext.requirePhoto
  if (photoRequired && !data.scenePhoto) {
    uni.showToast({ title: '请先拍摄现场照片', icon: 'none' })
    return false
  }
  const abnormalRemark = (action.remark || data.abnormalRemark || approvalContext.remark || '').trim()
  if (!abnormalRemark) {
    uni.showToast({ title: '请填写继续打卡原因', icon: 'none' })
    return false
  }
  data.abnormalRemark = abnormalRemark
  if (approvalContext.requireLateReason) {
    const inlineLateReason = (action.lateReason || data.lateReason || approvalContext.lateReason || '').trim()
    if (!inlineLateReason) {
      uni.showToast({ title: '请填写迟到原因', icon: 'none' })
      return false
    }
    data.lateReason = inlineLateReason
    data.lateScenePhoto = data.lateScenePhoto || data.scenePhoto || ''
  }
  if (approvalContext.requireFieldReason) {
    const inlineFieldReason = (action.fieldReason || data.fieldReason || approvalContext.fieldReason || '').trim()
    if (!inlineFieldReason) {
      uni.showToast({ title: '请填写外勤说明', icon: 'none' })
      return false
    }
    data.isFieldWork = 1
    data.fieldReason = inlineFieldReason
    data.scenePhoto = data.scenePhoto || action.photo || ''
  }
  data.deviceMismatchConfirmed = 1
  data.deviceRiskConfirmed = 1
  data.deviceRiskType = check.riskType || (check.mismatch ? 'OTHER_USER_DEVICE' : 'NON_PRIMARY_DEVICE')
  data.riskLevel = check.riskLevel || 'medium'
  data.riskTypes = check.riskTypes || data.deviceRiskType
  data.deviceOwnerId = check.ownerId || null
  data.deviceOwnerName = check.ownerName || ''
  data.abnormalScenePhoto = data.scenePhoto || ''
  data.abnormalProcessStatus = 'pending'
  data.__deviceRiskInlineCompleted = true
  const riskText = formatDeviceRisk({ ...check, deviceRiskType: data.deviceRiskType })
  data.remark = [
    data.remark,
    `异常原因：${riskText}`,
    check.ownerName ? `疑似归属：${check.ownerName}` : ''
  ].filter(Boolean).join('；')
  return true
}

const pendingDeviceClockData = ref(null)

function clearPendingDeviceClockData() {
  pendingDeviceClockData.value = null
}

function stripClientOnlyClockData(data = {}) {
  const { __deviceRiskInlineCompleted, ...submitData } = data
  return submitData
}

function isPreparedClockData(data) {
  return !!data && typeof data === 'object' && (
    data.__deviceRiskInlineCompleted ||
    Object.prototype.hasOwnProperty.call(data, 'gpsLat') ||
    Object.prototype.hasOwnProperty.call(data, 'deviceRiskConfirmed')
  )
}

async function prepareDeviceApprovedClockData(context = {}) {
  const locationRisk = await buildLocationRiskEvidence()
  await blockClockIfMockLocationDetected(locationRisk)
  const data = {
    gpsLat: userLat.value,
    gpsLng: userLng.value,
    address: currentAddr.value,
    remark: buildClockAuditRemark(),
    isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0,
    locationRisk
  }
  await attachTrustedDeviceSignature(data, { silent: false })
  logClockRiskEvidence('signed', data)
  const deviceApproved = await applyDeviceApproval(data, context)
  if (!deviceApproved) return null
  pendingDeviceClockData.value = { ...data }
  return data
}

async function getOrPrepareDeviceClockData() {
  if (pendingDeviceClockData.value) {
    return { ...pendingDeviceClockData.value }
  }
  return await prepareDeviceApprovedClockData()
}

function primeLateFormFromDeviceClockData(data) {
  const photo = data && (data.scenePhoto || data.abnormalScenePhoto)
  if (photo && !lateScenePhotoUrl.value) {
    lateScenePhotoUrl.value = photo
  }
}

function primeFieldFormFromDeviceClockData(data) {
  const photo = data && (data.scenePhoto || data.abnormalScenePhoto)
  if (photo && !scenePhotoUrl.value) {
    scenePhotoUrl.value = photo
  }
}

async function refreshClockSecurityEvidence(data) {
  data.locationRisk = await buildLocationRiskEvidence()
  await blockClockIfMockLocationDetected(data.locationRisk)
  await attachTrustedDeviceSignature(data, { silent: false })
  logClockRiskEvidence('signed', data)
  return data
}

function showMockLocationBlockedDialog() {
  return new Promise(resolve => {
    uni.showModal({
      title: '禁止打卡',
      content: '检测到你使用了虚拟定位或模拟定位软件，已禁止本次打卡。请关闭后使用真实定位重新打卡，本次异常已记录。',
      showCancel: false,
      confirmText: '我知道了',
      success: () => resolve(),
      fail: () => resolve()
    })
  })
}

async function blockClockIfMockLocationDetected(locationRisk) {
  if (!hasHardMockLocationEvidence(locationRisk)) return
  try {
    await reportPreparedLocationRiskEvidence(locationRisk, ['CLOCK_BLOCKED_BY_CLIENT'], { force: true })
  } catch (e) {
    console.warn('[location-risk] blocked mock report skipped:', e)
  }
  await showMockLocationBlockedDialog()
  throw { __clientClockBlocked: true, message: 'MOCK_LOCATION_BLOCKED' }
}

function isClientClockBlockedError(error) {
  return !!(error && error.__clientClockBlocked)
}

// 检测模拟定位
function checkMockLocation(res) {
  // #ifdef APP-PLUS
  if (res.isFromMockProvider || res.isMocked) {
    reportMockLocationAttempt(res, 'CLIENT_MOCKED')
    isMockLocation.value = true
    securityWarning.value = '检测到模拟定位，禁止打卡'
    return true
  }
  try {
    const Settings = plus.android.importClass('android.provider.Settings')
    const activity = plus.android.runtimeMainActivity()
    const cr = activity.getContentResolver()
    const mockEnabled = Settings.Secure.getInt(cr, Settings.Secure.ALLOW_MOCK_LOCATION, 0)
    if (mockEnabled !== 0) {
      reportMockLocationAttempt(res, 'MOCK_LOCATION_ENABLED')
      isMockLocation.value = true
      securityWarning.value = '请关闭开发者选项中的模拟定位'
      return true
    }
  } catch(e) { /* non-Android or API not available */ }
  // #endif
  isMockLocation.value = false
  if (securityWarning.value.includes('模拟定位')) securityWarning.value = ''
  return false
}

function reportMockLocationAttempt(res, flag) {
  reportLocationRiskEvidence({
    currentLocation: res || {},
    distanceToCompany: distance.value >= 0 ? distance.value : 0
  }, [flag, 'CLOCK_BLOCKED_BY_CLIENT'])
    .catch(e => console.warn('[location-risk] mock report skipped:', e))
}

function getCurrentMinutes() {
  const parts = (timeStr.value || '').split(':')
  const hours = Number.parseInt(parts[0], 10)
  const minutes = Number.parseInt(parts[1] || '0', 10)
  if (Number.isNaN(hours) || Number.isNaN(minutes)) {
    const now = new Date()
    return now.getHours() * 60 + now.getMinutes()
  }
  return hours * 60 + minutes
}

function getCurrentSegment() {
  const morningEndMinutes = parseTimeToMinutes(attendanceConfig.value.morningEndTime)
  const afternoonStartMinutes = parseTimeToMinutes(attendanceConfig.value.afternoonStartTime)
  if (!morningEndMinutes || !afternoonStartMinutes) return ''
  const afternoonCheckinStartMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinStart,
    afternoonStartMinutes
  )
  const currentMinutes = getCurrentMinutes()
  if (currentMinutes < morningEndMinutes) return 'morning'
  if (currentMinutes >= afternoonCheckinStartMinutes) return 'afternoon'
  return ''
}

const offSegmentInfo = computed(() => {
  const segment = getCurrentSegment()
  if (segment === 'morning' && offSegments.value.morning) return { segment, label: '上午' }
  if (segment === 'afternoon' && offSegments.value.afternoon) return { segment, label: '下午' }
  return null
})

const overrideHint = computed(() => {
  if (!offSegmentInfo.value) return ''
  return '当前时段已有请假/调休记录，打卡将新增记录并回补额度'
})

const canClock = computed(() => {
  if (isMockLocation.value) return false
  if (gpsAccuracy.value > 0 && gpsAccuracy.value > 100) return false
  return true
})
const cannotClockReason = computed(() => {
  if (isMockLocation.value) return '检测到模拟定位，禁止打卡'
  if (gpsAccuracy.value > 100) return 'GPS精度不足，请到空旷处重试'
  return ''
})

// ========== 时钟 ==========
const timeStr = ref('--:--')
let timer = null
function tick() {
  const n = new Date()
  timeStr.value = `${String(n.getHours()).padStart(2,'0')}:${String(n.getMinutes()).padStart(2,'0')}`
}

// ========== 公司位置 ==========
const companyLat = ref(0)
const companyLng = ref(0)
const companyName = ref('公司')
const checkRadius = ref(500)

// ========== 用户位置 ==========
const userLat = ref(0)
const userLng = ref(0)
const currentAddr = ref('')
const lastValidAddr = ref('')  // 最后一次有效地址，防止被清空
const distance = ref(-1)

const displayAddr = computed(() => {
  const addr = (currentAddr.value || lastValidAddr.value || '').trim()
  if (!addr) return '定位中...'
  return addr
})

const isInRange = computed(() => distance.value >= 0 && distance.value <= checkRadius.value)
const isLocated = computed(() => userLat.value !== 0 && userLng.value !== 0)
const locationFailed = ref(false)
const locationActionText = computed(() => locationFailed.value ? '定位失败，点击重试' : '正在定位')

const distanceDisplay = computed(() => {
  if (distance.value < 0) return '--'
  if (distance.value >= 1000) return (distance.value / 1000).toFixed(1) + 'km'
  return distance.value + 'm'
})

// ========== 地图 ==========
// 根据打卡半径动态计算地图缩放级别，确保圆完整可见
const mapScale = computed(() => {
  const r = checkRadius.value
  if (r <= 100) return 18
  if (r <= 300) return 16
  if (r <= 500) return 15
  if (r <= 1000) return 14
  if (r <= 2000) return 13
  return 12
})

const mapLat = computed(() => userLat.value || companyLat.value || 28.04)
const mapLng = computed(() => userLng.value || companyLng.value || 119.18)
const showNativeMapLocation = computed(() => shouldShowNativeMapLocation())

const markers = computed(() => {
  const list = []
  // 公司标记
  if (companyLat.value && companyLng.value) {
    const size = getMapMarkerSize('company')
    list.push({
      id: 1,
      latitude: companyLat.value,
      longitude: companyLng.value,
      width: size.width, height: size.height,
      iconPath: '/static/images/marker_company.png',
      callout: normalizeMapCallout({
        content: companyName.value,
        display: 'ALWAYS',
        fontSize: 14,
        fontWeight: 'bold',
        borderRadius: 12,
        padding: 10,
        bgColor: '#ffffff',
        color: '#e11d48',
        borderWidth: 1,
        borderColor: '#fecdd3'
      })
    })
  }
  // 员工实时位置标记
  if (userLat.value && userLng.value) {
    const size = getMapMarkerSize('user')
    list.push({
      id: 2,
      latitude: userLat.value,
      longitude: userLng.value,
      width: size.width, height: size.height,
      iconPath: '/static/images/marker_user.png',
      anchor: { x: 0.5, y: 0.5 },
      callout: normalizeMapCallout({
        content: '我的位置',
        display: 'ALWAYS',
        fontSize: 13,
        fontWeight: 'bold',
        borderRadius: 12,
        padding: 10,
        bgColor: '#ffffff',
        color: '#0891b2',
        borderWidth: 1,
        borderColor: '#a5f3fc'
      })
    })
  }
  return list
})

const circles = computed(() => {
  const list = []
  if (!companyLat.value || !companyLng.value) return list
  const lat = companyLat.value
  const lng = companyLng.value
  const r = checkRadius.value
  // 外层辉光 — 柔和扩散
  list.push(normalizeMapCircle({
    latitude: lat, longitude: lng,
    radius: r * 1.15,
    strokeWidth: 0,
    color: '#0891b200',
    fillColor: '#0891b208'
  }, 'outer'))
  // 主圆 — 半透明填充 + 描边
  list.push(normalizeMapCircle({
    latitude: lat, longitude: lng,
    radius: r,
    strokeWidth: 3,
    color: '#0891b250',
    fillColor: '#0891b215'
  }, 'main'))
  // 内层高亮 — 核心区域微亮
  list.push(normalizeMapCircle({
    latitude: lat, longitude: lng,
    radius: r * 0.3,
    strokeWidth: 0,
    color: '#0891b200',
    fillColor: '#0891b210'
  }, 'inner'))
  // 用户位置脉冲圈
  if (userLat.value && userLng.value) {
    list.push(normalizeMapCircle({
      latitude: userLat.value, longitude: userLng.value,
      radius: 30,
      strokeWidth: 2,
      color: '#0891b240',
      fillColor: '#0891b218'
    }, 'user'))
  }
  return list
})

// 自动适配视野，确保公司和用户标记都可见
const includePoints = computed(() => {
  const pts = []
  if (companyLat.value && companyLng.value) {
    pts.push({ latitude: companyLat.value, longitude: companyLng.value })
  }
  if (userLat.value && userLng.value) {
    pts.push({ latitude: userLat.value, longitude: userLng.value })
  }
  return pts
})

// ========== GPS轨迹显示 ==========
const showTrack = ref(false)
const trackPoints = ref([])

const polylines = computed(() => {
  if (!showTrack.value || trackPoints.value.length === 0) return []
  const pts = trackPoints.value
  const lines = []
  let segStart = 0
  for (let i = 1; i <= pts.length; i++) {
    if (i === pts.length || pts[i].trackMode !== pts[segStart].trackMode) {
      const points = pts.slice(segStart, i).map(p => ({ latitude: p.gpsLat, longitude: p.gpsLng }))
      const color = pts[segStart].trackMode === 2 ? '#f59e0b' : '#2563eb'
      lines.push({ points, color, width: getMapPolylineWidth(4), arrowLine: true })
      segStart = i
    }
  }
  return lines
})

function toggleTrack() {
  showTrack.value = !showTrack.value
  if (showTrack.value && trackPoints.value.length === 0) {
    loadTrackData()
  }
}

async function loadTrackData() {
  const today = new Date().toISOString().slice(0, 10)
  try {
    const res = await getGpsTrack({
      employeeId: userStore.userId,
      beginRecordTime: today + ' 00:00:00',
      endRecordTime: today + ' 23:59:59'
    })
    if (res.code === 200) {
      trackPoints.value = res.rows || []
    }
  } catch (e) {
    console.error('加载轨迹失败:', e)
  }
}

// ========== 距离计算 ==========
function calcDist(lat1, lng1, lat2, lng2) {
  const toRad = v => v * Math.PI / 180
  const R = 6378137
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat/2)**2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng/2)**2
  return Math.round(2 * R * Math.asin(Math.sqrt(a)))
}

// ========== 定位 ==========
let locationTimer = null

function getLocation() {
  uni.getLocation({
    type: 'gcj02',
    geocode: true,
    isHighAccuracy: true,
    highAccuracyExpireTime: 8000,
    success(res) {
      if (checkMockLocation(res)) return
      locationFailed.value = false
      userLat.value = res.latitude
      userLng.value = res.longitude
      gpsAccuracy.value = Math.round(res.accuracy || 0)
      rememberLocationRiskSample(res)
      if (res.address) {
        currentAddr.value = res.address
        lastValidAddr.value = res.address
      }
      if (companyLat.value && companyLng.value) {
        distance.value = calcDist(res.latitude, res.longitude, companyLat.value, companyLng.value)
      }
    },
    fail(err) {
      console.error('定位失败:', JSON.stringify(err))
      locationFailed.value = true
      HarmonyPermissionGuide.handleLocationFailure(err)
      if (!lastValidAddr.value) currentAddr.value = '定位失败，请检查权限'
    }
  })
}

function retryLocation() {
  locationFailed.value = false
  currentAddr.value = lastValidAddr.value || '定位中...'
  getLocation()
}

function startLocationTimer() {
  if (locationTimer) clearInterval(locationTimer)
  getLocation()
  locationTimer = setInterval(getLocation, 10000)
}

// ========== 打卡记录 & 考勤配置 ==========
const clockInTime = ref('')
const clockOutTime = ref('')
const clockInStatus = ref(0)
const clockOutStatus = ref(0)
const clockInDisplayStatus = ref('')
const clockOutDisplayStatus = ref('')
const clockInDisplayText = ref('')
const clockOutDisplayText = ref('')
const hasClockIn = ref(false)
const hasClockOut = ref(false)
const hasMorningClockIn = ref(false)
const hasAfternoonClockIn = ref(false)

const attendanceConfig = ref({
  workStartTime: '',
  workEndTime: '',
  clockOutStartTime: '',
  clockOutEndTime: '',
  morningEndTime: '',
  afternoonStartTime: '',
  afternoonCheckinStart: '',
  afternoonCheckinEnd: '',
  lateGraceMinutes: 0,
  earlyGraceMinutes: 0,
  isSummer: false
})

// 时间解析工具
function parseTimeToMinutes(timeStr, fallback = 0) {
  if (!timeStr) return fallback
  const parts = timeStr.split(':')
  const hours = Number.parseInt(parts[0], 10)
  const minutes = Number.parseInt(parts[1] || '0', 10)
  if (Number.isNaN(hours) || Number.isNaN(minutes)) return fallback
  return hours * 60 + minutes
}

function formatMinutes(m) {
  return `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`
}

const clockWindow = computed(() => {
  if (!attendanceConfig.value.workStartTime ||
      !attendanceConfig.value.workEndTime ||
      !attendanceConfig.value.morningEndTime ||
      !attendanceConfig.value.afternoonStartTime) {
    return { show: false, type: '', text: '加载配置中...', disabled: true, nextHint: '', statusHint: '' }
  }

  const now = new Date()
  const currentMinutes = now.getHours() * 60 + now.getMinutes()
  const startMinutes = parseTimeToMinutes(attendanceConfig.value.workStartTime)
  const endMinutes = parseTimeToMinutes(attendanceConfig.value.workEndTime)

  // 对齐后端: 上班~morningEnd，下午上班窗口，afternoonStart~下班
  const morningEndMinutes = parseTimeToMinutes(attendanceConfig.value.morningEndTime)
  const afternoonStartMinutes = parseTimeToMinutes(attendanceConfig.value.afternoonStartTime)
  const afternoonCheckinStartMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinStart,
    afternoonStartMinutes
  )
  const afternoonCheckinEndMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinEnd,
    afternoonStartMinutes
  )

  // 上班窗口: startTime ± 30min
  const clockInStart = startMinutes - 30
  const clockInEnd = startMinutes + 30
  // 下班窗口可单独配置；未配置时保持原来的 endTime ± 30min。
  let clockOutStart = parseTimeToMinutes(attendanceConfig.value.clockOutStartTime, endMinutes - 30)
  let clockOutEnd = parseTimeToMinutes(attendanceConfig.value.clockOutEndTime, endMinutes + 30)
  if (clockOutStart > clockOutEnd) {
    clockOutStart = endMinutes - 30
    clockOutEnd = endMinutes + 30
  }
  const morningClocked = hasMorningClockIn.value
  const afternoonClocked = hasMorningClockIn.value || hasAfternoonClockIn.value

  if (TEMP_ALLOW_ALL_DAY_CLOCK_FOR_TRUSTED_DEVICE_TEST) {
    if (!morningClocked) {
      const grace = attendanceConfig.value.lateGraceMinutes
      return {
        show: true,
        type: 'clockIn',
        text: '上班打卡',
        buttonType: 'btn-clockin',
        disabled: false,
        nextHint: '',
        statusHint: currentMinutes > startMinutes + grace ? '当前打卡将记为迟到' : ''
      }
    }
    return {
      show: true,
      type: 'clockOut',
      text: '下班打卡',
      buttonType: 'btn-clockout',
      disabled: hasClockOut.value,
      nextHint: '',
      statusHint: !hasClockOut.value && currentMinutes < endMinutes - attendanceConfig.value.earlyGraceMinutes
        ? '当前打卡将记为早退'
        : ''
    }
  }

  if (currentMinutes < morningEndMinutes) {
    // 上午段 → 上班打卡
    if (currentMinutes >= clockInStart && currentMinutes <= clockInEnd) {
      // 在上班打卡窗口内
      let statusHint = ''
      if (!morningClocked) {
        const grace = attendanceConfig.value.lateGraceMinutes
        if (currentMinutes > startMinutes + grace) {
          statusHint = '当前打卡将记为迟到'
        }
      }
      return {
        show: true,
        type: 'clockIn',
        text: '上班打卡',
        buttonType: 'btn-clockin',
        disabled: morningClocked,
        nextHint: '',
        statusHint
      }
    }
    // 上半场但不在窗口内
    if (currentMinutes < clockInStart) {
      return {
        show: false, type: '', text: '未到打卡时间', disabled: true,
        nextHint: `上班打卡窗口 ${formatMinutes(clockInStart)}~${formatMinutes(clockInEnd)}`,
        statusHint: ''
      }
    }
    // 过了上班窗口但还在上半场
    return {
      show: false, type: '', text: '不在打卡时间', disabled: true,
      nextHint: `下午上班打卡窗口 ${formatMinutes(afternoonCheckinStartMinutes)}~${formatMinutes(afternoonCheckinEndMinutes)}`,
      statusHint: ''
    }
  } else if (currentMinutes >= afternoonCheckinStartMinutes && currentMinutes <= afternoonCheckinEndMinutes) {
    // 下午上班打卡窗口
    let statusHint = ''
    if (!afternoonClocked) {
      const grace = attendanceConfig.value.lateGraceMinutes
      if (currentMinutes > afternoonStartMinutes + grace) {
        statusHint = '当前打卡将记为迟到'
      }
    }
    return {
      show: true,
      type: 'clockIn',
      text: '下午上班打卡',
      buttonType: 'btn-clockin',
      disabled: afternoonClocked,
      nextHint: '',
      statusHint
    }
  } else if (currentMinutes >= afternoonStartMinutes) {
    // 下午段 → 下班打卡
    if (currentMinutes >= clockOutStart && currentMinutes <= clockOutEnd) {
      let statusHint = ''
      if (!hasClockOut.value) {
        const grace = attendanceConfig.value.earlyGraceMinutes
        if (currentMinutes < endMinutes - grace) {
          statusHint = '当前打卡将记为早退'
        }
      }
      return {
        show: true,
        type: 'clockOut',
        text: '下班打卡',
        buttonType: 'btn-clockout',
        disabled: hasClockOut.value,
        nextHint: '',
        statusHint
      }
    }
    // 下半场但不在窗口内
    if (currentMinutes < clockOutStart) {
      return {
        show: false, type: '', text: '不在打卡时间', disabled: true,
        nextHint: `下班打卡窗口 ${formatMinutes(clockOutStart)}~${formatMinutes(clockOutEnd)}`,
        statusHint: ''
      }
    }
    // 过了下班窗口
    return {
      show: false, type: '', text: '今日打卡已结束', disabled: true,
      nextHint: '',
      statusHint: ''
    }
  } else {
    // 午休时间
    return {
      show: false, type: '', text: '午休时间', disabled: true,
      nextHint: `午休时间 ${attendanceConfig.value.morningEndTime}~${formatMinutes(afternoonCheckinStartMinutes)}`,
      statusHint: ''
    }
  }
})

function getStatusName(s, displayText = '') {
  if (s === 'makeup') return displayText || '补卡'
  return displayText || { 0:'正常', 1:'迟到', 2:'早退', 3:'缺卡', 4:'缺勤', 5:'请假', 6:'调休' }[Number(s)] || ''
}
function getStatusCls(s) {
  if (s === 'makeup') return 'makeup'
  return { 0:'ok', 1:'late', 2:'early', 3:'absent', 4:'absent', 5:'leave', 6:'off' }[Number(s)] || 'ok'
}

function shouldShowStatusTag(displayStatus, status) {
  if (displayStatus === 'makeup') return true
  const value = Number(status)
  return value > 0 && value !== 4
}

function isOffRecord(record) {
  if (!record) return false
  const status = Number(record.status)
  const attendanceType = Number(record.attendanceType)
  return status === 4 || status === 5 || status === 6 || (status === 0 && attendanceType === 3)
}

function recordTimestamp(record) {
  if (!record || !record.clockTime) return 0
  const t = new Date(record.clockTime).getTime()
  return Number.isFinite(t) ? t : 0
}

function pickDisplayRecord(records, clockType) {
  const slotRecords = (records || [])
    .filter(r => Number(r.clockType) === clockType)
    .slice()
    .sort((a, b) => recordTimestamp(b) - recordTimestamp(a) || Number(b.id || 0) - Number(a.id || 0))
  if (!slotRecords.length) return null
  return slotRecords.find(r => !isOffRecord(r)) || slotRecords[0]
}

function hasNormalRecord(records, clockType) {
  return (records || []).some(r => Number(r.clockType) === clockType && !isOffRecord(r))
}

function isMorningClockInRecord(record) {
  return Number(record?.clockType) === 1 && !isOffRecord(record) && Number(record?.isHalfDay) !== 1
}

function isAfternoonClockInRecord(record) {
  return Number(record?.clockType) === 1 && !isOffRecord(record) && Number(record?.isHalfDay) === 1
}

function hasOffOnlyRecord(records, clockType) {
  const slotRecords = (records || []).filter(r => Number(r.clockType) === clockType)
  if (!slotRecords.length) return false
  return slotRecords.some(isOffRecord) && !slotRecords.some(r => !isOffRecord(r))
}

function resolveOffSegments(records) {
  return {
    morningOff: hasOffOnlyRecord(records, 1),
    afternoonOff: hasOffOnlyRecord(records, 2)
  }
}

async function loadTodayRecords() {
  try {
    clockInTime.value = ''
    clockOutTime.value = ''
    clockInStatus.value = 0
    clockOutStatus.value = 0
    clockInDisplayStatus.value = ''
    clockOutDisplayStatus.value = ''
    clockInDisplayText.value = ''
    clockOutDisplayText.value = ''
    hasClockIn.value = false
    hasClockOut.value = false
    hasMorningClockIn.value = false
    hasAfternoonClockIn.value = false
    offSegments.value = { morning: false, afternoon: false }

    const res = await getMyTodayRecord()
    if (res.code === 200) {
      const rows = res.rows || res.data || []
      const { morningOff, afternoonOff } = resolveOffSegments(rows)
      offSegments.value = { morning: morningOff, afternoon: afternoonOff }
      const inR = pickDisplayRecord(rows, 1)
      const outR = pickDisplayRecord(rows, 2)
      if (inR) {
        const t = String(inR.clockTime || '')
        clockInTime.value = t.includes(' ') ? t.split(' ')[1].substring(0,5) : t.substring(11,16)
        clockInStatus.value = Number(inR.status) || 0
        clockInDisplayStatus.value = inR.displayStatus || (inR.makeupCorrected ? 'makeup' : '')
        clockInDisplayText.value = inR.displayStatusText || ''
      }
      hasClockIn.value = hasNormalRecord(rows, 1)
      hasMorningClockIn.value = rows.some(isMorningClockInRecord)
      hasAfternoonClockIn.value = rows.some(isAfternoonClockInRecord)
      if (outR) {
        const t = String(outR.clockTime || '')
        clockOutTime.value = t.includes(' ') ? t.split(' ')[1].substring(0,5) : t.substring(11,16)
        clockOutStatus.value = Number(outR.status) || 0
        clockOutDisplayStatus.value = outR.displayStatus || (outR.makeupCorrected ? 'makeup' : '')
        clockOutDisplayText.value = outR.displayStatusText || ''
      }
      hasClockOut.value = hasNormalRecord(rows, 2)
    }
  } catch(e) { console.error(e) }
}

async function loadAttendanceConfig() {
  try {
    const res = await getConfigForClock()
    console.log('考勤配置响应:', JSON.stringify(res))
    const configs = res.data || res.rows || []
    if (!Array.isArray(configs) || configs.length === 0) {
      console.warn('考勤配置为空或格式异常', res)
      return
    }
    const now = new Date()
    const month = now.getMonth() + 1
    const isSummer = month >= 5 && month <= 9
    attendanceConfig.value.isSummer = isSummer
    configs.forEach(item => {
      const val = item.configValue ? item.configValue.replace(/"/g, '') : ''
      switch (item.configKey) {
        case 'summer_work_start_time':
          if (isSummer) attendanceConfig.value.workStartTime = val
          break
        case 'winter_work_start_time':
          if (!isSummer) attendanceConfig.value.workStartTime = val
          break
        case 'work_end_time':
          attendanceConfig.value.workEndTime = val
          break
        case 'clock_out_start_time':
          attendanceConfig.value.clockOutStartTime = val
          break
        case 'clock_out_end_time':
          attendanceConfig.value.clockOutEndTime = val
          break
        case 'am_end_time':
          attendanceConfig.value.morningEndTime = val
          break
        case 'pm_start_time':
          attendanceConfig.value.afternoonStartTime = val
          break
        case 'pm_checkin_earliest':
          attendanceConfig.value.afternoonCheckinStart = val
          break
        case 'pm_checkin_latest':
          attendanceConfig.value.afternoonCheckinEnd = val
          break
        case 'late_grace_minutes':
          attendanceConfig.value.lateGraceMinutes = parseInt(val) || 0
          break
        case 'early_grace_minutes':
          attendanceConfig.value.earlyGraceMinutes = parseInt(val) || 0
          break
      }
    })
    console.log('考勤配置解析结果:', JSON.stringify(attendanceConfig.value))
  } catch(e) { console.error('加载考勤配置失败', e) }

  try {
    const timeRes = await getWorkTime()
    const timeData = timeRes?.data || timeRes || {}
    if (timeData.workStart) attendanceConfig.value.workStartTime = timeData.workStart
    if (timeData.workEnd) attendanceConfig.value.workEndTime = timeData.workEnd
    if (timeData.clockOutStart) attendanceConfig.value.clockOutStartTime = timeData.clockOutStart
    if (timeData.clockOutEnd) attendanceConfig.value.clockOutEndTime = timeData.clockOutEnd
    if (timeData.morningEnd) attendanceConfig.value.morningEndTime = timeData.morningEnd
    if (timeData.afternoonStart) attendanceConfig.value.afternoonStartTime = timeData.afternoonStart
    const pmCheckinEarliest = timeData.pmCheckinEarliest || timeData.pm_checkin_earliest
    const pmCheckinLatest = timeData.pmCheckinLatest || timeData.pm_checkin_latest
    if (pmCheckinEarliest) attendanceConfig.value.afternoonCheckinStart = pmCheckinEarliest
    if (pmCheckinLatest) attendanceConfig.value.afternoonCheckinEnd = pmCheckinLatest
  } catch (e) { console.error('加载工作时间失败', e) }
}

// ========== 打卡提交 ==========
const submitting = ref(false)
const refreshing = ref(false)

function isPredictedLateClock() {
  return clockWindow.value.type === 'clockIn' && !!clockWindow.value.statusHint
}

const isFieldLateClock = computed(() => {
  return !isInRange.value && isPredictedLateClock()
})

async function onRefresh() {
  refreshing.value = true
  try {
    getLocation()
    await loadAttendanceConfig()
    await loadTodayRecords()
  } finally {
    setTimeout(() => { refreshing.value = false }, 500)
  }
}

async function confirmOverrideIfNeeded() {
  if (!offSegmentInfo.value) return true
  return await new Promise(resolve => {
    uni.showModal({
      title: '确认打卡',
      content: `当前${offSegmentInfo.value.label}时段已有请假/调休记录，继续打卡将新增正常打卡记录并回补额度，是否继续？`,
      confirmText: '继续打卡',
      cancelText: '取消',
      success: res => resolve(!!res.confirm),
      fail: () => resolve(false)
    })
  })
}

async function handleClock() {
  let activeClockData = null
  try {
    if (submitting.value) return
    if (!canClock.value) {
      if (isMockLocation.value) {
        await showMockLocationBlockedDialog()
        return
      }
      uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
      return
    }
    if (clockWindow.value.disabled) return
    submitting.value = true
    const lateFlow = isPredictedLateClock()
    const deviceFirstData = await prepareDeviceApprovedClockData({
      requireLateReason: lateFlow,
      requirePhoto: lateFlow
    })
    submitting.value = false
    if (!deviceFirstData) return
    if (lateFlow) {
      if (deviceFirstData.__deviceRiskInlineCompleted) {
        await confirmLateClock(deviceFirstData)
        return
      }
      primeLateFormFromDeviceClockData(deviceFirstData)
      showLateModal.value = true
      return
    }
    const allowOverride = await confirmOverrideIfNeeded()
    if (!allowOverride) {
      clearPendingDeviceClockData()
      return
    }
    submitting.value = true
    const data = {
      ...deviceFirstData,
      clockRequestId: createClockRequestId(),
      gpsLat: userLat.value,
      gpsLng: userLng.value,
      address: currentAddr.value,
      remark: deviceFirstData.remark || buildClockAuditRemark(),
      isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
    }
    await refreshClockSecurityEvidence(data)
    activeClockData = stripClientOnlyClockData(data)
    logClockRiskEvidence('submit', activeClockData, { flow: 'normal' })
    const res = await clockIn(activeClockData)
    if (res.code === 200) {
      uni.showToast({ title: '打卡成功', icon: 'success' })
      clearPendingDeviceClockData()
      await loadTodayRecords()

      // 通知App.vue统一管理GPS追踪启停
      uni.$emit('clockSuccess', {
        clockType: clockWindow.value.type === 'clockIn' ? 1 : 2,
        isFieldWork: false
      })
    } else {
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'normal',
        code: res.code,
        msg: res.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(res.msg, '打卡失败'), icon: 'none' })
    }
  } catch(e) {
    if (isClientClockBlockedError(e)) return
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'normal' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 迟到打卡 ==========
const showLateModal = ref(false)
const lateReason = ref('')
const lateFieldReason = ref('')
const lateScenePhotoUrl = ref('')

function resetLateForm() {
  lateReason.value = ''
  lateFieldReason.value = ''
  lateScenePhotoUrl.value = ''
}

function closeLateModal() {
  showLateModal.value = false
  clearPendingDeviceClockData()
  resetLateForm()
}

function takeLateScenePhoto() {
  uni.chooseImage({
    count: 1,
    sourceType: ['camera'],
    async success(res) {
      const tempPath = res.tempFilePaths[0]
      try {
        const result = await upload({
          url: '/common/upload',
          filePath: tempPath,
          name: 'file'
        })
        lateScenePhotoUrl.value = result.fileName || result.url
        uni.showToast({ title: '照片已上传', icon: 'success' })
      } catch (e) {
        console.error('上传迟到现场照片失败', e)
        uni.showToast({ title: '照片上传失败，请重试', icon: 'none' })
      }
    },
    fail(error) {
      const message = error && error.errMsg ? error.errMsg : ''
      if (!message || !message.includes('cancel')) {
        const guided = HarmonyPermissionGuide.handleCameraFailure(error)
        if (!guided) {
          uni.showToast({ title: '拍照失败，请重试', icon: 'none' })
        }
      }
    }
  })
}

async function confirmLateClock(preparedData = null) {
  let activeClockData = null
  const hasPreparedData = isPreparedClockData(preparedData)
  if (clockWindow.value.disabled) return
  if (!canClock.value) {
    if (isMockLocation.value) {
      await showMockLocationBlockedDialog()
      return
    }
    uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
    return
  }
  const deviceBaseData = hasPreparedData ? { ...preparedData } : null
  const fieldLate = hasPreparedData ? !!deviceBaseData.isFieldWork : isFieldLateClock.value
  const submitLateReason = (hasPreparedData ? deviceBaseData.lateReason || '' : lateReason.value).trim()
  const submitFieldReason = (hasPreparedData ? deviceBaseData.fieldReason || '' : lateFieldReason.value).trim()
  const submitLatePhoto = hasPreparedData
    ? (deviceBaseData.lateScenePhoto || deviceBaseData.scenePhoto || deviceBaseData.abnormalScenePhoto || '')
    : lateScenePhotoUrl.value
  if (!submitLateReason) {
    uni.showToast({ title: '请填写迟到原因', icon: 'none' }); return
  }
  if (fieldLate && !submitFieldReason) {
    uni.showToast({ title: '请填写外勤说明', icon: 'none' }); return
  }
  if (!submitLatePhoto) {
    uni.showToast({ title: '请先拍摄现场照片', icon: 'none' }); return
  }
  try {
    if (submitting.value) return
    const allowOverride = await confirmOverrideIfNeeded()
    if (!allowOverride) {
      clearPendingDeviceClockData()
      return
    }
    submitting.value = true
    const baseData = deviceBaseData || await getOrPrepareDeviceClockData()
    if (!baseData) return
    const data = {
      ...baseData,
      gpsLat: userLat.value,
      gpsLng: userLng.value,
      address: currentAddr.value,
      lateReason: submitLateReason,
      lateScenePhoto: submitLatePhoto,
      ...(fieldLate ? {
        isFieldWork: 1,
        fieldLocationName: baseData.fieldLocationName || getFieldLocationName(),
        fieldReason: submitFieldReason,
        scenePhoto: baseData.scenePhoto || submitLatePhoto
      } : {}),
      remark: baseData.remark || buildClockAuditRemark(),
      isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
    }
    await refreshClockSecurityEvidence(data)
    activeClockData = stripClientOnlyClockData(data)
    logClockRiskEvidence('submit', activeClockData, { flow: 'late' })
    const res = await clockIn(activeClockData)
    if (res.code === 200) {
      uni.showToast({ title: fieldLate ? '外勤迟到打卡成功' : '打卡成功', icon: 'success' })
      closeLateModal()
      await loadTodayRecords()
      uni.$emit('clockSuccess', {
        clockType: clockWindow.value.type === 'clockIn' ? 1 : 2,
        isFieldWork: fieldLate
      })
    } else {
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'late',
        code: res.code,
        msg: res.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(res.msg, '打卡失败'), icon: 'none' })
    }
  } catch(e) {
    if (isClientClockBlockedError(e)) return
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'late' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 外勤打卡 ==========
const showFieldModal = ref(false)
const fieldReason = ref('')
const scenePhotoUrl = ref('')

function resetFieldForm() {
  fieldReason.value = ''
  scenePhotoUrl.value = ''
}

function closeFieldModal() {
  showFieldModal.value = false
  clearPendingDeviceClockData()
  resetFieldForm()
}

async function handleFieldClock() {
  if (!canClock.value) {
    if (isMockLocation.value) {
      await showMockLocationBlockedDialog()
      return
    }
    uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
    return
  }
  if (submitting.value) return
  ;(async () => {
    submitting.value = true
    try {
      const lateFlow = isPredictedLateClock()
      const deviceData = await prepareDeviceApprovedClockData({
        requireLateReason: lateFlow,
        requireFieldReason: true,
        requirePhoto: true
      })
      if (!deviceData) return
      if (lateFlow) {
        if (deviceData.__deviceRiskInlineCompleted) {
          submitting.value = false
          await confirmLateClock(deviceData)
          return
        }
        primeLateFormFromDeviceClockData(deviceData)
        showLateModal.value = true
        return
      }
      if (deviceData.__deviceRiskInlineCompleted) {
        submitting.value = false
        await confirmFieldClock(deviceData)
        return
      }
      primeFieldFormFromDeviceClockData(deviceData)
      showFieldModal.value = true
    } catch (e) {
      if (isClientClockBlockedError(e)) return
      uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
    } finally {
      submitting.value = false
    }
  })()
}

function takeScenePhoto() {
  uni.chooseImage({
    count: 1,
    sourceType: ['camera'],
    async success(res) {
      const tempPath = res.tempFilePaths[0]
      try {
        const result = await upload({
          url: '/common/upload',
          filePath: tempPath,
          name: 'file'
        })
        scenePhotoUrl.value = result.fileName || result.url
        uni.showToast({ title: '照片已上传', icon: 'success' })
      } catch (e) {
        console.error('上传现场照片失败', e)
      }
    },
    fail(error) {
      const message = error && error.errMsg ? error.errMsg : ''
      if (!message || !message.includes('cancel')) {
        const guided = HarmonyPermissionGuide.handleCameraFailure(error)
        if (!guided) {
          uni.showToast({ title: '拍照失败，请重试', icon: 'none' })
        }
      }
    }
  })
}

function getFieldLocationName() {
  const locationName = (currentAddr.value || '').trim()
  const fallbackLocation = isLocated.value
    ? `${Number(userLat.value).toFixed(6)}, ${Number(userLng.value).toFixed(6)}`
    : ''
  return locationName || fallbackLocation || '未知位置'
}

async function confirmFieldClock(preparedData = null) {
  let activeClockData = null
  const hasPreparedData = isPreparedClockData(preparedData)
  if (clockWindow.value.disabled) return
  if (!canClock.value) {
    if (isMockLocation.value) {
      await showMockLocationBlockedDialog()
      return
    }
    uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
    return
  }
  const deviceBaseData = hasPreparedData ? { ...preparedData } : null
  const submitFieldReason = (hasPreparedData ? deviceBaseData.fieldReason || '' : fieldReason.value).trim()
  const submitScenePhoto = hasPreparedData
    ? (deviceBaseData.scenePhoto || deviceBaseData.abnormalScenePhoto || '')
    : scenePhotoUrl.value
  if (!submitFieldReason) {
    uni.showToast({ title: '请填写外勤备注', icon: 'none' }); return
  }
  if (!submitScenePhoto) {
    uni.showToast({ title: '请先拍摄现场照片', icon: 'none' }); return
  }
  try {
    if (submitting.value) return
    const allowOverride = await confirmOverrideIfNeeded()
    if (!allowOverride) {
      clearPendingDeviceClockData()
      return
    }
    submitting.value = true
    // 对齐Web端: 不传clockType，由后端自动判断；外勤标记isFieldWork
    const baseData = deviceBaseData || await getOrPrepareDeviceClockData()
    if (!baseData) return
    const data = {
      ...baseData,
      gpsLat: userLat.value,
      gpsLng: userLng.value,
      address: currentAddr.value,
      isFieldWork: 1,
      fieldLocationName: baseData.fieldLocationName || getFieldLocationName(),
      fieldReason: submitFieldReason,
      scenePhoto: submitScenePhoto,
      remark: baseData.remark || buildClockAuditRemark(),
      isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
    }
    await refreshClockSecurityEvidence(data)
    activeClockData = stripClientOnlyClockData(data)
    logClockRiskEvidence('submit', activeClockData, { flow: 'field' })
    const res = await clockIn(activeClockData)
    if (res.code === 200) {
      uni.showToast({ title: '外勤打卡成功', icon: 'success' })
      closeFieldModal()
      await loadTodayRecords()

      // 通知App.vue统一管理GPS追踪启停
      uni.$emit('clockSuccess', {
        clockType: clockWindow.value.type === 'clockIn' ? 1 : 2,
        isFieldWork: true
      })
    } else {
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'field',
        code: res.code,
        msg: res.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(res.msg, '打卡失败'), icon: 'none' })
    }
  } catch(e) {
    if (isClientClockBlockedError(e)) return
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'field' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 初始化 ==========
async function init() {
  currentAddr.value = ''
  lastValidAddr.value = ''

  tick()
  timer = setInterval(tick, 1000)

  try {
    const res = await getActiveLocation()
    if (res.code === 200 && res.data) {
      companyLat.value = Number(res.data.gpsLat)
      companyLng.value = Number(res.data.gpsLng)
      companyName.value = res.data.locationName || '公司'
      checkRadius.value = Number(res.data.checkRadius) || 500
    }
  } catch(e) { console.error(e) }

  startLocationTimer()

  await loadAttendanceConfig()
  await loadTodayRecords()
}

onMounted(init)
onUnmounted(() => {
  if (timer) clearInterval(timer)
  if (locationTimer) { clearInterval(locationTimer); locationTimer = null }
  clearPendingDeviceClockData()
})

</script>

<style scoped>
.exempt-container {
  min-height: 100vh;
  background: var(--bg-base);
}
.exempt-card {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 120rpx 60rpx; margin: 40rpx 32rpx;
  background: var(--bg-card); border-radius: 32rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.03);
}
.exempt-icon { font-size: 100rpx; margin-bottom: 32rpx; }
.exempt-title { font-size: 38rpx; font-weight: 700; color: var(--text-title); margin-bottom: 16rpx; }
.exempt-desc { font-size: 28rpx; color: var(--text-muted); text-align: center; }

.clock-page {
  min-height: 100vh;
  background: var(--bg-base);
  font-family: -apple-system, 'SF Pro Display', 'Helvetica Neue', sans-serif;
}

.nav-bar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 100;
  background: rgba(245, 245, 247, 0.75);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: 0 1rpx 0 rgba(0,0,0,0.05);
}
.nav-inner {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16rpx;
}
.nav-back {
  width: 64rpx; height: 64rpx;
  display: flex; align-items: center; justify-content: center;
  border-radius: 50%;
  transition: background 0.2s;
}
.nav-back:active { background: rgba(0,0,0,0.05); }
.nav-back-icon { font-size: 44rpx; color: var(--text-body); font-weight: 300; }
.nav-title { font-size: 32rpx; font-weight: 700; color: var(--text-title); letter-spacing: -0.02em; }
.nav-placeholder { width: 64rpx; }

.page-body {
  height: 100vh;
  padding: 0 32rpx 40rpx;
  box-sizing: border-box;
}

.device-risk-open .page-body {
  overflow: hidden;
}

.security-warn {
  background: var(--error);
  padding: 16rpx 30rpx;
  text-align: center;
  box-shadow: 0 4rpx 12rpx rgba(239,68,68,0.2);
}
.warn-text { font-size: 24rpx; color: var(--text-inverse); font-weight: 700; letter-spacing: 0.05em; }

.map-area {
  position: relative;
  height: 40vh;
  border-radius: 0 0 40rpx 40rpx;
  overflow: visible;
  box-shadow: 0 12rpx 40rpx -12rpx rgba(0,0,0,0.1);
  transform: translateZ(0);
  margin: 0 -32rpx;
}
.clock-map { width: 100%; height: 100%; }
.map-provider-guard {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 260rpx;
  height: 96rpx;
  z-index: 8;
  background: rgba(255, 255, 255, 0.01);
}
.map-info-panel {
  position: absolute;
  bottom: 24rpx; left: 24rpx; right: 24rpx;
  z-index: 10;
  background: rgba(255,255,255,0.85);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  padding: 24rpx 32rpx;
  pointer-events: none;
  border-radius: 28rpx;
  border: 1rpx solid rgba(255,255,255,0.4);
  box-shadow: 0 8rpx 32rpx rgba(0,0,0,0.08);
}
.map-info-row { display: flex; align-items: center; }
.map-info-row.meta { margin-top: 10rpx; gap: 20rpx; }
.map-info-addr {
  font-size: 26rpx; color: var(--text-body); font-weight: 700;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  letter-spacing: -0.01em;
}
.map-meta-item { display: flex; align-items: center; gap: 8rpx; }
.meta-dot { width: 14rpx; height: 14rpx; border-radius: 50%; box-shadow: 0 0 8rpx currentColor; }
.meta-dot.inrange { background: var(--success); color: rgba(16,185,129,0.5); }
.meta-dot.outrange { background: var(--warning); color: rgba(245,158,11,0.5); }
.meta-text { font-size: 22rpx; color: var(--text-label); font-weight: 600; }
.meta-text.text-ok { color: var(--success); }
.map-area-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(180deg, rgba(245,246,250,0.96), rgba(255,255,255,0.98));
  border: 1rpx solid rgba(0,0,0,0.04);
}
.map-placeholder-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  padding: 28rpx 32rpx;
  text-align: center;
}
.map-placeholder-title {
  font-size: 30rpx;
  font-weight: 800;
  color: var(--text-title);
}
.map-placeholder-desc,
.map-placeholder-meta {
  font-size: 24rpx;
  color: var(--text-muted);
  line-height: 1.6;
}

.btn-area { display: flex; justify-content: center; margin: 64rpx 0 24rpx; }
.clockin-btn {
  width: 300rpx; height: 300rpx; border-radius: 50%;
  display: flex; flex-direction: column; justify-content: center; align-items: center;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
  position: relative; background: var(--bg-card);
}
.clockin-btn::before {
  content: ''; position: absolute; inset: 12rpx;
  border-radius: 50%; border: 2rpx dashed rgba(0,0,0,0.1); transition: all 0.3s;
}
.clockin-btn::after {
  content: ''; position: absolute; inset: 24rpx;
  border-radius: 50%; background: var(--bg-input); z-index: 0; transition: all 0.3s;
}
.clockin-btn:active { transform: scale(0.92); }
.time-text {
  font-size: 56rpx; font-weight: 800; color: var(--text-title);
  letter-spacing: -0.04em; font-family: 'JetBrains Mono', 'SF Mono', monospace;
  position: relative; z-index: 1;
}
.action-text {
  font-size: 22rpx; color: var(--text-label); margin-top: 8rpx;
  letter-spacing: 0.15em; font-weight: 700; text-transform: uppercase;
  position: relative; z-index: 1;
}
.clockin-btn.primary {
  background: linear-gradient(135deg, #e0f2fe, #bae6fd);
  box-shadow: 0 20rpx 50rpx -10rpx rgba(14,165,233,0.3); border: none;
}
.clockin-btn.primary::before { border-color: rgba(14,165,233,0.3); }
.clockin-btn.primary::after { background: var(--bg-card); box-shadow: 0 4rpx 16rpx rgba(14,165,233,0.1); }
.clockin-btn.primary .time-text { color: var(--info); }
.clockin-btn.primary .action-text { color: var(--info); }
.clockin-btn.done {
  background: var(--bg-inset); box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.03); pointer-events: none;
}
.clockin-btn.done::before { border-color: rgba(0,0,0,0.05); }
.clockin-btn.done::after { background: var(--bg-input); }
.clockin-btn.done .time-text { color: var(--text-muted); }
.clockin-btn.done .action-text { color: var(--text-disabled); }
.clockin-btn.field {
  background: linear-gradient(135deg, #fef3c7, #fde047);
  box-shadow: 0 20rpx 50rpx -10rpx rgba(234,179,8,0.3);
}
.clockin-btn.field::before { border-color: rgba(234,179,8,0.3); }
.clockin-btn.field::after { background: var(--bg-card); }
.clockin-btn.field .time-text { color: var(--warning); }
.clockin-btn.field .action-text { color: #eab308; }
.clockin-btn.off {
  background: var(--bg-card); border: 1rpx solid var(--border);
  box-shadow: 0 10rpx 30rpx rgba(0,0,0,0.02);
}
.clockin-btn.locating { background: #ecfeff; border: none; }
.clockin-btn.locating::before {
  border: 2rpx solid var(--cyan);
  animation: pulse-ring 2s cubic-bezier(0.4, 0, 0.6, 1) infinite;
}
.clockin-btn.locating::after { background: var(--bg-card); }
.clockin-btn.locating .time-text { color: var(--cyan); }
.clockin-btn.locating .action-text { color: var(--cyan); }
@keyframes pulse-ring {
  0% { transform: scale(0.95); opacity: 1; }
  100% { transform: scale(1.3); opacity: 0; }
}

.hint-text {
  display: block; text-align: center; font-size: 24rpx; color: var(--text-muted);
  font-weight: 600; margin-bottom: 40rpx; letter-spacing: 0.05em;
}
.hint-text.warn { color: var(--warning); }

.today-card {
  background: var(--bg-card); border-radius: 32rpx; padding: 10rpx 40rpx;
  box-shadow: 0 4rpx 24rpx rgba(0,0,0,0.03); border: 1px solid rgba(0,0,0,0.02);
}
.today-row { display: flex; align-items: center; padding: 32rpx 0; gap: 24rpx; }
.today-bar { width: 8rpx; height: 64rpx; border-radius: 8rpx; flex-shrink: 0; }
.bar-ok { background: var(--info); }
.bar-wait { background: var(--bg-inset); }
.today-info { flex: 1; }
.today-label { font-size: 24rpx; color: var(--text-label); font-weight: 700; display: block; }
.today-val {
  font-size: 36rpx; font-weight: 800; color: var(--text-title); display: block;
  margin-top: 4rpx; letter-spacing: -0.02em;
}
.today-val.ok { color: var(--info); }
.today-val.late { color: var(--error); }
.today-val.early { color: var(--warning); }
.today-val.absent { color: var(--error); }
.today-val.leave { color: var(--purple); }
.today-val.makeup { color: #7C3AED; }
.today-val.muted { color: var(--text-disabled); font-weight: 600; }
.today-tag { font-size: 22rpx; font-weight: 700; padding: 6rpx 18rpx; border-radius: 12rpx; flex-shrink: 0; }
.today-tag.ok { background: #f0f9ff; color: var(--info); }
.today-tag.late { background: #fef2f2; color: var(--error); }
.today-tag.early { background: #fffbeb; color: var(--warning); }
.today-tag.absent { background: #fef2f2; color: var(--error); }
.today-tag.leave { background: #f5f3ff; color: var(--purple); }
.today-tag.makeup { background: #ede9fe; color: #7C3AED; }
.today-divider {
  height: 2rpx;
  background: linear-gradient(to right, transparent, var(--border-light) 10%, var(--border-light) 90%, transparent);
}
.today-footer { padding: 24rpx 0; border-top: 2rpx dashed var(--border-light); text-align: center; }
.today-footer-text { font-size: 24rpx; color: var(--text-muted); font-weight: 600; letter-spacing: 0.02em; }

.dd-field-mask { position: fixed; inset: 0; z-index: 998; background: rgba(0,0,0,0.45); }
.dd-field-panel {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 999;
  background: #f5f6f7; border-radius: 24rpx 24rpx 0 0;
  transform: translateY(100%);
  transition: transform 0.32s cubic-bezier(0.32, 0.72, 0, 1);
  max-height: 90vh; display: flex; flex-direction: column;
}
.dd-panel-show { transform: translateY(0); }
.dd-drag-bar { display: flex; justify-content: center; padding: 16rpx 0 8rpx; }
.dd-drag-line { width: 64rpx; height: 8rpx; border-radius: 4rpx; background: #d9d9d9; }
.dd-panel-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8rpx 32rpx 20rpx;
}
.dd-panel-cancel { font-size: 30rpx; color: #666; }
.dd-panel-cancel:active { opacity: 0.6; }
.dd-panel-title { font-size: 34rpx; font-weight: 700; color: #1a1a1a; }
.dd-panel-body { flex: 1; overflow: hidden; padding: 0 24rpx; }
.dd-location-card {
  display: flex; align-items: flex-start; gap: 20rpx;
  background: #fff; border-radius: 20rpx; padding: 28rpx 24rpx; margin-bottom: 20rpx;
}
.dd-location-icon-wrap {
  width: 72rpx; height: 72rpx; border-radius: 50%;
  background: #e8f7f0; display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.dd-location-icon { font-size: 36rpx; }
.dd-location-info { flex: 1; }
.dd-location-addr { font-size: 28rpx; font-weight: 600; color: #1a1a1a; display: block; line-height: 1.5; }
.dd-location-sub { font-size: 24rpx; color: #999; margin-top: 8rpx; display: block; }
.dd-location-sub.out { color: #ff6b35; }
.dd-section { background: #fff; border-radius: 20rpx; padding: 28rpx 24rpx; margin-bottom: 20rpx; }
.dd-section-header { display: flex; align-items: center; gap: 12rpx; margin-bottom: 20rpx; }
.dd-section-title { font-size: 30rpx; font-weight: 600; color: #1a1a1a; }
.dd-section-required {
  font-size: 20rpx; color: #fff; background: #ff4d4f;
  padding: 2rpx 10rpx; border-radius: 6rpx; font-weight: 600;
}
.dd-photo-area {
  width: 160rpx; height: 160rpx; border-radius: 16rpx;
  border: 2rpx dashed #d9d9d9; overflow: hidden;
}
.dd-photo-area:active { opacity: 0.8; }
.dd-photo-placeholder {
  width: 100%; height: 100%; background: #f7f8fa;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8rpx;
}
.dd-photo-plus { font-size: 56rpx; color: #bbb; line-height: 1; }
.dd-photo-hint { font-size: 22rpx; color: #bbb; }
.dd-photo-preview { width: 100%; height: 100%; }
.dd-remark-wrap { position: relative; }
.dd-remark-input {
  width: 100%; min-height: 120rpx; font-size: 28rpx; color: #333;
  background: #f7f8fa; border: 1rpx solid #e8e8e8; border-radius: 16rpx;
  padding: 20rpx; box-sizing: border-box;
}
.dd-remark-counter { display: block; text-align: right; font-size: 20rpx; color: #bbb; margin-top: 8rpx; }
.dd-panel-footer { padding: 20rpx 24rpx 48rpx; }
.dd-clock-btn {
  width: 100%; height: 96rpx; border-radius: 48rpx; border: none;
  background: #00c06f;
  display: flex; flex-direction: row; align-items: center; justify-content: center; gap: 16rpx;
  box-shadow: 0 8rpx 24rpx rgba(0,192,111,0.3);
}
.dd-clock-btn.late { background: #ef4444; box-shadow: 0 8rpx 24rpx rgba(239,68,68,0.28); }
.dd-clock-btn[disabled] { opacity: 0.5; box-shadow: none; }
.dd-clock-time { font-size: 36rpx; font-weight: 800; color: #fff; font-family: 'SF Mono', monospace; }
.dd-clock-label { font-size: 28rpx; font-weight: 700; color: rgba(255,255,255,0.9); }
</style>
