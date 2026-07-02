<template>
  <scroll-view scroll-y class="stats-tab" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
    <!-- 日历卡片 -->
    <view class="cal-card">
      <view class="cal-head">
        <text class="cal-month">{{ year }}年 {{ month }}月</text>
        <view class="cal-arrows">
          <view class="cal-arrow" @click="changeMonth(-1)"><text>‹</text></view>
          <view class="cal-arrow" :class="{ disabled: isFutureMonth }" @click="!isFutureMonth && changeMonth(1)"><text>›</text></view>
        </view>
      </view>
      <view class="cal-week"><text v-for="w in weekDays" :key="w">{{ w }}</text></view>
      <view class="cal-days">
        <view v-for="(day, idx) in calendarDays" :key="idx" class="cal-day"
          :class="{ 'is-today': day.isToday, 'is-current': day.isCurrentMonth, 'is-selected': day.dateStr === selectedDate }"
          @click="day.isCurrentMonth && selectDay(day)">
          <text class="day-num">{{ day.day }}</text>
          <view v-if="day.status" class="day-dot" :class="day.status"></view>
        </view>
      </view>
    </view>

    <!-- 统计概览 -->
    <view class="stats-row">
      <view class="stat-chip"><text class="stat-val normal">{{ stats.attendanceDays || 0 }}</text><text class="stat-lbl">出勤</text></view>
      <view class="stat-chip"><text class="stat-val late">{{ stats.lateCount || 0 }}</text><text class="stat-lbl">迟到</text></view>
      <view class="stat-chip"><text class="stat-val absent">{{ stats.absentCount || 0 }}</text><text class="stat-lbl">异常</text></view>
      <view class="stat-chip"><text class="stat-val leave">{{ stats.leaveDays || 0 }}</text><text class="stat-lbl">请假</text></view>
      <view class="stat-chip"><text class="stat-val total">{{ stats.totalRecords || 0 }}</text><text class="stat-lbl">总记录</text></view>
    </view>

    <!-- 近期记录 -->
    <view class="section-title">{{ selectedDate ? formatDateCN(selectedDate) : '近期记录' }}</view>
    <view v-if="displayRecords.length === 0" class="empty-tip"><text>暂无打卡记录</text></view>
    <view v-for="(item, index) in displayRecords" :key="index" class="record-card" :style="{ animationDelay: index * 0.05 + 's' }">
      <view class="record-icon" :class="item.statusClass">
        <view class="status-icon" :class="'icon-status-' + item.statusClass"></view>
      </view>
      <view class="record-body">
        <text class="record-title">{{ item.dateCN }} · {{ item.statusText }}{{ item.riskText ? ' · ' + item.riskText : '' }}</text>
        <text class="record-desc">{{ item.clockInTime || '--:--' }} 上班 — {{ item.clockOutTime || '--:--' }} 下班{{ item.duration ? ' · ' + item.duration : '' }}</text>
      </view>
    </view>
    <view v-if="selectedDate" class="back-all" @click="selectedDate = ''"><text>查看全部记录</text></view>
  </scroll-view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getMyMonthRecord } from '@/api/attendance'
import { getPersonalStatistics } from '@/api/statistics'
import { useUserStore } from '@/store/modules/user'
import { formatDeviceRisk } from '@/utils/attendanceRiskText'

const userStore = useUserStore()
const weekDays = ['日', '一', '二', '三', '四', '五', '六']
const refreshing = ref(false)

const year = ref(new Date().getFullYear())
const month = ref(new Date().getMonth() + 1)
const stats = ref({})
const monthRecords = ref([])
const selectedDate = ref('')

const isFutureMonth = computed(() => {
  const now = new Date()
  return year.value > now.getFullYear() || (year.value === now.getFullYear() && month.value >= now.getMonth() + 1)
})

const statusPriority = { 4: 7, 3: 6, 1: 5, 2: 4, 5: 3, 6: 2, 0: 1 }
const statusTextMap = { 0: '正常出勤', 1: '迟到', 2: '早退', 3: '缺卡', 4: '缺勤', 5: '请假', 6: '调休' }
const statusClassMap = { 0: 'ok', 1: 'late', 2: 'early', 3: 'absent', 4: 'absent', 5: 'leave', 6: 'dayoff' }

function extractDate(r) {
  return (r.clockDate || (r.clockTime ? String(r.clockTime) : '')).substring(0, 10)
}

function isOffRecord(record) {
  if (!record) return false
  const status = Number(record.status)
  const attendanceType = Number(record.attendanceType)
  return status === 5 || status === 6 || (status === 0 && attendanceType === 3)
}

function isLegalPaidHolidayRecord(record) {
  return record && Number(record.status) === 6
    && (Number(record.quotaType || 1) === 2 || String(record.remark || '').includes('法定带薪假期'))
}

function resolveStatusClass(status, records = []) {
  if (Number(status) === 6 && records.some(isLegalPaidHolidayRecord)) return 'legalPaidHoliday'
  return statusClassMap[status] || 'ok'
}

function resolveStatusText(status, records = []) {
  if (Number(status) === 6 && records.some(isLegalPaidHolidayRecord)) return '法定带薪假期'
  return statusTextMap[status] || '正常出勤'
}

function recordTimestamp(record) {
  if (!record || !record.clockTime) return 0
  const t = new Date(record.clockTime).getTime()
  return Number.isFinite(t) ? t : 0
}

function shouldReplaceRecord(current, candidate) {
  if (!current) return true
  const currentOff = isOffRecord(current)
  const candidateOff = isOffRecord(candidate)
  if (currentOff !== candidateOff) return currentOff && !candidateOff
  const currentTs = recordTimestamp(current)
  const candidateTs = recordTimestamp(candidate)
  if (candidateTs !== currentTs) return candidateTs > currentTs
  return Number(candidate.id || 0) > Number(current.id || 0)
}

function buildGroupedByDate(records) {
  const grouped = {}
  ;(records || []).forEach(r => {
    const date = extractDate(r)
    if (!date) return
    if (!grouped[date]) grouped[date] = { clockIn: null, clockOut: null }
    const clockType = Number(r.clockType)
    if (clockType === 1 && shouldReplaceRecord(grouped[date].clockIn, r)) {
      grouped[date].clockIn = r
    } else if (clockType === 2 && shouldReplaceRecord(grouped[date].clockOut, r)) {
      grouped[date].clockOut = r
    }
  })
  return grouped
}

const calendarDays = computed(() => {
  const days = []
  const firstDay = new Date(year.value, month.value - 1, 1)
  const lastDay = new Date(year.value, month.value, 0)
  const startWeekday = firstDay.getDay()
  const totalDays = lastDay.getDate()
  const today = new Date()

  const grouped = buildGroupedByDate(monthRecords.value)
  const dayStatusMap = {}
  Object.keys(grouped).forEach(date => {
    const slotRecords = [grouped[date].clockIn, grouped[date].clockOut].filter(Boolean)
    const slotStatuses = slotRecords.map(r => Number(r.status))
    if (!slotStatuses.length) return
    const worstStatus = slotStatuses.reduce((worst, s) => {
      return (statusPriority[s] || 0) > (statusPriority[worst] || 0) ? s : worst
    }, slotStatuses[0])
    dayStatusMap[date] = resolveStatusClass(worstStatus, slotRecords)
  })

  const prevLastDay = new Date(year.value, month.value - 1, 0).getDate()
  for (let i = startWeekday - 1; i >= 0; i--) {
    days.push({ day: prevLastDay - i, isCurrentMonth: false })
  }
  for (let d = 1; d <= totalDays; d++) {
    const isToday = d === today.getDate() && month.value === today.getMonth() + 1 && year.value === today.getFullYear()
    const dateStr = `${year.value}-${String(month.value).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const status = dayStatusMap[dateStr] || null
    days.push({ day: d, isCurrentMonth: true, isToday, status, dateStr })
  }
  const remaining = 42 - days.length
  for (let i = 1; i <= remaining; i++) {
    days.push({ day: i, isCurrentMonth: false })
  }
  return days
})

const allRecords = computed(() => {
  if (!monthRecords.value || monthRecords.value.length === 0) return []
  const grouped = buildGroupedByDate(monthRecords.value)
  return Object.entries(grouped)
    .sort((a, b) => b[0].localeCompare(a[0]))
    .map(([date, data]) => {
      const slotRecords = [data.clockIn, data.clockOut].filter(Boolean)
      const slotStatuses = slotRecords.map(r => Number(r.status))
      const s = slotStatuses.length
        ? slotStatuses.reduce((worst, st) => (statusPriority[st] || 0) > (statusPriority[worst] || 0) ? st : worst, slotStatuses[0])
        : 0
      const inTime = data.clockIn ? formatTime(data.clockIn.clockTime) : null
      const outTime = data.clockOut ? formatTime(data.clockOut.clockTime) : null
      const deviceRiskType = data.clockIn?.deviceRiskType || data.clockOut?.deviceRiskType || ''
      return {
        dateStr: date, dateCN: formatDateCN(date),
        clockInTime: inTime, clockOutTime: outTime, duration: calcDuration(inTime, outTime),
        statusText: resolveStatusText(s, slotRecords), statusClass: resolveStatusClass(s, slotRecords),
        riskText: getDeviceRiskName(deviceRiskType)
      }
    })
})

const displayRecords = computed(() => {
  if (selectedDate.value) return allRecords.value.filter(r => r.dateStr === selectedDate.value)
  return allRecords.value
})

function formatTime(t) {
  if (!t) return null
  if (t.includes(' ')) return t.split(' ')[1].substring(0, 5)
  if (t.includes('T')) return t.split('T')[1].substring(0, 5)
  return t.substring(0, 5)
}
function formatDateCN(d) {
  if (!d) return ''
  const p = d.split('-')
  return `${Number.parseInt(p[1])}月${Number.parseInt(p[2])}日`
}
function getDeviceRiskName(type) {
  return type ? formatDeviceRisk(type, '疑似异常设备') : ''
}
function calcDuration(inTime, outTime) {
  if (!inTime || !outTime) return ''
  const [ih, im] = inTime.split(':').map(Number)
  const [oh, om] = outTime.split(':').map(Number)
  const mins = (oh * 60 + om) - (ih * 60 + im)
  if (mins <= 0) return ''
  const h = Math.floor(mins / 60), m = mins % 60
  return `${h}h${m > 0 ? m + 'm' : ''}`
}

function changeMonth(delta) {
  month.value += delta
  if (month.value > 12) { month.value = 1; year.value++ }
  if (month.value < 1) { month.value = 12; year.value-- }
  selectedDate.value = ''
  loadData()
}
function selectDay(day) {
  if (!day.dateStr) return
  selectedDate.value = selectedDate.value === day.dateStr ? '' : day.dateStr
}

async function loadData() {
  const monthStr = `${year.value}-${String(month.value).padStart(2, '0')}`
  try {
    const res = await getMyMonthRecord(monthStr)
    const rows = res.rows || res.data || []
    monthRecords.value = Array.isArray(rows) ? rows : []
  } catch (e) { console.error('加载月度记录失败', e) }
  try {
    const userId = userStore.id
    if (userId) {
      const statsRes = await getPersonalStatistics(userId, monthStr)
      if (statsRes.data) stats.value = statsRes.data
    }
  } catch (e) { console.error('加载统计失败', e) }
}

async function onRefresh() {
  refreshing.value = true
  try { await loadData() } finally { setTimeout(() => { refreshing.value = false }, 500) }
}

onMounted(() => loadData())
</script>

<style scoped>
.stats-tab { height: 100%; padding: 0 28rpx 40rpx; box-sizing: border-box; }

.cal-card { background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border-radius: 32rpx; padding: 36rpx; border: 1px solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm); transition: all 0.3s ease; }
.cal-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 28rpx; }
.cal-month { font-size: 30rpx; font-weight: 800; color: var(--text-title); font-family: var(--font-mono); }
.cal-arrows { display: flex; gap: 16rpx; }
.cal-arrow { width: 64rpx; height: 64rpx; border-radius: 16rpx; background: rgba(255,255,255,0.5); backdrop-filter: blur(10px); border: 1px solid rgba(255,255,255,0.8); display: flex; justify-content: center; align-items: center; box-shadow: 0 2px 10px rgba(191,162,219,0.08); transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); }
.cal-arrow:active { transform: scale(0.9); }
.cal-arrow.disabled { opacity: 0.3; pointer-events: none; }
.cal-arrow text { font-size: 36rpx; color: var(--text-muted); font-weight: 300; }

.cal-week { display: flex; margin-bottom: 20rpx; }
.cal-week text { flex: 1; text-align: center; font-size: 22rpx; color: var(--text-muted); font-weight: 800; opacity: 0.8; }

.cal-days { display: flex; flex-wrap: wrap; }
.cal-day { width: calc(100% / 7); height: 80rpx; display: flex; flex-direction: column; align-items: center; justify-content: center; position: relative; }
.day-num { font-size: 26rpx; color: var(--text-disabled); font-weight: 600; font-family: var(--font-mono); }
.is-current .day-num { color: var(--text-body); }
.is-today .day-num { background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #FFF; width: 52rpx; height: 52rpx; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-weight: 800; box-shadow: 0 6rpx 16rpx rgba(191,162,219,0.4); }
.is-selected .day-num { background: rgba(191,162,219,0.15); color: var(--brand); width: 52rpx; height: 52rpx; border-radius: 50%; display: flex; align-items: center; justify-content: center; border: 2rpx solid var(--brand-border); }

.day-dot { width: 8rpx; height: 8rpx; border-radius: 50%; position: absolute; bottom: 4rpx; }
.day-dot.ok { background: var(--success); }
.day-dot.late { background: var(--error); }
.day-dot.early { background: var(--warning); }
.day-dot.absent { background: var(--error); }
.day-dot.leave { background: var(--info); }
.day-dot.dayoff { background: var(--purple); }
.day-dot.legalPaidHoliday { background: #F97316; }

.stats-row { display: flex; gap: 16rpx; margin: 24rpx 0; }
.stat-chip { flex: 1; background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); border-radius: 20rpx; padding: 24rpx 0; text-align: center; border: 1px solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm); }
.stat-val { font-size: 40rpx; font-weight: 800; display: block; font-family: var(--font-mono); letter-spacing: -0.02em; }
.stat-val.normal { color: var(--success); }
.stat-val.late { color: var(--error); }
.stat-val.absent { color: var(--warning); }
.stat-val.leave { color: var(--info); }
.stat-val.total { color: var(--text-title); opacity: 0.8; }
.stat-lbl { font-size: 20rpx; color: var(--text-muted); font-weight: 700; margin-top: 4rpx; display: block; opacity: 0.8; }

.section-title { font-size: 30rpx; font-weight: 800; color: var(--text-title); margin-bottom: 20rpx; }

.record-card { display: flex; align-items: center; gap: 24rpx; padding: 28rpx; background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); border-radius: 28rpx; border: 1px solid rgba(255,255,255,0.6); box-shadow: var(--shadow-sm); margin-bottom: 20rpx; animation: slideUp 0.3s ease-out both; transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); }
.record-card:active { transform: scale(0.96); box-shadow: 0 4px 12px rgba(191,162,219,0.1); }
.record-icon { width: 80rpx; height: 80rpx; border-radius: 20rpx; display: flex; justify-content: center; align-items: center; flex-shrink: 0; }
.record-icon.ok { background: var(--success-bg); }
.record-icon.late { background: var(--error-bg); }
.record-icon.early { background: var(--warning-bg); }
.record-icon.absent { background: var(--error-bg); }
.record-icon.leave { background: var(--info-bg); }
.record-icon.dayoff { background: var(--purple-bg); }
.record-icon.legalPaidHoliday { background: rgba(249,115,22,0.12); }

.status-icon { width: 40rpx; height: 40rpx; position: relative; }

.icon-status-ok::before {
  content: ''; position: absolute; width: 32rpx; height: 32rpx;
  border: 3rpx solid var(--success); border-radius: 50%;
  left: 4rpx; top: 4rpx;
}
.icon-status-ok::after {
  content: ''; position: absolute; width: 14rpx; height: 8rpx;
  border-left: 3rpx solid var(--success); border-bottom: 3rpx solid var(--success);
  transform: rotate(-45deg); left: 13rpx; top: 14rpx;
}

.icon-status-late::before, .icon-status-early::before {
  content: ''; position: absolute; width: 28rpx; height: 28rpx;
  border: 3rpx solid var(--error); border-radius: 50%;
  left: 6rpx; top: 6rpx;
}
.icon-status-late::after, .icon-status-early::after {
  content: ''; position: absolute; width: 2rpx; height: 10rpx;
  background: var(--error); left: 19rpx; top: 10rpx;
}

.icon-status-absent::before {
  content: ''; position: absolute; width: 32rpx; height: 32rpx;
  border: 3rpx solid var(--error); border-radius: 50%;
  left: 4rpx; top: 4rpx;
}
.icon-status-absent::after {
  content: ''; position: absolute; width: 16rpx; height: 3rpx;
  background: var(--error); transform: rotate(45deg);
  left: 12rpx; top: 18rpx;
  box-shadow: 0 0 0 0 var(--error), 0 0 0 0 transparent,
              -11rpx 11rpx 0 0 var(--error);
}

.icon-status-leave::before {
  content: ''; position: absolute; width: 24rpx; height: 30rpx;
  border: 3rpx solid var(--info); border-radius: 4rpx;
  left: 8rpx; top: 5rpx;
}
.icon-status-leave::after {
  content: ''; position: absolute; width: 12rpx; height: 2rpx;
  background: var(--info); left: 14rpx; top: 16rpx;
  box-shadow: 0 5rpx 0 0 var(--info);
}

.icon-status-dayoff::before {
  content: ''; position: absolute; width: 20rpx; height: 20rpx;
  border: 3rpx solid var(--purple); border-radius: 50%;
  border-right-color: transparent; left: 10rpx; top: 10rpx;
  transform: rotate(-45deg);
}
.icon-status-dayoff::after {
  content: ''; position: absolute; width: 8rpx; height: 8rpx;
  border-top: 3rpx solid var(--purple); border-right: 3rpx solid var(--purple);
  transform: rotate(45deg); left: 22rpx; top: 8rpx;
}

.icon-status-legalPaidHoliday::before {
  content: ''; position: absolute; width: 20rpx; height: 20rpx;
  border: 3rpx solid #F97316; border-radius: 50%;
  border-right-color: transparent; left: 10rpx; top: 10rpx;
  transform: rotate(-45deg);
}
.icon-status-legalPaidHoliday::after {
  content: ''; position: absolute; width: 8rpx; height: 8rpx;
  border-top: 3rpx solid #F97316; border-right: 3rpx solid #F97316;
  transform: rotate(45deg); left: 22rpx; top: 8rpx;
}

.record-body { flex: 1; overflow: hidden; }
.record-title { font-size: 26rpx; font-weight: 700; color: var(--text-title); display: block; }
.record-desc { font-size: 22rpx; color: var(--text-muted); margin-top: 6rpx; font-weight: 500; display: block; }

.empty-tip { text-align: center; padding: 80rpx 0; color: var(--text-muted); font-size: 26rpx; }
.back-all { text-align: center; padding: 20rpx 0; }
.back-all text { font-size: 24rpx; color: var(--info); font-weight: 600; }

@keyframes slideUp { from { opacity: 0; transform: translateY(20rpx); } to { opacity: 1; transform: translateY(0); } }

/* ===== 暗色模式覆盖 ===== */
.dark-mode .cal-card,
.dark-mode .stat-chip,
.dark-mode .record-card {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
.dark-mode .cal-arrow {
  background: rgba(30,41,59,0.5);
  border-color: rgba(255,255,255,0.1);
}
</style>
