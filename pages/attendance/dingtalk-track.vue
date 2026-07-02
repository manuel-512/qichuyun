<template>
  <view class="track-h5-page" :class="{ 'dark-mode': $isDark }">
    <view class="nav-bar" :style="{ paddingTop: statusBarH + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="goBack">
          <text class="nav-back-icon">‹</text>
        </view>
        <text class="nav-title">今日轨迹</text>
        <view class="nav-placeholder"></view>
      </view>
    </view>

    <scroll-view class="page-body" scroll-y :style="{ paddingTop: (statusBarH + 44) + 'px' }">
      <view class="status-panel" :class="statusClass">
        <view class="status-main">
          <text class="status-label">{{ statusText }}</text>
          <text class="status-time">{{ runningText }}</text>
        </view>
        <view class="status-dot"></view>
      </view>

      <view class="metric-grid">
        <view class="metric-item">
          <text class="metric-value">{{ pointCount }}</text>
          <text class="metric-label">点位</text>
        </view>
        <view class="metric-item">
          <text class="metric-value">{{ lastHeartbeatShort }}</text>
          <text class="metric-label">心跳</text>
        </view>
        <view class="metric-item">
          <text class="metric-value">{{ accuracyText }}</text>
          <text class="metric-label">精度</text>
        </view>
      </view>

      <view class="location-card">
        <text class="location-title">当前位置</text>
        <text class="location-address">{{ currentAddress || coordinateText || '暂无定位' }}</text>
        <text class="location-meta">{{ networkText }} · {{ platformText }}</text>
      </view>

      <view class="action-area">
        <button v-if="!hasOpenSession" class="primary-btn" :disabled="submitting" @click="startTracking">
          {{ submitting ? '开启中...' : '开启今日轨迹' }}
        </button>
        <button v-else-if="canClose" class="secondary-btn" :disabled="submitting" @click="closeTracking">
          {{ submitting ? '关闭中...' : '停止今日轨迹' }}
        </button>
        <button v-else class="disabled-btn" disabled>{{ statusText }}</button>
        <button class="plain-btn" :disabled="!hasOpenSession || submitting" @click="sendHeartbeat">
          立即上报
        </button>
      </view>

      <view class="timeline-card" v-if="session.id">
        <view class="timeline-row">
          <text class="timeline-label">Session</text>
          <text class="timeline-value">#{{ session.id }}</text>
        </view>
        <view class="timeline-row">
          <text class="timeline-label">开始</text>
          <text class="timeline-value">{{ session.startTime || '-' }}</text>
        </view>
        <view class="timeline-row">
          <text class="timeline-label">预期结束</text>
          <text class="timeline-value">{{ session.expectedEndTime || '-' }}</text>
        </view>
        <view class="timeline-row">
          <text class="timeline-label">状态原因</text>
          <text class="timeline-value">{{ session.closeReason || session.startReason || '-' }}</text>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  closeAttendanceTrack,
  dingtalkAuthLogin,
  getDingTalkJsapiSign,
  heartbeatAttendanceTrack,
  startAttendanceTrack
} from '@/api/attendanceTrack'
import { getToken, setRefreshToken, setRememberMe, setToken } from '@/utils/auth'

const STORAGE_KEY = 'dingtalk_track_session'
const HEARTBEAT_INTERVAL = 60000

const statusBarH = ref(0)
// #ifdef APP-PLUS
statusBarH.value = plus.navigator.getStatusbarHeight()
// #endif
// #ifdef MP-WEIXIN
statusBarH.value = uni.getSystemInfoSync().statusBarHeight
// #endif

const submitting = ref(false)
const authLoading = ref(false)
const session = ref({})
const currentLocation = ref(null)
const currentAddress = ref('')
const networkText = ref('network')
const platformText = ref('h5')
const startedAt = ref(0)
const nowTick = ref(Date.now())

let heartbeatTimer = null
let clockTimer = null
let dingtalkReadyPromise = null

const today = computed(() => new Date().toISOString().slice(0, 10))
const hasOpenSession = computed(() => {
  return !!session.value.id && !['closed', 'exempt', 'interrupted'].includes(session.value.status)
})
const canClose = computed(() => hasOpenSession.value && ['tracking', 'paused'].includes(session.value.status))
const pointCount = computed(() => Number(session.value.pointCount || 0))

const statusText = computed(() => {
  return ({
    tracking: '采集中',
    paused: '午休/非采集时段',
    interrupted: '已中断',
    closed: '已结束',
    exempt: '无需采集'
  })[session.value.status] || '未开启'
})

const statusClass = computed(() => {
  if (session.value.status === 'tracking') return 'is-running'
  if (session.value.status === 'interrupted') return 'is-danger'
  if (session.value.status === 'paused') return 'is-paused'
  return 'is-idle'
})

const lastHeartbeatShort = computed(() => {
  const value = session.value.lastHeartbeatTime
  return value ? String(value).slice(11, 16) : '--:--'
})

const accuracyText = computed(() => {
  const accuracy = Number(currentLocation.value?.accuracy)
  if (!Number.isFinite(accuracy) || accuracy <= 0) return '--'
  return `${Math.round(accuracy)}m`
})

const coordinateText = computed(() => {
  const loc = currentLocation.value
  if (!loc?.latitude || !loc?.longitude) return ''
  return `${Number(loc.latitude).toFixed(6)}, ${Number(loc.longitude).toFixed(6)}`
})

const runningText = computed(() => {
  if (!startedAt.value || !hasOpenSession.value) return today.value
  const seconds = Math.max(0, Math.floor((nowTick.value - startedAt.value) / 1000))
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  return `${hours}小时${String(minutes).padStart(2, '0')}分钟`
})

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/work/index' })
  }
}

function saveSession(data) {
  session.value = data || {}
  if (session.value.id) {
    uni.setStorageSync(STORAGE_KEY, {
      date: today.value,
      session: session.value,
      startedAt: startedAt.value || Date.now()
    })
  }
}

function restoreSession() {
  try {
    const cached = uni.getStorageSync(STORAGE_KEY)
    if (cached?.date === today.value && cached.session?.id) {
      session.value = cached.session
      startedAt.value = cached.startedAt || Date.now()
    }
  } catch (e) {}
}

function clearStoredSession() {
  try {
    uni.removeStorageSync(STORAGE_KEY)
  } catch (e) {}
}

async function startTracking() {
  if (submitting.value) return
  submitting.value = true
  try {
    await ensureLocalAuth()
    const res = await startAttendanceTrack({
      source: 'dingtalk_h5',
      startReason: 'manual_start'
    })
    startedAt.value = Date.now()
    saveSession(res.data || {})
    if (hasOpenSession.value) {
      startHeartbeatTimer()
      await sendHeartbeat()
    }
    uni.showToast({ title: '已开启', icon: 'success' })
  } catch (e) {
    uni.showToast({ title: '开启失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

async function closeTracking() {
  if (!session.value.id || submitting.value) return
  submitting.value = true
  try {
    await ensureLocalAuth()
    const res = await closeAttendanceTrack(session.value.id, { remark: 'manual_close' })
    saveSession(res.data || {})
    stopHeartbeatTimer()
    clearStoredSession()
    uni.showToast({ title: '已停止', icon: 'success' })
  } catch (e) {
    uni.showToast({ title: '停止失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

async function sendHeartbeat() {
  if (!session.value.id || submitting.value) return
  try {
    await ensureLocalAuth()
    const location = await getCurrentLocation()
    currentLocation.value = location
    currentAddress.value = location.address || ''
    const network = await getNetworkType()
    networkText.value = network
    platformText.value = getPlatformText()
    const payload = {
      gpsLat: location.latitude,
      gpsLng: location.longitude,
      address: location.address || '',
      accuracy: location.accuracy || 0,
      speed: location.speed || 0,
      clientTimeMillis: Date.now(),
      provider: location.provider || 'unknown',
      networkType: network,
      appPlatform: platformText.value,
      appVersion: getAppVersion(),
      payload: JSON.stringify({
        coordinateType: location.coordinateType || '',
        source: location.source || '',
        userAgent: getUserAgent()
      })
    }
    const res = await heartbeatAttendanceTrack(session.value.id, payload)
    saveSession(res.data || session.value)
    if (!hasOpenSession.value) {
      stopHeartbeatTimer()
      clearStoredSession()
    }
  } catch (e) {
    uni.showToast({ title: '上报失败', icon: 'none' })
  }
}

function startHeartbeatTimer() {
  stopHeartbeatTimer()
  heartbeatTimer = setInterval(sendHeartbeat, HEARTBEAT_INTERVAL)
}

function stopHeartbeatTimer() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

function getNetworkType() {
  return new Promise(resolve => {
    uni.getNetworkType({
      success: res => resolve(res.networkType || 'unknown'),
      fail: () => resolve('unknown')
    })
  })
}

function getCurrentLocation() {
  return configureDingTalkJsapi()
    .then(() => getDingTalkLocation())
    .catch(() => getUniLocation())
}

function getSignUrl() {
  if (typeof window === 'undefined') return ''
  return window.location.href.split('#')[0]
}

async function ensureLocalAuth() {
  if (getToken()) return
  if (authLoading.value) return
  authLoading.value = true
  try {
    const dd = await loadDingTalkSdk()
    if (!dd?.runtime?.permission?.requestAuthCode) {
      throw new Error('NO_DD_AUTH_CODE')
    }
    const sign = await getDingTalkJsapiSign(getSignUrl())
    const corpId = sign.data?.corpId || ''
    const authCode = await requestDingTalkAuthCode(dd, corpId)
    const login = await dingtalkAuthLogin(authCode)
    if (!login.token) {
      throw new Error('NO_LOCAL_TOKEN')
    }
    setToken(login.token)
    setRefreshToken(login.refreshToken, true)
    setRememberMe(true)
  } finally {
    authLoading.value = false
  }
}

function requestDingTalkAuthCode(dd, corpId) {
  return new Promise((resolve, reject) => {
    dd.runtime.permission.requestAuthCode({
      corpId,
      onSuccess: res => {
        if (res?.code) {
          resolve(res.code)
        } else {
          reject(new Error('EMPTY_AUTH_CODE'))
        }
      },
      onFail: reject
    })
  })
}

function loadDingTalkSdk() {
  return new Promise((resolve, reject) => {
    if (typeof window === 'undefined') {
      reject(new Error('NO_WINDOW'))
      return
    }
    if (window.dd?.config) {
      resolve(window.dd)
      return
    }
    const existed = document.getElementById('dingtalk-jsapi-sdk')
    if (existed) {
      existed.addEventListener('load', () => resolve(window.dd))
      existed.addEventListener('error', reject)
      return
    }
    const script = document.createElement('script')
    script.id = 'dingtalk-jsapi-sdk'
    script.src = 'https://g.alicdn.com/dingding/dingtalk-jsapi/2.15.6/dingtalk.open.js'
    script.onload = () => resolve(window.dd)
    script.onerror = reject
    document.head.appendChild(script)
  })
}

function configureDingTalkJsapi() {
  if (dingtalkReadyPromise) return dingtalkReadyPromise
  dingtalkReadyPromise = loadDingTalkSdk().then(async dd => {
    if (!dd?.config) throw new Error('NO_DD_CONFIG')
    const signUrl = getSignUrl()
    if (!signUrl) throw new Error('NO_SIGN_URL')
    const res = await getDingTalkJsapiSign(signUrl)
    const data = res.data || {}
    return new Promise((resolve, reject) => {
      dd.config({
        agentId: data.agentId || undefined,
        corpId: data.corpId || undefined,
        timeStamp: data.timeStamp,
        nonceStr: data.nonceStr,
        signature: data.signature,
        jsApiList: ['device.geolocation.get']
      })
      dd.ready(() => resolve(dd))
      dd.error(error => reject(error))
    })
  }).catch(error => {
    dingtalkReadyPromise = null
    throw error
  })
  return dingtalkReadyPromise
}

function getDingTalkLocation() {
  return new Promise((resolve, reject) => {
    const dd = typeof window !== 'undefined' ? window.dd : null
    if (!dd?.device?.geolocation?.get) {
      reject(new Error('NO_DD_GEOLOCATION'))
      return
    }
    dd.device.geolocation.get({
      targetAccuracy: 100,
      coordinate: 1,
      withReGeocode: true,
      useCache: false,
      onSuccess: res => {
        resolve({
          latitude: Number(res.latitude),
          longitude: Number(res.longitude),
          accuracy: Number(res.accuracy || 0),
          speed: Number(res.speed || 0),
          address: res.address || res.addresses || '',
          provider: 'dingtalk',
          coordinateType: 'gcj02',
          source: 'dd.device.geolocation'
        })
      },
      onFail: reject
    })
  })
}

function getUniLocation() {
  return new Promise((resolve, reject) => {
    uni.getLocation({
      type: 'gcj02',
      geocode: false,
      isHighAccuracy: true,
      success: res => {
        resolve({
          latitude: Number(res.latitude),
          longitude: Number(res.longitude),
          accuracy: Number(res.accuracy || 0),
          speed: Number(res.speed || 0),
          address: res.address || '',
          provider: res.provider || 'uni',
          coordinateType: 'gcj02',
          source: 'uni.getLocation'
        })
      },
      fail: reject
    })
  })
}

function getPlatformText() {
  try {
    const info = uni.getSystemInfoSync()
    return info.uniPlatform || info.platform || 'h5'
  } catch (e) {
    return 'h5'
  }
}

function getAppVersion() {
  try {
    return uni.getSystemInfoSync().appVersion || ''
  } catch (e) {
    return ''
  }
}

function getUserAgent() {
  if (typeof navigator === 'undefined') return ''
  return navigator.userAgent || ''
}

onMounted(async () => {
  restoreSession()
  clockTimer = setInterval(() => {
    nowTick.value = Date.now()
  }, 10000)
  try {
    await ensureLocalAuth()
  } catch (e) {
    uni.showToast({ title: '钉钉免登失败', icon: 'none' })
  }
  if (hasOpenSession.value) {
    startHeartbeatTimer()
    sendHeartbeat()
  }
})

onBeforeUnmount(() => {
  stopHeartbeatTimer()
  if (clockTimer) {
    clearInterval(clockTimer)
    clockTimer = null
  }
})
</script>

<style scoped>
.track-h5-page {
  min-height: 100vh;
  background: #f5f7fb;
  color: #111827;
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(16px);
  box-shadow: 0 1rpx 0 rgba(15, 23, 42, 0.06);
}

.nav-inner {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 18rpx;
}

.nav-back,
.nav-placeholder {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-back-icon {
  font-size: 48rpx;
  color: #334155;
}

.nav-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #0f172a;
}

.page-body {
  height: 100vh;
  padding: 28rpx 28rpx 56rpx;
  box-sizing: border-box;
}

.status-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 180rpx;
  padding: 34rpx;
  border-radius: 22rpx;
  background: #fff;
  border: 1rpx solid #e5e7eb;
  box-shadow: 0 10rpx 30rpx rgba(15, 23, 42, 0.06);
}

.status-main {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.status-label {
  font-size: 44rpx;
  font-weight: 800;
  color: #0f172a;
}

.status-time {
  font-size: 25rpx;
  color: #64748b;
}

.status-dot {
  width: 28rpx;
  height: 28rpx;
  border-radius: 50%;
  background: #94a3b8;
}

.is-running .status-dot {
  background: #10b981;
  box-shadow: 0 0 0 12rpx rgba(16, 185, 129, 0.12);
}

.is-paused .status-dot {
  background: #f59e0b;
  box-shadow: 0 0 0 12rpx rgba(245, 158, 11, 0.12);
}

.is-danger .status-dot {
  background: #ef4444;
  box-shadow: 0 0 0 12rpx rgba(239, 68, 68, 0.12);
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
  margin-top: 20rpx;
}

.metric-item {
  min-height: 132rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  border-radius: 18rpx;
  background: #fff;
  border: 1rpx solid #e5e7eb;
}

.metric-value {
  font-size: 34rpx;
  font-weight: 800;
  color: #0f172a;
}

.metric-label {
  font-size: 23rpx;
  color: #64748b;
}

.location-card,
.timeline-card {
  margin-top: 20rpx;
  padding: 28rpx;
  border-radius: 20rpx;
  background: #fff;
  border: 1rpx solid #e5e7eb;
}

.location-title {
  display: block;
  font-size: 24rpx;
  color: #64748b;
  margin-bottom: 12rpx;
}

.location-address {
  display: block;
  min-height: 44rpx;
  font-size: 30rpx;
  line-height: 1.45;
  font-weight: 700;
  color: #111827;
  word-break: break-all;
}

.location-meta {
  display: block;
  margin-top: 12rpx;
  font-size: 23rpx;
  color: #94a3b8;
}

.action-area {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 28rpx;
}

.primary-btn,
.secondary-btn,
.disabled-btn,
.plain-btn {
  height: 92rpx;
  border-radius: 46rpx;
  font-size: 30rpx;
  font-weight: 700;
  border: none;
}

.primary-btn {
  color: #fff;
  background: #1677ff;
}

.secondary-btn {
  color: #fff;
  background: #0f172a;
}

.disabled-btn {
  color: #64748b;
  background: #e5e7eb;
}

.plain-btn {
  color: #1677ff;
  background: #eaf2ff;
}

.timeline-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20rpx;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef2f7;
}

.timeline-row:last-child {
  border-bottom: none;
}

.timeline-label {
  flex-shrink: 0;
  font-size: 25rpx;
  color: #64748b;
}

.timeline-value {
  min-width: 0;
  text-align: right;
  font-size: 25rpx;
  color: #111827;
  word-break: break-all;
}
</style>
