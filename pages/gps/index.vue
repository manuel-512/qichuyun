<template>
  <view class="gps-page" :class="{ 'dark-mode': themeStore.isDark }">
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="goBack">
          <text class="nav-back-icon">‹</text>
        </view>
        <text class="nav-title">GPS定位</text>
        <view class="nav-refresh" @click="refreshCurrent">
          <uni-icons type="refresh" size="18" color="var(--brand)"></uni-icons>
        </view>
      </view>
    </view>

    <view
      class="page-body"
      :style="{ paddingTop: (statusBarHeight + 56) + 'px' }"
    >
      <view class="mode-tabs">
        <view class="mode-tab" :class="{ active: activeTab === 'realtime' }" @click="switchTab('realtime')">
          <uni-icons type="location-filled" size="18" :color="activeTab === 'realtime' ? '#fff' : 'var(--brand)'"></uni-icons>
          <text>实时定位</text>
        </view>
        <view class="mode-tab" :class="{ active: activeTab === 'track' }" @click="switchTab('track')">
          <uni-icons type="paperplane-filled" size="18" :color="activeTab === 'track' ? '#fff' : 'var(--brand)'"></uni-icons>
          <text>轨迹回放</text>
        </view>
      </view>

      <view class="overview-card">
        <view class="overview-main">
          <text class="overview-kicker">{{ overviewKicker }}</text>
          <text class="overview-title">{{ overviewTitle }}</text>
          <text class="overview-desc">{{ overviewDesc }}</text>
        </view>
        <view class="overview-number">
          <text class="overview-value">{{ overviewValue }}</text>
          <text class="overview-label">{{ overviewLabel }}</text>
        </view>
      </view>

      <view class="metric-strip">
        <view v-for="metric in activeOverviewMetrics" :key="metric.label" class="metric-tile" :class="metric.tone">
          <text class="metric-value">{{ metric.value }}</text>
          <text class="metric-label">{{ metric.label }}</text>
        </view>
      </view>

      <view class="notice-card">
        <view class="notice-icon">
          <uni-icons type="info-filled" size="20" color="#2563EB"></uni-icons>
        </view>
        <view class="notice-main">
          <text class="notice-title">后台定位用于外勤考勤与轨迹核验</text>
          <text class="notice-desc">仅在员工打卡后的工作时段记录位置，午休和下班后自动暂停或停止。</text>
        </view>
      </view>

      <view v-show="activeTab === 'realtime'" class="panel">
        <view class="panel-head">
          <view>
            <text class="panel-title">员工实时位置</text>
            <text class="panel-desc">{{ realtimeSummary }}</text>
          </view>
          <text class="updated-at">{{ realtimeUpdatedText }}</text>
        </view>

        <view class="quick-filters">
          <view
            v-for="filter in realtimeFilterOptions"
            :key="filter.value"
            class="quick-filter"
            :class="{ active: realtimeFilter === filter.value }"
            @click="setRealtimeFilter(filter.value)"
          >
            <text class="quick-filter-value">{{ filter.count }}</text>
            <text class="quick-filter-label">{{ filter.label }}</text>
          </view>
        </view>

        <view class="map-shell">
          <map
            v-if="!overlayActive"
            id="gpsRealtimeMap"
            class="gps-map"
            :latitude="realtimeMapCenter.latitude"
            :longitude="realtimeMapCenter.longitude"
            :scale="realtimeMapScale"
            :markers="realtimeMarkers"
          />
          <view v-else class="map-native-placeholder">
            <text>关闭选择器后恢复地图</text>
          </view>
          <view class="map-legend">
            <view class="legend-row"><text class="legend-dot normal"></text><text>正常</text></view>
            <view class="legend-row"><text class="legend-dot field"></text><text>外勤</text></view>
          </view>
          <view class="map-badge">
            <text>{{ realtimeFreshRateText }}</text>
          </view>
        </view>

        <view v-if="!realtimeLoading && realtimeList.length === 0" class="empty-state">
          <uni-icons type="location" size="34" color="var(--text-muted)"></uni-icons>
          <text class="empty-title">暂无实时定位</text>
          <text class="empty-desc">实时定位只展示工作时段内最近上报过 GPS 的员工。</text>
        </view>

        <view v-else-if="!realtimeLoading && displayRealtimeList.length === 0" class="empty-state compact">
          <uni-icons type="search" size="30" color="var(--text-muted)"></uni-icons>
          <text class="empty-title">当前筛选暂无员工</text>
          <text class="empty-desc">切换上方状态后可以查看其它员工定位。</text>
        </view>

        <view
          v-for="item in displayRealtimeList"
          :key="item.employeeId || item.userId || item.id"
          class="location-card rich-card"
          @click="openTrackForEmployee(item)"
        >
          <view class="status-rail" :class="item.freshnessClass"></view>
          <view class="avatar">{{ getInitial(item.employeeName) }}</view>
          <view class="location-main">
            <view class="location-top">
              <text class="employee-name">{{ item.employeeName || '未知员工' }}</text>
              <view class="badge-row">
                <text class="mode-badge" :class="item.modeClass">{{ item.modeText }}</text>
                <text class="fresh-badge" :class="item.freshnessClass">{{ item.freshnessText }}</text>
              </view>
            </view>
            <text class="location-address">{{ item.address || '暂无地址' }}</text>
            <view class="location-meta">
              <text :class="item.accuracyClass">精度 {{ item.accuracyText }}</text>
              <text>{{ item.relativeTime }}</text>
              <text>{{ formatTime(item.recordTime) }}</text>
            </view>
          </view>
          <uni-icons type="right" size="16" color="var(--text-muted)"></uni-icons>
        </view>
      </view>

      <view v-show="activeTab === 'track'" class="panel">
        <view class="filter-card filter-grid">
          <AppPickerField
            v-if="canViewAllGps"
            :model-value="selectedEmployeeId"
            :options="employeeOptions"
            title="选择员工"
            @change="handleEmployeeChange"
          >
            <view class="filter-item">
              <view>
                <text class="filter-label">员工</text>
                <text class="filter-value">{{ selectedEmployeeLabel }}</text>
              </view>
              <uni-icons type="bottom" size="15" color="var(--text-muted)"></uni-icons>
            </view>
          </AppPickerField>
          <view v-else class="filter-item">
            <view>
              <text class="filter-label">员工</text>
              <text class="filter-value">{{ selectedEmployeeLabel }}</text>
            </view>
          </view>
          <AppPickerField v-model="trackDate" type="date" title="选择轨迹日期" :end="today" @change="handleDateChange">
            <view class="filter-item">
              <view>
                <text class="filter-label">日期</text>
                <text class="filter-value">{{ trackDate }}</text>
              </view>
              <uni-icons type="calendar" size="16" color="var(--text-muted)"></uni-icons>
            </view>
          </AppPickerField>
        </view>

        <view class="panel-head">
          <view>
            <text class="panel-title">轨迹回放</text>
            <text class="panel-desc">{{ trackSummary }}</text>
          </view>
          <text class="updated-at">{{ trackLoading ? '加载中' : '已同步' }}</text>
        </view>

        <view class="map-shell">
          <map
            v-if="!overlayActive"
            id="gpsTrackMap"
            class="gps-map"
            :latitude="trackMapCenter.latitude"
            :longitude="trackMapCenter.longitude"
            :scale="trackMapScale"
            :markers="trackMarkers"
            :polyline="trackPolylines"
          />
          <view v-else class="map-native-placeholder">
            <text>关闭选择器后恢复地图</text>
          </view>
          <view class="map-legend">
            <view class="legend-row"><text class="legend-line normal"></text><text>正常</text></view>
            <view class="legend-row"><text class="legend-line field"></text><text>外勤</text></view>
          </view>
          <view class="map-badge">
            <text>{{ trackMapBadgeText }}</text>
          </view>
        </view>

        <view class="stats-card">
          <view class="stat-item">
            <text class="stat-value">{{ trackStats.employeeCount }}</text>
            <text class="stat-label">员工</text>
          </view>
          <view class="stat-item">
            <text class="stat-value">{{ trackStats.pointCount }}</text>
            <text class="stat-label">轨迹点</text>
          </view>
          <view class="stat-item">
            <text class="stat-value">{{ trackStats.distance }}</text>
            <text class="stat-label">距离</text>
          </view>
        </view>

        <view v-if="trackHighlight.employeeName" class="track-highlight">
          <view>
            <text class="highlight-label">重点轨迹</text>
            <text class="highlight-title">{{ trackHighlight.employeeName }}</text>
          </view>
          <view class="highlight-meta">
            <text>{{ trackHighlight.distance }}</text>
            <text>{{ trackHighlight.durationText }}</text>
          </view>
        </view>

        <view v-if="!trackLoading && trackList.length === 0" class="empty-state">
          <uni-icons type="paperplane" size="34" color="var(--text-muted)"></uni-icons>
          <text class="empty-title">暂无轨迹数据</text>
          <text class="empty-desc">员工打卡后，APP 会在工作时段后台记录并上传轨迹。</text>
        </view>

        <view
          v-for="group in trackGroupCards"
          :key="group.employeeId"
          class="track-card"
          @click="focusTrackGroup(group)"
        >
          <view class="track-head">
            <view class="avatar">{{ getInitial(group.employeeName) }}</view>
            <view class="track-main">
              <text class="employee-name">{{ group.employeeName }}</text>
              <text class="track-time">{{ group.startTime }} - {{ group.endTime }} · {{ group.durationText }}</text>
            </view>
            <text class="point-count">{{ group.pointCount }}点</text>
          </view>
          <view class="track-metrics">
            <view>
              <text class="track-metric-value">{{ group.distanceText }}</text>
              <text class="track-metric-label">轨迹距离</text>
            </view>
            <view>
              <text class="track-metric-value">{{ group.modeText }}</text>
              <text class="track-metric-label">记录类型</text>
            </view>
            <view>
              <text class="track-metric-value">{{ group.endTime }}</text>
              <text class="track-metric-label">最后上报</text>
            </view>
          </view>
          <view class="track-progress">
            <view class="track-progress-bar" :class="group.modeClass" :style="{ width: group.activityWidth }"></view>
          </view>
          <text class="track-address">{{ group.address }}</text>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { getGpsTrack, getRealtimeLocations, listGpsEmployees } from '@/api/gps'
import { useThemeStore } from '@/store/modules/theme'
import { useUserStore } from '@/store/modules/user'
import { hasGpsViewAllRole } from '@/constants/roles'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import { overlayActive } from '@/utils/AppOverlayBus'
import LocationServiceV2 from '@/utils/LocationServiceV2'
import { isHarmonyRuntime } from '@/utils/platform/runtime'
import {
  formatHarmonyLocationDiagnostics,
  getHarmonyLocationDiagnostics
} from '@/utils/platform/location/HarmonyLocationDiagnostics'

const themeStore = useThemeStore()
const userStore = useUserStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const activeTab = ref('realtime')
const realtimeFilter = ref('all')

const defaultCenter = { latitude: 28.04, longitude: 119.18 }
const realtimeList = ref([])
const realtimeLoading = ref(false)
const realtimeUpdatedAt = ref('')
const realtimeMapCenter = ref(defaultCenter)
const realtimeMapScale = ref(13)
const realtimeMarkers = ref([])
const realtimeMapPoints = ref([])

const today = new Date().toISOString().slice(0, 10)
const trackDate = ref(today)
const employeeList = ref([])
const selectedEmployeeId = ref('')
const trackList = ref([])
const trackLoading = ref(false)
const trackMapCenter = ref(defaultCenter)
const trackMapScale = ref(13)
const trackMarkers = ref([])
const trackPolylines = ref([])
const trackMapPoints = ref([])
let trackMapReadyTimer = null
let harmonyDiagnosticsTimer = null

const harmonyDiagnostics = ref(getHarmonyLocationDiagnostics(LocationServiceV2))

const canViewAllGps = computed(() => hasGpsViewAllRole(userStore.roles || [], userStore.deptId))
const currentEmployeeId = computed(() => userStore.id || userStore.userId || '')
const currentEmployeeLabel = computed(() => userStore.name || '我的轨迹')

const employeeOptions = computed(() => {
  if (!canViewAllGps.value) {
    return [{ label: currentEmployeeLabel.value, value: currentEmployeeId.value }]
  }
  return [
    { label: '全部员工', value: '' },
    ...employeeList.value.map(item => ({
      label: item.nickName || item.realName || item.userName || item.employeeName || '未知员工',
      value: item.userId || item.employeeId || ''
    })).filter(item => item.value !== '')
  ]
})

const employeePickerIndex = computed(() => {
  const index = employeeOptions.value.findIndex(item => sameValue(item.value, selectedEmployeeId.value))
  return index >= 0 ? index : 0
})

const selectedEmployeeLabel = computed(() => {
  const item = employeeOptions.value[employeePickerIndex.value]
  return item ? item.label : '全部员工'
})

const realtimeStats = computed(() => {
  const total = realtimeList.value.length
  const fieldCount = realtimeList.value.filter(item => Number(item.trackMode) === 2).length
  const freshCount = realtimeList.value.filter(isFreshLocation).length
  const accurateCount = realtimeList.value.filter(item => Number(item.accuracy || 0) > 0 && Number(item.accuracy || 0) <= 50).length
  return {
    total,
    normalCount: Math.max(total - fieldCount, 0),
    fieldCount,
    freshCount,
    staleCount: Math.max(total - freshCount, 0),
    accurateCount
  }
})

const realtimeSummary = computed(() => {
  if (realtimeLoading.value) return '正在刷新员工实时位置'
  return `${realtimeStats.value.total} 名员工最近有位置上报，${realtimeStats.value.freshCount} 名位置新鲜`
})

const realtimeUpdatedText = computed(() => realtimeUpdatedAt.value || '等待刷新')

const realtimeFreshRateText = computed(() => {
  if (!realtimeStats.value.total) return '暂无上报'
  return `新鲜度 ${Math.round(realtimeStats.value.freshCount / realtimeStats.value.total * 100)}%`
})

const realtimeFilterOptions = computed(() => [
  { label: '全部', value: 'all', count: realtimeStats.value.total },
  { label: '正常', value: 'normal', count: realtimeStats.value.normalCount },
  { label: '外勤', value: 'field', count: realtimeStats.value.fieldCount },
  { label: '待确认', value: 'stale', count: realtimeStats.value.staleCount }
])

const displayRealtimeList = computed(() => {
  return realtimeList.value
    .map(buildRealtimeCard)
    .filter(item => {
      if (realtimeFilter.value === 'normal') return Number(item.trackMode) !== 2
      if (realtimeFilter.value === 'field') return Number(item.trackMode) === 2
      if (realtimeFilter.value === 'stale') return !item.isFresh
      return true
    })
    .sort((a, b) => {
      const freshSort = Number(b.isFresh) - Number(a.isFresh)
      if (freshSort !== 0) return freshSort
      return getRecordTimeMs(b.recordTime) - getRecordTimeMs(a.recordTime)
    })
})

const trackGroups = computed(() => {
  const map = new Map()
  trackList.value.forEach(item => {
    const key = String(item.employeeId || item.userId || 'unknown')
    if (!map.has(key)) {
      map.set(key, {
        employeeId: key,
        employeeName: item.employeeName || '未知员工',
        points: []
      })
    }
    map.get(key).points.push(item)
  })
  return Array.from(map.values()).map(group => {
    const points = group.points.slice().sort((a, b) => new Date(a.recordTime) - new Date(b.recordTime))
    return {
      ...group,
      points,
      startTime: formatClock(points[0]?.recordTime),
      endTime: formatClock(points[points.length - 1]?.recordTime),
      address: points[points.length - 1]?.address || '暂无地址'
    }
  })
})

const trackStats = computed(() => {
  const durationText = formatDurationFromRows(trackList.value)
  return {
    employeeCount: trackGroups.value.length,
    pointCount: trackList.value.length,
    distance: formatDistance(calcTotalDistance(trackList.value)),
    durationText
  }
})

const trackSummary = computed(() => {
  if (trackLoading.value) return '正在加载轨迹回放数据'
  return `${trackDate.value} · ${selectedEmployeeLabel.value}`
})

const trackGroupCards = computed(() => {
  const maxDistance = Math.max(...trackGroups.value.map(group => calcGroupDistance(group.points)), 0)
  return trackGroups.value.map(group => {
    const distance = calcGroupDistance(group.points)
    const hasField = group.points.some(item => Number(item.trackMode) === 2)
    const activityPercent = maxDistance > 0 ? Math.max(12, Math.round(distance / maxDistance * 100)) : 18
    return {
      ...group,
      pointCount: group.points.length,
      distance,
      distanceText: formatDistance(distance),
      durationText: formatDuration(group.points[0]?.recordTime, group.points[group.points.length - 1]?.recordTime),
      modeText: hasField ? '外勤' : '正常',
      modeClass: hasField ? 'field' : 'normal',
      activityWidth: `${Math.min(activityPercent, 100)}%`
    }
  }).sort((a, b) => b.distance - a.distance)
})

const trackHighlight = computed(() => {
  const item = trackGroupCards.value[0]
  if (!item) return {}
  return {
    employeeName: item.employeeName,
    distance: item.distanceText,
    durationText: item.durationText
  }
})

const trackMapBadgeText = computed(() => {
  if (!trackStats.value.pointCount) return '暂无轨迹'
  return `${trackStats.value.employeeCount}人 · ${trackStats.value.distance}`
})

const overviewKicker = computed(() => activeTab.value === 'realtime' ? '实时态势' : '轨迹复盘')
const overviewTitle = computed(() => activeTab.value === 'realtime' ? '员工位置看板' : `${trackDate.value} 轨迹概览`)
const overviewDesc = computed(() => {
  if (activeTab.value === 'realtime') {
    return `${realtimeStats.value.fieldCount} 名外勤，${realtimeStats.value.staleCount} 名位置待确认`
  }
  return `${selectedEmployeeLabel.value} · ${trackStats.value.durationText}`
})
const overviewValue = computed(() => activeTab.value === 'realtime' ? realtimeStats.value.total : trackStats.value.employeeCount)
const overviewLabel = computed(() => activeTab.value === 'realtime' ? '定位员工' : '轨迹员工')
const activeOverviewMetrics = computed(() => {
  if (activeTab.value === 'realtime') {
    return [
      { label: '新鲜位置', value: realtimeStats.value.freshCount, tone: 'success' },
      { label: '外勤中', value: realtimeStats.value.fieldCount, tone: 'warning' },
      { label: '高精度', value: realtimeStats.value.accurateCount, tone: 'primary' }
    ]
  }
  return [
    { label: '轨迹点', value: trackStats.value.pointCount, tone: 'primary' },
    { label: '总距离', value: trackStats.value.distance, tone: 'success' },
    { label: '时间跨度', value: trackStats.value.durationText, tone: 'warning' }
  ]
})

const harmonyStatusText = computed(() => formatHarmonyLocationDiagnostics(harmonyDiagnostics.value))

const harmonyDiagnosticsMetrics = computed(() => [
  {
    label: '前台定位',
    value: harmonyDiagnostics.value.foregroundLocationEnabled ? '已启用' : '关闭'
  },
  {
    label: '后台GPS',
    value: harmonyDiagnostics.value.backgroundGpsEnabled ? '已启用' : '未启用'
  },
  {
    label: '原生队列',
    value: harmonyDiagnostics.value.nativeQueueEnabled ? '已启用' : '未启用'
  },
  {
    label: '系统后台',
    value: harmonyDiagnostics.value.backgroundTaskActive
      ? '运行中'
      : (harmonyDiagnostics.value.backgroundTaskStarting ? '申请中' : '未激活')
  },
  {
    label: '原生轮询',
    value: harmonyDiagnostics.value.nativePollEnabled ? '运行中' : '未启动'
  },
  {
    label: '原生上传',
    value: harmonyDiagnostics.value.nativeUploadEnabled
      ? (harmonyDiagnostics.value.nativeUploadInFlight ? '上传中' : '已启用')
      : '未启用'
  },
  {
    label: '权限申请',
    value: harmonyDiagnostics.value.permissionRequestInFlight
      ? '申请中'
      : (harmonyDiagnostics.value.permissionRequestCount > 0 ? '已触发' : '未触发')
  },
  {
    label: '授权设置',
    value: harmonyDiagnostics.value.permissionSettingInFlight
      ? '打开中'
      : (harmonyDiagnostics.value.permissionSettingCount > 0 ? '已触发' : '未触发')
  },
  {
    label: '保活监控',
    value: harmonyDiagnostics.value.keepAliveRunning ? '运行中' : (harmonyDiagnostics.value.keepAliveEnabled ? '待启动' : '未启用')
  },
  {
    label: '重启',
    value: harmonyDiagnostics.value.keepAliveRestartCount
  },
  {
    label: '队列',
    value: harmonyDiagnostics.value.nativeQueueSize
  },
  {
    label: '未同步',
    value: harmonyDiagnostics.value.unsyncedSize
  },
  {
    label: '去重',
    value: harmonyDiagnostics.value.nativeDedupSkipCount || 0
  },
  {
    label: '缓存',
    value: harmonyDiagnostics.value.cacheSize
  }
])

const harmonyLastLocationText = computed(() => {
  const location = harmonyDiagnostics.value.lastLocation
  if (!location) return '暂无'
  return `${location.latitude.toFixed(6)}, ${location.longitude.toFixed(6)}`
})

const harmonyRawLocationText = computed(() => {
  const location = harmonyDiagnostics.value.lastLocation
  if (!location?.rawLatitude || !location?.rawLongitude) return '暂无'
  return `${location.rawLatitude.toFixed(6)}, ${location.rawLongitude.toFixed(6)}`
})

const harmonyCoordinateOffsetText = computed(() => {
  const meters = Number(harmonyDiagnostics.value.lastLocation?.coordinateOffsetMeters || 0)
  return meters > 0 ? `${Math.round(meters)}m · WGS84→GCJ02` : '未修正'
})

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/work/index' })
  }
}

function switchTab(tab) {
  activeTab.value = tab
  if (tab === 'track') {
    scheduleTrackMapReady()
  } else {
    resetTrackMapReady()
  }
  if (tab === 'realtime' && realtimeList.value.length === 0) loadRealtime()
  if (tab === 'track' && trackList.value.length === 0) loadTrack()
}

function resetTrackMapReady() {
  if (trackMapReadyTimer) {
    clearTimeout(trackMapReadyTimer)
    trackMapReadyTimer = null
  }
}

function scheduleTrackMapReady() {
  resetTrackMapReady()
  nextTick(() => {
    trackMapReadyTimer = setTimeout(() => {
      if (activeTab.value === 'track') {
        fitTrackMapToPoints()
      }
      trackMapReadyTimer = null
    }, 200)
  })
}

function sameValue(a, b) {
  return String(a ?? '') === String(b ?? '')
}

function setRealtimeFilter(value) {
  realtimeFilter.value = value
}

function getInitial(name) {
  return String(name || '?').trim().slice(0, 1) || '?'
}

function parseRecordDate(value) {
  if (!value) return null
  if (value instanceof Date) return Number.isFinite(value.getTime()) ? value : null
  if (typeof value === 'number') {
    const date = new Date(value)
    return Number.isFinite(date.getTime()) ? date : null
  }
  const normalized = String(value).replace('T', ' ').replace(/-/g, '/')
  const date = new Date(normalized)
  return Number.isFinite(date.getTime()) ? date : null
}

function getRecordTimeMs(value) {
  const date = parseRecordDate(value)
  return date ? date.getTime() : 0
}

function isFreshLocation(item) {
  const time = getRecordTimeMs(item.recordTime)
  if (!time) return false
  return Date.now() - time <= 30 * 60 * 1000
}

function formatRelativeTime(value) {
  const time = getRecordTimeMs(value)
  if (!time) return '暂无时间'
  const diff = Math.max(Date.now() - time, 0)
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚上报'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  return `${Math.floor(hours / 24)}天前`
}

function formatAccuracy(value) {
  const accuracy = Number(value || 0)
  if (!accuracy) return '--'
  return `${Math.round(accuracy)}m`
}

function getAccuracyClass(value) {
  const accuracy = Number(value || 0)
  if (!accuracy) return 'accuracy-muted'
  if (accuracy <= 50) return 'accuracy-good'
  if (accuracy <= 120) return 'accuracy-warn'
  return 'accuracy-risk'
}

function buildRealtimeCard(item) {
  const field = Number(item.trackMode) === 2
  const fresh = isFreshLocation(item)
  return {
    ...item,
    isFresh: fresh,
    modeText: field ? '外勤' : '正常',
    modeClass: field ? 'field' : 'normal',
    freshnessText: fresh ? '在线' : '待确认',
    freshnessClass: fresh ? 'fresh' : 'stale',
    relativeTime: formatRelativeTime(item.recordTime),
    accuracyText: formatAccuracy(item.accuracy),
    accuracyClass: getAccuracyClass(item.accuracy)
  }
}

function buildHarmonySelfRealtimeLocation(location) {
  const latitude = Number(location?.latitude)
  const longitude = Number(location?.longitude)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  return {
    employeeId: currentEmployeeId.value,
    userId: currentEmployeeId.value,
    employeeName: currentEmployeeLabel.value,
    gpsLat: latitude,
    gpsLng: longitude,
    address: '本机当前定位',
    accuracy: Number(location.accuracy || 0),
    speed: Number(location.speed || 0),
    recordTime: new Date().toISOString(),
    trackMode: 1,
    isLocalPreview: true
  }
}

async function getHarmonySelfLocationPreview(rows) {
  if (!isHarmonyRuntime() || canViewAllGps.value || rows.length > 0) return rows
  if (!currentEmployeeId.value) return rows
  try {
    const location = await LocationServiceV2.getCurrentLocation()
    refreshHarmonyDiagnostics()
    const selfLocation = buildHarmonySelfRealtimeLocation(location)
    return selfLocation ? [selfLocation] : rows
  } catch (e) {
    console.warn('鸿蒙本机定位预览失败', e)
    return rows
  }
}

function formatTime(value) {
  if (!value) return '暂无时间'
  return String(value).replace('T', ' ').slice(0, 16)
}

function formatClock(value) {
  if (!value) return '--:--'
  return String(value).replace('T', ' ').slice(11, 16)
}

function normalizePoint(item) {
  const latitude = Number(item.gpsLat || item.latitude)
  const longitude = Number(item.gpsLng || item.longitude)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  return { latitude, longitude }
}

function updateMapCenter(points, centerRef, scaleRef) {
  if (!points.length) {
    centerRef.value = defaultCenter
    scaleRef.value = 13
    return
  }
  const lats = points.map(item => item.latitude)
  const lngs = points.map(item => item.longitude)
  centerRef.value = {
    latitude: (Math.max(...lats) + Math.min(...lats)) / 2,
    longitude: (Math.max(...lngs) + Math.min(...lngs)) / 2
  }
  scaleRef.value = resolveMapScale(points)
}

function resolveMapScale(points) {
  if (!points || points.length <= 1) return 16
  const lats = points.map(item => item.latitude)
  const lngs = points.map(item => item.longitude)
  const span = Math.max(Math.max(...lats) - Math.min(...lats), Math.max(...lngs) - Math.min(...lngs))
  if (span <= 0.0015) return 17
  if (span <= 0.004) return 16
  if (span <= 0.008) return 15
  if (span <= 0.018) return 14
  if (span <= 0.04) return 13
  if (span <= 0.09) return 12
  if (span <= 0.18) return 11
  return 10
}

function fitTrackMapToPoints(points = trackMapPoints.value) {
  const fitPoints = (points || []).filter(item =>
    Number.isFinite(Number(item.latitude)) && Number.isFinite(Number(item.longitude))
  )
  if (!fitPoints.length) return

  updateMapCenter(fitPoints, trackMapCenter, trackMapScale)
}

function fitRealtimeMapToPoints(points = realtimeMapPoints.value) {
  const fitPoints = (points || []).filter(item =>
    Number.isFinite(Number(item.latitude)) && Number.isFinite(Number(item.longitude))
  )
  if (!fitPoints.length) return

  updateMapCenter(fitPoints, realtimeMapCenter, realtimeMapScale)
}

async function loadRealtime() {
  realtimeLoading.value = true
  try {
    const query = {}
    if (!canViewAllGps.value && currentEmployeeId.value) {
      query.employeeId = currentEmployeeId.value
    }
    const res = await getRealtimeLocations(query)
    const rows = await getHarmonySelfLocationPreview(scopeGpsRows(res.rows || res.data || []))
    realtimeList.value = rows
    mergeEmployeesFromGpsRows(rows)
    realtimeUpdatedAt.value = formatClock(new Date().toISOString())
    const points = rows.map(normalizePoint).filter(Boolean)
    realtimeMapPoints.value = points
    realtimeMarkers.value = rows.map((item, index) => {
      const point = normalizePoint(item)
      if (!point) return null
      const field = Number(item.trackMode) === 2
      return {
        id: index + 1,
        ...point,
        width: 28,
        height: 28,
        anchor: { x: 0.5, y: 0.5 },
        callout: {
          content: `${item.employeeName || '未知员工'}\n${field ? '外勤' : '正常'} · ${formatClock(item.recordTime)}`,
          color: '#111827',
          fontSize: 12,
          borderRadius: 6,
          bgColor: '#FFFFFF',
          padding: 8,
          display: 'BYCLICK'
        }
      }
    }).filter(Boolean)
    fitRealtimeMapToPoints(points)
  } catch (e) {
    console.error('加载实时定位失败', e)
    uni.showToast({ title: '实时定位加载失败', icon: 'none' })
  } finally {
    realtimeLoading.value = false
  }
}

async function loadEmployees() {
  if (!canViewAllGps.value) return
  try {
    const res = await listGpsEmployees({ pageNum: 1, pageSize: 500, status: '0' })
    employeeList.value = res.rows || res.data || []
  } catch (e) {
    if (Number(e) !== 403) {
      console.warn('加载员工列表失败，将从GPS数据中补充员工', e)
    }
  }
}

async function loadTrack() {
  trackLoading.value = true
  try {
    const query = {
      beginRecordTime: `${trackDate.value} 00:00:00`,
      endRecordTime: `${trackDate.value} 23:59:59`
    }
    if (canViewAllGps.value && selectedEmployeeId.value) {
      query.employeeId = selectedEmployeeId.value
    } else if (!canViewAllGps.value && currentEmployeeId.value) {
      query.employeeId = currentEmployeeId.value
    }
    const res = await getGpsTrack(query)
    const rows = scopeGpsRows(res.rows || res.data || [])
    trackList.value = rows.slice().sort((a, b) => new Date(a.recordTime) - new Date(b.recordTime))
    mergeEmployeesFromGpsRows(rows)
    drawTrack(rows)
  } catch (e) {
    console.error('加载轨迹回放失败', e)
    uni.showToast({ title: '轨迹加载失败', icon: 'none' })
  } finally {
    trackLoading.value = false
  }
}

function scopeGpsRows(rows) {
  if (canViewAllGps.value) return rows || []
  const employeeId = currentEmployeeId.value
  if (!employeeId) return []
  return (rows || []).filter(item => sameValue(item.employeeId || item.userId, employeeId))
}

function mergeEmployeesFromGpsRows(rows) {
  const exists = new Set(employeeList.value.map(item => String(item.userId || item.employeeId)))
  const additions = []
  rows.forEach(item => {
    const id = item.employeeId || item.userId
    if (!id || exists.has(String(id))) return
    exists.add(String(id))
    additions.push({ userId: id, nickName: item.employeeName || `员工${id}` })
  })
  if (additions.length) {
    employeeList.value = [...employeeList.value, ...additions]
  }
}

function drawTrack(rows) {
  const points = rows.map(normalizePoint).filter(Boolean)
  trackMapPoints.value = points
  fitTrackMapToPoints(points)
  const colors = ['#2563EB', '#0F766E', '#DB2777', '#D97706', '#7C3AED', '#0891B2']
  trackPolylines.value = trackGroups.value.map((group, index) => ({
    points: group.points.map(normalizePoint).filter(Boolean),
    color: group.points.some(item => Number(item.trackMode) === 2) ? '#F59E0B' : colors[index % colors.length],
    width: 5,
    arrowLine: true
  })).filter(item => item.points.length > 1)

  const markers = []
  trackGroups.value.forEach((group, groupIndex) => {
    const start = normalizePoint(group.points[0])
    const end = normalizePoint(group.points[group.points.length - 1])
    if (start) {
      markers.push({
        id: groupIndex * 2 + 1,
        ...start,
        width: 26,
        height: 26,
        callout: { content: `${group.employeeName} 起点`, display: 'BYCLICK', bgColor: '#FFFFFF', padding: 8, borderRadius: 6 }
      })
    }
    if (end) {
      markers.push({
        id: groupIndex * 2 + 2,
        ...end,
        width: 26,
        height: 26,
        callout: { content: `${group.employeeName} 终点`, display: 'BYCLICK', bgColor: '#FFFFFF', padding: 8, borderRadius: 6 }
      })
    }
  })
  trackMarkers.value = markers
}

function handleEmployeeChange(e) {
  const index = Number(e.detail.value || 0)
  selectedEmployeeId.value = employeeOptions.value[index]?.value || ''
  loadTrack()
}

function handleDateChange(e) {
  trackDate.value = e.detail.value
  loadTrack()
}

function refreshCurrent() {
  refreshHarmonyDiagnostics()
  if (activeTab.value === 'realtime') {
    return loadRealtime()
  }
  return loadTrack()
}

function refreshHarmonyDiagnostics() {
  harmonyDiagnostics.value = getHarmonyLocationDiagnostics(LocationServiceV2)
}

onPullDownRefresh(async () => {
  await refreshCurrent()
  uni.stopPullDownRefresh()
})

function openTrackForEmployee(item) {
  selectedEmployeeId.value = item.employeeId || item.userId || ''
  activeTab.value = 'track'
  scheduleTrackMapReady()
  loadTrack()
}

function focusTrackGroup(group) {
  const points = (group.points || []).map(normalizePoint).filter(Boolean)
  if (!points.length) return
  fitTrackMapToPoints(points)
  uni.pageScrollTo({ scrollTop: 0, duration: 180 })
  uni.showToast({ title: `已聚焦${group.employeeName}`, icon: 'none' })
}

function calcDistance(lat1, lng1, lat2, lng2) {
  const toRad = value => value * Math.PI / 180
  const earthRadius = 6378137
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return 2 * earthRadius * Math.asin(Math.sqrt(a))
}

function calcGroupDistance(rows) {
  const points = (rows || []).map(normalizePoint).filter(Boolean)
  let total = 0
  for (let index = 1; index < points.length; index++) {
    total += calcDistance(points[index - 1].latitude, points[index - 1].longitude, points[index].latitude, points[index].longitude)
  }
  return total
}

function calcTotalDistance(rows) {
  let total = 0
  trackGroups.value.forEach(group => {
    total += calcGroupDistance(group.points)
  })
  return total
}

function formatDistance(distance) {
  if (!distance) return '0m'
  return distance >= 1000 ? `${(distance / 1000).toFixed(1)}km` : `${Math.round(distance)}m`
}

function formatDuration(startValue, endValue) {
  const start = getRecordTimeMs(startValue)
  const end = getRecordTimeMs(endValue)
  if (!start || !end || end <= start) return '0分钟'
  const minutes = Math.round((end - start) / 60000)
  if (minutes < 60) return `${minutes}分钟`
  const hours = Math.floor(minutes / 60)
  const remain = minutes % 60
  return remain ? `${hours}小时${remain}分钟` : `${hours}小时`
}

function formatDurationFromRows(rows) {
  const times = (rows || []).map(item => getRecordTimeMs(item.recordTime)).filter(Boolean).sort((a, b) => a - b)
  if (times.length < 2) return '0分钟'
  return formatDuration(times[0], times[times.length - 1])
}

onMounted(async () => {
  if (isHarmonyRuntime()) {
    uni.$emit('harmonyGpsEnsureTracking')
  }
  refreshHarmonyDiagnostics()
  harmonyDiagnosticsTimer = setInterval(refreshHarmonyDiagnostics, 5000)
  await loadEmployees()
  await loadRealtime()
  loadTrack()
})

onUnmounted(() => {
  resetTrackMapReady()
  if (harmonyDiagnosticsTimer) {
    clearInterval(harmonyDiagnosticsTimer)
    harmonyDiagnosticsTimer = null
  }
})
</script>

<style lang="scss" scoped>
.gps-page {
  min-height: 100vh;
  background: var(--bg-base);
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(226, 232, 240, 0.72);
}

.nav-inner {
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28rpx;
}

.nav-back,
.nav-refresh {
  width: 68rpx;
  height: 68rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(148, 163, 184, 0.1);
}

.nav-back-icon {
  font-size: 38rpx;
  color: var(--text-title);
  font-weight: 700;
}

.nav-title {
  font-size: 34rpx;
  font-weight: 900;
  color: var(--text-title);
}

.page-body {
  min-height: 100vh;
  box-sizing: border-box;
  padding: 0 28rpx 48rpx;
}

.mode-tabs {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  margin: 24rpx 0;
}

.mode-tab {
  height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  color: var(--text-title);
  font-size: 26rpx;
  font-weight: 800;
}

.mode-tab.active {
  background: linear-gradient(135deg, #2563EB, #0F766E);
  color: #FFFFFF;
  border-color: transparent;
}

.overview-card {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 20rpx;
  padding: 28rpx;
  margin-bottom: 18rpx;
  border-radius: 24rpx;
  color: #FFFFFF;
  background: linear-gradient(135deg, #1D4ED8 0%, #0F766E 58%, #B45309 100%);
  box-shadow: 0 18rpx 42rpx rgba(15, 23, 42, 0.18);
}

.overview-main {
  flex: 1;
  min-width: 0;
}

.overview-kicker {
  display: block;
  font-size: 22rpx;
  font-weight: 800;
  opacity: 0.82;
}

.overview-title {
  display: block;
  margin-top: 10rpx;
  font-size: 38rpx;
  line-height: 1.15;
  font-weight: 900;
}

.overview-desc {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  line-height: 1.35;
  opacity: 0.88;
}

.overview-number {
  width: 154rpx;
  min-height: 154rpx;
  border-radius: 22rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.24);
}

.overview-value {
  font-size: 50rpx;
  line-height: 1;
  font-weight: 900;
}

.overview-label {
  margin-top: 10rpx;
  font-size: 22rpx;
  font-weight: 800;
  opacity: 0.86;
}

.metric-strip {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14rpx;
  margin-bottom: 18rpx;
}

.metric-tile {
  min-height: 112rpx;
  border-radius: 20rpx;
  padding: 20rpx 12rpx;
  border: 1px solid var(--border-light);
  background: var(--bg-card);
  box-sizing: border-box;
}

.metric-tile.primary {
  border-color: rgba(37, 99, 235, 0.24);
  background: rgba(37, 99, 235, 0.08);
}

.metric-tile.success {
  border-color: rgba(15, 118, 110, 0.24);
  background: rgba(15, 118, 110, 0.08);
}

.metric-tile.warning {
  border-color: rgba(217, 119, 6, 0.26);
  background: rgba(245, 158, 11, 0.1);
}

.metric-value {
  display: block;
  font-size: 31rpx;
  line-height: 1.1;
  color: var(--text-title);
  font-weight: 900;
  text-align: center;
}

.metric-label {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: var(--text-muted);
  font-weight: 800;
  text-align: center;
}

.notice-card,
.panel,
.filter-card,
.stats-card,
.location-card,
.track-card {
  background: var(--bg-card);
  border: 1px solid var(--border-light);
  border-radius: 24rpx;
  box-shadow: var(--shadow-sm);
}

.notice-card {
  display: flex;
  gap: 18rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
}

.notice-icon {
  width: 48rpx;
  height: 48rpx;
  border-radius: 16rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(37, 99, 235, 0.12);
  flex-shrink: 0;
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-title {
  display: block;
  font-size: 27rpx;
  font-weight: 900;
  color: var(--text-title);
}

.notice-desc {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  line-height: 1.45;
  color: var(--text-muted);
}

.panel {
  padding: 24rpx;
  margin-bottom: 28rpx;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 20rpx;
}

.panel-title {
  display: block;
  font-size: 31rpx;
  font-weight: 900;
  color: var(--text-title);
}

.panel-desc,
.updated-at {
  display: block;
  margin-top: 7rpx;
  font-size: 23rpx;
  color: var(--text-muted);
}

.updated-at {
  margin-top: 2rpx;
  white-space: nowrap;
}

.quick-filters {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12rpx;
  margin-bottom: 20rpx;
}

.quick-filter {
  min-height: 86rpx;
  border-radius: 18rpx;
  padding: 12rpx 8rpx;
  text-align: center;
  border: 1px solid var(--border-light);
  background: var(--bg-inset);
  box-sizing: border-box;
}

.quick-filter.active {
  border-color: rgba(37, 99, 235, 0.42);
  background: rgba(37, 99, 235, 0.1);
}

.quick-filter-value {
  display: block;
  font-size: 28rpx;
  line-height: 1.1;
  font-weight: 900;
  color: var(--text-title);
}

.quick-filter-label {
  display: block;
  margin-top: 7rpx;
  font-size: 21rpx;
  font-weight: 800;
  color: var(--text-muted);
}

.map-shell {
  position: relative;
  height: 520rpx;
  border-radius: 22rpx;
  overflow: hidden;
  background: var(--bg-inset);
  margin-bottom: 22rpx;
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

.gps-map {
  width: 100%;
  height: 100%;
}

.map-legend {
  position: absolute;
  left: 18rpx;
  bottom: 18rpx;
  display: flex;
  gap: 14rpx;
  padding: 12rpx 16rpx;
  border-radius: 16rpx;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 6rpx 18rpx rgba(15, 23, 42, 0.12);
}

.map-badge {
  position: absolute;
  right: 18rpx;
  top: 18rpx;
  padding: 10rpx 14rpx;
  border-radius: 14rpx;
  background: rgba(15, 23, 42, 0.72);
  color: #FFFFFF;
  font-size: 21rpx;
  font-weight: 800;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 21rpx;
  color: #334155;
}

.legend-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 999rpx;
}

.legend-dot.normal,
.legend-line.normal {
  background: #2563EB;
}

.legend-dot.field,
.legend-line.field {
  background: #F59E0B;
}

.legend-line {
  width: 28rpx;
  height: 6rpx;
  border-radius: 999rpx;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 32rpx;
}

.empty-state.compact {
  padding: 44rpx 32rpx;
}

.empty-title {
  margin-top: 16rpx;
  font-size: 29rpx;
  font-weight: 900;
  color: var(--text-title);
}

.empty-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: var(--text-muted);
  text-align: center;
  line-height: 1.45;
}

.location-card,
.track-card {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 22rpx;
  margin-top: 18rpx;
}

.rich-card {
  position: relative;
  overflow: hidden;
  padding-left: 30rpx;
}

.status-rail {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 8rpx;
  background: #94A3B8;
}

.status-rail.fresh {
  background: #0F766E;
}

.status-rail.stale {
  background: #D97706;
}

.avatar {
  width: 68rpx;
  height: 68rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: linear-gradient(135deg, #DBEAFE, #CCFBF1);
  color: #0F766E;
  font-size: 28rpx;
  font-weight: 900;
}

.location-main,
.track-main {
  flex: 1;
  min-width: 0;
}

.location-top,
.track-head {
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.location-top {
  justify-content: space-between;
}

.location-top .employee-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.employee-name {
  font-size: 27rpx;
  color: var(--text-title);
  font-weight: 900;
  min-width: 0;
}

.badge-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-shrink: 0;
}

.mode-badge,
.point-count,
.fresh-badge {
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  font-size: 21rpx;
  font-weight: 800;
}

.mode-badge.normal {
  color: #2563EB;
  background: rgba(37, 99, 235, 0.12);
}

.mode-badge.field {
  color: #D97706;
  background: rgba(245, 158, 11, 0.14);
}

.fresh-badge.fresh {
  color: #0F766E;
  background: rgba(15, 118, 110, 0.12);
}

.fresh-badge.stale {
  color: #B45309;
  background: rgba(217, 119, 6, 0.14);
}

.location-address,
.track-address {
  display: block;
  margin-top: 9rpx;
  font-size: 24rpx;
  line-height: 1.35;
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.location-meta,
.track-time {
  display: flex;
  gap: 18rpx;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-muted);
}

.location-meta {
  flex-wrap: wrap;
}

.accuracy-good {
  color: #0F766E;
}

.accuracy-warn {
  color: #B45309;
}

.accuracy-risk {
  color: #BE123C;
}

.accuracy-muted {
  color: var(--text-muted);
}

.filter-card {
  margin-bottom: 22rpx;
  overflow: hidden;
}

.filter-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
}

.filter-item {
  min-height: 82rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--border-light);
}

.filter-grid .filter-item {
  min-height: 98rpx;
  border-bottom: none;
}

.filter-grid picker:first-child .filter-item,
.filter-grid > .filter-item:first-child {
  border-right: 1px solid var(--border-light);
}

.filter-card picker:last-child .filter-item {
  border-bottom: none;
}

.filter-label {
  font-size: 25rpx;
  color: var(--text-muted);
  font-weight: 700;
}

.filter-value {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: var(--text-title);
  font-weight: 900;
  max-width: 240rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats-card {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  margin-bottom: 18rpx;
  overflow: hidden;
}

.stat-item {
  padding: 24rpx 12rpx;
  text-align: center;
  border-right: 1px solid var(--border-light);
}

.stat-item:last-child {
  border-right: none;
}

.stat-value {
  display: block;
  font-size: 32rpx;
  line-height: 1.2;
  color: var(--text-title);
  font-weight: 900;
}

.stat-label {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-muted);
  font-weight: 700;
}

.track-card {
  flex-direction: column;
  align-items: stretch;
}

.track-head {
  width: 100%;
}

.point-count {
  color: #0F766E;
  background: rgba(20, 184, 166, 0.12);
}

.track-highlight {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-bottom: 18rpx;
  padding: 22rpx;
  border-radius: 20rpx;
  border: 1px solid rgba(37, 99, 235, 0.18);
  background: linear-gradient(135deg, rgba(37, 99, 235, 0.1), rgba(15, 118, 110, 0.1));
}

.highlight-label {
  display: block;
  font-size: 21rpx;
  color: var(--text-muted);
  font-weight: 800;
}

.highlight-title {
  display: block;
  margin-top: 6rpx;
  font-size: 29rpx;
  color: var(--text-title);
  font-weight: 900;
}

.highlight-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6rpx;
  color: #0F766E;
  font-size: 23rpx;
  font-weight: 900;
  white-space: nowrap;
}

.track-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12rpx;
  width: 100%;
}

.track-metric-value {
  display: block;
  font-size: 25rpx;
  color: var(--text-title);
  font-weight: 900;
  text-align: center;
}

.track-metric-label {
  display: block;
  margin-top: 6rpx;
  font-size: 20rpx;
  color: var(--text-muted);
  font-weight: 700;
  text-align: center;
}

.track-progress {
  height: 10rpx;
  border-radius: 999rpx;
  overflow: hidden;
  background: var(--bg-inset);
}

.track-progress-bar {
  height: 100%;
  border-radius: 999rpx;
  background: #2563EB;
}

.track-progress-bar.field {
  background: #F59E0B;
}

.track-progress-bar.normal {
  background: #0F766E;
}

.dark-mode {
  .nav-bar {
    background: rgba(15, 23, 42, 0.86);
    border-bottom-color: rgba(255, 255, 255, 0.08);
  }

  .metric-tile,
  .quick-filter,
  .track-highlight {
    background: rgba(15, 23, 42, 0.56);
    border-color: rgba(255, 255, 255, 0.08);
  }

  .quick-filter.active {
    background: rgba(37, 99, 235, 0.22);
    border-color: rgba(96, 165, 250, 0.42);
  }

  .map-legend {
    background: rgba(15, 23, 42, 0.86);
  }

  .legend-row {
    color: #E2E8F0;
  }
}
</style>
