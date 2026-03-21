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
    <view class="map-area" v-if="!showFieldModal">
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
        :show-location="true"
        :enable-zoom="true"
        :enable-scroll="true"
      />
    </view>

    <!-- 定位信息面板 - 独立于地图外部 -->
    <view class="info-panel" v-if="!showFieldModal">
      <view style="display: flex; justify-content: space-between; align-items: center;">
        <view class="info-addr-wrap">
          <view class="icon-location"></view>
          <text class="info-addr">{{ currentAddr || '定位中...' }}</text>
        </view>
        <!-- 轨迹按钮 -->
        <view @tap="toggleTrack" style="padding: 8rpx 16rpx; background: #3b82f6; border-radius: 6rpx;">
          <text style="font-size: 22rpx; color: #fff; font-weight: 600;">{{ showTrack ? '隐藏轨迹' : '显示轨迹' }}</text>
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

    <!-- 可滚动内容区 -->
    <scroll-view scroll-y class="scroll-content" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
    <!-- 打卡按钮区 -->
    <view class="btn-area">
      <view v-if="!clockWindow.show" class="clockin-btn off">
        <text class="time-text">{{ timeStr }}</text>
        <text class="action-text">{{ clockWindow.text }}</text>
      </view>
      <view v-else-if="!isLocated" class="clockin-btn locating">
        <text class="time-text">•••</text>
        <text class="action-text">正在定位</text>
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
    <text class="hint-text ok" v-else-if="gpsAccuracy > 0 && gpsAccuracy <= 100">定位精度 {{ gpsAccuracy }}m</text>
    <text class="hint-text warn" v-else-if="gpsAccuracy > 100">定位精度 {{ gpsAccuracy }}m · 精度不足</text>

    <!-- 今日打卡记录 -->
    <view class="today-card">
      <view class="today-row">
        <view class="today-bar" :class="hasClockIn ? 'bar-ok' : 'bar-wait'"></view>
        <view class="today-info">
          <text class="today-label">上班</text>
          <text class="today-val absent" v-if="clockInStatus === 4">缺勤</text>
          <text class="today-val" :class="clockInTime ? getStatusCls(clockInStatus) : 'muted'" v-else>
            {{ clockInTime || '--:--' }}
          </text>
        </view>
        <text class="today-tag" :class="clockInTime ? getStatusCls(clockInStatus) : 'muted'" v-if="clockInTime && clockInStatus > 0 && clockInStatus !== 4">{{ getStatusName(clockInStatus) }}</text>
        <text class="today-tag ok" v-else-if="clockInTime && clockInStatus === 0">正常</text>
      </view>
      <view class="today-divider"></view>
      <view class="today-row">
        <view class="today-bar" :class="hasClockOut ? 'bar-ok' : 'bar-wait'"></view>
        <view class="today-info">
          <text class="today-label">下班</text>
          <text class="today-val absent" v-if="clockOutStatus === 4">缺勤</text>
          <text class="today-val" :class="clockOutTime ? getStatusCls(clockOutStatus) : 'muted'" v-else>
            {{ clockOutTime || '--:--' }}
          </text>
        </view>
        <text class="today-tag" :class="clockOutTime ? getStatusCls(clockOutStatus) : 'muted'" v-if="clockOutTime && clockOutStatus > 0 && clockOutStatus !== 4">{{ getStatusName(clockOutStatus) }}</text>
        <text class="today-tag ok" v-else-if="clockOutTime && clockOutStatus === 0">正常</text>
      </view>
      <view class="today-footer" v-if="attendanceConfig.workStartTime">
        <text class="today-footer-text">{{ attendanceConfig.workStartTime }} – {{ attendanceConfig.workEndTime }} · {{ attendanceConfig.isSummer ? '夏令时' : '冬令时' }}</text>
      </view>
    </view>

    </scroll-view>

    <!-- 外勤打卡弹窗 -->
    <view class="field-modal" v-if="showFieldModal">
      <view class="field-modal-content">
        <text class="field-modal-title">外勤打卡</text>
        <text class="field-modal-desc">当前不在打卡范围内，请填写外勤信息</text>
        <input class="field-input" v-model="fieldLocation" placeholder="外勤地点" />
        <textarea class="field-textarea" v-model="fieldReason" placeholder="外勤事由" :maxlength="200" />
        <view class="field-photo-row" @click="takeScenePhoto">
          <view class="icon-camera"></view>
          <text class="field-photo-label">{{ scenePhotoUrl ? '已拍摄现场照片' : '拍摄现场照片（必填）' }}</text>
        </view>
        <view class="field-modal-btns">
          <button class="field-cancel-btn" @click="showFieldModal = false">取消</button>
          <button class="field-confirm-btn" @click="confirmFieldClock" :disabled="submitting">
            {{ submitting ? '提交中...' : '确认打卡' }}
          </button>
        </view>
      </view>
    </view>
  </template><!-- v-else end -->
  </view>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { getActiveLocation } from '@/api/location'
import { clockIn, getMyTodayRecord, getConfigForClock } from '@/api/attendance'
import { getGpsTrack } from '@/api/gps'
import config from '@/config'
import { getToken } from '@/utils/auth'
import { useUserStore } from '@/store/modules/user'
import { isClockExempt } from '@/constants/roles'
import LocationService from '@/utils/LocationServiceV2.js'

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
      lines.push({ points, color, width: 4, arrowLine: true })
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

function checkMockLocation(res) {
  // #ifdef APP-PLUS
  if (res.isFromMockProvider || res.isMocked) {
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
const distance = ref(-1)

const isInRange = computed(() => distance.value >= 0 && distance.value <= checkRadius.value)
const isLocated = computed(() => userLat.value !== 0 && userLng.value !== 0)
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

const markers = computed(() => {
  const list = []
  if (companyLat.value && companyLng.value) {
    list.push({
      id: 1, latitude: companyLat.value, longitude: companyLng.value,
      width: 36, height: 36, iconPath: '/static/images/marker_company.png',
      callout: { content: companyName.value, display: 'ALWAYS', fontSize: 14, fontWeight: 'bold', borderRadius: 12, padding: 10, bgColor: '#ffffff', color: '#BFA2DB', borderWidth: 1, borderColor: '#F0E8F5' }
    })
  }
  if (userLat.value && userLng.value) {
    list.push({
      id: 2, latitude: userLat.value, longitude: userLng.value,
      width: 28, height: 28, iconPath: '/static/images/marker_user.png', anchor: { x: 0.5, y: 0.5 },
      callout: { content: '我的位置', display: 'ALWAYS', fontSize: 13, fontWeight: 'bold', borderRadius: 12, padding: 10, bgColor: '#ffffff', color: '#9AD1E0', borderWidth: 1, borderColor: '#EBF7FA' }
    })
  }
  return list
})

const circles = computed(() => {
  const list = []
  if (!companyLat.value || !companyLng.value) return list
  const lat = companyLat.value, lng = companyLng.value, r = checkRadius.value
  list.push({ latitude: lat, longitude: lng, radius: r * 1.15, strokeWidth: 0, color: '#00000000', fillColor: '#BFA2DB10' })
  list.push({ latitude: lat, longitude: lng, radius: r, strokeWidth: 3, color: '#BFA2DB40', fillColor: '#BFA2DB25' })
  list.push({ latitude: lat, longitude: lng, radius: r * 0.3, strokeWidth: 0, color: '#00000000', fillColor: '#BFA2DB10' })
  if (userLat.value && userLng.value) {
    list.push({ latitude: userLat.value, longitude: userLng.value, radius: 30, strokeWidth: 2, color: '#9AD1E050', fillColor: '#9AD1E020' })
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

function processLocationResult(res) {
  if (checkMockLocation(res)) return
  userLat.value = res.latitude
  userLng.value = res.longitude
  gpsAccuracy.value = Math.round(res.accuracy || res.horizontalAccuracy || 0)
  currentAddr.value = `${res.latitude.toFixed(6)}, ${res.longitude.toFixed(6)}`
  if (companyLat.value && companyLng.value) {
    distance.value = calcDist(res.latitude, res.longitude, companyLat.value, companyLng.value)
  }
}

function getLocation() {
  uni.getLocation({
    type: 'gcj02', altitude: true, isHighAccuracy: true, highAccuracyExpireTime: 10000,
    success(res) { processLocationResult(res) },
    fail() {
      uni.getLocation({
        type: 'gcj02',
        success(res2) { processLocationResult(res2) },
        fail() { currentAddr.value = '定位失败，请检查权限' }
      })
    }
  })
}

// ========== 打卡记录 & 考勤配置 ==========
const clockInTime = ref('')
const clockOutTime = ref('')
const clockInStatus = ref(0)
const clockOutStatus = ref(0)
const hasClockIn = ref(false)
const hasClockOut = ref(false)

const attendanceConfig = ref({
  workStartTime: '', workEndTime: '',
  lateGraceMinutes: 0, earlyGraceMinutes: 0, isSummer: false
})

function parseTimeToMinutes(t) {
  if (!t) return 0
  const p = t.split(':')
  return Number.parseInt(p[0]) * 60 + Number.parseInt(p[1] || '0')
}
function formatMinutes(m) {
  return `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`
}

const clockWindow = computed(() => {
  if (!attendanceConfig.value.workStartTime || !attendanceConfig.value.workEndTime) {
    return { show: false, type: '', text: '加载配置中...', disabled: true, nextHint: '', statusHint: '' }
  }
  const now = new Date()
  const cur = now.getHours() * 60 + now.getMinutes()
  const start = parseTimeToMinutes(attendanceConfig.value.workStartTime)
  const end = parseTimeToMinutes(attendanceConfig.value.workEndTime)
  const mid = start + Math.floor((end - start) / 2)
  const ciS = start - 30, ciE = start + 30, coS = end - 30, coE = end + 30

  if (cur < mid) {
    if (cur >= ciS && cur <= ciE) {
      let statusHint = ''
      if (!hasClockIn.value) {
        const grace = attendanceConfig.value.lateGraceMinutes
        if (cur > start + grace) statusHint = '当前打卡将记为迟到'
      }
      return { show: true, type: 'clockIn', text: '上班打卡', disabled: hasClockIn.value, nextHint: '', statusHint }
    }
    if (cur < ciS) return { show: false, type: '', text: '未到打卡时间', disabled: true, nextHint: `上班打卡窗口 ${formatMinutes(ciS)}~${formatMinutes(ciE)}`, statusHint: '' }
    return { show: false, type: '', text: '不在打卡时间', disabled: true, nextHint: `下班打卡窗口 ${formatMinutes(coS)}~${formatMinutes(coE)}`, statusHint: '' }
  } else {
    if (cur >= coS && cur <= coE) {
      let statusHint = ''
      if (!hasClockOut.value) {
        const grace = attendanceConfig.value.earlyGraceMinutes
        if (cur < end - grace) statusHint = '当前打卡将记为早退'
      }
      return { show: true, type: 'clockOut', text: '下班打卡', disabled: hasClockOut.value, nextHint: '', statusHint }
    }
    if (cur < coS) return { show: false, type: '', text: '不在打卡时间', disabled: true, nextHint: `下班打卡窗口 ${formatMinutes(coS)}~${formatMinutes(coE)}`, statusHint: '' }
    return { show: false, type: '', text: '今日打卡已结束', disabled: true, nextHint: '', statusHint: '' }
  }
})

function getStatusName(s) {
  return { 0:'正常', 1:'迟到', 2:'早退', 3:'缺卡', 4:'缺勤', 5:'请假', 6:'调休' }[s] || ''
}
function getStatusCls(s) {
  return { 0:'ok', 1:'late', 2:'early', 3:'absent', 4:'absent', 5:'leave', 6:'off' }[s] || 'ok'
}

async function loadTodayRecords() {
  try {
    const res = await getMyTodayRecord()
    if (res.code === 200) {
      const rows = res.rows || res.data || []
      const inR = rows.find(r => r.clockType === 1 || r.clockType === '1')
      const outR = rows.find(r => r.clockType === 2 || r.clockType === '2')
      if (inR) {
        const t = String(inR.clockTime || '')
        clockInTime.value = t.includes(' ') ? t.split(' ')[1].substring(0,5) : t.substring(11,16)
        clockInStatus.value = Number(inR.status) || 0
        hasClockIn.value = true
      }
      if (outR) {
        const t = String(outR.clockTime || '')
        clockOutTime.value = t.includes(' ') ? t.split(' ')[1].substring(0,5) : t.substring(11,16)
        clockOutStatus.value = Number(outR.status) || 0
        hasClockOut.value = true
      }
    }
  } catch(e) { console.error(e) }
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
        case 'late_grace_minutes': attendanceConfig.value.lateGraceMinutes = parseInt(val) || 0; break
        case 'early_grace_minutes': attendanceConfig.value.earlyGraceMinutes = parseInt(val) || 0; break
      }
    })
    // 设置GPS追踪时间段（隐私保护）
    if (attendanceConfig.value.workStartTime && attendanceConfig.value.workEndTime) {
      LocationService.setWorkingHours(attendanceConfig.value.workStartTime, attendanceConfig.value.workEndTime)
    }
  } catch(e) { console.error('加载考勤配置失败', e) }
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

async function handleClock() {
  if (submitting.value || clockWindow.value.disabled) return
  submitting.value = true
  try {
    const res = await clockIn({ gpsLat: userLat.value, gpsLng: userLng.value, address: currentAddr.value })
    if (res.code === 200) {
      uni.showToast({ title: '打卡成功', icon: 'success' })
      await loadTodayRecords()
      // 触发打卡成功事件，通知App.vue更新GPS追踪状态
      uni.$emit('clockSuccess', { clockType: res.data?.clockType || 1 })
    } else {
      uni.showToast({ title: res.msg || '打卡失败', icon: 'none' })
    }
  } catch(e) {
    uni.showToast({ title: e.msg || '打卡失败', icon: 'none' })
  } finally { submitting.value = false }
}

// ========== 外勤打卡 ==========
const showFieldModal = ref(false)
const fieldLocation = ref('')
const fieldReason = ref('')
const scenePhotoUrl = ref('')

function handleFieldClock() { showFieldModal.value = true }

function takeScenePhoto() {
  uni.chooseImage({
    count: 1, sourceType: ['camera'],
    success(res) {
      const tempPath = res.tempFilePaths[0]
      uni.uploadFile({
        url: config.baseUrl + '/common/upload',
        filePath: tempPath,
        name: 'file',
        header: {
          'Authorization': 'Bearer ' + getToken()
        },
        success(uploadRes) {
          try {
            const data = JSON.parse(uploadRes.data)
            if (data.code === 200) {
              scenePhotoUrl.value = data.fileName || data.url
              uni.showToast({ title: '照片已上传', icon: 'success' })
            } else {
              uni.showToast({ title: data.msg || '上传失败', icon: 'none' })
            }
          } catch(e) { console.error(e) }
        },
        fail() {
          uni.showToast({ title: '上传失败，请重试', icon: 'none' })
        }
      })
    }
  })
}

async function confirmFieldClock() {
  if (clockWindow.value.disabled) return
  if (!fieldLocation.value.trim()) { uni.showToast({ title: '请输入外勤地点', icon: 'none' }); return }
  if (!fieldReason.value.trim()) { uni.showToast({ title: '请输入外勤事由', icon: 'none' }); return }
  if (!scenePhotoUrl.value) { uni.showToast({ title: '请先拍摄现场照片', icon: 'none' }); return }
  submitting.value = true
  try {
    const res = await clockIn({
      gpsLat: userLat.value, gpsLng: userLng.value, address: currentAddr.value,
      isFieldWork: 1, fieldLocationName: fieldLocation.value.trim(),
      fieldReason: fieldReason.value.trim(), scenePhoto: scenePhotoUrl.value
    })
    if (res.code === 200) {
      uni.showToast({ title: '外勤打卡成功', icon: 'success' })
      showFieldModal.value = false
      fieldLocation.value = ''; fieldReason.value = ''; scenePhotoUrl.value = ''
      await loadTodayRecords()
      // 触发打卡成功事件，通知App.vue更新GPS追踪状态
      uni.$emit('clockSuccess', { clockType: res.data?.clockType || 1 })
    } else {
      uni.showToast({ title: res.msg || '打卡失败', icon: 'none' })
    }
  } catch(e) {
    uni.showToast({ title: e.msg || '打卡失败', icon: 'none' })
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
  } catch(e) { console.error(e) }
  getLocation()
  locationTimer = setInterval(getLocation, 5000)
  await loadAttendanceConfig()
  await loadTodayRecords()
}

// 可见性控制GPS轮询
watch(() => props.visible, (val) => {
  if (val) {
    getLocation()
    if (!locationTimer) locationTimer = setInterval(getLocation, 5000)
  } else {
    if (locationTimer) { clearInterval(locationTimer); locationTimer = null }
  }
})

onMounted(init)
onUnmounted(() => {
  if (timer) clearInterval(timer)
  if (locationTimer) clearInterval(locationTimer)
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
.clock-tab { display: flex; flex-direction: column; height: 100%; overflow: hidden; }

.security-warn { background: var(--error); padding: 16rpx 30rpx; text-align: center; border-radius: 16rpx; margin: 0 28rpx 8rpx; flex-shrink: 0; }
.warn-text { font-size: 24rpx; color: var(--text-inverse); font-weight: 700; }

.map-area { height: 28vh; margin: 0 28rpx; border-radius: 24rpx; overflow: hidden; box-shadow: var(--shadow-sm); flex-shrink: 0; position: relative; }
.clock-map { width: 100%; height: 100%; }

.info-panel {
  margin: 12rpx 28rpx 0; padding: 20rpx 28rpx; flex-shrink: 0;
  background: rgba(255,255,255,0.8); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 28px; border: 1px solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm);
}
.info-addr-wrap { display: flex; align-items: center; gap: 8rpx; }
.icon-location {
  width: 20rpx; height: 20rpx; position: relative; flex-shrink: 0;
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
.info-addr { font-size: 24rpx; color: var(--text-body); font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.info-meta { display: flex; align-items: center; margin-top: 8rpx; gap: 20rpx; }
.meta-item { display: flex; align-items: center; gap: 6rpx; }
.meta-dot { width: 12rpx; height: 12rpx; border-radius: 50%; }
.meta-dot.company { background: var(--error); }
.meta-dot.inrange { background: var(--cyan); }
.meta-dot.outrange { background: var(--warning); }
.meta-text { font-size: 20rpx; color: var(--text-label); font-weight: 600; }
.meta-text.text-ok { color: var(--cyan); }
.meta-text.dim { color: var(--text-muted); }

.scroll-content { flex: 1; padding: 0 28rpx 40rpx; box-sizing: border-box; }

.btn-area { display: flex; justify-content: center; margin: 24rpx 0 16rpx; }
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
.today-val.muted { color: var(--text-disabled); }
.today-tag { font-size: 20rpx; font-weight: 800; padding: 6rpx 16rpx; border-radius: 12rpx; flex-shrink: 0; border: 1rpx solid transparent; }
.today-tag.ok { background: var(--brand-bg); color: var(--brand); border-color: rgba(191,162,219,0.3); }
.today-tag.late { background: #fef2f2; color: var(--error); }
.today-tag.early { background: #fffbeb; color: var(--warning); }
.today-tag.absent { background: #fef2f2; color: var(--error); }
.today-tag.leave { background: #f0f9ff; color: var(--info); }
.today-divider { height: 1rpx; background: var(--border-light); }
.today-footer { padding: 18rpx 0; border-top: 1rpx solid var(--border-light); text-align: center; }
.today-footer-text { font-size: 22rpx; color: var(--text-muted); font-weight: 600; }

.field-modal {
  position: fixed; inset: 0; z-index: 999;
  background: rgba(15,23,42,0.5);
  display: flex; align-items: center; justify-content: center; padding: 40rpx;
}
.field-modal-content { background: var(--bg-card); border-radius: 24rpx; padding: 36rpx; width: 100%; }
.field-modal-title { font-size: 32rpx; font-weight: 800; color: var(--text-body); display: block; }
.field-modal-desc { font-size: 24rpx; color: var(--text-muted); margin-top: 8rpx; margin-bottom: 24rpx; display: block; }
.field-input { width: 100%; height: 84rpx; border: 2rpx solid var(--border); border-radius: 14rpx; padding: 0 24rpx; font-size: 28rpx; margin-bottom: 16rpx; box-sizing: border-box; background: var(--bg-input); }
.field-textarea { width: 100%; height: 150rpx; border: 2rpx solid var(--border); border-radius: 14rpx; padding: 18rpx 24rpx; font-size: 28rpx; margin-bottom: 16rpx; box-sizing: border-box; background: var(--bg-input); }
.field-photo-row { padding: 22rpx; background: #f0fdfa; border-radius: 14rpx; margin-bottom: 24rpx; border: 2rpx dashed #99f6e4; display: flex; align-items: center; gap: 12rpx; }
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
.field-photo-label { font-size: 26rpx; color: var(--cyan); font-weight: 700; }
.field-modal-btns { display: flex; gap: 16rpx; }
.field-cancel-btn { flex: 1; height: 84rpx; border-radius: 14rpx; border: 2rpx solid var(--border); background: var(--bg-card); font-size: 28rpx; color: var(--text-secondary); font-weight: 700; }
.field-confirm-btn { flex: 1; height: 84rpx; border-radius: 14rpx; border: none; background: var(--cyan); font-size: 28rpx; color: var(--text-inverse); font-weight: 700; }
.field-confirm-btn[disabled] { opacity: 0.5; }

/* ===== 暗色模式覆盖 ===== */
.dark-mode .exempt-card,
.dark-mode .info-panel,
.dark-mode .today-card,
.dark-mode .record-item,
.dark-mode .field-modal {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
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
