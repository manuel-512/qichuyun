<template>
  <scroll-view scroll-y class="settings-tab" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
    <view class="setting-card device-card">
      <view class="setting-title device-title-row">
        <view class="title-copy">
          <text>员工考勤手机</text>
          <text class="setting-subtitle">仅显示主设备可打卡设备</text>
        </view>
        <view class="refresh-chip" @click="loadPrimaryDevices">刷新</view>
      </view>

      <view v-if="canViewAllDevices" class="device-search">
        <input
          v-model="deviceKeyword"
          class="device-search-input"
          confirm-type="search"
          placeholder="搜索员工姓名或账号"
          placeholder-class="device-search-placeholder"
          @confirm="handleDeviceSearch"
        />
        <text class="device-search-action" @click="deviceKeyword ? clearDeviceSearch() : handleDeviceSearch()">
          {{ deviceKeyword ? '清除' : '搜索' }}
        </text>
      </view>

      <view class="device-summary">
        <text>{{ deviceTotal }} 部可打卡设备</text>
        <text>仅主设备</text>
      </view>

      <view v-if="deviceLoading" class="device-empty">正在读取主考勤手机...</view>
      <view v-else-if="primaryDevices.length === 0" class="device-empty">暂无主设备可打卡记录</view>
      <view v-else class="device-list">
        <view v-for="item in primaryDevices" :key="item.deviceId || item.id" class="device-item">
          <view class="device-head">
            <view class="device-owner">
              <text class="owner-name">{{ displayUserName(item) }}</text>
            </view>
            <view class="device-badges">
              <text v-if="Number(item.isPrimary) === 1" class="device-primary">主设备</text>
              <text class="device-status" :class="statusClass(item.status)">{{ displayDeviceStatusLabel(item) }}</text>
            </view>
          </view>
          <view class="device-info">
            <view class="device-info-row">
              <text class="device-info-label">设备型号</text>
              <text class="device-info-value strong">{{ displayDeviceModel(item) }}</text>
            </view>
            <view class="device-info-grid">
              <view class="device-info-chip">
                <text class="device-info-label">平台</text>
                <text class="device-info-value">{{ displayDevicePlatform(item) }}</text>
              </view>
              <view class="device-info-chip">
                <text class="device-info-label">最近使用</text>
                <text class="device-info-value">{{ displayDeviceTime(item) }}</text>
              </view>
            </view>
            <view class="device-id-line">
              <text class="device-id-text">{{ displayDeviceIdentity(item) }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <view class="setting-card">
      <view class="setting-title"><text>考勤时间</text></view>
      <view class="setting-row">
        <text class="setting-label">上班时间</text>
        <text class="setting-value">{{ config.workStartTime || '--:--' }}</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">下班时间</text>
        <text class="setting-value">{{ config.workEndTime || '--:--' }}</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">时令</text>
        <text class="setting-value">{{ config.isSummer ? '夏令时' : '冬令时' }}</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">迟到宽限</text>
        <text class="setting-value">{{ config.lateGraceMinutes || 0 }} 分钟</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">早退宽限</text>
        <text class="setting-value">{{ config.earlyGraceMinutes || 0 }} 分钟</text>
      </view>
    </view>
    <view class="setting-card">
      <view class="setting-title"><text>打卡范围</text></view>
      <view class="setting-row">
        <text class="setting-label">公司名称</text>
        <text class="setting-value">{{ location.name || '--' }}</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">打卡半径</text>
        <text class="setting-value">{{ location.radius || '--' }} 米</text>
      </view>
      <view class="setting-row">
        <text class="setting-label">坐标</text>
        <text class="setting-value dim">{{ location.lat && location.lng ? location.lat + ', ' + location.lng : '--' }}</text>
      </view>
    </view>
  </scroll-view>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { getConfigForClock } from '@/api/attendance'
import { getActiveLocation } from '@/api/location'
import { getMyTrustedDevices, listTrustedDevice } from '@/api/trustedDevice'
import { hasTrustedDeviceViewAllRole } from '@/constants/roles'
import { useUserStore } from '@/store/modules/user'

const refreshing = ref(false)
const config = ref({ workStartTime: '', workEndTime: '', lateGraceMinutes: 0, earlyGraceMinutes: 0, isSummer: false })
const location = ref({ name: '', radius: 0, lat: 0, lng: 0 })
const primaryDevices = ref([])
const deviceTotal = ref(0)
const deviceKeyword = ref('')
const deviceLoading = ref(false)
const userStore = useUserStore()
const canViewAllDevices = computed(() => hasTrustedDeviceViewAllRole(userStore.roles))

async function loadConfig() {
  try {
    const res = await getConfigForClock()
    const configs = res.data || res.rows || []
    if (!Array.isArray(configs) || configs.length === 0) return
    const month = new Date().getMonth() + 1
    const isSummer = month >= 5 && month <= 9
    config.value.isSummer = isSummer
    configs.forEach(item => {
      const val = item.configValue ? item.configValue.replace(/"/g, '') : ''
      switch (item.configKey) {
        case 'summer_work_start_time': if (isSummer) config.value.workStartTime = val; break
        case 'winter_work_start_time': if (!isSummer) config.value.workStartTime = val; break
        case 'work_end_time': config.value.workEndTime = val; break
        case 'late_grace_minutes': config.value.lateGraceMinutes = parseInt(val) || 0; break
        case 'early_grace_minutes': config.value.earlyGraceMinutes = parseInt(val) || 0; break
      }
    })
  } catch (e) { console.error(e) }
}

async function loadLocation() {
  try {
    const res = await getActiveLocation()
    if (res.code === 200 && res.data) {
      location.value.name = res.data.locationName || ''
      location.value.radius = Number(res.data.checkRadius) || 0
      location.value.lat = Number(res.data.gpsLat) || 0
      location.value.lng = Number(res.data.gpsLng) || 0
    }
  } catch (e) { console.error(e) }
}

async function loadPrimaryDevices() {
  deviceLoading.value = true
  try {
    if (canViewAllDevices.value) {
      const keyword = deviceKeyword.value.trim()
      const res = await listTrustedDevice({
        pageNum: 1,
        pageSize: 200,
        status: 'active',
        isPrimary: 1,
        ...(keyword ? { userName: keyword } : {})
      }, { hideErrorToast: true })
      const rows = Array.isArray(res.rows) ? res.rows : (Array.isArray(res.data) ? res.data : [])
      primaryDevices.value = rows
        .filter(isVisiblePunchDevice)
        .sort(sortDevicesByPrimaryAndTime)
      deviceTotal.value = Number(res.total || primaryDevices.value.length || 0)
    } else {
      const res = await getMyTrustedDevices()
      const rows = Array.isArray(res.data) ? res.data : (Array.isArray(res.rows) ? res.rows : [])
      primaryDevices.value = rows
        .filter(isVisiblePunchDevice)
        .sort(sortDevicesByPrimaryAndTime)
      deviceTotal.value = primaryDevices.value.length
    }
  } catch (e) {
    console.error(e)
    primaryDevices.value = []
    deviceTotal.value = 0
    if (canViewAllDevices.value) {
      uni.showToast({ title: '主考勤手机读取失败', icon: 'none' })
    }
  } finally {
    deviceLoading.value = false
  }
}

function sortDevicesByPrimaryAndTime(a, b) {
  const primarySort = Number(b?.isPrimary || 0) - Number(a?.isPrimary || 0)
  if (primarySort !== 0) return primarySort
  return getDeviceTime(b) - getDeviceTime(a)
}

function normalizeDeviceStatus(status) {
  return String(status || '').trim().toLowerCase()
}

function isVisiblePunchDevice(item) {
  return Number(item?.isPrimary || 0) === 1 && normalizeDeviceStatus(item?.status) === 'active'
}

function getDeviceTime(item) {
  const raw = item?.lastSeenTime || item?.bindTime || item?.createTime || ''
  const date = new Date(String(raw).replace(/-/g, '/'))
  return Number.isFinite(date.getTime()) ? date.getTime() : 0
}

function handleDeviceSearch() {
  if (canViewAllDevices.value) loadPrimaryDevices()
}

function clearDeviceSearch() {
  deviceKeyword.value = ''
  if (canViewAllDevices.value) loadPrimaryDevices()
}

function displayUserName(item) {
  return item.nickName || item.userName || item.phonenumber || '未命名员工'
}

function statusLabel(status) {
  const key = normalizeDeviceStatus(status)
  const map = {
    active: '可打卡',
    pending: '待确认',
    review: '需复核',
    blocked: '已拉黑',
    replaced: '已替换'
  }
  return map[key] || '待确认'
}

function displayDeviceStatusLabel(item) {
  if (isVisiblePunchDevice(item)) {
    return '可打卡设备'
  }
  return statusLabel(item?.status)
}

function statusClass(status) {
  return `status-${normalizeDeviceStatus(status) || 'pending'}`
}

function normalizeDeviceText(value) {
  const text = String(value || '').trim()
  return text || ''
}

function displayDeviceModel(item) {
  return normalizeDeviceText(item?.deviceModel) || '未知设备型号'
}

function displayDevicePlatform(item) {
  const raw = normalizeDeviceText(item?.platform || item?.deviceType).toLowerCase()
  const map = {
    ios: 'iOS',
    android: 'Android',
    harmony: 'HarmonyOS',
    harmonyos: 'HarmonyOS',
    ohos: 'HarmonyOS'
  }
  const platform = map[raw] || normalizeDeviceText(item?.platform || item?.deviceType) || 'APP'
  if (item?.recoveryType === 'ios_compat' || item?.keyAlgorithm === 'COMPAT') {
    return `${platform}兼容模式`
  }
  return platform
}

function displayDeviceTime(item) {
  const raw = item?.lastClockTime || item?.lastSeenTime || item?.bindTime || item?.updateTime || item?.createTime || ''
  if (!raw) return '--'
  const date = new Date(String(raw).replace(/-/g, '/'))
  if (!Number.isFinite(date.getTime())) return String(raw).slice(0, 16)
  const pad = value => String(value).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function displayDeviceIdentity(item) {
  const id = normalizeDeviceText(item?.deviceId || item?.installId)
  if (!id) return '设备标识 --'
  if (id.startsWith('ios_compat_')) return `设备标识 ${id}`
  return `设备标识 ${id.length > 18 ? id.slice(0, 8) + '...' + id.slice(-6) : id}`
}

async function loadAll() { await Promise.all([loadConfig(), loadLocation(), loadPrimaryDevices()]) }
async function onRefresh() {
  refreshing.value = true
  try { await loadAll() } finally { setTimeout(() => { refreshing.value = false }, 500) }
}
onMounted(() => loadAll())
</script>

<style scoped>
.settings-tab { height: 100%; padding: 0 28rpx 40rpx; box-sizing: border-box; }
.setting-card { background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: 32rpx; padding: 36rpx; margin-bottom: 24rpx; border: 1rpx solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm); }
.setting-title { margin-bottom: 24rpx; }
.setting-title text { font-size: 30rpx; font-weight: 800; color: var(--text-title); }
.setting-row { display: flex; justify-content: space-between; align-items: center; padding: 24rpx 0; border-bottom: 1px dashed rgba(191,162,219,0.2); }
.setting-row:last-child { border-bottom: none; padding-bottom: 0; }
.setting-label { font-size: 28rpx; color: var(--text-secondary); font-weight: 600; }
.setting-value { font-size: 28rpx; color: var(--text-body); font-weight: 800; font-family: var(--font-mono); }
.setting-value.dim { color: var(--text-muted); font-size: 24rpx; font-weight: 500; }
.device-card { padding-bottom: 28rpx; }
.device-title-row { display: flex; justify-content: space-between; align-items: flex-start; gap: 20rpx; }
.title-copy { display: flex; flex-direction: column; min-width: 0; }
.setting-subtitle { margin-top: 8rpx; font-size: 22rpx; color: var(--text-muted); font-weight: 500; }
.refresh-chip { min-width: 88rpx; height: 48rpx; padding: 0 18rpx; border-radius: 24rpx; background: rgba(31,148,121,0.1); color: var(--brand); font-size: 24rpx; font-weight: 700; display: flex; align-items: center; justify-content: center; }
.device-search { height: 72rpx; padding: 0 20rpx; border-radius: 20rpx; background: rgba(255,255,255,0.78); border: 1rpx solid rgba(31,148,121,0.16); display: flex; align-items: center; margin-bottom: 20rpx; }
.device-search-input { flex: 1; min-width: 0; height: 72rpx; font-size: 26rpx; color: var(--text-body); }
.device-search-placeholder { color: var(--text-muted); }
.device-search-action { margin-left: 16rpx; font-size: 26rpx; color: var(--brand); font-weight: 800; }
.device-summary { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18rpx; font-size: 23rpx; color: var(--text-muted); }
.device-list { display: flex; flex-direction: column; gap: 18rpx; }
.device-item { padding: 24rpx; border-radius: 24rpx; background: rgba(255,255,255,0.66); border: 1rpx solid rgba(255,255,255,0.72); }
.device-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 18rpx; }
.device-owner { display: flex; flex-direction: column; min-width: 0; }
.owner-name { font-size: 30rpx; color: var(--text-title); font-weight: 850; line-height: 1.25; }
.device-badges { display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; flex-shrink: 0; }
.device-primary { padding: 7rpx 14rpx; border-radius: 18rpx; font-size: 21rpx; font-weight: 900; color: #2563EB; background: rgba(37,99,235,0.1); }
.device-status { flex-shrink: 0; padding: 8rpx 16rpx; border-radius: 18rpx; font-size: 22rpx; font-weight: 800; color: #5f6472; background: rgba(95,100,114,0.1); }
.device-status.status-active { color: #168466; background: rgba(22,132,102,0.12); }
.device-status.status-review,
.device-status.status-pending { color: #b7791f; background: rgba(183,121,31,0.12); }
.device-status.status-blocked { color: #c24141; background: rgba(194,65,65,0.12); }
.device-status.status-replaced { color: #6b7280; background: rgba(107,114,128,0.12); }
.device-info { margin-top: 22rpx; padding-top: 20rpx; border-top: 1rpx dashed rgba(120,96,150,0.16); display: flex; flex-direction: column; gap: 14rpx; }
.device-info-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 18rpx; }
.device-info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14rpx; }
.device-info-chip { min-width: 0; display: flex; flex-direction: column; gap: 6rpx; }
.device-info-label { flex-shrink: 0; font-size: 22rpx; color: var(--text-muted); font-weight: 600; line-height: 1.25; }
.device-info-value { min-width: 0; font-size: 24rpx; color: var(--text-secondary); font-weight: 800; line-height: 1.35; word-break: break-all; }
.device-info-value.strong { max-width: 430rpx; color: var(--text-body); text-align: right; }
.device-id-line { min-height: 34rpx; display: flex; align-items: center; }
.device-id-text { font-size: 21rpx; color: var(--text-muted); font-family: var(--font-mono); line-height: 1.35; word-break: break-all; }
.device-empty { padding: 34rpx 0 12rpx; text-align: center; color: var(--text-muted); font-size: 26rpx; }

/* ===== 暗色模式覆盖 ===== */
.dark-mode .setting-card {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
.dark-mode .device-search,
.dark-mode .device-item {
  background: rgba(15,23,42,0.46);
  border-color: rgba(255,255,255,0.08);
}
.dark-mode .device-info { border-top-color: rgba(255,255,255,0.08); }
</style>
