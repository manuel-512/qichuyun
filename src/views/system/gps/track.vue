<template>
  <div class="app-container gps-track-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-left">
        <div class="page-icon">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="22 12 18 12 15 21 9 3 6 12 2 12" />
          </svg>
        </div>
        <div>
          <h3 class="page-title">轨迹回放</h3>
          <p class="page-subtitle">查看员工历史移动轨迹与回放（隐私保护：仅追踪上班-11:30、13:30-下班时段）</p>
        </div>
      </div>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="selectedEmployee" placeholder="选择员工" filterable clearable class="toolbar-select">
          <el-option v-for="emp in employeeList" :key="emp.userId" :label="emp.nickName" :value="emp.userId">
            <span>{{ emp.nickName }}</span>
            <span style="color:#a1a1aa;font-size:12px;margin-left:8px">{{ emp.dept?.deptName }}</span>
          </el-option>
        </el-select>
        <el-date-picker v-model="selectedDate" type="date" placeholder="选择日期"
          value-format="YYYY-MM-DD" class="toolbar-date" />
        <button class="search-btn" @click="loadTrack" :disabled="loading || !selectedDate">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8" /><line x1="21" y1="21" x2="16.65" y2="16.65" />
          </svg>
          <span>查询轨迹</span>
        </button>
        <button class="clear-btn" @click="clearTrack" :disabled="trackPoints.length === 0">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="3 6 5 6 21 6" /><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
          </svg>
          <span>清除</span>
        </button>
        <button class="export-btn" @click="handleExport" :disabled="!selectedDate || exporting">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
            <polyline points="7 10 12 15 17 10" />
            <line x1="12" y1="15" x2="12" y2="3" />
          </svg>
          <span>{{ exporting ? '导出中...' : '导出轨迹' }}</span>
        </button>
      </div>
    </div>

    <!-- 主体区域：地图 + 侧边栏 -->
    <div class="main-layout">
      <!-- 地图区域 -->
      <div class="map-section">
        <div class="map-wrapper">
          <div id="trackMap" class="map-container"></div>
          <!-- 地图浮层图例 -->
          <div class="map-legend">
            <div class="legend-row"><span class="legend-dot start"></span>起点</div>
            <div class="legend-row"><span class="legend-dot end"></span>终点</div>
            <div class="legend-row"><span class="legend-line normal"></span>正常</div>
            <div class="legend-row"><span class="legend-line field"></span>外勤</div>
          </div>
        </div>
        <!-- 回放控制条 -->
        <div class="playback-bar" v-if="trackPoints.length > 0">
          <button class="play-btn" @click="togglePlayback">
            <svg v-if="!isPlaying" viewBox="0 0 24 24" width="18" height="18" fill="currentColor" stroke="none">
              <polygon points="5 3 19 12 5 21 5 3" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="currentColor" stroke="none">
              <rect x="6" y="4" width="4" height="16" rx="1" /><rect x="14" y="4" width="4" height="16" rx="1" />
            </svg>
          </button>
          <div class="playback-track">
            <el-slider v-model="playbackIndex" :max="trackPoints.length - 1" :format-tooltip="formatSlider"
              @change="onSliderChange" />
          </div>
          <div class="speed-selector">
            <button v-for="s in [0.5, 1, 2, 4]" :key="s"
              :class="['speed-btn', { active: playbackSpeed === s }]"
              @click="playbackSpeed = s">
              {{ s }}x
            </button>
          </div>
        </div>
      </div>

      <!-- 右侧统计面板 -->
      <div class="side-panel">
        <div class="stat-card">
          <div class="stat-card-header">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="20" x2="18" y2="10" /><line x1="12" y1="20" x2="12" y2="4" /><line x1="6" y1="20" x2="6" y2="14" />
            </svg>
            <span>轨迹统计</span>
          </div>
          <div class="stat-grid">
            <div class="stat-item highlight">
              <span class="stat-num">{{ trackPoints.length }}</span>
              <span class="stat-label">轨迹点数</span>
            </div>
            <div class="stat-item highlight">
              <span class="stat-num">{{ stats.distance || '--' }}</span>
              <span class="stat-label">移动距离</span>
            </div>
          </div>
          <div class="stat-list">
            <div class="stat-row">
              <span class="stat-row-label">开始时间</span>
              <span class="stat-row-value">{{ stats.startTime || '--' }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-row-label">结束时间</span>
              <span class="stat-row-value">{{ stats.endTime || '--' }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-row-label">持续时长</span>
              <span class="stat-row-value">{{ stats.duration || '--' }}</span>
            </div>
            <div class="stat-row">
              <span class="stat-row-label">平均速度</span>
              <span class="stat-row-value">{{ stats.avgSpeed || '--' }}</span>
            </div>
          </div>
        </div>

        <!-- 当前回放点信息 -->
        <div class="current-point-card" v-if="trackPoints.length > 0">
          <div class="stat-card-header">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="10" r="3" /><path d="M12 21.7C17.3 17 20 13 20 10a8 8 0 1 0-16 0c0 3 2.7 7 8 11.7z" />
            </svg>
            <span>当前位置</span>
          </div>
          <div class="current-info" v-if="trackPoints[playbackIndex]">
            <p class="current-address">{{ trackPoints[playbackIndex].address }}</p>
            <div class="current-meta">
              <span>精度 {{ trackPoints[playbackIndex].accuracy }}m</span>
              <span>速度 {{ trackPoints[playbackIndex].speed }}km/h</span>
            </div>
            <div class="current-time">{{ trackPoints[playbackIndex].recordTime }}</div>
          </div>
          <div v-else class="current-empty">暂无数据</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { getTrackList, getWorkTime, listGpsEmployees } from '@/api/system/gps'
import useUserStore from '@/store/modules/user'
import AMapLoader from '@amap/amap-jsapi-loader'
import { getXlsx } from '@/utils/lazy-loaders'

const AMAP_JS_KEY = import.meta.env.VITE_APP_AMAP_KEY || import.meta.env.VITE_APP_AMAP_WEB_KEY
const AMAP_REST_KEY = import.meta.env.VITE_APP_AMAP_WEB_KEY || import.meta.env.VITE_APP_AMAP_KEY
const EXPORT_CLUSTER_DISTANCE_METERS = 35

const route = useRoute()
const userStore = useUserStore()
const loading = ref(false)
const exporting = ref(false)
const selectedEmployee = ref(undefined)
const selectedDate = ref('')
const employeeList = ref([])
const trackPoints = ref([])
const workTimeConfig = ref({ workStart: '09:00' })

const isPlaying = ref(false)
const playbackIndex = ref(0)
const playbackSpeed = ref(1)

const stats = reactive({
  startTime: '', endTime: '', duration: '', distance: '', avgSpeed: ''
})

let map = null
let polylines = []
let startMarker = null
let endMarker = null
let movingMarker = null
let playTimer = null
let amapSecurityDevWarned = false

const exportAddressCache = new Map()

/* ---- 工具函数 ---- */
function fmtTime(d) {
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth()+1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function haversine(lat1, lng1, lat2, lng2) {
  const R = 6371000
  const dLat = (lat2 - lat1) * Math.PI / 180
  const dLng = (lng2 - lng1) * Math.PI / 180
  const a = Math.sin(dLat/2)**2 + Math.cos(lat1*Math.PI/180) * Math.cos(lat2*Math.PI/180) * Math.sin(dLng/2)**2
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a))
}

function formatSlider(val) {
  if (trackPoints.value[val]) return trackPoints.value[val].recordTime
  return ''
}

function normalizeAmapCity(city) {
  if (city == null || city === '') return ''
  return Array.isArray(city) ? (city[0] || '') : city
}

function normalizeAddressText(value) {
  return String(value || '')
    .trim()
    .replace(/[（）()]/g, '')
    .replace(/[·•]/g, '')
    .replace(/[\s,，。.、；;：:]/g, '')
}

function getTrackCoordinateKey(track) {
  const lng = Number(track?.gpsLng)
  const lat = Number(track?.gpsLat)
  if (!Number.isFinite(lng) || !Number.isFinite(lat)) return ''
  return `${lng.toFixed(4)},${lat.toFixed(4)}`
}

function sortTracksByTime(list = []) {
  return [...list].sort((a, b) => new Date(a.recordTime) - new Date(b.recordTime))
}

function formatAddressFromComponent(ac) {
  if (!ac) return ''

  const neighborhood = typeof ac.neighborhood === 'object' ? ac.neighborhood?.name : ac.neighborhood
  const building = typeof ac.building === 'object' ? ac.building?.name : ac.building
  const streetNumber = typeof ac.streetNumber === 'object'
    ? [ac.streetNumber?.street, ac.streetNumber?.number].filter(Boolean).join('')
    : ac.streetNumber

  return [
    ac.province,
    normalizeAmapCity(ac.city),
    ac.district,
    ac.township,
    neighborhood,
    streetNumber || ac.street,
    building
  ].filter(Boolean).join('')
}

function buildAddressMergeKey(address, addressComponent) {
  const structured = formatAddressFromComponent(addressComponent)
  const display = normalizeAddressText(address)
  const fallback = normalizeAddressText(structured)
  return display || fallback
}

function isResolvedAddressItem(item) {
  const key = String(item?.resolvedAddressKey || '')
  const address = String(item?.resolvedAddress || '').trim()
  return !!address && address !== '地址解析失败' && !key.startsWith('unresolved:')
}

function canReuseAddressByDistance(source, target, threshold = 120) {
  if (!source || !target) return false
  const sourceLat = Number(source.gpsLat)
  const sourceLng = Number(source.gpsLng)
  const targetLat = Number(target.gpsLat)
  const targetLng = Number(target.gpsLng)
  if (![sourceLat, sourceLng, targetLat, targetLng].every(Number.isFinite)) return false
  return haversine(sourceLat, sourceLng, targetLat, targetLng) <= threshold
}

function inheritResolvedAddresses(tracks, threshold = 120) {
  const list = tracks.map(item => ({ ...item }))
  const prevResolvedIndex = new Array(list.length).fill(-1)
  const nextResolvedIndex = new Array(list.length).fill(-1)

  let lastResolved = -1
  for (let i = 0; i < list.length; i++) {
    prevResolvedIndex[i] = lastResolved
    if (isResolvedAddressItem(list[i])) lastResolved = i
  }

  let nextResolved = -1
  for (let i = list.length - 1; i >= 0; i--) {
    nextResolvedIndex[i] = nextResolved
    if (isResolvedAddressItem(list[i])) nextResolved = i
  }

  for (let i = 0; i < list.length; i++) {
    if (isResolvedAddressItem(list[i])) continue

    const candidates = [prevResolvedIndex[i], nextResolvedIndex[i]]
      .filter(index => index >= 0)
      .map(index => ({
        index,
        distance: haversine(
          Number(list[i].gpsLat),
          Number(list[i].gpsLng),
          Number(list[index].gpsLat),
          Number(list[index].gpsLng)
        )
      }))
      .filter(item => Number.isFinite(item.distance) && item.distance <= threshold)
      .sort((a, b) => a.distance - b.distance)

    if (candidates.length === 0) continue

    const matched = list[candidates[0].index]
    list[i].resolvedAddress = matched.resolvedAddress
    list[i].resolvedAddressKey = matched.resolvedAddressKey
  }

  return list
}

function buildTrackClusters(tracks, threshold = 120) {
  const list = Array.isArray(tracks) ? tracks : []
  const clusters = []

  for (const item of list) {
    const lastCluster = clusters[clusters.length - 1]
    if (lastCluster) {
      const firstTrack = lastCluster.tracks[0]
      const centroidLat = lastCluster.tracks.reduce((sum, track) => sum + Number(track.gpsLat || 0), 0) / lastCluster.tracks.length
      const centroidLng = lastCluster.tracks.reduce((sum, track) => sum + Number(track.gpsLng || 0), 0) / lastCluster.tracks.length
      const distanceToFirst = haversine(
        Number(firstTrack.gpsLat),
        Number(firstTrack.gpsLng),
        Number(item.gpsLat),
        Number(item.gpsLng)
      )
      const distanceToCentroid = haversine(
        centroidLat,
        centroidLng,
        Number(item.gpsLat),
        Number(item.gpsLng)
      )

      if (
        Number.isFinite(distanceToFirst) &&
        Number.isFinite(distanceToCentroid) &&
        distanceToFirst <= threshold &&
        distanceToCentroid <= threshold
      ) {
        lastCluster.tracks.push(item)
        continue
      }
    }

    clusters.push({ tracks: [item] })
  }

  return clusters.map((cluster, index) => {
    const pointCount = cluster.tracks.length
    const centerLat = cluster.tracks.reduce((sum, item) => sum + Number(item.gpsLat || 0), 0) / pointCount
    const centerLng = cluster.tracks.reduce((sum, item) => sum + Number(item.gpsLng || 0), 0) / pointCount
    const representativeTrack = cluster.tracks.reduce((best, current) => {
      if (!best) return current
      const bestDistance = haversine(centerLat, centerLng, Number(best.gpsLat), Number(best.gpsLng))
      const currentDistance = haversine(centerLat, centerLng, Number(current.gpsLat), Number(current.gpsLng))
      return currentDistance < bestDistance ? current : best
    }, null)

    const addressCounter = new Map()
    for (const item of cluster.tracks) {
      const address = (item.address || '').trim()
      if (!address) continue
      const mergeKey = buildAddressMergeKey(address)
      const current = addressCounter.get(mergeKey) || { address, count: 0 }
      current.count += 1
      addressCounter.set(mergeKey, current)
    }

    const directAddress = [...addressCounter.entries()]
      .sort((a, b) => b[1].count - a[1].count)
      .map(([, value]) => value)[0]

    return {
      index,
      tracks: cluster.tracks,
      pointCount,
      startTime: cluster.tracks[0]?.recordTime || '',
      endTime: cluster.tracks[pointCount - 1]?.recordTime || '',
      representativeTrack,
      directAddress: directAddress?.address || '',
      directAddressKey: directAddress ? buildAddressMergeKey(directAddress.address) : '',
      centerLat,
      centerLng
    }
  })
}

async function resolveTrackClusterAddress(cluster, AMap) {
  if (cluster.directAddress) {
    return {
      ...cluster,
      resolvedAddress: cluster.directAddress,
      resolvedAddressKey: cluster.directAddressKey,
      resolved: true
    }
  }

  const coordinateKey = getTrackCoordinateKey(cluster.representativeTrack)
  if (!coordinateKey) {
    return { ...cluster, resolvedAddress: '', resolvedAddressKey: '', resolved: false }
  }

  if (!exportAddressCache.has(coordinateKey)) {
    const task = (async () => {
      const byRest = await fetchTrackAddressByRest(cluster.representativeTrack.gpsLng, cluster.representativeTrack.gpsLat)
      if (byRest) return byRest

      if (AMap) {
        const byJs = await geocodeTrackAddress(AMap, Number(cluster.representativeTrack.gpsLng), Number(cluster.representativeTrack.gpsLat))
        if (byJs) return byJs
      }

      return null
    })()
    exportAddressCache.set(coordinateKey, task)
  }

  const resolved = await exportAddressCache.get(coordinateKey)
  return {
    ...cluster,
    resolvedAddress: resolved?.displayAddress || '',
    resolvedAddressKey: resolved?.mergeKey || '',
    resolved: !!resolved?.displayAddress
  }
}

function buildRouteSegmentsFromClusters(clusters) {
  const segments = []

  for (const cluster of clusters) {
    if (!cluster?.resolved || !cluster.resolvedAddress || !cluster.resolvedAddressKey) continue

    const last = segments[segments.length - 1]
    if (last && last.addressKey === cluster.resolvedAddressKey) {
      last.endTime = cluster.endTime || last.endTime
      last.pointCount += cluster.pointCount
      last.clusterCount += 1
      continue
    }

    segments.push({
      address: cluster.resolvedAddress,
      addressKey: cluster.resolvedAddressKey,
      startTime: cluster.startTime,
      endTime: cluster.endTime,
      pointCount: cluster.pointCount,
      clusterCount: 1
    })
  }

  return segments
}

async function fetchTrackAddressByRest(lng, lat) {
  if (!AMAP_REST_KEY) return null

  const location = `${Number(lng).toFixed(6)},${Number(lat).toFixed(6)}`
  const url =
    `https://restapi.amap.com/v3/geocode/regeo?key=${encodeURIComponent(AMAP_REST_KEY)}` +
    `&location=${encodeURIComponent(location)}&extensions=all&radius=1000&roadlevel=0`

  try {
    const response = await fetch(url)
    const data = await response.json()
    if (data.status !== '1' || !data.regeocode) return null

    const addressComponent = data.regeocode.addressComponent || null
    const displayAddress = (data.regeocode.formatted_address || '').trim() || formatAddressFromComponent(addressComponent)
    if (!displayAddress) return null

    return {
      displayAddress,
      mergeKey: buildAddressMergeKey(displayAddress, addressComponent)
    }
  } catch (error) {
    console.warn('轨迹 REST 逆地理编码失败:', error)
    return null
  }
}

async function loadAmap(plugins = []) {
  const sec = import.meta.env.VITE_APP_AMAP_SECURITY_CODE
  if (sec) {
    window._AMapSecurityConfig = { securityJsCode: sec }
  } else if (import.meta.env.DEV && !amapSecurityDevWarned) {
    amapSecurityDevWarned = true
    console.warn('[GPS轨迹] 未配置 VITE_APP_AMAP_SECURITY_CODE，若地图灰底或逆地理编码异常，请补充该配置')
  }

  if (!AMAP_JS_KEY) {
    throw new Error('未配置 VITE_APP_AMAP_KEY，无法解析轨迹地址')
  }

  return AMapLoader.load({
    key: AMAP_JS_KEY,
    version: '2.0',
    plugins
  })
}

function geocodeTrackAddress(AMap, lng, lat) {
  return new Promise(resolve => {
    const geocoder = new AMap.Geocoder({ city: '全国' })
    geocoder.getAddress([lng, lat], (status, result) => {
      if (status !== 'complete' || !result?.regeocode) {
        resolve(null)
        return
      }

      const regeocode = result.regeocode
      let address = (regeocode.formattedAddress || '').trim()
      const addressComponent = regeocode.addressComponent || null
      if (!address) {
        address = formatAddressFromComponent(addressComponent)
      }

      if (!address) {
        resolve(null)
        return
      }

      resolve({
        displayAddress: address,
        mergeKey: buildAddressMergeKey(address, addressComponent)
      })
    })
  })
}

async function resolveTrackAddresses(tracks) {
  const list = Array.isArray(tracks) ? tracks : []
  const targets = []

  for (const item of list) {
    const directAddress = (item.address || '').trim()
    const coordinateKey = getTrackCoordinateKey(item)
    if (directAddress || !coordinateKey || exportAddressCache.has(coordinateKey)) continue
    targets.push({ coordinateKey, item })
  }

  if (targets.length > 0) {
    let AMap = null
    if (AMAP_JS_KEY) {
      try {
        AMap = await loadAmap(['AMap.Geocoder'])
      } catch (error) {
        console.error('加载轨迹地理编码失败:', error)
      }
    }

    let cursor = 0
    const workers = Array.from({ length: Math.min(5, targets.length) }, async () => {
      while (cursor < targets.length) {
        const current = targets[cursor++]
        const task = (async () => {
          const byRest = await fetchTrackAddressByRest(current.item.gpsLng, current.item.gpsLat)
          if (byRest) return byRest

          if (AMap) {
            const byJs = await geocodeTrackAddress(AMap, Number(current.item.gpsLng), Number(current.item.gpsLat))
            if (byJs) return byJs
          }

          return {
            displayAddress: '地址解析失败',
            mergeKey: `unresolved:${current.coordinateKey}`
          }
        })()
        exportAddressCache.set(current.coordinateKey, task)
        await task
      }
    })
    await Promise.all(workers)
  }

  return Promise.all(list.map(async item => {
    const directAddress = (item.address || '').trim()
    if (directAddress) {
      return {
        ...item,
        resolvedAddress: directAddress,
        resolvedAddressKey: buildAddressMergeKey(directAddress)
      }
    }

    const coordinateKey = getTrackCoordinateKey(item)
    const cachedAddress = coordinateKey && exportAddressCache.has(coordinateKey)
      ? await exportAddressCache.get(coordinateKey)
      : null

    return {
      ...item,
      resolvedAddress: cachedAddress?.displayAddress || '地址解析失败',
      resolvedAddressKey: cachedAddress?.mergeKey || `unresolved:${coordinateKey || Math.random()}`
    }
  }))
}

function buildRouteSegments(tracks) {
  const segments = []

  for (const item of tracks) {
    const address = (item.resolvedAddress || item.address || '').trim()
    const addressKey = item.resolvedAddressKey || buildAddressMergeKey(address)
    if (!address) continue

    const unresolved = !isResolvedAddressItem(item)

    const last = segments[segments.length - 1]
    if (last && last.addressKey === addressKey) {
      last.endTime = item.recordTime || last.endTime
      last.pointCount += 1
      last.lastGpsLat = item.gpsLat
      last.lastGpsLng = item.gpsLng
      continue
    }

    if (
      last &&
      unresolved &&
      last.unresolved &&
      canReuseAddressByDistance(
        { gpsLat: last.lastGpsLat, gpsLng: last.lastGpsLng },
        item,
        120
      )
    ) {
      last.endTime = item.recordTime || last.endTime
      last.pointCount += 1
      last.lastGpsLat = item.gpsLat
      last.lastGpsLng = item.gpsLng
      continue
    }

    segments.push({
      address,
      addressKey,
      unresolved,
      startTime: item.recordTime || '',
      endTime: item.recordTime || '',
      pointCount: 1,
      lastGpsLat: item.gpsLat,
      lastGpsLng: item.gpsLng
    })
  }

  return segments
}

async function buildExportRow(tracks, meta = {}, index = 1) {
  const sortedTracks = sortTracksByTime(tracks)
  if (sortedTracks.length === 0) return null

  const trackClusters = buildTrackClusters(sortedTracks, EXPORT_CLUSTER_DISTANCE_METERS)
  let AMap = null
  if (trackClusters.some(item => !item.directAddress) && AMAP_JS_KEY) {
    try {
      AMap = await loadAmap(['AMap.Geocoder'])
    } catch (error) {
      console.error('加载轨迹地理编码失败:', error)
    }
  }

  const resolvedClusters = []
  for (const cluster of trackClusters) {
    resolvedClusters.push(await resolveTrackClusterAddress(cluster, AMap))
  }

  const routeSegments = buildRouteSegmentsFromClusters(resolvedClusters)
  const startTrack = sortedTracks[0]
  const endTrack = sortedTracks[sortedTracks.length - 1]
  const normalCount = sortedTracks.filter(item => Number(item.trackMode) === 1).length
  const fieldCount = sortedTracks.filter(item => Number(item.trackMode) === 2).length

  return {
    '序号': index,
    '员工姓名': meta.employeeName || startTrack.employeeName || '未知员工',
    '部门': meta.deptName || startTrack.deptName || '',
    '日期': selectedDate.value,
    '开始时间': startTrack.recordTime || '',
    '结束时间': endTrack.recordTime || '',
    '位置轨迹': routeSegments.map(item => item.address).join(' -> '),
    '地址节点数': routeSegments.length,
    '轨迹点数': sortedTracks.length,
    '正常点数': normalCount,
    '外勤点数': fieldCount
  }
}

/* ---- 数据加载 ---- */
function loadEmployeeList() {
  listGpsEmployees({ pageNum: 1, pageSize: 200 })
    .then(res => {
      employeeList.value = res.rows || []
    })
    .catch(() => {
      employeeList.value = []
      if (!canViewAllGps() && userStore.id) {
        employeeList.value = [{
          userId: userStore.id,
          nickName: userStore.nickName || userStore.name || '本人',
          dept: { deptName: '' }
        }]
        if (!selectedEmployee.value) {
          selectedEmployee.value = userStore.id
        }
      }
    })
}

function canViewAllGps() {
  const roles = userStore.roles || []
  return roles.includes('admin') ||
    roles.includes('general_manager') ||
    roles.includes('admin_manager') ||
    Number(userStore.deptId) === 101
}

function loadWorkTimeConfig() {
  getWorkTime().then(res => {
    if (res.data) {
      workTimeConfig.value = res.data
    }
  })
}

function loadTrack() {
  if (!selectedDate.value) return

  // 只在上班前限制查看今天的数据，下班后可以查看
  const today = new Date().toISOString().slice(0, 10)
  const isToday = selectedDate.value === today
  const isBeforeWork = checkBeforeWorkStart()

  if (isToday && isBeforeWork) {
    trackPoints.value = []
    calcStats()
    drawTrack()
    return
  }

  loading.value = true
  stopPlayback()

  // 如果选择了员工，只加载该员工的轨迹
  if (selectedEmployee.value) {
    getTrackList({
      employeeId: selectedEmployee.value,
      beginRecordTime: selectedDate.value + ' 00:00:00',
      endRecordTime: selectedDate.value + ' 23:59:59'
    }).then(res => {
      trackPoints.value = res.rows || []
    }).catch(err => {
      console.error('加载轨迹失败:', err)
      trackPoints.value = []
    }).finally(() => {
      loading.value = false
      calcStats()
      drawTrack()
    })
  } else {
    // 没选择员工，加载所有员工的轨迹
    const promises = employeeList.value.map(emp =>
      getTrackList({
        employeeId: emp.userId,
        beginRecordTime: selectedDate.value + ' 00:00:00',
        endRecordTime: selectedDate.value + ' 23:59:59'
      }).then(res => {
        const rows = res.rows || []
        return rows.map(r => ({ ...r, employeeName: emp.nickName, employeeId: emp.userId }))
      }).catch(() => [])
    )

    Promise.all(promises).then(results => {
      trackPoints.value = results.flat()
      loading.value = false
      calcStats()
      drawTrack()
    })
  }
}

function checkBeforeWorkStart() {
  const now = new Date()
  const hour = now.getHours()
  const minute = now.getMinutes()
  const time = hour * 60 + minute
  const [startH, startM] = workTimeConfig.value.workStart.split(':').map(Number)
  const workStart = startH * 60 + startM
  return time < workStart
}

function checkWorkingTime() {
  const now = new Date()
  const hour = now.getHours()
  const minute = now.getMinutes()
  const time = hour * 60 + minute
  const morningStart = 8 * 60 + 30
  const morningEnd = 11 * 60 + 30
  const afternoonStart = 13 * 60 + 30
  const afternoonEnd = 18 * 60
  return (time >= morningStart && time <= morningEnd) || (time >= afternoonStart && time <= afternoonEnd)
}

function calcStats() {
  const pts = trackPoints.value
  if (pts.length === 0) {
    Object.assign(stats, { startTime:'', endTime:'', duration:'', distance:'', avgSpeed:'' })
    return
  }
  stats.startTime = pts[0].recordTime
  stats.endTime = pts[pts.length - 1].recordTime
  const ms = new Date(pts[pts.length-1].recordTime) - new Date(pts[0].recordTime)
  const mins = Math.round(ms / 60000)
  stats.duration = mins >= 60 ? `${Math.floor(mins/60)}小时${mins%60}分钟` : `${mins}分钟`
  let totalDist = 0
  for (let i = 1; i < pts.length; i++) {
    totalDist += haversine(pts[i-1].gpsLat, pts[i-1].gpsLng, pts[i].gpsLat, pts[i].gpsLng)
  }
  stats.distance = totalDist >= 1000 ? `${(totalDist/1000).toFixed(2)} km` : `${Math.round(totalDist)} m`
  const hours = ms / 3600000
  stats.avgSpeed = hours > 0 ? `${(totalDist/1000/hours).toFixed(1)} km/h` : '--'
}

/* ---- 地图初始化 ---- */
function initMap() {
  loadAmap(['AMap.Scale', 'AMap.ToolBar', 'AMap.Geocoder']).then(AMap => {
    map = new AMap.Map('trackMap', {
      center: [119.183397, 28.041428],
      zoom: 15,
      mapStyle: 'amap://styles/whitesmoke'
    })
    map.addControl(new AMap.Scale())
    map.addControl(new AMap.ToolBar({ position: 'RT' }))
    // 如果URL带了employeeId参数，自动加载
    if (route.query.employeeId) {
      selectedEmployee.value = Number(route.query.employeeId)
      selectedDate.value = new Date().toISOString().slice(0, 10)
      loadTrack()
    }
  }).catch(e => console.error('地图加载失败:', e))
}

/* ---- 绘制轨迹 ---- */
function drawTrack() {
  if (!map || !window.AMap) return
  const AMap = window.AMap
  clearMapObjects()
  const pts = trackPoints.value
  if (pts.length === 0) return

  // 如果选择了员工，绘制单个员工的轨迹（带起点终点和回放标记）
  if (selectedEmployee.value) {
    // 按 trackMode 分段绘制不同颜色
    let segStart = 0
    for (let i = 1; i <= pts.length; i++) {
      if (i === pts.length || pts[i].trackMode !== pts[segStart].trackMode) {
        const path = pts.slice(segStart, i).map(p => [p.gpsLng, p.gpsLat])
        const color = pts[segStart].trackMode === 2 ? '#f59e0b' : '#2563eb'
        const line = new AMap.Polyline({
          path, strokeColor: color, strokeWeight: 5, strokeOpacity: 0.85, lineJoin: 'round', lineCap: 'round',
          showDir: true, borderWeight: 1, borderColor: color === '#2563eb' ? '#1d4ed8' : '#d97706'
        })
        map.add(line)
        polylines.push(line)
        segStart = i
      }
    }

    // 起点标记
    startMarker = new AMap.Marker({
      position: [pts[0].gpsLng, pts[0].gpsLat],
      content: `<div style="width:28px;height:28px;background:#10b981;border-radius:50%;border:3px solid #fff;box-shadow:0 2px 10px rgba(16,185,129,0.4);display:flex;align-items:center;justify-content:center"><svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="#fff" stroke-width="3"><polyline points="20 6 9 17 4 12"/></svg></div>`,
      offset: new AMap.Pixel(-14, -14),
      label: { content: '<span style="background:#10b981;color:#fff;padding:3px 10px;border-radius:20px;font-size:11px;font-weight:500;box-shadow:0 2px 8px rgba(16,185,129,0.3)">起点</span>', direction: 'top', offset: new AMap.Pixel(0, -8) }
    })
    map.add(startMarker)

    // 终点标记
    endMarker = new AMap.Marker({
      position: [pts[pts.length-1].gpsLng, pts[pts.length-1].gpsLat],
      content: `<div style="width:28px;height:28px;background:#ef4444;border-radius:50%;border:3px solid #fff;box-shadow:0 2px 10px rgba(239,68,68,0.4);display:flex;align-items:center;justify-content:center"><svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="#fff" stroke-width="3"><rect x="6" y="6" width="12" height="12" rx="1"/></svg></div>`,
      offset: new AMap.Pixel(-14, -14),
      label: { content: '<span style="background:#ef4444;color:#fff;padding:3px 10px;border-radius:20px;font-size:11px;font-weight:500;box-shadow:0 2px 8px rgba(239,68,68,0.3)">终点</span>', direction: 'top', offset: new AMap.Pixel(0, -8) }
    })
    map.add(endMarker)

    // 移动标记（回放用）
    movingMarker = new AMap.Marker({
      position: [pts[0].gpsLng, pts[0].gpsLat],
      content: `<div style="width:36px;height:36px;background:#2563eb;border-radius:50%;border:3px solid #fff;box-shadow:0 0 0 4px rgba(37,99,235,0.2),0 2px 12px rgba(37,99,235,0.4);display:flex;align-items:center;justify-content:center"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#fff" stroke-width="2.5"><circle cx="12" cy="10" r="3"/><path d="M12 21.7C17.3 17 20 13 20 10a8 8 0 1 0-16 0c0 3 2.7 7 8 11.7z"/></svg></div>`,
      offset: new AMap.Pixel(-18, -18)
    })
    map.add(movingMarker)

    map.setFitView([...polylines, startMarker, endMarker], false, [60,60,60,60])
    playbackIndex.value = 0
  } else {
    // 没选择员工，绘制所有员工的轨迹
    const empGroups = {}
    pts.forEach(pt => {
      if (!empGroups[pt.employeeId]) empGroups[pt.employeeId] = []
      empGroups[pt.employeeId].push(pt)
    })

    const colors = ['#2563eb', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899', '#06b6d4', '#84cc16']
    let colorIdx = 0
    const allMarkers = []

    Object.values(empGroups).forEach(empPts => {
      if (empPts.length === 0) return
      empPts.sort((a, b) => new Date(a.recordTime) - new Date(b.recordTime))

      const color = colors[colorIdx % colors.length]
      colorIdx++

      // 按 trackMode 分段绘制
      let segStart = 0
      for (let i = 1; i <= empPts.length; i++) {
        if (i === empPts.length || empPts[i].trackMode !== empPts[segStart].trackMode) {
          const path = empPts.slice(segStart, i).map(p => [p.gpsLng, p.gpsLat])
          const segColor = empPts[segStart].trackMode === 2 ? '#f59e0b' : color
          const line = new AMap.Polyline({
            path, strokeColor: segColor, strokeWeight: 4, strokeOpacity: 0.7, lineJoin: 'round', lineCap: 'round'
          })
          map.add(line)
          polylines.push(line)
          segStart = i
        }
      }

      // 在起点添加员工姓名标记
      const startPt = empPts[0]
      const marker = new AMap.Marker({
        position: [startPt.gpsLng, startPt.gpsLat],
        content: `<div style="width:32px;height:32px;background:${color};border-radius:50%;border:3px solid #fff;box-shadow:0 2px 12px ${color}50;display:flex;align-items:center;justify-content:center"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#fff" stroke-width="2.5"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg></div>`,
        offset: new AMap.Pixel(-16, -16),
        label: { content: `<span style="background:${color};color:#fff;padding:3px 10px;border-radius:20px;font-size:11px;font-weight:500;box-shadow:0 2px 8px ${color}40;white-space:nowrap">${startPt.employeeName}</span>`, direction: 'top', offset: new AMap.Pixel(0, -8) }
      })
      map.add(marker)
      allMarkers.push(marker)
    })

    if (polylines.length > 0) map.setFitView([...polylines, ...allMarkers], false, [60,60,60,60])
  }
}

/* ---- 回放控制 ---- */
function togglePlayback() {
  isPlaying.value ? stopPlayback() : startPlayback()
}

function startPlayback() {
  if (trackPoints.value.length === 0) return
  if (playbackIndex.value >= trackPoints.value.length - 1) playbackIndex.value = 0
  isPlaying.value = true
  playTimer = setInterval(() => {
    if (playbackIndex.value >= trackPoints.value.length - 1) {
      stopPlayback()
      return
    }
    playbackIndex.value++
    moveMarkerTo(playbackIndex.value)
  }, 1000 / playbackSpeed.value)
}

function stopPlayback() {
  isPlaying.value = false
  if (playTimer) { clearInterval(playTimer); playTimer = null }
}

function onSliderChange(val) {
  moveMarkerTo(val)
}

function moveMarkerTo(idx) {
  if (!movingMarker || !trackPoints.value[idx]) return
  const pt = trackPoints.value[idx]
  movingMarker.setPosition([pt.gpsLng, pt.gpsLat])
  map.setCenter([pt.gpsLng, pt.gpsLat])
}

/* ---- 清除 ---- */
function clearMapObjects() {
  polylines.forEach(l => map.remove(l)); polylines = []
  if (startMarker) { map.remove(startMarker); startMarker = null }
  if (endMarker) { map.remove(endMarker); endMarker = null }
  if (movingMarker) { map.remove(movingMarker); movingMarker = null }
}

function clearTrack() {
  stopPlayback()
  trackPoints.value = []
  playbackIndex.value = 0
  Object.assign(stats, { startTime:'', endTime:'', duration:'', distance:'', avgSpeed:'' })
  if (map) clearMapObjects()
}

/* ---- 导出轨迹 ---- */
async function handleExport() {
  if (!selectedDate.value) return
  const XLSX = await getXlsx()

  exporting.value = true
  exportAddressCache.clear()

  try {
    let exportRows = []
    let filename = `所有员工_${selectedDate.value}_轨迹汇总.xlsx`

    if (selectedEmployee.value) {
      const employee = employeeList.value.find(item => item.userId === selectedEmployee.value)
      const empName = employee?.nickName || '未知员工'
      const res = await getTrackList({
        employeeId: selectedEmployee.value,
        beginRecordTime: selectedDate.value + ' 00:00:00',
        endRecordTime: selectedDate.value + ' 23:59:59'
      })
      const tracks = res.rows || []
      const row = await buildExportRow(tracks, {
        employeeName: empName,
        deptName: employee?.dept?.deptName || tracks[0]?.deptName || ''
      }, 1)
      exportRows = row ? [row] : []
      filename = `${empName}_${selectedDate.value}_轨迹汇总.xlsx`
    } else {
      const employeeTracks = await Promise.all(employeeList.value.map(async emp => {
        const res = await getTrackList({
          employeeId: emp.userId,
          beginRecordTime: selectedDate.value + ' 00:00:00',
          endRecordTime: selectedDate.value + ' 23:59:59'
        }).catch(() => ({ rows: [] }))
        const tracks = (res.rows || []).map(item => ({
          ...item,
          employeeName: item.employeeName || emp.nickName,
          deptName: item.deptName || emp.dept?.deptName || ''
        }))
        return {
          employeeName: emp.nickName,
          deptName: emp.dept?.deptName || tracks[0]?.deptName || '',
          tracks
        }
      }))

      const validGroups = employeeTracks.filter(item => item.tracks.length > 0)
      for (let i = 0; i < validGroups.length; i++) {
        const row = await buildExportRow(validGroups[i].tracks, validGroups[i], i + 1)
        if (row) exportRows.push(row)
      }
    }

    if (exportRows.length === 0) return

    const wb = XLSX.utils.book_new()
    const ws = XLSX.utils.json_to_sheet(exportRows)
    ws['!cols'] = [
      { wch: 6 }, { wch: 12 }, { wch: 14 }, { wch: 12 }, { wch: 20 },
      { wch: 20 }, { wch: 80 }, { wch: 10 }, { wch: 10 }, { wch: 10 }, { wch: 10 }
    ]
    XLSX.utils.book_append_sheet(wb, ws, 'GPS轨迹汇总')
    XLSX.writeFile(wb, filename)
  } catch (err) {
    console.error('导出失败:', err)
  } finally {
    exporting.value = false
  }
}

/* ---- 生命周期 ---- */
onMounted(() => {
  loadWorkTimeConfig()
  loadEmployeeList()
  nextTick(() => initMap())
})

onUnmounted(() => {
  stopPlayback()
  if (map) { map.destroy(); map = null }
})
</script>

<style lang="scss" scoped>
// ========== 页面容器 ==========
.gps-track-container {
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
  background: linear-gradient(135deg, #7c3aed, #8b5cf6);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  box-shadow: 0 4px 12px rgba(124, 58, 237, 0.2);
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

// ========== 工具栏 ==========
.toolbar {
  display: flex;
  align-items: center;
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

.toolbar-select {
  width: 180px;

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    height: 38px;
    box-shadow: none !important;
    border: 1px solid #e4e4e7;
    transition: border-color 0.2s;

    &:hover { border-color: #a1a1aa; }
    &.is-focus { border-color: #7c3aed; box-shadow: 0 0 0 3px rgba(124, 58, 237, 0.08) !important; }
  }
}

.toolbar-date {
  width: 160px;

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    height: 38px;
    box-shadow: none !important;
    border: 1px solid #e4e4e7;
    transition: border-color 0.2s;

    &:hover { border-color: #a1a1aa; }
    &.is-focus { border-color: #7c3aed; box-shadow: 0 0 0 3px rgba(124, 58, 237, 0.08) !important; }
  }
}

.search-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0 18px;
  height: 38px;
  border-radius: 10px;
  border: none;
  background: linear-gradient(135deg, #7c3aed, #8b5cf6);
  color: #fff;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(124, 58, 237, 0.25);
  transition: all 0.2s;

  &:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(124, 58, 237, 0.35); }
  &:disabled { opacity: 0.5; cursor: not-allowed; }
}

.clear-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 0 14px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid #e4e4e7;
  background: #fff;
  color: #71717a;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &:hover:not(:disabled) { border-color: #ef4444; color: #ef4444; background: #fef2f2; }
  &:disabled { opacity: 0.4; cursor: not-allowed; }
}

.export-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 0 14px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid #10b981;
  background: #ecfdf5;
  color: #059669;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &:hover:not(:disabled) { background: #059669; color: #fff; border-color: #059669; }
  &:disabled { opacity: 0.4; cursor: not-allowed; &:hover { background: #ecfdf5; color: #059669; } }
}

// ========== 主体布局 ==========
.main-layout {
  display: flex;
  gap: 16px;
}

.map-section {
  flex: 1;
  min-width: 0;
}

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
  height: calc(100vh - 300px);
  min-height: 450px;
}

// ========== 地图浮层图例 ==========
.map-legend {
  position: absolute;
  bottom: 16px;
  left: 16px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(8px);
  border-radius: 10px;
  padding: 10px 14px;
  display: flex;
  gap: 14px;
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

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.15);

  &.start { background: #10b981; }
  &.end { background: #ef4444; }
}

.legend-line {
  width: 20px;
  height: 4px;
  border-radius: 2px;

  &.normal { background: #2563eb; }
  &.field { background: #f59e0b; }
}

// ========== 回放控制条 ==========
.playback-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  background: #fafafa;
  border-top: 1px solid #f4f4f5;
  border-radius: 0 0 14px 14px;
}

.play-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #7c3aed, #8b5cf6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(124, 58, 237, 0.3);
  transition: all 0.2s;
  flex-shrink: 0;

  &:hover { transform: scale(1.08); box-shadow: 0 4px 12px rgba(124, 58, 237, 0.4); }
  &:active { transform: scale(0.95); }
}

.playback-track {
  flex: 1;
  min-width: 0;

  :deep(.el-slider__runway) {
    height: 6px;
    border-radius: 3px;
    background: #e4e4e7;
  }

  :deep(.el-slider__bar) {
    height: 6px;
    border-radius: 3px;
    background: linear-gradient(90deg, #7c3aed, #a78bfa);
  }

  :deep(.el-slider__button) {
    width: 16px;
    height: 16px;
    border: 3px solid #7c3aed;
    box-shadow: 0 2px 6px rgba(124, 58, 237, 0.3);
  }
}

.speed-selector {
  display: flex;
  background: #f4f4f5;
  border-radius: 8px;
  padding: 2px;
  gap: 1px;
  flex-shrink: 0;
}

.speed-btn {
  padding: 4px 10px;
  border-radius: 6px;
  border: none;
  background: transparent;
  color: #71717a;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;

  &.active {
    background: #fff;
    color: #7c3aed;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
  }

  &:hover:not(.active) { color: #3f3f46; }
}

// ========== 右侧面板 ==========
.side-panel {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.stat-card {
  background: #fff;
  border-radius: 14px;
  border: 1px solid #e4e4e7;
  padding: 18px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}

.stat-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #18181b;
  margin-bottom: 16px;
  color: #71717a;

  span { color: #18181b; }
}

.stat-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 16px;
}

.stat-item.highlight {
  background: #fafafa;
  border-radius: 10px;
  padding: 14px 12px;
  text-align: center;
}

.stat-num {
  display: block;
  font-size: 22px;
  font-weight: 700;
  color: #18181b;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
}

.stat-label {
  display: block;
  font-size: 11px;
  color: #a1a1aa;
  margin-top: 4px;
  font-weight: 500;
}

// ========== 统计列表 ==========
.stat-list {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid #f4f4f5;

  &:last-child { border-bottom: none; }
}

.stat-row-label {
  font-size: 13px;
  color: #a1a1aa;
}

.stat-row-value {
  font-size: 13px;
  font-weight: 500;
  color: #3f3f46;
  font-variant-numeric: tabular-nums;
}

// ========== 当前位置卡片 ==========
.current-point-card {
  background: #fff;
  border-radius: 14px;
  border: 1px solid #e4e4e7;
  padding: 18px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}

.current-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.current-address {
  font-size: 13px;
  color: #3f3f46;
  line-height: 1.5;
  margin: 0;
}

.current-meta {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #71717a;
}

.current-time {
  font-size: 12px;
  color: #a1a1aa;
  font-variant-numeric: tabular-nums;
}

.current-empty {
  font-size: 13px;
  color: #d4d4d8;
  text-align: center;
  padding: 12px 0;
}

// ========== 响应式适配 ==========
@media (max-width: 768px) {
  .gps-track-container { padding: 12px; }

  .page-header { margin-bottom: 14px; }
  .page-icon { width: 36px; height: 36px; border-radius: 10px; }
  .page-title { font-size: 17px; }
  .page-subtitle { font-size: 12px; }

  .toolbar {
    padding: 12px;
    border-radius: 10px;
    margin-bottom: 12px;
  }

  .toolbar-left {
    flex-wrap: wrap;
    gap: 8px;
    width: 100%;
  }

  .toolbar-select,
  .toolbar-date { width: calc(50% - 4px); }

  .search-btn {
    flex: 1;
    justify-content: center;
    height: 36px;
    font-size: 12px;
    padding: 0 12px;
  }

  .clear-btn {
    height: 36px;
    font-size: 12px;
    padding: 0 10px;
  }

  .main-layout {
    flex-direction: column;
    gap: 12px;
  }

  .map-wrapper { border-radius: 10px; }

  .map-container {
    height: 45vh;
    min-height: 280px;
  }

  .map-legend {
    bottom: 10px;
    left: 10px;
    padding: 8px 10px;
    gap: 10px;
    font-size: 11px;
  }

  .playback-bar {
    gap: 10px;
    padding: 10px 12px;
    flex-wrap: wrap;
  }

  .play-btn {
    width: 36px;
    height: 36px;
  }

  .playback-track { flex: 1; min-width: 0; }

  .speed-selector {
    width: 100%;
    justify-content: center;
    margin-top: 2px;
  }

  .speed-btn { flex: 1; text-align: center; }

  .side-panel {
    width: 100%;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 10px;
  }

  .stat-card,
  .current-point-card {
    flex: 1;
    min-width: calc(50% - 5px);
    padding: 14px;
    border-radius: 10px;
  }

  .stat-card-header { margin-bottom: 12px; font-size: 13px; }
  .stat-num { font-size: 18px; }
  .stat-item.highlight { padding: 10px 8px; }
  .stat-row { padding: 8px 0; }
  .stat-row-label, .stat-row-value { font-size: 12px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .gps-track-container { padding: 16px; }

  .page-icon { width: 40px; height: 40px; }
  .page-title { font-size: 18px; }

  .toolbar-select { width: 160px; }
  .toolbar-date { width: 140px; }

  .side-panel { width: 240px; }

  .map-container {
    height: calc(100vh - 300px);
    min-height: 380px;
  }

  .stat-num { font-size: 20px; }
  .stat-card { padding: 14px; }
  .current-point-card { padding: 14px; }
}
</style>
