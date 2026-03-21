<template>
  <scroll-view scroll-y class="settings-tab" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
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
import { ref, onMounted } from 'vue'
import { getConfigForClock } from '@/api/attendance'
import { getActiveLocation } from '@/api/location'

const refreshing = ref(false)
const config = ref({ workStartTime: '', workEndTime: '', lateGraceMinutes: 0, earlyGraceMinutes: 0, isSummer: false })
const location = ref({ name: '', radius: 0, lat: 0, lng: 0 })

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

async function loadAll() { await Promise.all([loadConfig(), loadLocation()]) }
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

/* ===== 暗色模式覆盖 ===== */
.dark-mode .setting-card {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
</style>
