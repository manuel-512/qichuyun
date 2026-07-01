<template>
  <div class="app-container gps-realtime-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-left">
        <div class="page-icon">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="10" r="3" />
            <path d="M12 21.7C17.3 17 20 13 20 10a8 8 0 1 0-16 0c0 3 2.7 7 8 11.7z" />
          </svg>
        </div>
        <div>
          <h3 class="page-title">实时定位</h3>
          <p class="page-subtitle">查看员工当前GPS位置与状态（隐私保护：仅追踪上班-11:30、13:30-下班时段）</p>
        </div>
      </div>
      <div class="page-header-right">
        <div class="status-pill" :class="{ active: onlineCount > 0 }">
          <span class="status-dot"></span>
          <span>{{ onlineCount }} 人在线</span>
        </div>
        <div class="update-pill">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10" /><polyline points="12 6 12 12 16 14" />
          </svg>
          <span>{{ lastUpdateTime || '等待刷新' }}</span>
        </div>
      </div>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="queryParams.deptId" placeholder="全部部门" clearable class="dept-select"
          @change="handleQuery">
          <el-option v-for="dept in deptList" :key="dept.deptId" :label="dept.deptName" :value="dept.deptId" />
        </el-select>
        <button class="refresh-btn" @click="handleQuery" :disabled="loading">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" :class="{ spinning: loading }">
            <polyline points="23 4 23 10 17 10" /><polyline points="1 20 1 14 7 14" />
            <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15" />
          </svg>
          <span>刷新数据</span>
        </button>
      </div>
      <div class="toolbar-right">
        <div class="view-switcher">
          <button :class="['view-btn', { active: viewMode === 'map' }]" @click="viewMode = 'map'">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6" />
              <line x1="8" y1="2" x2="8" y2="18" /><line x1="16" y1="6" x2="16" y2="22" />
            </svg>
            <span>地图</span>
          </button>
          <button :class="['view-btn', { active: viewMode === 'list' }]" @click="viewMode = 'list'">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="8" y1="6" x2="21" y2="6" /><line x1="8" y1="12" x2="21" y2="12" /><line x1="8" y1="18" x2="21" y2="18" />
              <line x1="3" y1="6" x2="3.01" y2="6" /><line x1="3" y1="12" x2="3.01" y2="12" /><line x1="3" y1="18" x2="3.01" y2="18" />
            </svg>
            <span>列表</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 地图视图 -->
    <div v-show="viewMode === 'map'" class="map-wrapper">
      <div id="realtimeMap" class="map-container"></div>
      <!-- 地图图例浮层 -->
      <div class="map-legend">
        <div class="legend-row"><span class="legend-marker normal"></span>正常</div>
        <div class="legend-row"><span class="legend-marker field"></span>外勤</div>
      </div>
    </div>

    <!-- 非工作时间提示 -->
    <div v-if="!isWorkingTime && locationList.length === 0 && !loading" class="work-time-notice">
      <svg viewBox="0 0 24 24" width="48" height="48" fill="none" stroke="currentColor" stroke-width="2">
        <circle cx="12" cy="12" r="10" /><polyline points="12 6 12 12 16 14" />
      </svg>
      <h4>当前不在工作时间</h4>
      <p>实时定位功能仅在工作时间（08:30-11:30、13:30-18:00）开放</p>
      <p style="color:#a1a1aa;font-size:13px;margin-top:8px">您仍可使用导出功能查看当天的GPS数据</p>
    </div>

    <!-- 列表视图 -->
    <div v-show="viewMode === 'list'" class="list-wrapper">
      <el-table :data="locationList" style="width: 100%" v-loading="loading" class="modern-table">
        <el-table-column label="员工" width="140">
          <template #default="{ row }">
            <div class="emp-cell">
              <div class="emp-avatar">{{ row.employeeName?.charAt(0) }}</div>
              <span>{{ row.employeeName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="部门" prop="deptName" width="120" />
        <el-table-column label="当前位置" prop="address" show-overflow-tooltip />
        <el-table-column label="精度" width="100" align="center">
          <template #default="{ row }">
            <span :class="['accuracy-badge', row.accuracy <= 50 ? 'good' : row.accuracy <= 200 ? 'fair' : 'poor']">
              {{ row.accuracy }}m
            </span>
          </template>
        </el-table-column>
        <el-table-column label="速度" width="90" align="center">
          <template #default="{ row }">
            <span class="speed-text">{{ row.speed || 0 }} km/h</span>
          </template>
        </el-table-column>
        <el-table-column label="模式" width="90" align="center">
          <template #default="{ row }">
            <span :class="['mode-badge', row.trackMode === 1 ? 'normal' : 'field']">
              {{ row.trackMode === 1 ? '正常' : '外勤' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="170" align="center">
          <template #default="{ row }">
            <span class="time-text">{{ row.recordTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <button class="track-link" @click="goToTrack(row)">
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="22 12 18 12 15 21 9 3 6 12 2 12" />
              </svg>
              轨迹
            </button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { getRealtimeLocations, getWorkTime, listGpsDepts } from '@/api/system/gps'
import AMapLoader from '@amap/amap-jsapi-loader'

const router = useRouter()
const loading = ref(false)
const viewMode = ref('map')
const lastUpdateTime = ref('')
const onlineCount = ref(0)
const locationList = ref([])
const deptList = ref([])
const queryParams = ref({ deptId: undefined })
const isWorkingTime = ref(true)
const workTimeConfig = ref({ workStart: '09:00', workEnd: '17:30', morningEnd: '11:30', afternoonStart: '13:30' })

let map = null
let markers = []
let infoWindow = null
let refreshTimer = null

function fmtTime(d) {
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth()+1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

/* ---- 工作时间判断 ---- */
function loadWorkTimeConfig() {
  getWorkTime().then(res => {
    if (res.data) {
      workTimeConfig.value = res.data
    }
  })
}

function checkWorkingTime() {
  const now = new Date()
  const hour = now.getHours()
  const minute = now.getMinutes()
  const time = hour * 60 + minute

  const [startH, startM] = workTimeConfig.value.workStart.split(':').map(Number)
  const [endH, endM] = workTimeConfig.value.workEnd.split(':').map(Number)
  const [morningEndH, morningEndM] = workTimeConfig.value.morningEnd.split(':').map(Number)
  const [afternoonStartH, afternoonStartM] = workTimeConfig.value.afternoonStart.split(':').map(Number)

  const workStart = startH * 60 + startM
  const morningEnd = morningEndH * 60 + morningEndM
  const afternoonStart = afternoonStartH * 60 + afternoonStartM
  const workEnd = endH * 60 + endM

  isWorkingTime.value = (time >= workStart && time <= morningEnd) ||
                        (time >= afternoonStart && time <= workEnd)
}

/* ---- 数据加载 ---- */
function loadDeptList() {
  listGpsDepts()
    .then(res => { deptList.value = res.data || [] })
    .catch(() => { deptList.value = [] })
}

function loadLocations() {
  loading.value = true
  getRealtimeLocations(queryParams.value).then(res => {
    locationList.value = res.rows || []
  }).catch(err => {
    console.error('加载实时位置失败:', err)
    locationList.value = []
  }).finally(() => {
    if (queryParams.value.deptId) {
      locationList.value = locationList.value.filter(i => i.deptId === queryParams.value.deptId)
    }
    onlineCount.value = locationList.value.length
    lastUpdateTime.value = fmtTime(new Date())
    loading.value = false
    if (map) updateMapMarkers()
  })
}

function handleQuery() { loadLocations() }

function goToTrack(row) {
  router.push({ path: '/attendance/gps/track', query: { employeeId: row.employeeId } })
}

/* ---- 地图初始化 ---- */
function initMap() {
  AMapLoader.load({
    key: import.meta.env.VITE_APP_AMAP_KEY,
    version: '2.0',
    plugins: ['AMap.Scale', 'AMap.ToolBar', 'AMap.InfoWindow']
  }).then(AMap => {
    map = new AMap.Map('realtimeMap', {
      center: [119.183397, 28.041428],
      zoom: 15,
      mapStyle: 'amap://styles/whitesmoke'
    })
    map.addControl(new AMap.Scale())
    map.addControl(new AMap.ToolBar({ position: 'RT' }))
    infoWindow = new AMap.InfoWindow({ offset: new AMap.Pixel(0, -24), closeWhenClickMap: true })
    loadLocations()
  }).catch(e => {
    console.error('地图加载失败:', e)
    loadLocations()
  })
}

/* ---- 更新地图标记 ---- */
function updateMapMarkers() {
  if (!map || !window.AMap) return
  const AMap = window.AMap
  // 清除旧标记
  markers.forEach(m => map.remove(m))
  markers = []

  locationList.value.forEach(item => {
    const isField = item.trackMode === 2
    const color = isField ? '#f59e0b' : '#2563eb'
    const marker = new AMap.Marker({
      position: [item.gpsLng, item.gpsLat],
      label: {
        content: `<span style="background:${color};color:#fff;padding:3px 10px;border-radius:20px;font-size:11px;white-space:nowrap;font-weight:500;letter-spacing:0.02em;box-shadow:0 2px 8px ${color}40">${item.employeeName}</span>`,
        direction: 'top',
        offset: new AMap.Pixel(0, -8)
      },
      content: `<div style="width:32px;height:32px;background:${color};border-radius:50%;border:3px solid #fff;box-shadow:0 2px 12px ${color}50;display:flex;align-items:center;justify-content:center;position:relative"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#fff" stroke-width="2.5"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg></div>`
    })
    marker.on('click', () => {
      const modeColor = isField ? '#f59e0b' : '#10b981'
      const modeLabel = isField ? '外勤' : '正常'
      const accColor = item.accuracy <= 50 ? '#10b981' : item.accuracy <= 200 ? '#f59e0b' : '#ef4444'
      const content = `
        <div style="padding:16px 18px;min-width:240px;font-family:Inter,'PingFang SC','Microsoft YaHei',sans-serif">
          <div style="display:flex;align-items:center;gap:10px;margin-bottom:14px">
            <div style="width:36px;height:36px;background:${color};border-radius:10px;display:flex;align-items:center;justify-content:center;flex-shrink:0">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#fff" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
            </div>
            <div>
              <div style="font-weight:600;font-size:15px;color:#18181b;line-height:1.3">${item.employeeName}</div>
              <div style="font-size:12px;color:#71717a">${item.deptName}</div>
            </div>
            <span style="margin-left:auto;background:${modeColor}18;color:${modeColor};padding:2px 10px;border-radius:20px;font-size:11px;font-weight:500">${modeLabel}</span>
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;font-size:13px;color:#3f3f46">
            <div style="display:flex;align-items:flex-start;gap:8px">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="#a1a1aa" stroke-width="2" style="flex-shrink:0;margin-top:1px"><circle cx="12" cy="10" r="3"/><path d="M12 21.7C17.3 17 20 13 20 10a8 8 0 1 0-16 0c0 3 2.7 7 8 11.7z"/></svg>
              <span>${item.address}</span>
            </div>
            <div style="display:flex;gap:16px">
              <div style="display:flex;align-items:center;gap:6px">
                <span style="width:6px;height:6px;border-radius:50%;background:${accColor};display:inline-block"></span>
                精度 ${item.accuracy}m
              </div>
              <div>速度 ${item.speed}km/h</div>
            </div>
            <div style="color:#a1a1aa;font-size:12px">${item.recordTime}</div>
          </div>
        </div>`
      infoWindow.setContent(content)
      infoWindow.open(map, [item.gpsLng, item.gpsLat])
    })
    map.add(marker)
    markers.push(marker)
  })
  if (markers.length > 0) map.setFitView(markers, false, [50, 50, 50, 50])
}

/* ---- 生命周期 ---- */
onMounted(() => {
  loadWorkTimeConfig()
  checkWorkingTime()
  loadDeptList()
  nextTick(() => { initMap() })
  refreshTimer = setInterval(() => {
    checkWorkingTime()
    loadLocations()
  }, 30000)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  if (map) { map.destroy(); map = null }
})
</script>

<style lang="scss" scoped>
// ========== 页面容器 ==========
.gps-realtime-container {
  padding: 20px 24px;
  background: #f8fafc;
  min-height: 100%;
}

// ========== 页面头部 ==========
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.page-icon {
  width: 44px;
  height: 44px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.2);
}

.page-title {
  font-size: 20px;
  font-weight: 700;
  color: #18181b;
  margin: 0;
  letter-spacing: -0.01em;
}

.page-subtitle {
  font-size: 13px;
  color: #a1a1aa;
  margin: 2px 0 0;
}

.page-header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 14px;
  border-radius: 20px;
  background: #f4f4f5;
  font-size: 13px;
  font-weight: 500;
  color: #71717a;
  transition: all 0.3s;

  &.active {
    background: #ecfdf5;
    color: #059669;
  }
}

.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #d4d4d8;
  transition: background 0.3s;

  .status-pill.active & {
    background: #10b981;
    box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.2);
    animation: pulse-dot 2s ease-in-out infinite;
  }
}

@keyframes pulse-dot {
  0%, 100% { box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.2); }
  50% { box-shadow: 0 0 0 6px rgba(16, 185, 129, 0.08); }
}

.update-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 20px;
  background: #f4f4f5;
  font-size: 12px;
  color: #a1a1aa;
}

// ========== 工具栏 ==========
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 18px;
  background: #fff;
  border-radius: 14px;
  border: 1px solid #e4e4e7;
  margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dept-select {
  width: 180px;

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    height: 38px;
    box-shadow: none !important;
    border: 1px solid #e4e4e7;
    transition: border-color 0.2s;

    &:hover { border-color: #a1a1aa; }
    &.is-focus { border-color: #2563eb; box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.08) !important; }
  }
}

.refresh-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0 16px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid #e4e4e7;
  background: #fff;
  color: #3f3f46;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &:hover { border-color: #2563eb; color: #2563eb; background: #eff6ff; }
  &:disabled { opacity: 0.5; cursor: not-allowed; }
}

.spinning {
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

// ========== 视图切换 ==========
.view-switcher {
  display: flex;
  background: #f4f4f5;
  border-radius: 10px;
  padding: 3px;
  gap: 2px;
}

.view-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 8px;
  border: none;
  background: transparent;
  color: #71717a;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &.active {
    background: #fff;
    color: #18181b;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  }

  &:hover:not(.active) { color: #3f3f46; }
}

// ========== 地图区域 ==========
.map-wrapper {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #e4e4e7;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
  background: #fff;
}

.map-container {
  width: 100%;
  height: calc(100vh - 260px);
  min-height: 500px;
}

.map-legend {
  position: absolute;
  bottom: 16px;
  left: 16px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(8px);
  border-radius: 10px;
  padding: 10px 14px;
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #52525b;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(228, 228, 231, 0.6);
  z-index: 10;
}

.legend-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.legend-marker {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.15);

  &.normal { background: #2563eb; }
  &.field { background: #f59e0b; }
}

// ========== 非工作时间提示 ==========
.work-time-notice {
  background: #fff;
  border-radius: 14px;
  border: 1px solid #e4e4e7;
  padding: 48px 24px;
  text-align: center;
  margin-bottom: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);

  svg {
    color: #a1a1aa;
    margin-bottom: 16px;
  }

  h4 {
    font-size: 18px;
    font-weight: 600;
    color: #18181b;
    margin: 0 0 8px;
  }

  p {
    font-size: 14px;
    color: #71717a;
    margin: 4px 0;
  }
}

// ========== 列表区域 ==========
.list-wrapper {
  background: #fff;
  border-radius: 14px;
  border: 1px solid #e4e4e7;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}

.modern-table {
  :deep(th.el-table__cell) {
    background: #fafafa;
    font-weight: 600;
    font-size: 12px;
    color: #71717a;
    text-transform: uppercase;
    letter-spacing: 0.04em;
    border-bottom: 1px solid #f4f4f5;
  }

  :deep(td.el-table__cell) {
    border-bottom: 1px solid #f4f4f5;
    padding: 14px 0;
  }

  :deep(.el-table__row:hover > td.el-table__cell) {
    background: #fafbfc;
  }
}

.emp-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 500;
  color: #18181b;
}

.emp-avatar {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: linear-gradient(135deg, #dbeafe, #ede9fe);
  color: #4f46e5;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.accuracy-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;

  &.good { background: #ecfdf5; color: #059669; }
  &.fair { background: #fffbeb; color: #d97706; }
  &.poor { background: #fef2f2; color: #dc2626; }
}

.speed-text {
  font-size: 13px;
  color: #52525b;
  font-variant-numeric: tabular-nums;
}

.mode-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;

  &.normal { background: #eff6ff; color: #2563eb; }
  &.field { background: #fffbeb; color: #d97706; }
}

.time-text {
  font-size: 12px;
  color: #a1a1aa;
  font-variant-numeric: tabular-nums;
}

.track-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border-radius: 8px;
  border: none;
  background: #eff6ff;
  color: #2563eb;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    background: #2563eb;
    color: #fff;
  }
}

// ========== 响应式适配 ==========
@media (max-width: 768px) {
  .gps-realtime-container { padding: 12px; }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .page-header-right {
    width: 100%;
    justify-content: flex-start;
    gap: 8px;
  }

  .page-icon { width: 36px; height: 36px; border-radius: 10px; }
  .page-title { font-size: 17px; }
  .page-subtitle { font-size: 12px; }

  .status-pill, .update-pill {
    padding: 4px 10px;
    font-size: 12px;
  }

  .toolbar {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
    padding: 12px;
    border-radius: 10px;
  }

  .toolbar-left {
    flex-wrap: wrap;
    gap: 8px;
  }

  .dept-select { width: 100%; }

  .refresh-btn {
    flex: 1;
    justify-content: center;
    height: 36px;
    font-size: 12px;
  }

  .toolbar-right { width: 100%; }

  .view-switcher {
    width: 100%;
    .view-btn { flex: 1; justify-content: center; }
  }

  .map-wrapper { border-radius: 10px; }

  .map-container {
    height: 50vh;
    min-height: 300px;
  }

  .map-legend {
    bottom: 10px;
    left: 10px;
    padding: 8px 10px;
    gap: 10px;
    font-size: 11px;
  }

  .list-wrapper { border-radius: 10px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .gps-realtime-container { padding: 16px; }

  .page-icon { width: 40px; height: 40px; }
  .page-title { font-size: 18px; }

  .dept-select { width: 160px; }

  .map-container {
    height: calc(100vh - 280px);
    min-height: 400px;
  }
}
</style>
