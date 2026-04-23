<template>
  <div class="clock-container">
    <!-- 打卡主区域 -->
    <div class="clock-hero">
      <div class="clock-time-section">
        <div class="time-display">{{ currentTime }}</div>
        <div class="date-display">{{ currentDate }}</div>
      </div>
      <div class="clock-action-section">
        <div
          v-if="clockWindow.show"
          class="clock-btn-wrapper"
          @click="handleClock"
        >
          <button
            :class="['clock-btn', clockWindow.type === 'clockIn' ? 'btn-clockin' : 'btn-clockout']"
            :disabled="clockWindow.disabled || clockLoading"
          >
            <div class="btn-ripple"></div>
            <el-icon v-if="clockLoading" class="is-loading" :size="28"><Loading /></el-icon>
            <span v-else class="btn-text">{{ clockWindow.text }}</span>
          </button>
        </div>
        <div v-else class="clock-status-tip">
          <el-icon :size="18"><InfoFilled /></el-icon>
          <span>{{ clockWindow.text }}</span>
        </div>
      </div>
    </div>

    <el-row :gutter="16" class="clock-detail-row">
      <!-- 位置信息 -->
      <el-col :xs="24" :sm="12">
        <div class="detail-card clock-map-card">
          <div class="detail-header clock-map-header">
            <div class="header-left">
              <el-icon :size="18" color="#2563EB"><Location /></el-icon>
              <span>当前位置</span>
              <span class="header-hint">地图上蓝点为实时位置，点击标记查看详情</span>
            </div>
            <el-button size="small" :loading="locationLoading" @click="relocate">重新定位</el-button>
          </div>
          <div class="clock-map-wrap">
            <div
              id="clockLocationMap"
              class="clock-map-inner"
              v-loading="locationLoading"
              :element-loading-text="locationLoadingText"
            ></div>
          </div>
          <div v-if="locationError" class="clock-map-error">{{ locationError }}</div>
          <div v-if="locationInfo.gpsWarning" class="clock-map-error" style="background: #FEF3C7; color: #92400E; border: 1px solid #F59E0B;">
            ⚠️ {{ locationInfo.gpsWarning }}
          </div>
          <div v-if="showManualConfirm" class="clock-manual-confirm">
            <div class="confirm-warning">
              <el-icon :size="16"><WarningFilled /></el-icon>
              <span>定位距离公司{{ displayDistance || '—' }}，可能不准确</span>
            </div>
            <el-button type="primary" size="small" @click="confirmInOffice">
              📍 我确认在公司内
            </el-button>
          </div>
        </div>
      </el-col>

      <!-- 今日记录 -->
      <el-col :xs="24" :sm="12">
        <div class="detail-card">
          <div class="detail-header">
            <el-icon :size="18" color="#2563EB"><Clock /></el-icon>
            <span>今日打卡记录</span>
          </div>
          <div class="detail-body">
            <el-table :data="todayRecords" :show-header="true" size="small" class="modern-table">
              <el-table-column prop="clockType" label="类型" width="90">
                <template #default="scope">
                  <dict-tag :options="attendance_clock_type" :value="scope.row.clockType"/>
                </template>
              </el-table-column>
              <el-table-column prop="clockTime" label="时间" width="160" />
              <el-table-column prop="status" label="状态">
                <template #default="scope">
                  <dict-tag :options="attendance_record_status" :value="scope.row.status"/>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 月度考勤日历 -->
    <div class="calendar-card">
      <div class="calendar-header">
        <button class="cal-nav-btn" @click="changeMonth(-1)">
          <el-icon :size="16"><ArrowLeft /></el-icon>
        </button>
        <span class="calendar-title">{{ calendarTitle }}</span>
        <button class="cal-nav-btn" @click="changeMonth(1)" :disabled="isCurrentMonth">
          <el-icon :size="16"><ArrowRight /></el-icon>
        </button>
      </div>
      <div class="calendar-weekdays">
        <span v-for="d in weekdayLabels" :key="d" class="weekday-label">{{ d }}</span>
      </div>
      <div class="calendar-grid" v-loading="calendarLoading">
        <div
          v-for="(cell, idx) in calendarCells"
          :key="idx"
          :class="['cal-cell', { 'other-month': !cell.currentMonth, 'is-today': cell.isToday }]"
        >
          <span class="cell-day">{{ cell.day }}</span>
          <div v-if="cell.currentMonth && cell.records.length" class="cell-dots">
            <span
              v-for="(r, ri) in cell.records"
              :key="ri"
              :class="['dot', `dot-${r.status}`]"
              :title="(r.clockType === '1' || r.clockType === 1 ? '上班' : '下班') + '：' + statusLabel(r.status)"
            ></span>
          </div>
        </div>
      </div>
      <div class="calendar-legend">
        <span class="legend-item"><span class="dot dot-0"></span>正常</span>
        <span class="legend-item"><span class="dot dot-1"></span>迟到</span>
        <span class="legend-item"><span class="dot dot-2"></span>早退</span>
        <span class="legend-item"><span class="dot dot-3"></span>缺卡</span>
        <span class="legend-item"><span class="dot dot-4"></span>缺勤</span>
        <span class="legend-item"><span class="dot dot-5"></span>请假</span>
        <span class="legend-item"><span class="dot dot-6"></span>调休</span>
      </div>
    </div>

    <el-dialog
      v-model="fieldClockVisible"
      title="外勤打卡"
      width="420px"
      append-to-body
      class="field-clock-dialog"
      @closed="resetFieldForm"
    >
      <div class="field-clock-body">
        <div class="field-section">
          <div class="field-label">我的位置</div>
          <div class="field-value">{{ displayAddress }}</div>
          <div class="field-meta" v-if="displayDistance">距离 {{ displayDistance }}</div>
        </div>
        <div class="field-section">
          <div class="field-label">拍照</div>
          <image-upload v-model="fieldForm.scenePhoto" :limit="1" :is-show-tip="false" />
        </div>
        <div class="field-section">
          <div class="field-label">备注</div>
          <el-input
            v-model="fieldForm.reason"
            type="textarea"
            :maxlength="200"
            show-word-limit
            placeholder="填写说明文字"
          />
        </div>
      </div>
      <template #footer>
        <el-button @click="fieldClockVisible = false">取消</el-button>
        <el-button type="success" :loading="fieldClockLoading" @click="submitFieldClock">
          {{ currentTime }} 外勤打卡
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Clock">
import { ref, onMounted, onUnmounted, computed, getCurrentInstance, nextTick } from 'vue'
import { clock, myTodayRecords, myMonthRecords } from '@/api/system/record'
import { getActiveLocation } from '@/api/system/location'
import { getConfigForClock } from '@/api/system/attendanceConfig'
import { getCurrentUserLocation } from '@/api/system/userLocation'
import { Loading, InfoFilled, Location, Clock, ArrowLeft, ArrowRight, WarningFilled } from '@element-plus/icons-vue'
import AMapLoader from '@amap/amap-jsapi-loader'

const { proxy } = getCurrentInstance()
const { attendance_clock_type, attendance_record_status } = proxy.useDict('attendance_clock_type', 'attendance_record_status')

/**
 * 前端地图瓦片必须用「Web 端(JS API)」类型 Key（与 gps/track 一致）。
 * 若误用仅开通「Web 服务」的 Key 加载 JSAPI，会出现底图灰白、仅有网格与控件的现象。
 */
const AMAP_JS_KEY = import.meta.env.VITE_APP_AMAP_KEY || import.meta.env.VITE_APP_AMAP_WEB_KEY
/** REST geocode/regeo 须用「Web 服务」Key */
const AMAP_REST_KEY = import.meta.env.VITE_APP_AMAP_WEB_KEY || import.meta.env.VITE_APP_AMAP_KEY

let amapSecurityDevWarned = false

const currentTime = ref('')
const currentDate = ref('')
let timeInterval = null

const clockLoading = ref(false)
const attendanceConfig = ref({
  workStartTime: '',
  workEndTime: '',
  morningEndTime: '',
  afternoonStartTime: '',
  afternoonCheckinStart: '',
  afternoonCheckinEnd: ''
})

const locationInfo = ref({
  address: '',
  coordinates: '',
  distance: '',
  inRange: false,
  lat: null,
  lng: null,
  accuracy: null,
  locSource: '',
  gpsWarning: ''  // GPS偏移警告
})

const manualConfirmed = ref(false)
const fieldClockVisible = ref(false)
const fieldClockLoading = ref(false)
const fieldForm = ref({
  reason: '',
  scenePhoto: ''
})

const coordinateTextPattern = /^-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?$/

function isCoordinateText(value) {
  return coordinateTextPattern.test((value || '').trim())
}

function formatCoordinateText(value) {
  const text = (value || '').trim()
  return text ? `经纬度：${text}` : ''
}

const displayAddress = computed(() => {
  const addr = (locationInfo.value.address || '').trim()
  if (!addr) {
    if (locationLoading.value) return '定位中...'
    return formatCoordinateText(locationInfo.value.coordinates) || '未获取到位置'
  }
  return isCoordinateText(addr) ? formatCoordinateText(addr) : addr
})

const displayDistance = computed(() => {
  const dist = (locationInfo.value.distance || '').trim()
  return /米$/.test(dist) ? dist : ''
})

/** 公司围栏（地图圆圈 + 算距） */
const companySite = ref({
  gpsLat: null,
  gpsLng: null,
  checkRadius: 1000,
  shortName: '公司'
})

const locationLoading = ref(true)
const locationLoadingText = ref(
  '正在融合定位，请尽量靠近窗户或室外并允许定位权限…'
)
const locationError = ref('')

let clockMap = null
let clockAMap = null
let userMarker = null
let companyCircle = null
let companyMarker = null
let mapInfoWindow = null

function createPinHtml(color, size = 26, borderColor = '#FFFFFF') {
  const innerSize = Math.max(size - 10, 10)
  const tailSize = Math.max(Math.round(size * 0.36), 8)
  return `
    <div style="position:relative;width:${size}px;height:${size + tailSize}px;display:flex;align-items:flex-start;justify-content:center;">
      <div style="width:${size}px;height:${size}px;border-radius:50% 50% 50% 0;background:${color};transform:rotate(-45deg);border:3px solid ${borderColor};box-shadow:0 2px 8px rgba(0,0,0,.28);"></div>
      <div style="position:absolute;top:${Math.round((size - innerSize) / 2)}px;left:${Math.round((size - innerSize) / 2)}px;width:${innerSize}px;height:${innerSize}px;border-radius:50%;background:#FFFFFF;"></div>
    </div>
  `
}

function applyMarkerLabel(marker, text) {
  if (!marker || !text) return
  marker.setLabel({
    content: `<div style="padding:2px 8px;border-radius:12px;background:rgba(255,255,255,.96);border:1px solid rgba(37,99,235,.15);box-shadow:0 2px 6px rgba(0,0,0,.12);font-size:12px;color:#1F2937;white-space:nowrap;">${escapeHtml(text)}</div>`,
    direction: 'top',
    offset: new clockAMap.Pixel(0, -8)
  })
}

function escapeHtml(text) {
  if (text == null || text === '') return ''
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function destroyClockMap() {
  try {
    if (mapInfoWindow) {
      mapInfoWindow.close()
      mapInfoWindow = null
    }
    userMarker = null
    companyCircle = null
    companyMarker = null
    if (clockMap) {
      clockMap.destroy()
      clockMap = null
    }
  } catch (e) {
    console.warn('destroy map', e)
  }
  clockAMap = null
}

function sleep(ms) {
  return new Promise(res => setTimeout(res, ms))
}

/** 单次定位 Promise（高德 AMap.Geolocation） */
function geolocationOnce(geolocation) {
  return new Promise((resolve, reject) => {
    geolocation.getCurrentPosition((status, result) => {
      if (status === 'complete') resolve(result)
      else reject(result)
    })
  })
}

/**
 * 浏览器端提高可信度：短时间多次采样，取 accuracy 最优（参见高德 Geolocation / 浏览器定位特性）
 */
async function sampleBestPosition(geolocation, attempts = 3, gapMs = 800) {
  const samples = []
  for (let i = 0; i < attempts; i++) {
    try {
      const r = await geolocationOnce(geolocation)
      samples.push(r)
    } catch (_) {
      /* 单次失败继续 */
    }
    if (i < attempts - 1) {
      await sleep(gapMs)
    }
  }
  if (!samples.length) {
    throw new Error('定位失败')
  }
  samples.sort((a, b) => (a.accuracy || 999999) - (b.accuracy || 999999))
  return samples[0]
}

/**
 * 原生GPS定位：使用多次getCurrentPosition主动获取GPS点
 * 策略：并行多次调用，等待所有结果返回，取精度最好的点
 */
function nativeWatchCollect(durationMs = 8000, minGapMs = 600, targetAccuracy = 50) {
  return new Promise(resolve => {
    if (!navigator.geolocation) {
      resolve([])
      return
    }

    const MAX_ATTEMPTS = 5  // 最多尝试5次
    const TIMEOUT_PER_CALL = 5000  // 每次调用超时5秒
    const buf = []
    let completed = 0

    const checkDone = () => {
      completed++
      console.log('[GPS] 第', completed, '次完成，当前收集到', buf.length, '个点')
      if (completed >= MAX_ATTEMPTS || buf.length >= 3) {
        console.log('[GPS] 采样完成，返回', buf.length, '个点')
        resolve(buf)
      }
    }

    for (let i = 0; i < MAX_ATTEMPTS; i++) {
      const delay = i * 1500 // 每次间隔1.5秒
      setTimeout(() => {
        console.log('[GPS] 开始第', i + 1, '次定位请求')
        navigator.geolocation.getCurrentPosition(
          pos => {
            const accuracy = pos.coords.accuracy
            const lat = pos.coords.latitude
            const lng = pos.coords.longitude
            buf.push({ lat, lng, accuracy })
            console.log('[GPS] 第', i + 1, '次结果:', { lat: lat.toFixed(6), lng: lng.toFixed(6), accuracy })
            checkDone()
          },
          err => {
            console.warn('[GPS] 第', i + 1, '次失败:', err.message)
            checkDone()
          },
          { enableHighAccuracy: true, maximumAge: 0, timeout: TIMEOUT_PER_CALL }
        )
      }, delay)
    }

    // 总超时保护
    setTimeout(() => {
      console.log('[GPS] 总超时，返回', buf.length, '个点')
      resolve(buf)
    }, durationMs)
  })
}

/** WGS84 → GCJ-02（高德），与地图/围栏一致 */
function convertGpsBatchToGcj02(AMap, samples) {
  return new Promise(resolve => {
    if (!samples.length) {
      resolve([])
      return
    }
    const path = samples.map(s => [s.lng, s.lat])
    console.log('[CONVERT] 调用高德坐标转换，原始点:', path)
    AMap.convertFrom(path, 'gps', (status, result) => {
      console.log('[CONVERT] 转换结果:', status, result)
      if (status === 'complete' && result.info === 'ok' && result.locations && result.locations.length > 0) {
        const out = result.locations.map((loc, i) => {
          const lat = typeof loc.getLat === 'function' ? loc.getLat() : loc.lat
          const lng = typeof loc.getLng === 'function' ? loc.getLng() : loc.lng
          return {
            lat,
            lng,
            accuracy: samples[i] != null ? samples[i].accuracy : undefined
          }
        })
        resolve(out)
      } else {
        // 转换失败，返回原始坐标
        console.log('[CONVERT] 转换失败，返回原始坐标')
        resolve(samples.map(s => ({ lat: s.lat, lng: s.lng, accuracy: s.accuracy })))
      }
    })
  })
}

/**
 * GPS定位：直接取精度最好的点，不做加权平均
 * GPS信号是围绕真值分布的，最好的点最接近真值，多点平均反而会叠加噪声
 */
function bestLocationGcj(points, companyLat = null, companyLng = null) {
  if (!points?.length) return null
  let valid = points.filter(p => p && Number.isFinite(p.lat) && Number.isFinite(p.lng))
  if (!valid.length) return null

  // 计算所有点的中心位置，用于判断GPS是否漂移
  let sumLat = 0, sumLng = 0
  for (const p of valid) {
    sumLat += p.lat
    sumLng += p.lng
  }
  const centerLat = sumLat / valid.length
  const centerLng = sumLng / valid.length

  // 计算所有点到中心的平均距离（衡量GPS稳定性）
  let avgDistToCenter = 0
  for (const p of valid) {
    avgDistToCenter += calculateDistance(p.lat, p.lng, centerLat, centerLng)
  }
  avgDistToCenter /= valid.length

// 按精度排序，取最好的那个点
  valid.sort((a, b) => (a.accuracy ?? 9999) - (b.accuracy ?? 9999))
  const best = valid[0]

  let bestDistToCompany = null
  if (Number.isFinite(companyLat) && Number.isFinite(companyLng)) {
    bestDistToCompany = calculateDistance(best.lat, best.lng, companyLat, companyLng)
    console.log('[bestLocationGcj] 最佳点距离公司:', bestDistToCompany.toFixed(1), '米', 'GPS稳定性:', avgDistToCenter.toFixed(1), '米')
  }

  // 检测GPS异常：如果GPS很稳定（<50米）但距离公司很远（>300米），说明GPS可能有整体偏移
  if (avgDistToCenter < 50 && bestDistToCompany !== null && bestDistToCompany > 300) {
    // GPS稳定但偏移很大，返回中心点并标记警告
    console.warn('[bestLocationGcj] GPS稳定但偏移过大，avgDist:', avgDistToCenter, 'distToCompany:', bestDistToCompany)
    return {
      lat: centerLat,
      lng: centerLng,
      accuracy: best.accuracy,
      _warning: 'gps_offset_detected',
      _offsetMeters: bestDistToCompany
    }
  }

  return {
    lat: best.lat,
    lng: best.lng,
    accuracy: best.accuracy
  }
}

function chooseBetterFused(nativePt, amapPt, companyLat = null, companyLng = null) {
  if (nativePt && !amapPt) return { ...nativePt, _source: 'device_gps' }
  if (!nativePt && amapPt) return { ...amapPt, _source: 'amap_geoloc' }
  if (!nativePt && !amapPt) return null

  const nativeAcc = Number.isFinite(nativePt?.accuracy) ? nativePt.accuracy : 999999
  const amapAcc = Number.isFinite(amapPt?.accuracy) ? amapPt.accuracy : 999999

  if (nativeAcc <= 80) {
    return { ...nativePt, _source: 'device_gps' }
  }

  if (nativeAcc >= 300 && amapAcc <= 120) {
    return { ...amapPt, _source: 'amap_geoloc' }
  }

  if (Number.isFinite(companyLat) && Number.isFinite(companyLng)) {
    const nativeDist = calculateDistance(nativePt.lat, nativePt.lng, companyLat, companyLng)
    const amapDist = calculateDistance(amapPt.lat, amapPt.lng, companyLat, companyLng)
    if (nativeAcc >= 150 && amapAcc <= nativeAcc && nativeDist - amapDist >= 150) {
      return { ...amapPt, _source: 'amap_geoloc' }
    }
  }

  if (nativeAcc <= amapAcc) {
    return { ...nativePt, _source: 'device_gps' }
  }
  if (amapPt) return { ...amapPt, _source: 'amap_geoloc' }
  return null
}

/**
 * 并行：原生持续采样（转 GCJ‑02） + 高德插件多次采样（不触发逆地理以加快轮询），再按精度优选
 * 优化：GPS精度达标则提前返回，不再傻等所有任务完成
 */
async function acquireBestLocation(AMap, companyLat = null, companyLng = null) {
  const MIN_ACCURACY = 50  // 精度达标阈值

  const geoFast = new AMap.Geolocation({
    enableHighAccuracy: true,
    timeout: 10000,  // 优化：从22000减少到10000
    maximumAge: 0,
    convert: true,
    showButton: false,
    showMarker: false,
    showCircle: false,
    needAddress: false,
    extensions: 'all'
  })

  // 原生GPS任务 - 已内置提前退出机制
  const nativeTask = (async () => {
    const raw = await nativeWatchCollect(8000, 500, MIN_ACCURACY)
    console.log('[GPS] 原生采样原始数据:', raw.length, '个点', raw.map(p => ({a: p.accuracy, lat: p.lat.toFixed(6), lng: p.lng.toFixed(6)})))
    if (!raw.length) return null
    const gcj = await convertGpsBatchToGcj02(AMap, raw)
    console.log('[GPS] 转换GCJ-02后:', gcj.length, '个点')
    if (!gcj.length) return null
    const result = bestLocationGcj(gcj, companyLat, companyLng)
    console.log('[GPS] 原生GPS最终结果:', result ? {lat: result.lat.toFixed(6), lng: result.lng.toFixed(6), accuracy: result.accuracy, warning: result._warning} : null)
    return result
  })()

  // 高德定位任务 - 优化采样参数
  const amapTask = (async () => {
    const samples = []
    for (let i = 0; i < 3; i++) {  // 优化：从6次减少到3次
      if (i > 0) await sleep(1000)  // 优化：从2100ms减少到1000ms
      try {
        const r = await geolocationOnce(geoFast)
        if (r?.position) {
          samples.push({
            lat: r.position.lat,
            lng: r.position.lng,
            accuracy: r.accuracy
          })
        }
      } catch (_) {}
    }
    console.log('[AMAP] 高德采样:', samples.length, '个点', samples.map(p => ({a: p.accuracy, lat: p.lat.toFixed(6), lng: p.lng.toFixed(6)})))
    const result = bestLocationGcj(samples, companyLat, companyLng)
    console.log('[AMAP] 高德最终结果:', result ? {lat: result.lat.toFixed(6), lng: result.lng.toFixed(6), accuracy: result.accuracy, warning: result._warning} : null)
    return result
  })()

  // 优化：3秒快速检查，如果GPS精度已达标则提前返回
  const fastCheck = new Promise(resolve => {
    setTimeout(() => resolve(null), 3000)
  })

  // 等待任一任务完成且精度达标
  const racePromise = Promise.race([
    nativeTask.then(p => {
      if (p?.accuracy && p.accuracy <= MIN_ACCURACY) {
        return { ...p, _source: 'device_gps' }
      }
      return null
    }),
    fastCheck
  ])

  const raceResult = await racePromise
  if (raceResult) {
    return {
      position: { lat: raceResult.lat, lng: raceResult.lng },
      accuracy: raceResult.accuracy,
      _source: raceResult._source,
      _warning: raceResult._warning,
      _offsetMeters: raceResult._offsetMeters
    }
  }

  // 否则等待两个任务都完成
  const [nativeResult, amapResult] = await Promise.all([nativeTask, amapTask])
  console.log('[FUSION] 原生GPS结果:', nativeResult ? {lat: nativeResult.lat.toFixed(6), lng: nativeResult.lng.toFixed(6), accuracy: nativeResult.accuracy, warning: nativeResult._warning} : null)
  console.log('[FUSION] 高德定位结果:', amapResult ? {lat: amapResult.lat.toFixed(6), lng: amapResult.lng.toFixed(6), accuracy: amapResult.accuracy, warning: amapResult._warning} : null)
  const fused = chooseBetterFused(nativeResult, amapResult, companyLat, companyLng)
  console.log('[FUSION] 融合选择:', fused ? {lat: fused.lat.toFixed(6), lng: fused.lng.toFixed(6), accuracy: fused.accuracy, source: fused._source, warning: fused._warning} : '无结果')
  if (fused) {
    return {
      position: { lat: fused.lat, lng: fused.lng },
      accuracy: fused.accuracy,
      _source: fused._source,
      _warning: fused._warning,
      _offsetMeters: fused._offsetMeters
    }
  }

  const geoAddr = new AMap.Geolocation({
    enableHighAccuracy: true,
    timeout: 22000,
    maximumAge: 0,
    convert: true,
    showButton: false,
    showMarker: false,
    showCircle: false,
    needAddress: true,
    extensions: 'all'
  })
  const fb = await sampleBestPosition(geoAddr, 4, 900)
  return { ...fb, _source: 'plugin_only' }
}

/** 直辖市等场景 city 可能为数组 */
function normalizeAmapCity(city) {
  if (city == null || city === '') return ''
  return Array.isArray(city) ? (city[0] || '') : city
}

/** 从 Web 服务 v3 regeocode 拼详细地址（streetNumber 多为 { street, number } 对象） */
function formatAddressFromRestRegeo(rg) {
  if (!rg) return ''
  const line = rg.formatted_address
  if (line) return line

  const ac = rg.addressComponent
  if (!ac) return ''

  const city = normalizeAmapCity(ac.city) || ''
  const neigh = ac.neighborhood
  const neighName =
    neigh && typeof neigh === 'object' && neigh.name
      ? neigh.name
      : typeof neigh === 'string'
        ? neigh
        : ''

  const sn = ac.streetNumber
  let streetLine = ''
  if (sn && typeof sn === 'object') {
    streetLine = [sn.street, sn.number].filter(Boolean).join('')
  } else if (typeof sn === 'string') {
    streetLine = sn
  }
  if (!streetLine && ac.street) {
    streetLine = ac.street
  }

  const b = ac.building
  const buildingName =
    b && typeof b === 'object' && b.name ? b.name : typeof b === 'string' ? b : ''

  const parts = [ac.province, city, ac.district, ac.township, neighName, streetLine, buildingName].filter(
    Boolean
  )

  let s = parts.join('')
  if (!s && Array.isArray(rg.pois) && rg.pois.length > 0) {
    const p = rg.pois[0]
    const head = [ac.province, city, ac.district].filter(Boolean).join('')
    s = (head + (p.name || '')).trim() || p.name || ''
  }
  return s || ''
}

/**
 * REST 逆地理（通常比 JS Geocoder 更易返回完整 formatted_address；与系统公司位置页同源）
 */
async function fetchDetailAddressByRest(lng, lat) {
  const key = AMAP_REST_KEY
  if (!key) return ''
  const loc = `${Number(lng).toFixed(6)},${Number(lat).toFixed(6)}`
  const url =
    `https://restapi.amap.com/v3/geocode/regeo?key=${encodeURIComponent(key)}` +
    `&location=${encodeURIComponent(loc)}&extensions=all&radius=1000&roadlevel=0`
  try {
    const data = await (await fetch(url)).json()
    if (data.status === '1' && data.regeocode) {
      return formatAddressFromRestRegeo(data.regeocode)
    }
    if (data.info) {
      console.warn('逆地理 REST 未成功', data.status, data.info)
    }
  } catch (e) {
    console.warn('逆地理 REST 失败', e)
  }
  return ''
}

/** JS Geocoder 兜底（需控制台开启「地理编码」并建议配置安全密钥） */
function fetchDetailAddressByJs(AMap, lng, lat) {
  return new Promise(resolve => {
    const geocoder = new AMap.Geocoder({ city: '全国' })
    geocoder.getAddress([lng, lat], (status, r) => {
      if (status !== 'complete' || !r.regeocode) {
        resolve('')
        return
      }
      const rg = r.regeocode
      let s = rg.formattedAddress || ''
      if (!s && rg.addressComponent) {
        const ac = rg.addressComponent
        const city = normalizeAmapCity(ac.city)
        s = [
          ac.province,
          city,
          ac.district,
          ac.township,
          ac.neighborhood,
          ac.street,
          ac.streetNumber
        ]
          .filter(Boolean)
          .join('')
      }
      resolve(s || '')
    })
  })
}

/** 定位成功后：用户与公司都在视野内（有公司时）；否则对准用户 */
function fitClockMapBounds() {
  if (!clockMap) return
  const list = []
  if (userMarker) list.push(userMarker)
  if (companyMarker) list.push(companyMarker)
  if (list.length >= 2) {
    clockMap.setFitView(list, false, [40, 90, 40, 140], 17)
  } else if (userMarker) {
    clockMap.setCenter(userMarker.getPosition())
    clockMap.setZoom(17)
  } else if (companyMarker) {
    clockMap.setCenter(companyMarker.getPosition())
    clockMap.setZoom(17)
  }
}

function buildMarkerInfoHtml() {
  const lat = locationInfo.value.lat
  const lng = locationInfo.value.lng
  const acc = locationInfo.value.accuracy
  const addr = escapeHtml(displayAddress.value || '—')
  const dist = escapeHtml(displayDistance.value || locationInfo.value.distance || '—')
  const src = locationInfo.value.locSource

  let modeHint = ''
  let suggestion = ''
  if (src === 'device_gps') {
    modeHint = '设备GPS定位（精度较高）'
  } else if (src === 'amap_geoloc') {
    modeHint = '高德网络定位'
    if (acc > 100) suggestion = '<div class="iw-tip">💡 建议：靠近窗户或到室外可提高精度</div>'
  } else if (src === 'plugin_only') {
    modeHint = '基站/WiFi定位'
    suggestion = '<div class="iw-tip">⚠️ 室内GPS信号弱，定位可能不准确</div>'
  }

  const inRange = locationInfo.value.inRange
  const rangeCls = inRange ? '#10B981' : '#EF4444'
  const rangeText = inRange ? '✓ 在打卡范围内' : '✗ 不在打卡范围内'

  return `
    <div class="clock-amap-infowin">
      <div class="iw-title">当前位置</div>
      <div class="iw-row"><span class="iw-k">地址</span><span class="iw-v">${addr}</span></div>
      <div class="iw-row"><span class="iw-k">距公司</span><span class="iw-v">${dist}</span></div>
      <div class="iw-row"><span class="iw-k">定位方式</span><span class="iw-v">${modeHint}</span></div>
      <div class="iw-range" style="color:${rangeCls}">${rangeText}</div>
      ${suggestion}
    </div>
  `
}

function openUserInfoWindow() {
  if (!clockMap || !userMarker || !mapInfoWindow || !clockAMap) return
  mapInfoWindow.setContent(buildMarkerInfoHtml())
  mapInfoWindow.open(clockMap, userMarker.getPosition())
}

function applyPositionToState(AMap, lat, lng, accuracy, formattedAddress, locSource = '', gpsWarning = '') {
  locationInfo.value.lat = lat
  locationInfo.value.lng = lng
  locationInfo.value.accuracy = accuracy
  locationInfo.value.locSource = locSource || ''
  locationInfo.value.coordinates = `${lat.toFixed(6)}, ${lng.toFixed(6)}`
  locationInfo.value.address = formattedAddress || `${lat.toFixed(6)}, ${lng.toFixed(6)}`
  locationInfo.value.gpsWarning = gpsWarning || ''

  const c = companySite.value
  if (Number.isFinite(c.gpsLat) && Number.isFinite(c.gpsLng)) {
    const distance = calculateDistance(lat, lng, c.gpsLat, c.gpsLng)
    locationInfo.value.distance = `${Math.round(distance)}米`
    locationInfo.value.inRange = distance <= (c.checkRadius || 500)
  } else {
    locationInfo.value.distance = '未配置公司位置'
    locationInfo.value.inRange = false
  }

  if (!clockMap) return

  const pos = new AMap.LngLat(lng, lat)
  if (!userMarker) {
    userMarker = new AMap.Marker({
      position: pos,
      content: createPinHtml('#2563EB', 28),
      offset: new AMap.Pixel(-14, -36),
      title: '我的位置',
      zIndex: 120
    })
    userMarker.on('click', () => openUserInfoWindow())
    clockMap.add(userMarker)
  } else {
    userMarker.setPosition(pos)
  }
  applyMarkerLabel(userMarker, '我的位置')
}

async function initOrRefreshLocationMap() {
  locationError.value = ''
  locationLoading.value = true

  try {
    const companyRes = await getActiveLocation().catch(() => ({ data: null }))
    const row = companyRes?.data
    if (row) {
      const plat = Number(row.gpsLat)
      const plng = Number(row.gpsLng)
      if (Number.isFinite(plat) && Number.isFinite(plng)) {
        companySite.value = {
          gpsLat: plat,
          gpsLng: plng,
          checkRadius: Number(row.checkRadius) || 1200,
          shortName: row.shortName || row.name || '公司'
        }
      } else {
        companySite.value = { gpsLat: null, gpsLng: null, checkRadius: 1200, shortName: '公司' }
      }
    } else {
      companySite.value = { gpsLat: null, gpsLng: null, checkRadius: 1200, shortName: '公司' }
    }

    const sec = import.meta.env.VITE_APP_AMAP_SECURITY_CODE
    if (sec) {
      window._AMapSecurityConfig = { securityJsCode: sec }
    } else if (import.meta.env.DEV && !amapSecurityDevWarned) {
      amapSecurityDevWarned = true
      console.warn(
        '[打卡地图] 未配置 VITE_APP_AMAP_SECURITY_CODE。若底图仍为灰底，请到高德控制台该 Key 对应应用下复制「安全密钥」写入 .env'
      )
    }

    if (!AMAP_JS_KEY) {
      throw new Error('未配置 VITE_APP_AMAP_KEY（JS 地图 Key），无法加载底图')
    }

    const AMap = await AMapLoader.load({
      key: AMAP_JS_KEY,
      version: '2.0',
      plugins: [
        'AMap.Geolocation',
        'AMap.Geocoder',
        'AMap.Marker',
        'AMap.Circle',
        'AMap.InfoWindow',
        'AMap.Scale',
        'AMap.ToolBar'
      ]
    })
    clockAMap = AMap

    await nextTick()

    if (!clockMap) {
      clockMap = new AMap.Map('clockLocationMap', {
        zoom: 17,
        viewMode: '2D',
        mapStyle: 'amap://styles/normal'
      })
      clockMap.addControl(new AMap.Scale())
      clockMap.addControl(new AMap.ToolBar({ position: 'RT' }))
      mapInfoWindow = new AMap.InfoWindow({
        offset: new AMap.Pixel(0, -30),
        closeWhenClickMap: true
      })
    }

    const c = companySite.value
    const hasCompany = Number.isFinite(c.gpsLat) && Number.isFinite(c.gpsLng)
    if (!hasCompany && clockMap) {
      if (companyCircle) {
        clockMap.remove(companyCircle)
        companyCircle = null
      }
      if (companyMarker) {
        clockMap.remove(companyMarker)
        companyMarker = null
      }
    } else if (hasCompany && clockMap) {
      const center = new AMap.LngLat(c.gpsLng, c.gpsLat)
      const radius = c.checkRadius || 500
      const companyLabel = `${c.shortName || '公司'}（打卡中心）`
      if (!companyCircle) {
        companyCircle = new AMap.Circle({
          center,
          radius,
          strokeColor: '#2563EB',
          strokeWeight: 2,
          strokeOpacity: 0.85,
          fillColor: '#2563EB',
          fillOpacity: 0.08,
          zIndex: 50
        })
        clockMap.add(companyCircle)
      } else {
        companyCircle.setCenter(center)
        companyCircle.setRadius(radius)
      }
      if (!companyMarker) {
        companyMarker = new AMap.Marker({
          position: center,
          title: companyLabel,
          content: createPinHtml('#EA580C', 32),
          offset: new AMap.Pixel(-16, -40),
          zIndex: 110
        })
        clockMap.add(companyMarker)
      } else {
        companyMarker.setPosition(center)
        companyMarker.setTitle(companyLabel)
      }
      applyMarkerLabel(companyMarker, companyLabel)
    }

    // 优先尝试从服务器获取App上传的精准位置
    let serverLocation = null
    try {
      const serverRes = await getCurrentUserLocation()
      if (serverRes?.data) {
        const sl = serverRes.data
        const uploadTime = new Date(sl.uploadTime)
        const now = new Date()
        const diffMinutes = (now - uploadTime) / 1000 / 60
        console.log('[Web定位] 服务器位置: 精度', sl.accuracy, '米, 上传于', diffMinutes.toFixed(1), '分钟前')
        if (diffMinutes <= 10) {
          serverLocation = {
            position: { lat: Number(sl.latitude), lng: Number(sl.longitude) },
            accuracy: sl.accuracy || 10,
            _source: 'app_upload',
            _isServerLocation: true
          }
          console.log('[Web定位] 使用服务器精准位置')
        } else {
          console.log('[Web定位] 服务器位置已超时(', diffMinutes.toFixed(1), '分钟), 将使用高德定位')
        }
      }
    } catch (e) {
      console.warn('[Web定位] 获取服务器位置失败:', e)
    }

    if (!serverLocation && !window.isSecureContext) {
      locationError.value = '当前站点未使用 HTTPS 安全访问，浏览器会阻止精确定位。请改用 HTTPS 域名访问；若已打开 App，可先上传位置后再刷新本页。'
      if (clockMap && Number.isFinite(c.gpsLat) && Number.isFinite(c.gpsLng)) {
        clockMap.setCenter([c.gpsLng, c.gpsLat])
        clockMap.setZoom(17)
      }
      proxy.$modal.msgWarning(locationError.value)
      return
    }

    const result = serverLocation || await acquireBestLocation(AMap, c.gpsLat, c.gpsLng)
    const lat = result.position.lat
    const lng = result.position.lng
    const accuracy = result.accuracy
    const locSrc = result._source || ''
    const gpsWarning = result._warning || (result._offsetMeters ? `GPS可能存在约${Math.round(result._offsetMeters)}米的偏移，请检查是否使用了虚拟定位` : '')

    let formatted = await fetchDetailAddressByRest(lng, lat)
    if (!formatted && result.formattedAddress) {
      formatted = result.formattedAddress
    }
    if (!formatted) {
      formatted = await fetchDetailAddressByJs(AMap, lng, lat)
    }

    applyPositionToState(AMap, lat, lng, accuracy, formatted, locSrc, gpsWarning)
    fitClockMapBounds()
    openUserInfoWindow()
  } catch (e) {
    console.error(e)
    locationError.value = '定位失败：请允许浏览器位置权限，或在窗口/室外重试。'
    proxy.$modal.msgError(locationError.value)
  } finally {
    locationLoading.value = false
    if (clockMap) {
      clockMap.resize()
      fitClockMapBounds()
    }
  }
}

function relocate() {
  initOrRefreshLocationMap()
}

const todayRecords = ref([])

// 日历相关
const calendarMonth = ref(new Date())
const monthRecords = ref([])
const calendarLoading = ref(false)
const weekdayLabels = ['一', '二', '三', '四', '五', '六', '日']

const calendarTitle = computed(() => {
  const y = calendarMonth.value.getFullYear()
  const m = calendarMonth.value.getMonth() + 1
  return `${y}年${m}月`
})

const isCurrentMonth = computed(() => {
  const now = new Date()
  return calendarMonth.value.getFullYear() === now.getFullYear() &&
    calendarMonth.value.getMonth() === now.getMonth()
})

const monthRecordMap = computed(() => {
  const map = {}
  monthRecords.value.forEach(record => {
    const dateStr = record.clockTime ? record.clockTime.substring(0, 10) : null
    if (dateStr) {
      if (!map[dateStr]) map[dateStr] = []
      map[dateStr].push({ clockType: record.clockType, status: record.status })
    }
  })
  return map
})

const calendarCells = computed(() => {
  const year = calendarMonth.value.getFullYear()
  const month = calendarMonth.value.getMonth()
  const firstDay = new Date(year, month, 1)
  const lastDay = new Date(year, month + 1, 0)
  const today = new Date()
  const todayStr = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`

  let startWd = firstDay.getDay() - 1
  if (startWd < 0) startWd = 6

  const cells = []
  const prevLast = new Date(year, month, 0).getDate()
  for (let i = startWd - 1; i >= 0; i--) {
    cells.push({ day: prevLast - i, currentMonth: false, isToday: false, records: [] })
  }
  for (let d = 1; d <= lastDay.getDate(); d++) {
    const ds = `${year}-${String(month + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    cells.push({ day: d, currentMonth: true, isToday: ds === todayStr, records: monthRecordMap.value[ds] || [] })
  }
  const rem = 7 - (cells.length % 7)
  if (rem < 7) {
    for (let i = 1; i <= rem; i++) {
      cells.push({ day: i, currentMonth: false, isToday: false, records: [] })
    }
  }
  return cells
})

function parseTimeToMinutes(timeStr, fallback = 0) {
  if (!timeStr) return fallback
  const [h, m] = timeStr.split(':').map(Number)
  if (!Number.isFinite(h) || !Number.isFinite(m)) return fallback
  return h * 60 + m
}

function recordTimestamp(record) {
  if (!record || !record.clockTime) return 0
  const t = new Date(record.clockTime).getTime()
  return Number.isFinite(t) ? t : 0
}

function isOffRecord(record) {
  if (!record) return false
  const status = Number(record.status)
  const attendanceType = Number(record.attendanceType)
  return status === 5 || status === 6 || (status === 0 && attendanceType === 3)
}

function isMorningClockInRecord(record) {
  return Number(record?.clockType) === 1 && !isOffRecord(record) && Number(record?.isHalfDay) !== 1
}

function isAfternoonClockInRecord(record) {
  return Number(record?.clockType) === 1 && !isOffRecord(record) && Number(record?.isHalfDay) === 1
}

function getCurrentClockSegment() {
  const morningEndMinutes = parseTimeToMinutes(attendanceConfig.value.morningEndTime)
  const afternoonStartMinutes = parseTimeToMinutes(attendanceConfig.value.afternoonStartTime)
  if (!morningEndMinutes || !afternoonStartMinutes) return ''
  const afternoonCheckinStartMinutes = parseTimeToMinutes(
    attendanceConfig.value.afternoonCheckinStart,
    afternoonStartMinutes
  )
  const now = new Date()
  const currentMinutes = now.getHours() * 60 + now.getMinutes()
  if (currentMinutes < morningEndMinutes) return 'morning'
  if (currentMinutes >= afternoonCheckinStartMinutes) return 'afternoon'
  return ''
}

function pickDisplayRecord(clockType) {
  const records = todayRecords.value
    .filter(r => Number(r.clockType) === clockType)
    .slice()
    .sort((a, b) => recordTimestamp(b) - recordTimestamp(a) || Number(b.id || 0) - Number(a.id || 0))
  if (!records.length) return null
  return records.find(r => !isOffRecord(r)) || records[0]
}

function hasOffOnlyRecord(clockType) {
  const records = todayRecords.value.filter(r => Number(r.clockType) === clockType)
  if (!records.length) return false
  const hasOff = records.some(isOffRecord)
  const hasNormal = records.some(r => !isOffRecord(r))
  return hasOff && !hasNormal
}

const todayClockIn = computed(() => pickDisplayRecord(1))
const todayClockOut = computed(() => pickDisplayRecord(2))
const hasNormalClockIn = computed(() => !!todayClockIn.value && !isOffRecord(todayClockIn.value))
const hasNormalClockOut = computed(() => !!todayClockOut.value && !isOffRecord(todayClockOut.value))
const hasWindowMorningClockIn = computed(() => todayRecords.value.some(isMorningClockInRecord))
const hasWindowAfternoonClockIn = computed(() => todayRecords.value.some(isAfternoonClockInRecord))

function shouldConfirmOverride() {
  return shouldConfirmSegmentOverride()
  const type = clockWindow.value.type
  const clockType = type === 'clockIn' ? 1 : type === 'clockOut' ? 2 : null
  if (!clockType) return false
  return hasOffOnlyRecord(clockType)
}

function confirmOverrideIfNeeded() {
  return confirmSegmentOverrideIfNeeded()
  if (!shouldConfirmOverride()) return Promise.resolve(true)
  return proxy.$modal.confirm('当前时段已有请假/调休记录，继续打卡将新增打卡记录并回补额度，是否继续？')
    .then(() => true)
    .catch(() => false)
}

function shouldConfirmSegmentOverride() {
  const type = clockWindow.value.type
  if (type === 'clockOut') return hasOffOnlyRecord(2)
  if (type !== 'clockIn') return false
  const segment = getCurrentClockSegment()
  if (segment === 'morning') return hasOffOnlyRecord(1)
  if (segment === 'afternoon') return hasOffOnlyRecord(2)
  return false
}

function confirmSegmentOverrideIfNeeded() {
  if (!shouldConfirmSegmentOverride()) return Promise.resolve(true)
  const segmentLabel = getCurrentClockSegment() === 'afternoon' ? '下午' : '上午'
  return proxy.$modal.confirm(`当前${segmentLabel}时段已有请假/调休记录，继续打卡将新增正常打卡记录并回补额度，是否继续？`)
    .then(() => true)
    .catch(() => false)
}

const clockWindow = computed(() => {
  if (!attendanceConfig.value.workStartTime || !attendanceConfig.value.workEndTime) {
    return { show: false, type: '', text: '', disabled: false }
  }

  const now = new Date()
  const currentMinutes = now.getHours() * 60 + now.getMinutes()

  const startMinutes = parseTimeToMinutes(attendanceConfig.value.workStartTime)
  const endMinutes = parseTimeToMinutes(attendanceConfig.value.workEndTime)
  const morningEndMinutes = parseTimeToMinutes(attendanceConfig.value.morningEndTime, startMinutes + 240)
  const afternoonStartMinutes = parseTimeToMinutes(attendanceConfig.value.afternoonStartTime, morningEndMinutes + 120)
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
  const clockOutStart = endMinutes - 30
  const clockOutEnd = endMinutes + 30
  const morningClocked = hasWindowMorningClockIn.value
  const afternoonClocked = hasWindowAfternoonClockIn.value

  if (currentMinutes < morningEndMinutes) {
    if (currentMinutes >= clockInStart && currentMinutes <= clockInEnd) {
      return {
        show: true,
        type: 'clockIn',
        text: '上班打卡',
        buttonType: 'primary',
        disabled: morningClocked
      }
    }
    if (currentMinutes < clockInStart) {
      return { show: false, type: '', text: '未到打卡时间', disabled: true }
    }
    return { show: false, type: '', text: '不在打卡时间', disabled: true }
  }

  if (currentMinutes >= afternoonCheckinStartMinutes && currentMinutes <= afternoonCheckinEndMinutes) {
    return {
      show: true,
      type: 'clockIn',
      text: '下午上班打卡',
      buttonType: 'primary',
      disabled: afternoonClocked
    }
  }

  if (currentMinutes >= afternoonStartMinutes) {
    if (currentMinutes >= clockOutStart && currentMinutes <= clockOutEnd) {
      return {
        show: true,
        type: 'clockOut',
        text: '下班打卡',
        buttonType: 'success',
        disabled: hasNormalClockOut.value
      }
    }
    if (currentMinutes < clockOutStart) {
      return { show: false, type: '', text: '不在打卡时间', disabled: true }
    }
    return { show: false, type: '', text: '今日打卡已结束', disabled: true }
  }

  return { show: false, type: '', text: '午休时间', disabled: true }
})

const showManualConfirm = computed(() => {
  if (!locationInfo.value.lat || !locationInfo.value.lng) return false
  if (manualConfirmed.value) return false
  if (locationInfo.value.inRange) return false

  const c = companySite.value
  if (!Number.isFinite(c.gpsLat) || !Number.isFinite(c.gpsLng)) return false

  const distance = calculateDistance(locationInfo.value.lat, locationInfo.value.lng, c.gpsLat, c.gpsLng)
  return distance > 500 && distance <= 2000
})

function updateTime() {
  const now = new Date()
  currentTime.value = now.toLocaleTimeString('zh-CN', { hour12: false })
  const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  const year = now.getFullYear()
  const month = now.getMonth() + 1
  const date = now.getDate()
  const weekday = weekdays[now.getDay()]
  currentDate.value = `${year}年${month}月${date}日 ${weekday}`
}

function calculateDistance(lat1, lng1, lat2, lng2) {
  const R = 6371000 // 地球半径（米）
  const dLat = (lat2 - lat1) * Math.PI / 180
  const dLng = (lng2 - lng1) * Math.PI / 180
  const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return R * c
}

function getTodayRecords() {
  myTodayRecords().then(response => {
    todayRecords.value = response.rows || []
  })
}

// 日历函数
function getMonthRecords() {
  const year = calendarMonth.value.getFullYear()
  const month = calendarMonth.value.getMonth() + 1
  const monthStr = `${year}-${String(month).padStart(2, '0')}`
  calendarLoading.value = true
  myMonthRecords(monthStr).then(response => {
    monthRecords.value = response.rows || []
  }).finally(() => {
    calendarLoading.value = false
  })
}

function changeMonth(delta) {
  const d = new Date(calendarMonth.value)
  d.setMonth(d.getMonth() + delta)
  calendarMonth.value = d
  getMonthRecords()
}

const statusLabels = { 0: '正常', 1: '迟到', 2: '早退', 3: '缺卡', 4: '缺勤', 5: '请假', 6: '调休' }
function statusLabel(s) {
  return statusLabels[s] || ''
}

function loadAttendanceConfig() {
  getConfigForClock().then(response => {
    const configs = response.data || []
    const now = new Date()
    const month = now.getMonth() + 1

    configs.forEach(item => {
      if (item.configKey === 'summer_work_start_time' && month >= 5 && month <= 9) {
        attendanceConfig.value.workStartTime = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'winter_work_start_time' && (month < 5 || month > 9)) {
        attendanceConfig.value.workStartTime = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'work_end_time') {
        attendanceConfig.value.workEndTime = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'am_end_time') {
        attendanceConfig.value.morningEndTime = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'pm_start_time') {
        attendanceConfig.value.afternoonStartTime = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'pm_checkin_earliest') {
        attendanceConfig.value.afternoonCheckinStart = item.configValue ? item.configValue.replace(/"/g, '') : ''
      } else if (item.configKey === 'pm_checkin_latest') {
        attendanceConfig.value.afternoonCheckinEnd = item.configValue ? item.configValue.replace(/"/g, '') : ''
      }
    })
  }).catch(error => {
    console.error('加载考勤配置失败:', error)
  })
}

function confirmInOffice() {
  manualConfirmed.value = true
  locationInfo.value.inRange = true
  proxy.$modal.msgSuccess('已确认您在公司内，可以打卡')
}

function resetFieldForm() {
  fieldForm.value.reason = ''
  fieldForm.value.scenePhoto = ''
}

function openFieldClock() {
  fieldClockVisible.value = true
}

async function submitFieldClock() {
  if (!locationInfo.value.lat || !locationInfo.value.lng) {
    proxy.$modal.msgError('正在获取位置信息，请稍后再试')
    return
  }
  if (!fieldForm.value.scenePhoto) {
    proxy.$modal.msgError('请上传现场照片')
    return
  }
  if (!fieldForm.value.reason || !fieldForm.value.reason.trim()) {
    proxy.$modal.msgError('请填写外勤备注')
    return
  }
  const allowOverride = await confirmOverrideIfNeeded()
  if (!allowOverride) return
  fieldClockLoading.value = true
  const fieldLocationName = locationInfo.value.address || locationInfo.value.coordinates || ''
  clock({
    gpsLat: locationInfo.value.lat,
    gpsLng: locationInfo.value.lng,
    address: locationInfo.value.address,
    isFieldWork: 1,
    attendanceType: 2,
    fieldLocationName: fieldLocationName,
    fieldReason: fieldForm.value.reason.trim(),
    scenePhoto: fieldForm.value.scenePhoto,
    isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentClockSegment() === 'afternoon' ? 1 : 0
  }).then(() => {
    const msg = clockWindow.value.type === 'clockIn' ? '外勤上班打卡成功' : '外勤下班打卡成功'
    proxy.$modal.msgSuccess(msg)
    fieldClockVisible.value = false
    resetFieldForm()
    getTodayRecords()
    getMonthRecords()
  }).finally(() => {
    fieldClockLoading.value = false
  })
}

async function handleClock() {
  if (!locationInfo.value.lat || !locationInfo.value.lng) {
    proxy.$modal.msgError('正在获取位置信息，请稍后再试')
    return
  }
  if (!locationInfo.value.inRange) {
    openFieldClock()
    return
  }
  const allowOverride = await confirmOverrideIfNeeded()
  if (!allowOverride) return
  clockLoading.value = true
  clock({
    gpsLat: locationInfo.value.lat,
    gpsLng: locationInfo.value.lng,
    address: locationInfo.value.address,
    isHalfDay: clockWindow.value.type === 'clockIn' && getCurrentClockSegment() === 'afternoon' ? 1 : 0
  }).then(() => {
    const msg = clockWindow.value.type === 'clockIn' ? '上班打卡成功' : '下班打卡成功'
    proxy.$modal.msgSuccess(msg)
    getTodayRecords()
    getMonthRecords()
  }).finally(() => {
    clockLoading.value = false
  })
}

onMounted(() => {
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
  initOrRefreshLocationMap()
  getTodayRecords()
  loadAttendanceConfig()
  getMonthRecords()
})

onUnmounted(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
  destroyClockMap()
})
</script>

<style scoped lang="scss">
.clock-container {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

// 打卡主区域
.clock-hero {
  background: linear-gradient(135deg, #0F172A 0%, #1E293B 100%);
  border-radius: 20px;
  padding: 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -40%;
    right: -10%;
    width: 300px;
    height: 300px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(37, 99, 235, 0.2), transparent 70%);
  }
}

.clock-time-section {
  position: relative;
  z-index: 1;
}

.time-display {
  font-family: 'Poppins', monospace;
  font-size: 52px;
  font-weight: 700;
  color: #fff;
  letter-spacing: -0.02em;
  line-height: 1.1;
}

.date-display {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.55);
  margin-top: 6px;
}

.clock-action-section {
  position: relative;
  z-index: 1;
}

.clock-btn {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  border: none;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
  box-shadow: 0 8px 30px rgba(37, 99, 235, 0.4);

  &.btn-clockin {
    background: linear-gradient(135deg, #2563EB, #3B82F6);
  }

  &.btn-clockout {
    background: linear-gradient(135deg, #10B981, #34D399);
    box-shadow: 0 8px 30px rgba(16, 185, 129, 0.4);
  }

  &:hover:not(:disabled) {
    transform: scale(1.05);
  }

  &:active:not(:disabled) {
    transform: scale(0.98);
  }

  &:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .btn-text {
    font-size: 18px;
    font-weight: 700;
    color: #fff;
    letter-spacing: 0.05em;
  }
}

.clock-status-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(255, 255, 255, 0.5);
  font-size: 14px;
}

// 详情卡片
.clock-detail-row {
  margin-top: 4px;
}

.detail-card {
  background: var(--card-bg, #fff);
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));
  overflow: hidden;
  margin-bottom: 12px;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #0F172A);
}

.detail-body {
  padding: 16px 20px;
}

.clock-map-card {
  .clock-map-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
      min-width: 0;
    }

    .header-hint {
      font-size: 12px;
      font-weight: 400;
      color: var(--text-secondary, #64748B);
      margin-left: 4px;
    }
  }

  .clock-map-wrap {
    padding: 0 12px 12px;
  }

  .clock-map-inner {
    width: 100%;
    height: 320px;
    border-radius: 12px;
    overflow: hidden;
    border: 1px solid var(--card-border, rgba(226, 232, 240, 0.8));
  }

  .clock-map-error {
    padding: 0 20px 12px;
    font-size: 13px;
    color: #EF4444;
  }

  .clock-manual-confirm {
    padding: 12px 20px;
    background: #FEF3C7;
    border-top: 1px solid #FDE68A;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;

    .confirm-warning {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: #92400E;
      flex: 1;
    }
  }
}

.info-row {
  display: flex;
  align-items: baseline;
  padding: 8px 0;

  &:not(:last-child) {
    border-bottom: 1px solid var(--card-border, rgba(226, 232, 240, 0.3));
  }
}

.info-label {
  width: 60px;
  flex-shrink: 0;
  font-size: 13px;
  color: var(--text-secondary, #64748B);
}

.info-value {
  font-size: 14px;
  color: var(--text-primary, #0F172A);

  &.mono {
    font-family: 'Poppins', monospace;
    font-size: 13px;
  }

  &.status-ok {
    color: #10B981;
    font-weight: 600;
  }

  &.status-warn {
    color: #EF4444;
    font-weight: 600;
  }
}

.modern-table {
  border-radius: 8px;
  overflow: hidden;
}

// 考勤日历
.calendar-card {
  background: var(--card-bg, #fff);
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));
  padding: 20px;
  margin-top: 16px;
}

.calendar-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-bottom: 16px;
}

.calendar-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary, #0F172A);
  min-width: 100px;
  text-align: center;
}

.cal-nav-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  background: transparent;
  cursor: pointer;
  color: var(--text-primary, #0F172A);
  transition: all 0.2s;

  &:hover:not(:disabled) {
    background: rgba(37, 99, 235, 0.08);
    border-color: #2563EB;
    color: #2563EB;
  }

  &:disabled {
    opacity: 0.35;
    cursor: not-allowed;
  }
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 4px;
}

.weekday-label {
  text-align: center;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #64748B);
  padding: 8px 0;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
  min-height: 240px;
}

.cal-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 6px 2px;
  border-radius: 8px;
  min-height: 52px;
  transition: background 0.15s;

  &:hover {
    background: rgba(37, 99, 235, 0.04);
  }

  &.other-month {
    opacity: 0.3;
  }

  &.is-today .cell-day {
    background: #2563EB;
    color: #fff;
    border-radius: 50%;
    width: 26px;
    height: 26px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
}

.cell-day {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #0F172A);
  line-height: 26px;
}

.cell-dots {
  display: flex;
  gap: 3px;
  margin-top: 2px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;

  &.dot-0 { background: #10B981; }
  &.dot-1 { background: #F59E0B; }
  &.dot-2 { background: #F97316; }
  &.dot-3 { background: #EF4444; }
  &.dot-4 { background: #DC2626; }
  &.dot-5 { background: #94A3B8; }
  &.dot-6 { background: #2563EB; }
}

.calendar-legend {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--text-secondary, #64748B);
}

.field-clock-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.field-section {
  background: #f7f8fa;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  padding: 12px 14px;
}
.field-label {
  font-size: 13px;
  color: #4e5969;
  font-weight: 600;
  margin-bottom: 8px;
}
.field-value {
  font-size: 14px;
  color: #1f2329;
  font-weight: 600;
}
.field-meta {
  font-size: 12px;
  color: #86909c;
  margin-top: 4px;
}

// ========== 响应式适配 ==========
@media (max-width: 768px) {
  .clock-container { padding: 12px; }

  .clock-hero {
    flex-direction: column;
    padding: 24px 20px;
    gap: 24px;
    text-align: center;
    border-radius: 14px;
    margin-bottom: 14px;
  }

  .time-display { font-size: 36px; }
  .date-display { font-size: 13px; }

  .clock-btn {
    width: 100px;
    height: 100px;
    .btn-text { font-size: 16px; }
  }

  .detail-card { border-radius: 10px; }
  .detail-header { padding: 12px 14px; font-size: 14px; }
  .detail-body { padding: 12px 14px; }
  .info-label { font-size: 12px; }
  .info-value { font-size: 13px; }

  .calendar-card {
    padding: 14px;
    border-radius: 10px;
    margin-top: 12px;
  }

  .clock-map-card .clock-map-inner { height: 260px; }

  .calendar-title { font-size: 15px; }

  .cal-cell {
    min-height: 42px;
    padding: 4px 1px;
  }

  .cell-day { font-size: 12px; }

  .dot { width: 5px; height: 5px; }
  .cell-dots { gap: 2px; }

  .calendar-legend { gap: 8px; font-size: 11px; }
  .legend-item { gap: 3px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .clock-container { padding: 16px; }

  .clock-hero { padding: 32px; border-radius: 16px; }
  .time-display { font-size: 44px; }

  .clock-btn { width: 110px; height: 110px; }

  .calendar-card { padding: 16px; }
}
</style>

<!-- 信息窗 DOM 由高德挂到地图容器外，需非 scoped 样式 -->
<style lang="scss">
.clock-amap-infowin {
  max-width: 280px;
  font-size: 13px;
  line-height: 1.45;
  color: #0f172a;

  .iw-title {
    font-weight: 700;
    margin-bottom: 8px;
    padding-bottom: 6px;
    border-bottom: 1px solid #e2e8f0;
  }

  .iw-row {
    display: flex;
    gap: 8px;
    margin-bottom: 6px;
    align-items: flex-start;
  }

  .iw-k {
    flex: 0 0 56px;
    color: #64748b;
    font-size: 12px;
  }

  .iw-v {
    flex: 1;
    word-break: break-all;
  }

  .iw-v.mono {
    font-family: 'Poppins', 'Consolas', monospace;
    font-size: 12px;
  }

  .iw-range {
    margin-top: 8px;
    font-size: 12px;
    font-weight: 600;
  }

  .iw-tip {
    margin-top: 8px;
    padding: 6px 8px;
    background: #FEF3C7;
    border-left: 3px solid #F59E0B;
    font-size: 12px;
    color: #92400E;
    line-height: 1.4;
  }
}
</style>
