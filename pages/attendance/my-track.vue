<template>
  <view class="track-page" :class="{'dark-mode': $isDark}">
    <!-- 顶部导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarH + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="goBack">
          <text class="nav-back-icon">‹</text>
        </view>
        <text class="nav-title">我的轨迹</text>
        <view class="nav-placeholder"></view>
      </view>
    </view>

    <scroll-view
      class="page-body"
      scroll-y
      :style="{ paddingTop: (statusBarH + 44) + 'px' }"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 日期选择 -->
      <view class="date-selector">
        <AppPickerField v-model="selectedDate" type="date" title="选择轨迹日期" :end="today" @change="onDateChange">
          <view class="date-picker-btn">
            <text class="date-icon">📅</text>
            <text class="date-text">{{ selectedDate }}</text>
            <text class="date-arrow">▼</text>
          </view>
        </AppPickerField>
      </view>

      <!-- 地图区域 -->
      <view class="map-area">
        <map
          v-if="!overlayActive"
          id="myTrackMap"
          class="track-map"
          :latitude="mapCenter.lat"
          :longitude="mapCenter.lng"
          :scale="mapScale"
          :polyline="polylines"
          :markers="markers"
          :include-points="includePoints"
          :show-location="false"
        />
        <view v-else class="map-native-placeholder">
          <text>关闭选择器后恢复地图</text>
        </view>
        <!-- 地图图例 -->
        <view class="map-legend" v-if="trackPoints.length > 0">
          <view class="legend-item"><span class="legend-dot start"></span>起点</view>
          <view class="legend-item"><span class="legend-dot end"></span>终点</view>
          <view class="legend-item"><span class="legend-line normal"></span>正常</view>
          <view class="legend-item"><span class="legend-line field"></span>外勤</view>
        </view>
      </view>

      <!-- 统计卡片 -->
      <view class="stats-card" v-if="trackPoints.length > 0">
        <view class="stats-row">
          <view class="stat-item">
            <text class="stat-num">{{ trackPoints.length }}</text>
            <text class="stat-label">轨迹点</text>
          </view>
          <view class="stat-item">
            <text class="stat-num">{{ stats.distance }}</text>
            <text class="stat-label">移动距离</text>
          </view>
        </view>
        <view class="stats-divider"></view>
        <view class="stats-detail">
          <view class="detail-row">
            <text class="detail-label">开始时间</text>
            <text class="detail-value">{{ stats.startTime }}</text>
          </view>
          <view class="detail-row">
            <text class="detail-label">结束时间</text>
            <text class="detail-value">{{ stats.endTime }}</text>
          </view>
          <view class="detail-row">
            <text class="detail-label">持续时长</text>
            <text class="detail-value">{{ stats.duration }}</text>
          </view>
        </view>
      </view>

      <!-- 空状态 -->
      <view class="empty-state" v-if="!loading && trackPoints.length === 0">
        <text class="empty-icon">📍</text>
        <text class="empty-text">{{ selectedDate === today ? '今日暂无轨迹数据' : '当日暂无轨迹数据' }}</text>
        <text class="empty-hint">上班打卡后系统会自动记录您的位置轨迹</text>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getGpsTrack } from '@/api/gps'
import { useUserStore } from '@/store/modules/user'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import { overlayActive } from '@/utils/AppOverlayBus'
import {
  getMapMarkerSize,
  getMapPolylineWidth,
  getTrackEndpointCallout
} from '@/utils/platform/map/HarmonyMapStyle.js'

const userStore = useUserStore()

// 系统状态栏高度
const statusBarH = ref(0)
// #ifdef APP-PLUS
statusBarH.value = plus.navigator.getStatusbarHeight()
// #endif
// #ifdef MP-WEIXIN
statusBarH.value = uni.getSystemInfoSync().statusBarHeight
// #endif

function goBack() {
  uni.navigateBack()
}

// 日期选择
const today = ref(new Date().toISOString().slice(0, 10))
const selectedDate = ref(today.value)

function onDateChange(e) {
  selectedDate.value = e.detail.value
  loadTrackData()
}

// 数据加载
const loading = ref(false)
const refreshing = ref(false)
const trackPoints = ref([])

async function loadTrackData() {
  loading.value = true
  try {
    const res = await getGpsTrack({
      employeeId: userStore.userId,
      beginRecordTime: selectedDate.value + ' 00:00:00',
      endRecordTime: selectedDate.value + ' 23:59:59'
    })
    if (res.code === 200) {
      trackPoints.value = res.rows || []
      calcStats()
      drawMap()
    } else {
      uni.showToast({ title: res.msg || '加载失败', icon: 'none' })
    }
  } catch (e) {
    console.error('加载轨迹失败:', e)
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function onRefresh() {
  refreshing.value = true
  await loadTrackData()
  setTimeout(() => { refreshing.value = false }, 500)
}

// 统计计算
const stats = ref({
  startTime: '--:--',
  endTime: '--:--',
  duration: '--',
  distance: '--'
})

function calcStats() {
  const pts = trackPoints.value
  if (pts.length === 0) {
    stats.value = { startTime: '--:--', endTime: '--:--', duration: '--', distance: '--' }
    return
  }

  stats.value.startTime = pts[0].recordTime.substring(11, 16)
  stats.value.endTime = pts[pts.length - 1].recordTime.substring(11, 16)

  const ms = new Date(pts[pts.length - 1].recordTime) - new Date(pts[0].recordTime)
  const mins = Math.round(ms / 60000)
  stats.value.duration = mins >= 60 ? `${Math.floor(mins / 60)}小时${mins % 60}分` : `${mins}分钟`

  let totalDist = 0
  for (let i = 1; i < pts.length; i++) {
    totalDist += calcDistance(pts[i - 1].gpsLat, pts[i - 1].gpsLng, pts[i].gpsLat, pts[i].gpsLng)
  }
  stats.value.distance = totalDist >= 1000 ? `${(totalDist / 1000).toFixed(2)}km` : `${Math.round(totalDist)}m`
}

function calcDistance(lat1, lng1, lat2, lng2) {
  const toRad = v => v * Math.PI / 180
  const R = 6378137
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return Math.round(2 * R * Math.asin(Math.sqrt(a)))
}

// 地图绘制
const mapCenter = ref({ lat: 28.04, lng: 119.18 })
const mapScale = ref(14)
const polylines = ref([])
const markers = ref([])
const includePoints = ref([])

function drawMap() {
  const pts = trackPoints.value
  if (pts.length === 0) return

  // 计算地图中心
  const lats = pts.map(p => p.gpsLat)
  const lngs = pts.map(p => p.gpsLng)
  mapCenter.value = {
    lat: (Math.max(...lats) + Math.min(...lats)) / 2,
    lng: (Math.max(...lngs) + Math.min(...lngs)) / 2
  }

  // 绘制轨迹线（按trackMode分段）
  const lines = []
  let segStart = 0
  for (let i = 1; i <= pts.length; i++) {
    if (i === pts.length || pts[i].trackMode !== pts[segStart].trackMode) {
      const points = pts.slice(segStart, i).map(p => ({ latitude: p.gpsLat, longitude: p.gpsLng }))
      const color = pts[segStart].trackMode === 2 ? '#f59e0b' : '#2563eb'
      lines.push({
        points,
        color,
        width: getMapPolylineWidth(5),
        arrowLine: true,
        borderColor: color,
        borderWidth: 1
      })
      segStart = i
    }
  }
  polylines.value = lines

  const endpointSize = getMapMarkerSize('endpoint')
  // 起点和终点标记
  markers.value = [
    {
      id: 1,
      latitude: pts[0].gpsLat,
      longitude: pts[0].gpsLng,
      width: endpointSize.width,
      height: endpointSize.height,
      anchor: { x: 0.5, y: 0.5 },
      callout: getTrackEndpointCallout('start')
    },
    {
      id: 2,
      latitude: pts[pts.length - 1].gpsLat,
      longitude: pts[pts.length - 1].gpsLng,
      width: endpointSize.width,
      height: endpointSize.height,
      anchor: { x: 0.5, y: 0.5 },
      callout: getTrackEndpointCallout('end')
    }
  ]

  includePoints.value = pts.map(p => ({ latitude: p.gpsLat, longitude: p.gpsLng }))
}

onMounted(() => {
  loadTrackData()
})
</script>

<style scoped>
.track-page {
  min-height: 100vh;
  background: var(--bg-base);
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(245, 245, 247, 0.75);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: 0 1rpx 0 rgba(0, 0, 0, 0.05);
}

.nav-inner {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16rpx;
}

.nav-back {
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: background 0.2s;
}

.nav-back:active {
  background: rgba(0, 0, 0, 0.05);
}

.nav-back-icon {
  font-size: 44rpx;
  color: var(--text-body);
  font-weight: 300;
}

.nav-title {
  font-size: 32rpx;
  font-weight: 700;
  color: var(--text-title);
}

.nav-placeholder {
  width: 64rpx;
}

.page-body {
  height: 100vh;
  padding: 0 32rpx 40rpx;
  box-sizing: border-box;
}

.date-selector {
  margin: 24rpx 0;
}

.date-picker-btn {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 24rpx 32rpx;
  background: var(--bg-card);
  border-radius: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.03);
}

.date-icon {
  font-size: 32rpx;
}

.date-text {
  flex: 1;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-title);
}

.date-arrow {
  font-size: 20rpx;
  color: var(--text-muted);
}

.map-area {
  position: relative;
  height: 50vh;
  border-radius: 24rpx;
  overflow: hidden;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.08);
  margin-bottom: 24rpx;
}

.track-map {
  width: 100%;
  height: 100%;
}

.map-native-placeholder {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #eef2ff, #f8fafc);
  color: var(--text-muted);
  font-size: 25rpx;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.map-legend {
  position: absolute;
  bottom: 20rpx;
  left: 20rpx;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(8px);
  border-radius: 16rpx;
  padding: 16rpx 20rpx;
  display: flex;
  gap: 20rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.1);
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 22rpx;
  color: var(--text-body);
}

.legend-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  border: 2rpx solid #fff;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.15);
}

.legend-dot.start {
  background: #10b981;
}

.legend-dot.end {
  background: #ef4444;
}

.legend-line {
  width: 32rpx;
  height: 6rpx;
  border-radius: 3rpx;
}

.legend-line.normal {
  background: #2563eb;
}

.legend-line.field {
  background: #f59e0b;
}

.stats-card {
  background: var(--bg-card);
  border-radius: 24rpx;
  padding: 32rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.03);
  margin-bottom: 24rpx;
}

.stats-row {
  display: flex;
  gap: 24rpx;
  margin-bottom: 24rpx;
}

.stat-item {
  flex: 1;
  text-align: center;
  padding: 24rpx;
  background: var(--bg-inset);
  border-radius: 16rpx;
}

.stat-num {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: var(--info);
  margin-bottom: 8rpx;
}

.stat-label {
  font-size: 24rpx;
  color: var(--text-muted);
}

.stats-divider {
  height: 2rpx;
  background: var(--border-light);
  margin-bottom: 24rpx;
}

.stats-detail {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-label {
  font-size: 26rpx;
  color: var(--text-label);
}

.detail-value {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--text-title);
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 120rpx 60rpx;
}

.empty-icon {
  font-size: 100rpx;
  margin-bottom: 32rpx;
}

.empty-text {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-title);
  margin-bottom: 16rpx;
}

.empty-hint {
  font-size: 24rpx;
  color: var(--text-muted);
  text-align: center;
}
</style>
