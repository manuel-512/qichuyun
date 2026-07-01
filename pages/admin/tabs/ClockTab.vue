<template>
  <view class="clock-tab">
    <!-- 总经理免打卡提示 -->
    <view v-if="isExemptFromClock" class="exempt-card">
      <view class="exempt-icon-wrap">
        <view class="icon-crown"></view>
      </view>
      <text class="exempt-title">您无需打卡</text>
      <text class="exempt-desc">总经理岗位已免除考勤打卡要求</text>
    </view>
    <template v-else>
    <!-- 安全警告条 -->
    <view class="security-warn" v-if="securityWarning">
      <text class="warn-text">{{ securityWarning }}</text>
    </view>

    <!-- 地图区域 - 固定不滚动 -->
    <view class="map-area" v-if="!showFieldModal && !showLateModal && !deviceRiskDialog.visible">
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
      />
    </view>

    <!-- 定位信息面板 - 独立于地图外部 -->
    <view class="info-panel" v-if="!showFieldModal && !showLateModal && !deviceRiskDialog.visible">
      <view class="info-header">
        <view class="info-addr-wrap">
          <view class="icon-location"></view>
          <view class="addr-text-group">
            <text class="info-label">当前位置</text>
            <text class="info-addr">{{ displayAddr }}</text>
          </view>
        </view>
        <view class="track-btn" @tap="toggleTrack">
          <text class="track-btn-text">{{ showTrack ? '隐藏轨迹' : '显示轨迹' }}</text>
        </view>
      </view>
      <view class="info-meta">
        <view class="meta-item" v-if="companyName">
          <text class="meta-dot company"></text>
          <text class="meta-text">{{ companyName }}</text>
        </view>
        <view class="meta-item" v-if="distance >= 0">
          <text class="meta-dot" :class="isInRange ? 'inrange' : 'outrange'"></text>
          <text class="meta-text" :class="isInRange ? 'text-ok' : ''">{{ isInRange ? '范围内' : distanceDisplay }}</text>
        </view>
        <view class="meta-item" v-if="gpsAccuracy > 0">
          <text class="meta-text dim">精度 {{ gpsAccuracy }}m</text>
        </view>
      </view>
    </view>

    <view v-else-if="deviceRiskDialog.visible" class="risk-placeholder">
      <text class="risk-placeholder-title">异常打卡处理中</text>
      <text class="risk-placeholder-desc">请先完成风险确认，地图将暂时收起</text>
    </view>

    <!-- 可滚动内容区 -->
    <scroll-view v-if="!deviceRiskDialog.visible" scroll-y class="scroll-content" :class="{ 'is-modal-open': isModalOverlayActive }" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
    <!-- 打卡按钮区 -->
    <view class="btn-area">
      <view v-if="!clockWindow.show" class="clockin-btn off">
        <text class="time-text">{{ timeStr }}</text>
        <text class="action-text">{{ clockWindow.text }}</text>
      </view>
      <view v-else-if="!isLocated" class="clockin-btn locating" @click="retryLocation">
        <text class="time-text">...</text>
        <text class="action-text">{{ locationActionText }}</text>
      </view>
      <view v-else-if="isInRange" class="clockin-btn primary" :class="{ done: clockWindow.disabled || submitting || !canClock }" @click="handleClock">
        <text class="time-text">{{ timeStr }}</text>
        <text class="action-text">{{ clockWindow.disabled ? '已打卡' : clockWindow.text }}</text>
      </view>
      <view v-else class="clockin-btn field" :class="{ done: clockWindow.disabled || submitting || !canClock }" @click="handleFieldClock">
        <text class="time-text">{{ timeStr }}</text>
        <text class="action-text">外勤{{ clockWindow.text }}</text>
      </view>
    </view>

    <!-- 提示信息 -->
    <text class="hint-text warn" v-if="clockWindow.statusHint">{{ clockWindow.statusHint }}</text>
    <text class="hint-text" v-else-if="clockWindow.nextHint">{{ clockWindow.nextHint }}</text>
    <text class="hint-text" v-else-if="!canClock && isLocated">{{ cannotClockReason }}</text>
    <text class="hint-text warn" v-else-if="locationFailed">定位失败，请开启定位权限后点击重试</text>
    <text class="hint-text warn" v-if="overrideHint">{{ overrideHint }}</text>
    <text class="hint-text ok" v-else-if="gpsAccuracy > 0 && gpsAccuracy <= 100">定位精度 {{ gpsAccuracy }}m</text>
    <text class="hint-text warn" v-else-if="gpsAccuracy > 100">定位精度 {{ gpsAccuracy }}m · 精度不足</text>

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
        <text class="today-tag" :class="clockInTime ? getStatusCls(clockInDisplayStatus || clockInStatus) : 'muted'" v-if="clockInTime && shouldShowStatusTag(clockInDisplayStatus, clockInStatus)">{{ getStatusName(clockInDisplayStatus || clockInStatus, clockInDisplayText) }}</text>
        <text class="today-tag ok" v-else-if="clockInTime && clockInStatus === 0">正常</text>
        <text class="today-tag warn" v-if="clockInDeviceRisk">{{ getDeviceRiskName(clockInDeviceRisk) }}</text>
        <text class="today-tag warn" v-if="clockInLocationRisk">{{ clockInLocationRisk }}</text>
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
        <text class="today-tag warn" v-if="clockOutDeviceRisk">{{ getDeviceRiskName(clockOutDeviceRisk) }}</text>
        <text class="today-tag warn" v-if="clockOutLocationRisk">{{ clockOutLocationRisk }}</text>
      </view>
      <view class="today-footer" v-if="attendanceConfig.workStartTime">
        <text class="today-footer-text">{{ attendanceConfig.workStartTime }} - {{ attendanceConfig.workEndTime }} · {{ attendanceConfig.isSummer ? '夏令时' : '冬令时' }}</text>
      </view>
    </view>

    </scroll-view>

    <!-- 外勤打卡弹窗 -->
    <view class="field-modal" v-if="showFieldModal" @click.self="closeFieldModal">
      <view class="field-modal-dialog">
        <view class="field-modal-content">
          <scroll-view scroll-y class="field-modal-scroll" show-scrollbar="false">
            <view class="field-modal-hero">
              <view class="field-modal-topline">
                <view class="field-hero-badge">
                  <text class="field-hero-badge-text">外勤打卡</text>
                </view>
                <text class="field-modal-caption">请确认地址、说明与现场照片</text>
              </view>
              <text class="field-modal-title">保持地址与轨迹一致</text>
              <view class="field-hero-meta">
                <text class="field-hero-meta-item">自动定位详细地址</text>
                <text class="field-hero-meta-item">补充信息一并提交</text>
                <text class="field-hero-meta-item">现场照片必传</text>
              </view>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">外勤地点</text>
                <text class="field-refresh-btn" @click="refreshFieldAddress">刷新地址</text>
              </view>
              <view class="field-address-chip">
                <view class="icon-location field-address-icon"></view>
                <text class="field-address-text">{{ fieldResolvedAddress }}</text>
              </view>
              <view class="field-location-meta">
                <text class="field-meta-pill" v-if="distance >= 0">距考勤点 {{ distanceDisplay }}</text>
                <text class="field-meta-pill" v-if="gpsAccuracy > 0">定位精度 {{ gpsAccuracy }}m</text>
                <text class="field-meta-pill" v-if="fieldCoordinateText">{{ fieldCoordinateText }}</text>
              </view>
              <input
                class="field-input"
                v-model="fieldLocation"
                maxlength="40"
                placeholder="可补充楼栋、门牌或客户名称（选填）"
              />
              <text class="field-help-text">补充信息会与详细地址一并保存到外勤记录。</text>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">外勤说明</text>
                <text class="field-count-text">{{ fieldReasonCount }}/200</text>
              </view>
              <textarea
                class="field-textarea"
                v-model="fieldReason"
                placeholder="请填写拜访对象、外勤事项或现场情况"
                :maxlength="200"
              ></textarea>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">现场照片</text>
                <text class="field-photo-status" :class="scenePhotoStateClass">{{ scenePhotoStateText }}</text>
              </view>
              <view
                v-if="!scenePhotoPreview"
                class="field-photo-upload"
                :class="{ 'is-uploading': scenePhotoUploading }"
                @click="takeScenePhoto"
              >
                <view class="icon-camera"></view>
                <text class="field-photo-upload-title">{{ scenePhotoUploading ? '照片上传中...' : '拍摄现场照片' }}</text>
                <text class="field-photo-upload-desc">建议拍摄门头、现场环境或客户接待区域</text>
              </view>
              <view v-else class="field-photo-preview-wrap">
                <image class="field-photo-image" :src="scenePhotoPreview" mode="aspectFill" @click="previewScenePhoto" />
                <view class="field-photo-actions">
                  <text class="field-link-btn" @click="previewScenePhoto">预览</text>
                  <text class="field-link-btn" @click="takeScenePhoto">{{ scenePhotoUploading ? '上传中' : '重拍' }}</text>
                  <text class="field-link-btn danger" v-if="scenePhotoUploadError" @click="retryScenePhotoUpload">重试上传</text>
                </view>
                <text class="field-help-text" v-if="scenePhotoUploadError">{{ scenePhotoUploadError }}</text>
                <text class="field-help-text" v-else>照片会在提交前上传到服务器，当前状态会实时同步。</text>
              </view>
            </view>

            <text class="field-submit-tip">
              {{ fieldHasPreciseAddress ? '提交后将保留当前定位地址、说明与现场照片。' : '正在解析详细地址，请稍候后再提交。' }}
            </text>
          </scroll-view>
          <view class="field-modal-btns">
            <button class="field-cancel-btn" @click="closeFieldModal">取消</button>
            <button class="field-confirm-btn" @click="confirmFieldClock" :disabled="submitting || scenePhotoUploading">
              {{ submitting ? '提交中...' : scenePhotoUploading ? '照片上传中...' : '确认外勤打卡' }}
            </button>
          </view>
        </view>
      </view>
    </view>

    <view class="field-modal" v-if="showLateModal" @click.self="closeLateModal">
      <view class="field-modal-dialog">
        <view class="field-modal-content">
          <scroll-view scroll-y class="field-modal-scroll" show-scrollbar="false">
            <view class="field-modal-hero late-hero">
              <view class="field-modal-topline">
                <view class="field-hero-badge late-badge">
                  <text class="field-hero-badge-text">{{ isFieldLateClock ? '外勤迟到' : '迟到打卡' }}</text>
                </view>
                <text class="field-modal-caption">{{ isFieldLateClock ? '请补充迟到原因、外勤说明与现场照片' : '请补充迟到原因与公司现场照片' }}</text>
              </view>
              <text class="field-modal-title">{{ isFieldLateClock ? '确认外勤迟到打卡' : '确认已到达公司' }}</text>
              <view class="field-hero-meta">
                <text class="field-hero-meta-item">迟到原因必填</text>
                <text class="field-hero-meta-item" v-if="isFieldLateClock">外勤说明必填</text>
                <text class="field-hero-meta-item">现场照片必传</text>
              </view>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">当前位置</text>
              </view>
              <view class="field-address-chip">
                <view class="icon-location field-address-icon"></view>
                <text class="field-address-text">{{ displayAddr }}</text>
              </view>
            </view>

            <view class="field-section-card" v-if="isFieldLateClock">
              <view class="field-section-head">
                <text class="field-section-title">外勤说明</text>
                <text class="field-count-text">{{ lateFieldReason.length }}/200</text>
              </view>
              <textarea
                class="field-textarea"
                v-model="lateFieldReason"
                placeholder="请填写拜访对象、外勤事项或现场情况"
                :maxlength="200"
              ></textarea>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">迟到原因</text>
                <text class="field-count-text">{{ lateReason.length }}/200</text>
              </view>
              <textarea
                class="field-textarea"
                v-model="lateReason"
                placeholder="请填写迟到原因"
                :maxlength="200"
              ></textarea>
            </view>

            <view class="field-section-card">
              <view class="field-section-head">
                <text class="field-section-title">现场照片</text>
                <text class="field-photo-status" :class="latePhotoStateClass">{{ latePhotoStateText }}</text>
              </view>
              <view
                v-if="!latePhotoPreview"
                class="field-photo-upload"
                :class="{ 'is-uploading': latePhotoUploading }"
                @click="takeLateScenePhoto"
              >
                <view class="icon-camera"></view>
                <text class="field-photo-upload-title">{{ latePhotoUploading ? '照片上传中...' : '拍摄现场照片' }}</text>
                <text class="field-photo-upload-desc">建议拍摄公司门头、工位或办公现场</text>
              </view>
              <view v-else class="field-photo-preview-wrap">
                <image class="field-photo-image" :src="latePhotoPreview" mode="aspectFill" @click="previewLateScenePhoto" />
                <view class="field-photo-actions">
                  <text class="field-link-btn" @click="previewLateScenePhoto">预览</text>
                  <text class="field-link-btn" @click="takeLateScenePhoto">{{ latePhotoUploading ? '上传中' : '重拍' }}</text>
                  <text class="field-link-btn danger" v-if="latePhotoUploadError" @click="retryLateScenePhotoUpload">重试上传</text>
                </view>
                <text class="field-help-text" v-if="latePhotoUploadError">{{ latePhotoUploadError }}</text>
                <text class="field-help-text" v-else>照片会作为迟到打卡凭证保存到考勤记录。</text>
              </view>
            </view>
          </scroll-view>
          <view class="field-modal-btns">
            <button class="field-cancel-btn" @click="closeLateModal">取消</button>
            <button class="field-confirm-btn late-confirm" @click="confirmLateClock" :disabled="submitting || latePhotoUploading">
              {{ submitting ? '提交中...' : latePhotoUploading ? '照片上传中...' : '确认迟到打卡' }}
            </button>
          </view>
        </view>
      </view>
    </view>
    </template><!-- v-else end -->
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
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import DeviceRiskDialog from '@/components/DeviceRiskDialog.vue'
import { getActiveLocation } from '@/api/location'
import { clockIn, precheckClock, getMyTodayRecord, getConfigForClock } from '@/api/attendance'
import { getGpsTrack } from '@/api/gps'
import config from '@/config'
import upload from '@/utils/upload'
import { useUserStore } from '@/store/modules/user'
import { isClockExempt } from '@/constants/roles'
import LocationService from '@/utils/LocationServiceV2.js'
import { attachTrustedDeviceSignature } from '@/utils/TrustedDeviceService'
import { collectLocationRiskEvidence, reportLocationRiskEvidence } from '@/utils/LocationRiskCollector'
import { getWarmClockLocation, rememberClockLocation } from '@/utils/ClockLocationWarmup'
import { createClockPerfTrace } from '@/utils/ClockPerfTrace'
import { buildClockDeviceRiskMessage, formatDeviceRisk, sanitizeBackendMessage } from '@/utils/attendanceRiskText'
import {
  getMapMarkerSize,
  getMapPolylineWidth,
  normalizeMapCircle,
  normalizeMapCallout,
  shouldShowNativeMapLocation
} from '@/utils/platform/map/HarmonyMapStyle.js'
import HarmonyPermissionGuide from '@/utils/platform/permission/HarmonyPermissionGuide.js'

const CLOCK_SECURITY_EVIDENCE_MAX_AGE_MS = 90 * 1000

const props = defineProps({ visible: Boolean })

// ========== 轨迹功能 ==========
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
  try {
    const today = new Date().toISOString().split('T')[0]
    const res = await getGpsTrack({
      employeeId: userStore.id,
      beginRecordTime: today + ' 00:00:00',
      endRecordTime: today + ' 23:59:59'
    })
    if (res.code === 200 && res.rows) {
      trackPoints.value = res.rows.sort((a, b) => new Date(a.recordTime) - new Date(b.recordTime))
      console.log('加载轨迹成功:', trackPoints.value.length, '个点')
    }
  } catch (e) {
    console.error('加载轨迹失败', e)
    uni.showToast({ title: '加载轨迹失败', icon: 'none' })
  }
}

// ========== 角色检查 ==========
const userStore = useUserStore()
const isExemptFromClock = computed(() => isClockExempt(userStore.roles))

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

function getClockPerfMeta() {
  let platform = ''
  try {
    platform = (uni.getSystemInfoSync() || {}).platform || ''
  } catch (e) {}
  return {
    platform,
    clockType: clockWindow.value.type || ''
  }
}

async function runClockPerfStep(perfTrace, name, fn) {
  return perfTrace ? perfTrace.measure(name, fn) : fn()
}

async function attachClockSecurityEvidence(data, perfTrace = null) {
  try {
    data.locationRisk = await runClockPerfStep(perfTrace, 'locationRisk.collect', () => collectLocationRiskEvidence({
      currentLocation: {
        latitude: userLat.value,
        longitude: userLng.value,
        accuracy: gpsAccuracy.value
      },
      distanceToCompany: distance.value >= 0 ? distance.value : 0
    }))
  } catch (e) {
    console.warn('[location-risk] collect skipped:', e)
    data.locationRisk = {
      gpsAccuracy: gpsAccuracy.value || 0,
      sampleCount: 0,
      distanceToCompany: distance.value >= 0 ? distance.value : 0,
      riskFlags: ['CLIENT_COLLECT_FAILED']
    }
  }

  logClockRiskEvidence('collected', data)
  await runClockPerfStep(perfTrace, 'trustedDevice.attachSignatureTotal', () =>
    attachTrustedDeviceSignature(data, { silent: false, perfTrace })
  )
  logClockRiskEvidence('signed', data)

  data.__clockSecurityEvidenceAt = Date.now()
  return data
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
  return !!showFieldModal.value || !!showLateModal.value || !!deviceRiskDialog.value.visible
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

async function applyDeviceApproval(data, context = {}, perfTrace = null) {
  const approvalContext = normalizeDeviceRiskDialogContext(context)
  Object.assign(data, getClockDeviceInfo())
  const res = await runClockPerfStep(perfTrace, 'clock.precheckRequest', () => precheckClock(data))
  const check = res.data || {}
  if (!check.risk && !check.mismatch) return true
  if (check.allowContinue === false) {
    uni.showToast({ title: sanitizeBackendMessage(check.message || '当前手机暂不可继续打卡', '当前手机暂不可继续打卡'), icon: 'none' })
    return false
  }
  const action = await runClockPerfStep(perfTrace, 'clock.deviceRiskDialogWait', () => openDeviceRiskDialog(check, {
    remark: data.abnormalRemark || approvalContext.remark || '',
    lateReason: data.lateReason || approvalContext.lateReason || '',
    fieldReason: data.fieldReason || approvalContext.fieldReason || '',
    requireLateReason: !!approvalContext.requireLateReason,
    requireFieldReason: !!approvalContext.requireFieldReason,
    requirePhoto: !!approvalContext.requirePhoto
  }))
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
  const { __deviceRiskInlineCompleted, __clockSecurityEvidenceAt, ...submitData } = data
  return submitData
}

function isPreparedClockData(data) {
  return !!data && typeof data === 'object' && (
    data.__deviceRiskInlineCompleted ||
    Object.prototype.hasOwnProperty.call(data, 'gpsLat') ||
    Object.prototype.hasOwnProperty.call(data, 'deviceRiskConfirmed')
  )
}

async function prepareDeviceApprovedClockData(context = {}, perfTrace = null) {
  const data = {
    clockRequestId: createClockRequestId(),
    gpsLat: userLat.value,
    gpsLng: userLng.value,
    address: getSubmitAddress(),
    remark: buildClockAuditRemark(),
    isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
  }
  await attachClockSecurityEvidence(data, perfTrace)
  const deviceApproved = await applyDeviceApproval(data, context, perfTrace)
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
    latePhotoUploadError.value = ''
  }
}

function primeFieldFormFromDeviceClockData(data) {
  const photo = data && (data.scenePhoto || data.abnormalScenePhoto)
  if (photo && !scenePhotoUrl.value) {
    scenePhotoUrl.value = photo
    scenePhotoUploadError.value = ''
  }
}

function hasFreshClockSecurityEvidence(data = {}) {
  const evidenceAt = Number(data.__clockSecurityEvidenceAt || 0)
  if (!evidenceAt || Date.now() - evidenceAt > CLOCK_SECURITY_EVIDENCE_MAX_AGE_MS) {
    return false
  }
  return !!(data.locationRisk && data.trustedDeviceId && data.trustedChallengeId && data.trustedSignature)
}

async function ensureFreshClockSecurityEvidence(data, perfTrace = null) {
  if (hasFreshClockSecurityEvidence(data)) return data
  await attachClockSecurityEvidence(data, perfTrace)
  return data
}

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
  } catch(e) {}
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
  return '当前时段已有请假或调休记录，继续打卡会新增正常打卡记录并回补额度'
})

const canClock = computed(() => {
  if (isMockLocation.value) return false
  if (gpsAccuracy.value > 0 && gpsAccuracy.value > 100) return false
  return true
})
const cannotClockReason = computed(() => {
  if (isMockLocation.value) return '检测到模拟定位，禁止打卡'
  if (gpsAccuracy.value > 100) return `GPS精度不足(${gpsAccuracy.value}m)，请到空旷处重试`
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
const lastValidAddr = ref('')
const distance = ref(-1)

function isCoordinateText(addr) {
  return /^-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?$/.test((addr || '').trim())
}

const displayAddr = computed(() => {
  const addr = (currentAddr.value || lastValidAddr.value || '').trim()
  if (!addr) return '定位中...'
  if (isCoordinateText(addr) && lastValidAddr.value) return lastValidAddr.value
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
  if (companyLat.value && companyLng.value) {
    const size = getMapMarkerSize('company')
    list.push({
      id: 1, latitude: companyLat.value, longitude: companyLng.value,
      width: size.width, height: size.height, iconPath: '/static/images/marker_company.png',
      callout: normalizeMapCallout({ content: companyName.value, display: 'ALWAYS', fontSize: 14, fontWeight: 'bold', borderRadius: 12, padding: 10, bgColor: '#ffffff', color: '#BFA2DB', borderWidth: 1, borderColor: '#F0E8F5' })
    })
  }
  if (userLat.value && userLng.value) {
    const size = getMapMarkerSize('user')
    list.push({
      id: 2, latitude: userLat.value, longitude: userLng.value,
      width: size.width, height: size.height, iconPath: '/static/images/marker_user.png', anchor: { x: 0.5, y: 0.5 },
      callout: normalizeMapCallout({ content: '我的位置', display: 'ALWAYS', fontSize: 13, fontWeight: 'bold', borderRadius: 12, padding: 10, bgColor: '#ffffff', color: '#9AD1E0', borderWidth: 1, borderColor: '#EBF7FA' })
    })
  }
  return list
})

const circles = computed(() => {
  const list = []
  if (!companyLat.value || !companyLng.value) return list
  const lat = companyLat.value, lng = companyLng.value, r = checkRadius.value
  list.push(normalizeMapCircle({ latitude: lat, longitude: lng, radius: r * 1.15, strokeWidth: 0, color: '#00000000', fillColor: '#BFA2DB10' }, 'outer'))
  list.push(normalizeMapCircle({ latitude: lat, longitude: lng, radius: r, strokeWidth: 3, color: '#BFA2DB40', fillColor: '#BFA2DB25' }, 'main'))
  list.push(normalizeMapCircle({ latitude: lat, longitude: lng, radius: r * 0.3, strokeWidth: 0, color: '#00000000', fillColor: '#BFA2DB10' }, 'inner'))
  if (userLat.value && userLng.value) {
    list.push(normalizeMapCircle({ latitude: userLat.value, longitude: userLng.value, radius: 30, strokeWidth: 2, color: '#9AD1E050', fillColor: '#9AD1E020' }, 'user'))
  }
  return list
})

const includePoints = computed(() => {
  // 显示轨迹时，包含所有轨迹点以自适应视野
  if (showTrack.value && trackPoints.value.length > 0) {
    return trackPoints.value.map(p => ({ latitude: p.gpsLat, longitude: p.gpsLng }))
  }
  // 默认包含公司和用户位置
  const pts = []
  if (companyLat.value && companyLng.value) pts.push({ latitude: companyLat.value, longitude: companyLng.value })
  if (userLat.value && userLng.value) pts.push({ latitude: userLat.value, longitude: userLng.value })
  return pts
})

// ========== 距离计算 ==========
function calcDist(lat1, lng1, lat2, lng2) {
  const toRad = v => v * Math.PI / 180
  const R = 6378137
  const dLat = toRad(lat2 - lat1), dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat/2)**2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng/2)**2
  return Math.round(2 * R * Math.asin(Math.sqrt(a)))
}

// ========== 定位 ==========
let locationTimer = null
const addressState = {
  lastLat: 0,
  lastLng: 0,
  isResolved: false,
  requestId: 0
}

function getCoordinateAddress() {
  if (!isLocated.value) return ''
  return `${Number(userLat.value).toFixed(6)}, ${Number(userLng.value).toFixed(6)}`
}

function getSubmitAddress() {
  const addr = (currentAddr.value || lastValidAddr.value || '').trim()
  if (addr) return addr
  return getCoordinateAddress()
}

function processLocationResult(res, options = {}) {
  if (checkMockLocation(res)) return
  if (options.remember !== false) {
    rememberClockLocation(res, 'clock-tab')
  }
  locationFailed.value = false
  userLat.value = res.latitude
  userLng.value = res.longitude
  gpsAccuracy.value = Math.round(res.accuracy || res.horizontalAccuracy || 0)

  const nativeAddress = (res.address || '').trim()
  if (nativeAddress) {
    addressState.requestId += 1
    currentAddr.value = nativeAddress
    lastValidAddr.value = nativeAddress
    addressState.lastLat = res.latitude
    addressState.lastLng = res.longitude
    addressState.isResolved = true
  }

  const moveDist = (addressState.lastLat && addressState.lastLng)
    ? calcDist(res.latitude, res.longitude, addressState.lastLat, addressState.lastLng)
    : -1
  if (moveDist < 0 || moveDist >= 50 || !addressState.isResolved) {
    getAddressFromCoords(res.longitude, res.latitude)
  }

  if (companyLat.value && companyLng.value) {
    distance.value = calcDist(res.latitude, res.longitude, companyLat.value, companyLng.value)
  }
}

async function getAddressFromCoords(lng, lat) {
  const key = config.amapWebApiKey
  if (!key) return
  const requestId = ++addressState.requestId
  try {
    const response = await uni.request({
      url: 'https://restapi.amap.com/v3/geocode/regeo',
      method: 'GET',
      data: {
        key,
        location: `${lng},${lat}`,
        extensions: 'base'
      }
    })
    if (requestId !== addressState.requestId) {
      return
    }
    if (response.data.status === '1' && response.data.regeocode) {
      const formattedAddress = (response.data.regeocode.formatted_address || '').trim()
      if (!formattedAddress) {
        return
      }
      currentAddr.value = formattedAddress
      lastValidAddr.value = formattedAddress
      addressState.lastLat = lat
      addressState.lastLng = lng
      addressState.isResolved = true
    }
  } catch (error) {
    console.error('逆地址解析失败', error)
  }
}

function applyWarmClockLocation() {
  const warmLocation = getWarmClockLocation({ maxAgeMs: 30000 })
  if (!warmLocation) return false
  processLocationResult(warmLocation, { remember: false })
  return true
}

function getLocation() {
  uni.getLocation({
    type: 'gcj02', altitude: true, isHighAccuracy: true, highAccuracyExpireTime: 10000,
    success(res) {
      processLocationResult(res)
    },
    fail(err) {
      HarmonyPermissionGuide.handleLocationFailure(err)
      uni.getLocation({
        type: 'gcj02',
        success(res2) {
          processLocationResult(res2)
        },
        fail(err2) {
          locationFailed.value = true
          HarmonyPermissionGuide.handleLocationFailure(err2)
          if (!lastValidAddr.value) currentAddr.value = '定位失败，请检查权限'
        }
      })
    }
  })
}

function retryLocation() {
  locationFailed.value = false
  currentAddr.value = lastValidAddr.value || '定位中...'
  getLocation()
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
const clockInDeviceRisk = ref('')
const clockOutDeviceRisk = ref('')
const clockInLocationRisk = ref('')
const clockOutLocationRisk = ref('')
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
  const morningEndMinutes = parseTimeToMinutes(attendanceConfig.value.morningEndTime, startMinutes + 240)
  const afternoonStartMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonStartTime,
    morningEndMinutes + 120
  )
  const afternoonCheckinStartMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinStart,
    afternoonStartMinutes
  )
  const afternoonCheckinEndMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinEnd,
    afternoonStartMinutes
  )

  const clockInStart = startMinutes - 30
  const clockInEnd = startMinutes + 30
  let clockOutStart = parseTimeToMinutes(attendanceConfig.value.clockOutStartTime, endMinutes - 30)
  let clockOutEnd = parseTimeToMinutes(attendanceConfig.value.clockOutEndTime, endMinutes + 30)
  if (clockOutStart > clockOutEnd) {
    clockOutStart = endMinutes - 30
    clockOutEnd = endMinutes + 30
  }
  const morningClocked = hasMorningClockIn.value
  const afternoonClocked = hasMorningClockIn.value || hasAfternoonClockIn.value

  if (currentMinutes < morningEndMinutes) {
    if (currentMinutes >= clockInStart && currentMinutes <= clockInEnd) {
      let statusHint = ''
      if (!morningClocked) {
        const grace = attendanceConfig.value.lateGraceMinutes
        if (currentMinutes > startMinutes + grace) {
          statusHint = '当前打卡将记为迟到'
        }
      }
      return { show: true, type: 'clockIn', text: '上班打卡', disabled: morningClocked, nextHint: '', statusHint }
    }
    if (currentMinutes < clockInStart) {
      return {
        show: false,
        type: '',
        text: '未到打卡时间',
        disabled: true,
        nextHint: `上班打卡窗口 ${formatMinutes(clockInStart)}~${formatMinutes(clockInEnd)}`,
        statusHint: ''
      }
    }
    return {
      show: false,
      type: '',
      text: '不在打卡时间',
      disabled: true,
      nextHint: `下午上班打卡窗口 ${formatMinutes(afternoonCheckinStartMinutes)}~${formatMinutes(afternoonCheckinEndMinutes)}`,
      statusHint: ''
    }
  }

  if (currentMinutes >= afternoonCheckinStartMinutes && currentMinutes <= afternoonCheckinEndMinutes) {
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
      disabled: afternoonClocked,
      nextHint: '',
      statusHint
    }
  }

  if (currentMinutes >= afternoonStartMinutes) {
    if (currentMinutes >= clockOutStart && currentMinutes <= clockOutEnd) {
      let statusHint = ''
      if (!hasClockOut.value) {
        const grace = attendanceConfig.value.earlyGraceMinutes
        if (currentMinutes < endMinutes - grace) {
          statusHint = '当前打卡将记为早退'
        }
      }
      return { show: true, type: 'clockOut', text: '下班打卡', disabled: hasClockOut.value, nextHint: '', statusHint }
    }
    if (currentMinutes < clockOutStart) {
      return {
        show: false,
        type: '',
        text: '不在打卡时间',
        disabled: true,
        nextHint: `下班打卡窗口 ${formatMinutes(clockOutStart)}~${formatMinutes(clockOutEnd)}`,
        statusHint: ''
      }
    }
    return { show: false, type: '', text: '今日打卡已结束', disabled: true, nextHint: '', statusHint: '' }
  }

  return {
    show: false,
    type: '',
    text: '午休时间',
    disabled: true,
    nextHint: `午休时间 ${attendanceConfig.value.morningEndTime}~${formatMinutes(afternoonCheckinStartMinutes)}`,
    statusHint: ''
  }
})

function getStatusName(s, displayText = '') {
  if (s === 'makeup') return displayText || '补卡'
  if (displayText) return displayText
  return { 0:'正常', 1:'迟到', 2:'早退', 3:'缺卡', 4:'缺勤', 5:'请假', 6:'调休' }[s] || ''
}
function getStatusCls(s) {
  if (s === 'makeup') return 'makeup'
  return { 0:'ok', 1:'late', 2:'early', 3:'absent', 4:'absent', 5:'leave', 6:'off' }[s] || 'ok'
}
function shouldShowStatusTag(displayStatus, status) {
  if (displayStatus === 'makeup') return true
  const value = Number(status)
  return value > 0 && value !== 4
}
function getDeviceRiskName(type) {
  return formatDeviceRisk(type, '疑似异常设备')
}

function isLocationRiskRecord(record) {
  return !!record && String(record.riskTypes || '').split(',').includes('LOCATION_RISK')
}

function getLocationRiskName(record) {
  if (!isLocationRiskRecord(record)) return ''
  return record.riskLevel === 'high' ? '定位高风险' : '定位异常'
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

let todayRecordsPromise = null

async function doLoadTodayRecords() {
  try {
    const res = await getMyTodayRecord()
    if (res.code === 200) {
      clockInTime.value = ''
      clockOutTime.value = ''
      clockInStatus.value = 0
      clockOutStatus.value = 0
      clockInDisplayStatus.value = ''
      clockOutDisplayStatus.value = ''
      clockInDisplayText.value = ''
      clockOutDisplayText.value = ''
      clockInDeviceRisk.value = ''
      clockOutDeviceRisk.value = ''
      clockInLocationRisk.value = ''
      clockOutLocationRisk.value = ''
      hasClockIn.value = false
      hasClockOut.value = false
      hasMorningClockIn.value = false
      hasAfternoonClockIn.value = false
      offSegments.value = { morning: false, afternoon: false }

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
        clockInDeviceRisk.value = inR.deviceRiskType || ''
        clockInLocationRisk.value = getLocationRiskName(inR)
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
        clockOutDeviceRisk.value = outR.deviceRiskType || ''
        clockOutLocationRisk.value = getLocationRiskName(outR)
      }
      hasClockOut.value = hasNormalRecord(rows, 2)
    }
  } catch(e) {
    console.error(e)
  }
}

async function loadTodayRecords() {
  if (todayRecordsPromise) {
    return todayRecordsPromise
  }
  todayRecordsPromise = doLoadTodayRecords().finally(() => {
    todayRecordsPromise = null
  })
  return todayRecordsPromise
}

function refreshTodayRecordsInBackground() {
  loadTodayRecords().catch(e => console.error(e))
}

async function loadAttendanceConfig() {
  try {
    const res = await getConfigForClock()
    const configs = res.data || res.rows || []
    if (!Array.isArray(configs) || configs.length === 0) return
    const month = new Date().getMonth() + 1
    const isSummer = month >= 5 && month <= 9
    attendanceConfig.value.isSummer = isSummer
    configs.forEach(item => {
      const val = item.configValue ? item.configValue.replace(/"/g, '') : ''
      switch (item.configKey) {
        case 'summer_work_start_time': if (isSummer) attendanceConfig.value.workStartTime = val; break
        case 'winter_work_start_time': if (!isSummer) attendanceConfig.value.workStartTime = val; break
        case 'work_end_time': attendanceConfig.value.workEndTime = val; break
        case 'clock_out_start_time': attendanceConfig.value.clockOutStartTime = val; break
        case 'clock_out_end_time': attendanceConfig.value.clockOutEndTime = val; break
        case 'am_end_time': attendanceConfig.value.morningEndTime = val; break
        case 'pm_start_time': attendanceConfig.value.afternoonStartTime = val; break
        case 'pm_checkin_earliest': attendanceConfig.value.afternoonCheckinStart = val; break
        case 'pm_checkin_latest': attendanceConfig.value.afternoonCheckinEnd = val; break
        case 'late_grace_minutes': attendanceConfig.value.lateGraceMinutes = parseInt(val) || 0; break
        case 'early_grace_minutes': attendanceConfig.value.earlyGraceMinutes = parseInt(val) || 0; break
      }
    })
    if (!attendanceConfig.value.morningEndTime) attendanceConfig.value.morningEndTime = '12:00'
    if (!attendanceConfig.value.afternoonStartTime) attendanceConfig.value.afternoonStartTime = '13:30'
    if (!attendanceConfig.value.afternoonCheckinStart) attendanceConfig.value.afternoonCheckinStart = '13:00'
    if (!attendanceConfig.value.afternoonCheckinEnd) attendanceConfig.value.afternoonCheckinEnd = '14:00'
    // 设置 GPS 追踪时间段（隐私保护）
    if (attendanceConfig.value.workStartTime && attendanceConfig.value.workEndTime) {
      LocationService.setWorkingHours(attendanceConfig.value.workStartTime, attendanceConfig.value.workEndTime)
    }
  } catch(e) {
    console.error('加载考勤配置失败', e)
  }
}

// ========== 打卡提交 ==========
const submitting = ref(false)
const refreshing = ref(false)

async function onRefresh() {
  refreshing.value = true
  try {
    getLocation()
    await loadAttendanceConfig()
    await loadTodayRecords()
  } finally { setTimeout(() => { refreshing.value = false }, 500) }
}

function getLocalClockTimeText() {
  if (timeStr.value && timeStr.value !== '--:--') {
    return timeStr.value
  }
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

function getLocalClockStatus(clockType) {
  if (!clockWindow.value.statusHint) {
    return 0
  }
  return clockType === 1 ? 1 : 2
}

function applyClockSuccessLocalState(clockType) {
  const displayTime = getLocalClockTimeText()
  const status = getLocalClockStatus(clockType)
  if (clockType === 1) {
    clockInTime.value = displayTime
    clockInStatus.value = status
    clockInDisplayStatus.value = ''
    clockInDisplayText.value = ''
    hasClockIn.value = true
    if (getCurrentSegment() === 'afternoon') {
      hasAfternoonClockIn.value = true
    } else {
      hasMorningClockIn.value = true
    }
    return
  }
  clockOutTime.value = displayTime
  clockOutStatus.value = status
  clockOutDisplayStatus.value = ''
  clockOutDisplayText.value = ''
  hasClockOut.value = true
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
  const perfTrace = createClockPerfTrace('normalClock', getClockPerfMeta())
  perfTrace.mark('clock.click')
  try {
    if (submitting.value) {
      perfTrace.finish('skipped', { reason: 'submitting' })
      return
    }
    if (!canClock.value) {
      perfTrace.finish('skipped', { reason: 'cannotClock', message: cannotClockReason.value || '' })
      uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
      return
    }
    if (clockWindow.value.disabled) {
      perfTrace.finish('skipped', { reason: 'clockWindowDisabled' })
      return
    }
    submitting.value = true
    const lateFlow = isPredictedLateClock()
    const deviceFirstData = await runClockPerfStep(perfTrace, 'clock.prepareDeviceApprovedData', () => prepareDeviceApprovedClockData({
      requireLateReason: lateFlow,
      requirePhoto: lateFlow
    }, perfTrace))
    submitting.value = false
    if (!deviceFirstData) {
      perfTrace.finish('cancelled', { reason: 'deviceApprovalRejected' })
      return
    }
    if (lateFlow) {
      if (deviceFirstData.__deviceRiskInlineCompleted) {
        await confirmLateClock(deviceFirstData, perfTrace)
        return
      }
      primeLateFormFromDeviceClockData(deviceFirstData)
      showLateModal.value = true
      perfTrace.finish('waiting_user', { reason: 'lateModalOpened' })
      return
    }
    const deviceFirstAllowOverride = await runClockPerfStep(perfTrace, 'clock.confirmOverrideIfNeeded', () => confirmOverrideIfNeeded())
    if (!deviceFirstAllowOverride) {
      clearPendingDeviceClockData()
      perfTrace.finish('cancelled', { reason: 'overrideCancelled' })
      return
    }
    submitting.value = true
    activeClockData = stripClientOnlyClockData(deviceFirstData)
    logClockRiskEvidence('submit', activeClockData, { flow: 'normal' })
    const deviceFirstRes = await runClockPerfStep(perfTrace, 'clock.submitRequest', () => clockIn(activeClockData))
    if (deviceFirstRes.code === 200) {
      const successClockType = clockWindow.value.type === 'clockIn' ? 1 : 2
      uni.showToast({ title: '打卡成功', icon: 'success' })
      clearPendingDeviceClockData()
      applyClockSuccessLocalState(successClockType)
      refreshTodayRecordsInBackground()
      perfTrace.mark('clock.refreshTodayRecordsBackgroundQueued')
      uni.$emit('clockSuccess', {
        clockType: successClockType
      })
      perfTrace.finish('success', { clockType: successClockType })
    } else {
      perfTrace.finish('failed', { code: deviceFirstRes.code, msg: deviceFirstRes.msg || '' })
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'normal',
        code: deviceFirstRes.code,
        msg: deviceFirstRes.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(deviceFirstRes.msg, '打卡失败'), icon: 'none' })
    }
    return
  } catch(e) {
    perfTrace.finish('error', { error: e?.msg || e?.message || String(e || '') })
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'normal' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 外勤打卡 ==========
function isPredictedLateClock() {
  return clockWindow.value.type === 'clockIn' && !!clockWindow.value.statusHint
}

const isFieldLateClock = computed(() => !isInRange.value && isPredictedLateClock())
const showLateModal = ref(false)
const lateReason = ref('')
const lateFieldReason = ref('')
const lateScenePhotoUrl = ref('')
const lateScenePhotoLocalPath = ref('')
const latePhotoUploading = ref(false)
const latePhotoUploadError = ref('')

const latePhotoPreview = computed(() => lateScenePhotoLocalPath.value || lateScenePhotoUrl.value || '')
const latePhotoStateText = computed(() => {
  if (latePhotoUploading.value) return '上传中'
  if (lateScenePhotoUrl.value) return '已上传'
  if (latePhotoUploadError.value) return '上传失败'
  return '必传'
})
const latePhotoStateClass = computed(() => ({
  'is-uploading': latePhotoUploading.value,
  'is-uploaded': !!lateScenePhotoUrl.value,
  'is-error': !!latePhotoUploadError.value
}))

function resetLateForm() {
  lateReason.value = ''
  lateFieldReason.value = ''
  lateScenePhotoUrl.value = ''
  lateScenePhotoLocalPath.value = ''
  latePhotoUploadError.value = ''
}

function closeLateModal() {
  if (latePhotoUploading.value) {
    uni.showToast({ title: '照片上传中，请稍候', icon: 'none' })
    return
  }
  showLateModal.value = false
  clearPendingDeviceClockData()
}

async function uploadLateScenePhoto(filePath) {
  if (!filePath) return
  latePhotoUploading.value = true
  latePhotoUploadError.value = ''
  lateScenePhotoUrl.value = ''
  try {
    const data = await upload({ url: '/common/upload', filePath, name: 'file' })
    const uploadedUrl = (data.fileName || data.url || '').trim()
    if (!uploadedUrl) throw new Error('missing uploaded file url')
    lateScenePhotoUrl.value = uploadedUrl
    uni.showToast({ title: '现场照片已上传', icon: 'success' })
  } catch (error) {
    console.error('迟到现场照片上传失败', error)
    latePhotoUploadError.value = '现场照片上传失败，请重新拍摄或重试上传'
    uni.showToast({ title: latePhotoUploadError.value, icon: 'none' })
  } finally {
    latePhotoUploading.value = false
  }
}

async function takeLateScenePhoto() {
  if (latePhotoUploading.value) return
  try {
    const res = await chooseCameraImage()
    const tempPath = res.tempFilePaths && res.tempFilePaths[0]
    if (!tempPath) return
    lateScenePhotoLocalPath.value = tempPath
    latePhotoUploadError.value = ''
    await uploadLateScenePhoto(tempPath)
  } catch (error) {
    const message = error && error.errMsg ? error.errMsg : ''
    if (!message || !message.includes('cancel')) {
      const guided = HarmonyPermissionGuide.handleCameraFailure(error)
      if (!guided) {
        uni.showToast({ title: '拍照失败，请重试', icon: 'none' })
      }
    }
  }
}

function previewLateScenePhoto() {
  const current = latePhotoPreview.value
  if (!current) return
  uni.previewImage({ current, urls: [current] })
}

async function retryLateScenePhotoUpload() {
  if (!lateScenePhotoLocalPath.value || latePhotoUploading.value) return
  await uploadLateScenePhoto(lateScenePhotoLocalPath.value)
}

async function confirmLateClock(preparedData = null, perfTrace = null) {
  const activePerfTrace = perfTrace || createClockPerfTrace('lateClock', getClockPerfMeta())
  activePerfTrace.mark('lateClock.confirmClick')
  let activeClockData = null
  const hasPreparedData = isPreparedClockData(preparedData)
  if (clockWindow.value.disabled) {
    return
  }
  if (!canClock.value) {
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
  if (!submitLateReason) { uni.showToast({ title: '请填写迟到原因', icon: 'none' }); return }
  if (fieldLate && !submitFieldReason) { uni.showToast({ title: '请填写外勤说明', icon: 'none' }); return }
  if (!hasPreparedData && latePhotoUploading.value) { uni.showToast({ title: '照片上传中，请稍候', icon: 'none' }); return }
  if (!submitLatePhoto) { uni.showToast({ title: '请先拍摄现场照片', icon: 'none' }); return }
  const allowOverride = await runClockPerfStep(activePerfTrace, 'clock.confirmOverrideIfNeeded', () => confirmOverrideIfNeeded())
  if (!allowOverride) {
    clearPendingDeviceClockData()
    activePerfTrace.finish('cancelled', { reason: 'overrideCancelled' })
    return
  }
  submitting.value = true
  try {
    const baseData = deviceBaseData || await runClockPerfStep(activePerfTrace, 'clock.prepareDeviceApprovedData', () => getOrPrepareDeviceClockData())
    if (!baseData) {
      activePerfTrace.finish('cancelled', { reason: 'deviceApprovalRejected' })
      return
    }
    const data = {
      ...baseData,
      clockRequestId: createClockRequestId(),
      gpsLat: userLat.value,
      gpsLng: userLng.value,
      address: getSubmitAddress(),
      lateReason: submitLateReason,
      lateScenePhoto: submitLatePhoto,
      ...(fieldLate ? {
        isFieldWork: 1,
        fieldLocationName: baseData.fieldLocationName || getLateFieldLocationName(),
        fieldReason: submitFieldReason,
        scenePhoto: baseData.scenePhoto || submitLatePhoto
      } : {}),
      remark: baseData.remark || buildClockAuditRemark(),
      isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
    }
    await ensureFreshClockSecurityEvidence(data, activePerfTrace)
    activeClockData = stripClientOnlyClockData(data)
    logClockRiskEvidence('submit', activeClockData, { flow: 'late' })
    const res = await runClockPerfStep(activePerfTrace, 'clock.submitRequest', () => clockIn(activeClockData))
    if (res.code === 200) {
      const successClockType = clockWindow.value.type === 'clockIn' ? 1 : 2
      uni.showToast({ title: fieldLate ? '外勤迟到打卡成功' : '打卡成功', icon: 'success' })
      showLateModal.value = false
      clearPendingDeviceClockData()
      resetLateForm()
      applyClockSuccessLocalState(successClockType)
      refreshTodayRecordsInBackground()
      activePerfTrace.mark('clock.refreshTodayRecordsBackgroundQueued')
      uni.$emit('clockSuccess', { clockType: successClockType, isFieldWork: fieldLate })
      activePerfTrace.finish('success', { clockType: successClockType, isFieldWork: fieldLate })
    } else {
      activePerfTrace.finish('failed', { code: res.code, msg: res.msg || '' })
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'late',
        code: res.code,
        msg: res.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(res.msg, '打卡失败'), icon: 'none' })
    }
  } catch(e) {
    activePerfTrace.finish('error', { error: e?.msg || e?.message || String(e || '') })
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'late' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

const showFieldModal = ref(false)
const fieldLocation = ref('')
const fieldReason = ref('')
const scenePhotoUrl = ref('')
const scenePhotoLocalPath = ref('')
const scenePhotoUploading = ref(false)
const scenePhotoUploadError = ref('')

const fieldResolvedAddress = computed(() => {
  const addr = getSubmitAddress()
  return addr || '定位中...'
})

const fieldHasPreciseAddress = computed(() => {
  const addr = fieldResolvedAddress.value
  return !!addr && addr !== '定位中...' && addr !== '定位失败，请检查权限' && !isCoordinateText(addr)
})

const fieldCoordinateText = computed(() => {
  if (!isLocated.value) return ''
  return `${Number(userLat.value).toFixed(6)}, ${Number(userLng.value).toFixed(6)}`
})

const fieldReasonCount = computed(() => fieldReason.value.length)

const scenePhotoPreview = computed(() => scenePhotoLocalPath.value || scenePhotoUrl.value || '')

const scenePhotoStateText = computed(() => {
  if (scenePhotoUploading.value) return '上传中'
  if (scenePhotoUrl.value) return '已上传'
  if (scenePhotoUploadError.value) return '上传失败'
  return '必传'
})

const scenePhotoStateClass = computed(() => ({
  'is-uploading': scenePhotoUploading.value,
  'is-uploaded': !!scenePhotoUrl.value,
  'is-error': !!scenePhotoUploadError.value
}))

const fieldLocationSummary = computed(() => {
  const extra = fieldLocation.value.trim()
  if (!extra) return fieldResolvedAddress.value
  return `${fieldResolvedAddress.value}，${extra}`
})

function getLateFieldLocationName() {
  const addr = getSubmitAddress()
  return addr || fieldCoordinateText.value || '未知位置'
}

function resetFieldForm() {
  fieldLocation.value = ''
  fieldReason.value = ''
  scenePhotoUrl.value = ''
  scenePhotoLocalPath.value = ''
  scenePhotoUploadError.value = ''
}

function handleFieldClock() {
  const perfTrace = createClockPerfTrace('fieldClockStart', getClockPerfMeta())
  perfTrace.mark('fieldClock.click')
  if (!canClock.value) {
    perfTrace.finish('skipped', { reason: 'cannotClock', message: cannotClockReason.value || '' })
    uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
    return
  }
  if (submitting.value) {
    perfTrace.finish('skipped', { reason: 'submitting' })
    return
  }
  ;(async () => {
    submitting.value = true
    try {
      const lateFlow = isPredictedLateClock()
      const deviceData = await runClockPerfStep(perfTrace, 'clock.prepareDeviceApprovedData', () => prepareDeviceApprovedClockData({
        requireLateReason: lateFlow,
        requireFieldReason: true,
        requirePhoto: true
      }, perfTrace))
      if (!deviceData) {
        perfTrace.finish('cancelled', { reason: 'deviceApprovalRejected' })
        return
      }
      if (lateFlow) {
        if (deviceData.__deviceRiskInlineCompleted) {
          submitting.value = false
          await confirmLateClock(deviceData, perfTrace)
          return
        }
        primeLateFormFromDeviceClockData(deviceData)
        showLateModal.value = true
        perfTrace.finish('waiting_user', { reason: 'lateModalOpened' })
        return
      }
      if (deviceData.__deviceRiskInlineCompleted) {
        submitting.value = false
        await confirmFieldClock(deviceData, perfTrace)
        return
      }
      primeFieldFormFromDeviceClockData(deviceData)
      showFieldModal.value = true
      perfTrace.finish('waiting_user', { reason: 'fieldModalOpened' })
      if (isLocated.value && !fieldHasPreciseAddress.value) {
        refreshFieldAddress(true)
      }
    } catch (e) {
      perfTrace.finish('error', { error: e?.msg || e?.message || String(e || '') })
      uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
    } finally {
      submitting.value = false
    }
  })()
}

function closeFieldModal() {
  if (scenePhotoUploading.value) {
    uni.showToast({ title: '照片上传中，请稍候', icon: 'none' })
    return
  }
  showFieldModal.value = false
  clearPendingDeviceClockData()
}

async function refreshFieldAddress(silent = false) {
  if (!isLocated.value) {
    getLocation()
    if (!silent) {
      uni.showToast({ title: '正在重新定位，请稍候', icon: 'none' })
    }
    return
  }
  if (!silent) {
    uni.showToast({ title: '地址刷新中...', icon: 'none' })
  }
  await getAddressFromCoords(userLng.value, userLat.value)
}

function chooseCameraImage() {
  return new Promise((resolve, reject) => {
    uni.chooseImage({
      count: 1,
      sourceType: ['camera'],
      sizeType: ['compressed'],
      success: resolve,
      fail: reject
    })
  })
}

async function uploadScenePhoto(filePath) {
  if (!filePath) return
  scenePhotoUploading.value = true
  scenePhotoUploadError.value = ''
  scenePhotoUrl.value = ''
  try {
    const data = await upload({
      url: '/common/upload',
      filePath,
      name: 'file'
    })
    const uploadedUrl = (data.fileName || data.url || '').trim()
    if (!uploadedUrl) {
      throw new Error('missing uploaded file url')
    }
    scenePhotoUrl.value = uploadedUrl
    uni.showToast({ title: '现场照片已上传', icon: 'success' })
  } catch (error) {
    console.error('现场照片上传失败', error)
    scenePhotoUploadError.value = '现场照片上传失败，请重新拍摄或重试上传'
    uni.showToast({ title: scenePhotoUploadError.value, icon: 'none' })
  } finally {
    scenePhotoUploading.value = false
  }
}

async function takeScenePhoto() {
  if (scenePhotoUploading.value) return
  try {
    const res = await chooseCameraImage()
    const tempPath = res.tempFilePaths && res.tempFilePaths[0]
    if (!tempPath) return
    scenePhotoLocalPath.value = tempPath
    scenePhotoUploadError.value = ''
    await uploadScenePhoto(tempPath)
  } catch (error) {
    const message = error && error.errMsg ? error.errMsg : ''
    if (!message || !message.includes('cancel')) {
      const guided = HarmonyPermissionGuide.handleCameraFailure(error)
      if (!guided) {
        uni.showToast({ title: '拍照失败，请重试', icon: 'none' })
      }
    }
  }
}

function previewScenePhoto() {
  const current = scenePhotoPreview.value
  if (!current) return
  uni.previewImage({
    current,
    urls: [current]
  })
}

async function retryScenePhotoUpload() {
  if (!scenePhotoLocalPath.value || scenePhotoUploading.value) return
  await uploadScenePhoto(scenePhotoLocalPath.value)
}

async function confirmFieldClock(preparedData = null, perfTrace = null) {
  const activePerfTrace = perfTrace || createClockPerfTrace('fieldClockConfirm', getClockPerfMeta())
  activePerfTrace.mark('fieldClock.confirmClick')
  let activeClockData = null
  const hasPreparedData = isPreparedClockData(preparedData)
  if (clockWindow.value.disabled) {
    return
  }
  if (!canClock.value) {
    uni.showToast({ title: cannotClockReason.value || '当前不可打卡', icon: 'none' })
    return
  }
  const deviceBaseData = hasPreparedData ? { ...preparedData } : null
  const submitFieldReason = (hasPreparedData ? deviceBaseData.fieldReason || '' : fieldReason.value).trim()
  const submitScenePhoto = hasPreparedData
    ? (deviceBaseData.scenePhoto || deviceBaseData.abnormalScenePhoto || '')
    : scenePhotoUrl.value
  if (!hasPreparedData && !fieldHasPreciseAddress.value) { uni.showToast({ title: '正在解析详细地址，请稍后重试', icon: 'none' }); return }
  if (!submitFieldReason) { uni.showToast({ title: '请填写外勤说明', icon: 'none' }); return }
  if (!hasPreparedData && scenePhotoUploading.value) { uni.showToast({ title: '照片上传中，请稍候', icon: 'none' }); return }
  if (!submitScenePhoto) { uni.showToast({ title: '请先拍摄现场照片', icon: 'none' }); return }
  const allowOverride = await runClockPerfStep(activePerfTrace, 'clock.confirmOverrideIfNeeded', () => confirmOverrideIfNeeded())
  if (!allowOverride) {
    clearPendingDeviceClockData()
    activePerfTrace.finish('cancelled', { reason: 'overrideCancelled' })
    return
  }
  submitting.value = true
  try {
    const baseData = deviceBaseData || await runClockPerfStep(activePerfTrace, 'clock.prepareDeviceApprovedData', () => getOrPrepareDeviceClockData())
    if (!baseData) {
      activePerfTrace.finish('cancelled', { reason: 'deviceApprovalRejected' })
      return
    }
    const submitAddress = hasPreparedData
      ? (baseData.address || getSubmitAddress() || fieldResolvedAddress.value)
      : fieldResolvedAddress.value
    const data = {
      ...baseData,
      clockRequestId: createClockRequestId(),
      gpsLat: userLat.value,
      gpsLng: userLng.value,
      address: submitAddress,
      isFieldWork: 1,
      fieldLocationName: baseData.fieldLocationName || fieldLocationSummary.value,
      fieldReason: submitFieldReason,
      scenePhoto: submitScenePhoto,
      remark: baseData.remark || buildClockAuditRemark(),
      isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentSegment() === 'afternoon' ? 1 : 0
    }
    await ensureFreshClockSecurityEvidence(data, activePerfTrace)
    activeClockData = stripClientOnlyClockData(data)
    logClockRiskEvidence('submit', activeClockData, { flow: 'field' })
    const res = await runClockPerfStep(activePerfTrace, 'clock.submitRequest', () => clockIn(activeClockData))
    if (res.code === 200) {
      const successClockType = clockWindow.value.type === 'clockIn' ? 1 : 2
      uni.showToast({ title: '外勤打卡成功', icon: 'success' })
      showFieldModal.value = false
      clearPendingDeviceClockData()
      resetFieldForm()
      applyClockSuccessLocalState(successClockType)
      refreshTodayRecordsInBackground()
      activePerfTrace.mark('clock.refreshTodayRecordsBackgroundQueued')
      uni.$emit('clockSuccess', {
        clockType: successClockType
      })
      activePerfTrace.finish('success', { clockType: successClockType })
    } else {
      activePerfTrace.finish('failed', { code: res.code, msg: res.msg || '' })
      logClockRiskEvidence('response_error', activeClockData, {
        flow: 'field',
        code: res.code,
        msg: res.msg || ''
      })
      uni.showToast({ title: sanitizeBackendMessage(res.msg, '打卡失败'), icon: 'none' })
    }
  } catch(e) {
    activePerfTrace.finish('error', { error: e?.msg || e?.message || String(e || '') })
    logClockSubmitError('submit_exception', e, activeClockData || pendingDeviceClockData.value || {}, { flow: 'field' })
    uni.showToast({ title: sanitizeBackendMessage(e?.msg || e?.message || e, '打卡失败'), icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 生命周期 & 可见性控制 ==========
async function init() {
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
  } catch(e) {
    console.error(e)
  }

  applyWarmClockLocation()
  getLocation()
  locationTimer = setInterval(getLocation, 5000)

  await loadAttendanceConfig()
  await loadTodayRecords()
}

// 可见性控制GPS轮询
watch(() => props.visible, (val) => {
  if (val) {
    applyWarmClockLocation()
    getLocation()
    if (!locationTimer) locationTimer = setInterval(getLocation, 5000)
  } else {
    if (locationTimer) { clearInterval(locationTimer); locationTimer = null }
    clearPendingDeviceClockData()
  }
})

onMounted(init)
onUnmounted(() => {
  if (timer) clearInterval(timer)
  if (locationTimer) clearInterval(locationTimer)
  clearPendingDeviceClockData()
})
</script>

<style scoped>
.exempt-card {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 120rpx 60rpx; margin: 40rpx 32rpx;
  background: var(--bg-card); border-radius: 32rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.03);
}
.exempt-icon-wrap { width: 100rpx; height: 100rpx; margin-bottom: 32rpx; position: relative; }
.icon-crown {
  width: 100rpx; height: 100rpx; position: relative;
}
.icon-crown::before {
  content: ''; position: absolute; width: 60rpx; height: 40rpx;
  border: 4rpx solid #F59E0B; border-bottom: none;
  border-radius: 8rpx 8rpx 0 0; left: 20rpx; top: 30rpx;
}
.icon-crown::after {
  content: ''; position: absolute; width: 12rpx; height: 12rpx;
  background: #F59E0B; border-radius: 50%; left: 44rpx; top: 22rpx;
  box-shadow: -20rpx 0 0 0 #F59E0B, 20rpx 0 0 0 #F59E0B;
}
.exempt-title { font-size: 38rpx; font-weight: 700; color: var(--text-title); margin-bottom: 16rpx; }
.exempt-desc { font-size: 28rpx; color: var(--text-muted); text-align: center; }
.clock-tab { display: flex; flex-direction: column; position: relative; height: 100%; min-height: 0; overflow: hidden; }

.security-warn { background: var(--error); padding: 16rpx 30rpx; text-align: center; border-radius: 16rpx; margin: 0 28rpx 8rpx; flex-shrink: 0; }
.warn-text { font-size: 24rpx; color: var(--text-inverse); font-weight: 700; }

.map-area { height: 28vh; margin: 0 28rpx; border-radius: 24rpx; overflow: hidden; box-shadow: var(--shadow-sm); flex-shrink: 0; position: relative; }
.clock-map { width: 100%; height: 100%; }

.info-panel {
  margin: 12rpx 28rpx 0; padding: 20rpx 28rpx; flex-shrink: 0;
  background: linear-gradient(145deg, rgba(255,255,255,0.94), rgba(246,250,255,0.86));
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: 28px;
  border: 1px solid rgba(205, 225, 244, 0.7);
  box-shadow: 0 12rpx 30rpx rgba(15, 23, 42, 0.08);
}
.info-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16rpx;
}
.info-addr-wrap { display: flex; align-items: flex-start; gap: 10rpx; flex: 1; min-width: 0; }
.addr-text-group { flex: 1; min-width: 0; }
.info-label {
  font-size: 20rpx;
  color: var(--text-muted);
  font-weight: 700;
  letter-spacing: 1rpx;
  display: block;
  margin-bottom: 4rpx;
}
.icon-location {
  width: 20rpx; height: 20rpx; position: relative; flex-shrink: 0; margin-top: 6rpx;
}
.icon-location::before {
  content: ''; position: absolute; width: 16rpx; height: 16rpx;
  border: 2rpx solid var(--cyan); border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg); left: 2rpx; top: 0;
}
.icon-location::after {
  content: ''; position: absolute; width: 6rpx; height: 6rpx;
  background: var(--cyan); border-radius: 50%; left: 7rpx; top: 4rpx;
}
.info-addr {
  display: block;
  font-size: 24rpx;
  line-height: 34rpx;
  color: var(--text-body);
  font-weight: 700;
  white-space: normal;
  word-break: break-all;
  overflow: hidden;
}
.track-btn {
  padding: 10rpx 16rpx;
  border-radius: 14rpx;
  background: linear-gradient(135deg, #2563eb, #1d4ed8);
  box-shadow: 0 8rpx 18rpx rgba(37, 99, 235, 0.25);
  flex-shrink: 0;
}
.track-btn-text {
  color: #fff;
  font-size: 22rpx;
  font-weight: 700;
}
.info-meta { display: flex; align-items: center; flex-wrap: wrap; margin-top: 12rpx; gap: 20rpx; }
.meta-item { display: flex; align-items: center; gap: 6rpx; }
.meta-dot { width: 12rpx; height: 12rpx; border-radius: 50%; }
.meta-dot.company { background: var(--error); }
.meta-dot.inrange { background: var(--cyan); }
.meta-dot.outrange { background: var(--warning); }
.meta-text { font-size: 20rpx; color: var(--text-label); font-weight: 600; }
.meta-text.text-ok { color: var(--cyan); }
.meta-text.dim { color: var(--text-muted); }

.scroll-content { flex: 1; min-height: 0; padding: 0 28rpx 40rpx; box-sizing: border-box; }
.scroll-content.is-modal-open { overflow: hidden; }

.risk-placeholder {
  flex: 1;
  min-height: 0;
  margin: 20rpx 28rpx 0;
  border-radius: 24rpx;
  background: linear-gradient(180deg, rgba(245,246,250,0.96), rgba(255,255,255,0.98));
  border: 1rpx solid rgba(0,0,0,0.04);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40rpx 32rpx;
  box-sizing: border-box;
  text-align: center;
}
.risk-placeholder-title { font-size: 30rpx; font-weight: 800; color: var(--text-title); }
.risk-placeholder-desc { margin-top: 10rpx; font-size: 24rpx; color: var(--text-muted); line-height: 1.6; }

.btn-area { display: flex; justify-content: center; align-items: center; gap: 28rpx; margin: 24rpx 0 16rpx; }
.clockin-btn {
  width: 250rpx; height: 250rpx; border-radius: 50%;
  display: flex; flex-direction: column; justify-content: center; align-items: center;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.clockin-btn:active { transform: scale(0.92); box-shadow: none !important; }
.clockin-btn.primary { background: linear-gradient(135deg, var(--brand), var(--brand-light)); box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.35), 0 0 0 12rpx rgba(191,162,219,0.1); border: 2rpx solid rgba(255,255,255,0.4); }
.clockin-btn.primary .time-text { color: #FFF; }
.clockin-btn.primary .action-text { color: rgba(255,255,255,0.9); }
.clockin-btn.done { background: var(--bg-inset); box-shadow: none; border: 2px solid var(--border); pointer-events: none; }
.clockin-btn.done .time-text { color: var(--text-muted); }
.clockin-btn.done .action-text { color: var(--text-muted); }
.clockin-btn.field { background: linear-gradient(135deg, var(--warning), #FCD34D); box-shadow: 0 12rpx 36rpx rgba(245,158,11,0.3), 0 0 0 12rpx rgba(245,158,11,0.1); border: 2rpx solid rgba(255,255,255,0.4); }
.clockin-btn.field .time-text { color: #FFF; }
.clockin-btn.field .action-text { color: rgba(255,255,255,0.9); }
.clockin-btn.field.done { background: var(--bg-inset); box-shadow: none; }
.clockin-btn.off { background: rgba(255,255,255,0.6); backdrop-filter: blur(12px); border: 2rpx solid var(--border); box-shadow: var(--shadow-sm); }
.clockin-btn.off .time-text { color: var(--text-secondary); }
.clockin-btn.off .action-text { color: var(--text-disabled); }
.clockin-btn.locating { background: var(--bg-card); border: 2rpx dashed var(--brand); animation: breathe 2s ease-in-out infinite; box-shadow: var(--shadow-sm); }
.clockin-btn.locating .time-text { color: var(--brand); }
.clockin-btn.locating .action-text { color: var(--brand); }
.time-text { font-size: 56rpx; font-weight: 800; color: var(--text-title); letter-spacing: -0.02em; font-family: var(--font-mono); }
.action-text { font-size: 24rpx; color: var(--text-muted); margin-top: 8rpx; letter-spacing: 0.05em; font-weight: 800; }
@keyframes breathe { 0%, 100% { transform: scale(1); box-shadow: 0 4px 16px rgba(191, 162, 219, 0.1); } 50% { transform: scale(1.03); box-shadow: 0 8px 32px rgba(191, 162, 219, 0.25); } }

.hint-text { display: block; text-align: center; font-size: 22rpx; color: var(--text-muted); font-weight: 600; margin-bottom: 24rpx; opacity: 0.8; }
.hint-text.warn { color: var(--warning); }
.hint-text.ok { color: var(--brand); }

.today-card { background: rgba(255,255,255,0.8); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: 28px; padding: 12rpx 36rpx; border: 1rpx solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm); margin-bottom: 30rpx;}
.today-row { display: flex; align-items: center; padding: 22rpx 0; gap: 20rpx; }
.today-bar { width: 6rpx; height: 56rpx; border-radius: 6rpx; flex-shrink: 0; }
.bar-ok { background: var(--cyan); }
.bar-wait { background: var(--border); }
.today-info { flex: 1; }
.today-label { font-size: 22rpx; color: var(--text-muted); font-weight: 600; display: block; }
.today-val { font-size: 32rpx; font-weight: 800; color: var(--text-body); display: block; margin-top: 2rpx; }
.today-val.ok { color: var(--cyan); }
.today-val.late { color: var(--error); }
.today-val.early { color: var(--warning); }
.today-val.absent { color: var(--error); }
.today-val.leave { color: var(--info); }
.today-val.makeup { color: #7C3AED; }
.today-val.muted { color: var(--text-disabled); }
.today-tag { font-size: 20rpx; font-weight: 800; padding: 6rpx 16rpx; border-radius: 12rpx; flex-shrink: 0; border: 1rpx solid transparent; }
.today-tag.ok { background: var(--brand-bg); color: var(--brand); border-color: rgba(191,162,219,0.3); }
.today-tag.late { background: #fef2f2; color: var(--error); }
.today-tag.early { background: #fffbeb; color: var(--warning); }
.today-tag.absent { background: #fef2f2; color: var(--error); }
.today-tag.leave { background: #f0f9ff; color: var(--info); }
.today-tag.makeup { background: #ede9fe; color: #7C3AED; }
.today-tag.warn { background: #fff7ed; color: #ea580c; border-color: rgba(234,88,12,0.22); }
.today-divider { height: 1rpx; background: var(--border-light); }
.today-footer { padding: 18rpx 0; border-top: 1rpx solid var(--border-light); text-align: center; }
.today-footer-text { font-size: 22rpx; color: var(--text-muted); font-weight: 600; }

.field-modal {
  position: absolute;
  inset: 0;
  z-index: 20;
  background: rgba(15,23,42,0.58);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  display: flex;
  align-items: stretch;
  justify-content: center;
  padding: 10rpx 18rpx 8rpx;
  box-sizing: border-box;
}
.field-modal-dialog {
  width: 100%;
  height: 100%;
  max-height: 100%;
  display: flex;
  align-items: stretch;
}
.field-modal-content {
  position: relative;
  overflow: hidden;
  width: 100%;
  height: 100%;
  max-height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border-radius: 24rpx;
  padding: 0;
  background: linear-gradient(180deg, rgba(255,255,255,0.98), rgba(247,244,251,0.96));
  border: 1rpx solid rgba(255,255,255,0.78);
  box-shadow: 0 20rpx 52rpx rgba(15, 23, 42, 0.15);
}
.field-modal-scroll {
  flex: 1;
  min-height: 0;
  padding: 18rpx 18rpx 8rpx;
  box-sizing: border-box;
  position: relative;
  z-index: 1;
}
.field-modal-content::before {
  content: '';
  position: absolute;
  top: -140rpx;
  right: -110rpx;
  width: 320rpx;
  height: 320rpx;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(191,162,219,0.28), rgba(191,162,219,0));
  pointer-events: none;
}
.field-modal-hero,
.field-section-card,
.field-submit-tip,
.field-modal-btns {
  position: relative;
  z-index: 1;
}
.field-modal-hero { margin-bottom: 10rpx; }
.field-modal-topline {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
}
.field-hero-badge {
  display: inline-flex;
  align-items: center;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  background: rgba(191,162,219,0.14);
  border: 1rpx solid rgba(191,162,219,0.26);
}
.field-hero-badge-text { font-size: 18rpx; color: var(--brand); font-weight: 800; letter-spacing: 1rpx; }
.field-modal-caption {
  flex: 1;
  min-width: 0;
  text-align: right;
  font-size: 18rpx;
  line-height: 28rpx;
  color: var(--text-muted);
  font-weight: 600;
}
.field-modal-title {
  display: block;
  margin-top: 10rpx;
  font-size: 28rpx;
  line-height: 36rpx;
  font-weight: 800;
  color: var(--text-title);
}
.field-hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 10rpx;
}
.field-hero-meta-item {
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  background: rgba(248,250,252,0.9);
  border: 1rpx solid rgba(226,232,240,0.86);
  font-size: 18rpx;
  color: var(--text-secondary);
  font-weight: 700;
}
.field-section-card {
  margin-bottom: 10rpx;
  padding: 18rpx;
  border-radius: 20rpx;
  background: rgba(255,255,255,0.76);
  border: 1rpx solid rgba(219,226,236,0.85);
  box-shadow: inset 0 1rpx 0 rgba(255,255,255,0.65);
}
.field-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10rpx;
  margin-bottom: 10rpx;
}
.field-section-title { font-size: 22rpx; color: var(--text-title); font-weight: 800; }
.field-refresh-btn {
  flex-shrink: 0;
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  background: rgba(37,99,235,0.08);
  color: #2563eb;
  font-size: 18rpx;
  font-weight: 700;
}
.field-address-chip {
  display: flex;
  align-items: flex-start;
  gap: 10rpx;
  padding: 14rpx;
  border-radius: 16rpx;
  background: linear-gradient(145deg, rgba(255,255,255,0.98), rgba(240,246,255,0.9));
  border: 1rpx solid rgba(214,226,244,0.8);
}
.field-address-icon { transform: scale(1.2); margin-top: 6rpx; }
.field-address-text {
  flex: 1;
  min-width: 0;
  font-size: 22rpx;
  line-height: 30rpx;
  color: var(--text-body);
  font-weight: 700;
  word-break: break-all;
}
.field-location-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 10rpx;
}
.field-meta-pill {
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  background: rgba(255,255,255,0.9);
  border: 1rpx solid rgba(222,226,236,0.9);
  font-size: 16rpx;
  color: var(--text-secondary);
  font-weight: 700;
}
.field-input {
  width: 100%;
  height: 70rpx;
  margin-top: 10rpx;
  padding: 0 18rpx;
  box-sizing: border-box;
  border-radius: 16rpx;
  border: 2rpx solid rgba(214,220,233,0.9);
  background: rgba(248,250,252,0.9);
  font-size: 22rpx;
  color: var(--text-body);
}
.field-textarea {
  width: 100%;
  min-height: 120rpx;
  padding: 16rpx 18rpx;
  box-sizing: border-box;
  border-radius: 16rpx;
  border: 2rpx solid rgba(214,220,233,0.9);
  background: rgba(248,250,252,0.92);
  font-size: 22rpx;
  line-height: 30rpx;
  color: var(--text-body);
}
.field-help-text {
  display: block;
  margin-top: 8rpx;
  font-size: 18rpx;
  line-height: 26rpx;
  color: var(--text-muted);
}
.field-count-text { font-size: 18rpx; color: var(--text-muted); font-weight: 700; }
.field-photo-upload {
  min-height: 132rpx;
  border-radius: 18rpx;
  border: 2rpx dashed rgba(45,212,191,0.4);
  background: linear-gradient(145deg, rgba(240,253,250,0.95), rgba(236,253,245,0.88));
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6rpx;
  padding: 18rpx 16rpx;
}
.field-photo-upload.is-uploading { opacity: 0.75; }
.field-photo-upload-title { font-size: 24rpx; color: var(--text-title); font-weight: 800; }
.field-photo-upload-desc { font-size: 18rpx; line-height: 26rpx; color: var(--text-muted); text-align: center; }
.field-photo-preview-wrap { border-radius: 18rpx; }
.field-photo-image {
  width: 100%;
  height: 156rpx;
  border-radius: 16rpx;
  background: rgba(226,232,240,0.6);
}
.field-photo-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-top: 10rpx;
}
.field-link-btn { font-size: 20rpx; color: var(--brand); font-weight: 800; }
.field-link-btn.danger { color: var(--error); }
.field-photo-status {
  flex-shrink: 0;
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  font-size: 16rpx;
  font-weight: 800;
  background: rgba(245,158,11,0.12);
  color: var(--warning);
}
.field-photo-status.is-uploading {
  background: rgba(37,99,235,0.1);
  color: #2563eb;
}
.field-photo-status.is-uploaded {
  background: rgba(16,185,129,0.14);
  color: #059669;
}
.field-photo-status.is-error {
  background: rgba(239,68,68,0.12);
  color: var(--error);
}
.field-submit-tip {
  display: block;
  margin: 0 0 8rpx;
  font-size: 18rpx;
  line-height: 26rpx;
  color: var(--text-muted);
}
.icon-camera {
  width: 32rpx; height: 32rpx; position: relative; flex-shrink: 0;
}
.icon-camera::before {
  content: ''; position: absolute; width: 28rpx; height: 22rpx;
  border: 2rpx solid var(--cyan); border-radius: 6rpx;
  left: 2rpx; top: 8rpx;
}
.icon-camera::after {
  content: ''; position: absolute; width: 10rpx; height: 4rpx;
  background: var(--cyan); border-radius: 2rpx 2rpx 0 0;
  left: 11rpx; top: 6rpx;
}
.field-modal-btns {
  display: flex;
  flex-shrink: 0;
  gap: 16rpx;
  padding: 10rpx 18rpx 12rpx;
  background: linear-gradient(180deg, rgba(247,244,251,0), rgba(247,244,251,0.95) 24%, rgba(247,244,251,0.98));
  border-top: 1rpx solid rgba(219,226,236,0.72);
}
.field-cancel-btn {
  flex: 1;
  height: 72rpx;
  border-radius: 16rpx;
  border: 2rpx solid rgba(214,220,233,0.9);
  background: rgba(255,255,255,0.76);
  font-size: 24rpx;
  color: var(--text-secondary);
  font-weight: 700;
}
.field-confirm-btn {
  flex: 1;
  height: 72rpx;
  border-radius: 16rpx;
  border: none;
  background: linear-gradient(135deg, #14b8a6, #0f766e);
  box-shadow: 0 18rpx 38rpx rgba(20,184,166,0.24);
  font-size: 24rpx;
  color: var(--text-inverse);
  font-weight: 800;
}
.field-confirm-btn.late-confirm {
  background: linear-gradient(135deg, #ef4444, #dc2626);
  box-shadow: 0 18rpx 38rpx rgba(239,68,68,0.24);
}
.field-confirm-btn[disabled] { opacity: 0.5; }

@media screen and (max-height: 900px) {
  .field-hero-meta {
    display: none;
  }
}

@media screen and (max-height: 780px) {
  .field-modal {
    padding-top: 6rpx;
    padding-bottom: 6rpx;
  }
  .field-modal-scroll {
    padding-top: 14rpx;
    padding-left: 14rpx;
    padding-right: 14rpx;
    padding-bottom: 6rpx;
  }
  .field-modal-title {
    font-size: 26rpx;
    line-height: 34rpx;
  }
  .field-section-card {
    padding: 14rpx;
    margin-bottom: 8rpx;
  }
  .field-textarea {
    min-height: 104rpx;
  }
  .field-photo-upload {
    min-height: 118rpx;
  }
  .field-photo-image {
    height: 140rpx;
  }
  .field-modal-btns {
    padding: 8rpx 14rpx 10rpx;
  }
  .field-cancel-btn,
  .field-confirm-btn {
    height: 66rpx;
    font-size: 22rpx;
  }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode .exempt-card,
.dark-mode .info-panel,
.dark-mode .today-card,
.dark-mode .record-item,
.dark-mode .field-modal {
  background: rgba(2,6,23,0.76);
}
.dark-mode .field-modal-content,
.dark-mode .field-section-card {
  border-color: rgba(148,163,184,0.14);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
.dark-mode .field-modal-content {
  background: linear-gradient(180deg, rgba(15,23,42,0.98), rgba(30,41,59,0.96));
}
.dark-mode .field-section-card,
.dark-mode .field-address-chip,
.dark-mode .field-meta-pill,
.dark-mode .field-cancel-btn,
.dark-mode .field-input,
.dark-mode .field-textarea {
  background: rgba(15,23,42,0.58);
  border-color: rgba(148,163,184,0.18);
}
.dark-mode .field-photo-upload {
  background: linear-gradient(145deg, rgba(15,118,110,0.16), rgba(15,23,42,0.72));
  border-color: rgba(45,212,191,0.28);
}
.dark-mode .field-modal-btns {
  background: linear-gradient(180deg, rgba(15,23,42,0), rgba(15,23,42,0.92) 24%, rgba(15,23,42,0.98));
  border-top-color: rgba(148,163,184,0.14);
}
.dark-mode .field-refresh-btn {
  background: rgba(59,130,246,0.16);
}
.dark-mode .clockin-btn.primary,
.dark-mode .clockin-btn.field {
  background: rgba(30,41,59,0.7);
  border-color: rgba(255,255,255,0.1);
}
.dark-mode .security-warn {
  background: rgba(220,38,38,0.2);
  border-color: rgba(220,38,38,0.3);
}
</style>

