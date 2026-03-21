<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 日历卡片 -->
    <view class="cal-card">
      <view class="cal-head">
        <text class="cal-month">{{ year }}年 {{ month }}月</text>
        <view class="cal-arrows">
          <view class="cal-arrow" @click="changeMonth(-1)">
            <text>‹</text>
          </view>
          <view class="cal-arrow" :class="{ disabled: isFutureMonth }" @click="!isFutureMonth && changeMonth(1)">
            <text>›</text>
          </view>
        </view>
      </view>
      <view class="cal-week">
        <text v-for="w in weekDays" :key="w">{{ w }}</text>
      </view>
      <view class="cal-days">
        <view
          v-for="(day, idx) in calendarDays"
          :key="idx"
          class="cal-day"
          :class="{
            'is-today': day.isToday,
            'is-current': day.isCurrentMonth,
            'is-selected': day.dateStr === selectedDate
          }"
          @click="day.isCurrentMonth && selectDay(day)"
        >
          <text class="day-num">{{ day.day }}</text>
          <view v-if="day.status" class="day-dot" :class="day.status"></view>
        </view>
      </view>
    </view>

    <!-- 统计概览: 后端字段 attendanceDays/lateCount/absentCount/leaveDays/totalRecords -->
    <view class="stats-row">
      <view class="stat-chip">
        <text class="stat-val normal">{{ stats.attendanceDays || 0 }}</text>
        <text class="stat-lbl">出勤</text>
      </view>
      <view class="stat-chip">
        <text class="stat-val late">{{ stats.lateCount || 0 }}</text>
        <text class="stat-lbl">迟到</text>
      </view>
      <view class="stat-chip">
        <text class="stat-val absent">{{ stats.absentCount || 0 }}</text>
        <text class="stat-lbl">异常</text>
      </view>
      <view class="stat-chip">
        <text class="stat-val leave">{{ stats.leaveDays || 0 }}</text>
        <text class="stat-lbl">请假</text>
      </view>
      <view class="stat-chip">
        <text class="stat-val total">{{ stats.totalRecords || 0 }}</text>
        <text class="stat-lbl">总记录</text>
      </view>
    </view>

    <!-- 近期记录 -->
    <view class="section-title">{{ selectedDate ? formatDateCN(selectedDate) : '近期记录' }}</view>
    <view v-if="displayRecords.length === 0" class="empty-tip">
      <text>暂无打卡记录</text>
    </view>
    <view
      v-for="(item, index) in displayRecords"
      :key="index"
      class="record-card"
      :style="{ animationDelay: index * 0.05 + 's' }"
    >
      <view class="record-icon" :class="item.statusClass">
        <text class="icon-text">{{ item.statusIcon }}</text>
      </view>
      <view class="record-body">
        <text class="record-title">{{ item.dateCN }} · {{ item.statusText }}</text>
        <text class="record-desc">{{ item.clockInTime || '--:--' }} 上班 — {{ item.clockOutTime || '--:--' }} 下班{{ item.duration ? ' · ' + item.duration : '' }}</text>
      </view>
    </view>

    <!-- 选中日期时显示返回全部 -->
    <view v-if="selectedDate" class="back-all" @click="selectedDate = ''">
      <text>查看全部记录</text>
    </view>
  </view>
</template>

<script setup>
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { ref, computed, onMounted } from 'vue'
import { getMyMonthRecord } from '@/api/attendance'
import { getPersonalStatistics } from '@/api/statistics'
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()
const weekDays = ['日', '一', '二', '三', '四', '五', '六']

const year = ref(new Date().getFullYear())
const month = ref(new Date().getMonth() + 1)
const stats = ref({})
const monthRecords = ref([])
const selectedDate = ref('')

const isFutureMonth = computed(() => {
  const now = new Date()
  return year.value > now.getFullYear() || (year.value === now.getFullYear() && month.value >= now.getMonth() + 1)
})

// 状态优先级: 缺勤>缺卡>迟到>早退>请假>调休>正常
const statusPriority = { 4: 7, 3: 6, 1: 5, 2: 4, 5: 3, 6: 2, 0: 1 }
const statusCalMap = { 0: 'ok', 1: 'late', 2: 'early', 3: 'absent', 4: 'absent', 5: 'leave', 6: 'dayoff' }
const statusTextMap = { 0: '正常出勤', 1: '迟到', 2: '早退', 3: '缺卡', 4: '缺勤', 5: '请假', 6: '调休' }
const statusClassMap = { 0: 'ok', 1: 'late', 2: 'early', 3: 'absent', 4: 'absent', 5: 'leave', 6: 'dayoff' }
const statusIconMap = { 0: '✓', 1: '⏰', 2: '⏰', 3: '✗', 4: '✗', 5: '📋', 6: '🔄' }

// 日历天数
const calendarDays = computed(() => {
  const days = []
  const firstDay = new Date(year.value, month.value - 1, 1)
  const lastDay = new Date(year.value, month.value, 0)
  const startWeekday = firstDay.getDay()
  const totalDays = lastDay.getDate()
  const today = new Date()

  // 按日期分组，取最差状态
  const dayStatusMap = {}
  monthRecords.value.forEach(r => {
    const date = (r.clockDate || (r.clockTime ? String(r.clockTime) : '')).substring(0, 10)
    if (!date) return
    const s = Number(r.status)
    const prev = dayStatusMap[date]
    if (prev === undefined || (statusPriority[s] || 0) > (statusPriority[prev] || 0)) {
      dayStatusMap[date] = s
    }
  })

  // 上月填充
  const prevLastDay = new Date(year.value, month.value - 1, 0).getDate()
  for (let i = startWeekday - 1; i >= 0; i--) {
    days.push({ day: prevLastDay - i, isCurrentMonth: false })
  }

  // 当月
  for (let d = 1; d <= totalDays; d++) {
    const isToday = d === today.getDate() && month.value === today.getMonth() + 1 && year.value === today.getFullYear()
    const dateStr = `${year.value}-${String(month.value).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const worstStatus = dayStatusMap[dateStr]
    const status = worstStatus !== undefined ? (statusCalMap[worstStatus] || 'ok') : null
    days.push({ day: d, isCurrentMonth: true, isToday, status, dateStr })
  }

  // 下月填充
  const remaining = 42 - days.length
  for (let i = 1; i <= remaining; i++) {
    days.push({ day: i, isCurrentMonth: false })
  }
  return days
})

// 打卡记录 -> 按日期分组
const allRecords = computed(() => {
  if (!monthRecords.value || monthRecords.value.length === 0) return []
  const grouped = {}
  monthRecords.value.forEach(r => {
    const date = (r.clockDate || (r.clockTime ? String(r.clockTime) : '')).substring(0, 10)
    if (!date) return
    if (!grouped[date]) grouped[date] = { clockIn: null, clockOut: null, worstStatus: 0 }
    if (r.clockType === 1 || r.clockType === '1') grouped[date].clockIn = r
    else if (r.clockType === 2 || r.clockType === '2') grouped[date].clockOut = r
    const s = Number(r.status)
    if ((statusPriority[s] || 0) > (statusPriority[grouped[date].worstStatus] || 0)) {
      grouped[date].worstStatus = s
    }
  })

  return Object.entries(grouped)
    .sort((a, b) => b[0].localeCompare(a[0]))
    .map(([date, data]) => {
      const s = data.worstStatus
      const inTime = data.clockIn ? formatTime(data.clockIn.clockTime) : null
      const outTime = data.clockOut ? formatTime(data.clockOut.clockTime) : null
      return {
        dateStr: date,
        dateCN: formatDateCN(date),
        clockInTime: inTime,
        clockOutTime: outTime,
        duration: calcDuration(inTime, outTime),
        statusText: statusTextMap[s] || '正常出勤',
        statusClass: statusClassMap[s] || 'ok',
        statusIcon: statusIconMap[s] || '✓'
      }
    })
})

// 展示的记录（支持按日期筛选）
const displayRecords = computed(() => {
  if (selectedDate.value) {
    return allRecords.value.filter(r => r.dateStr === selectedDate.value)
  }
  return allRecords.value
})

function formatTime(timeStr) {
  if (!timeStr) return null
  if (timeStr.includes(' ')) return timeStr.split(' ')[1].substring(0, 5)
  if (timeStr.includes('T')) return timeStr.split('T')[1].substring(0, 5)
  return timeStr.substring(0, 5)
}

function formatDateCN(dateStr) {
  if (!dateStr) return ''
  const parts = dateStr.split('-')
  return `${Number.parseInt(parts[1])}月${Number.parseInt(parts[2])}日`
}

function calcDuration(inTime, outTime) {
  if (!inTime || !outTime) return ''
  const [ih, im] = inTime.split(':').map(Number)
  const [oh, om] = outTime.split(':').map(Number)
  const mins = (oh * 60 + om) - (ih * 60 + im)
  if (mins <= 0) return ''
  const h = Math.floor(mins / 60)
  const m = mins % 60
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
  } catch (e) {
    console.error('加载月度记录失败', e)
  }

  // 加载已批准的请假记录
  try {
    const { listLeave } = await import('@/api/leave')
    const leaveRes = await listLeave({ status: 1 })
    const leaveRows = leaveRes.rows || leaveRes.data || []
    if (Array.isArray(leaveRows) && leaveRows.length > 0) {
      leaveRows.forEach(leave => {
        if (!leave.startTime || !leave.endTime) return

        const start = new Date(leave.startTime.substring(0, 10))
        const end = new Date(leave.endTime.substring(0, 10))
        const currentMonth = new Date(monthStr + '-01')
        const nextMonth = new Date(year.value, month.value, 1)

        // 遍历请假的每一天
        for (let d = new Date(start); d <= end; d.setDate(d.getDate() + 1)) {
          if (d >= currentMonth && d < nextMonth) {
            const dateStr = d.toISOString().substring(0, 10)
            monthRecords.value.push({
              clockDate: dateStr,
              clockTime: dateStr + ' 00:00:00',
              status: 5,
              clockType: 1
            })
          }
        }
      })
    }
  } catch (e) {
    console.error('加载请假记录失败', e)
  }

  try {
    const userId = userStore.id
    if (userId) {
      const statsRes = await getPersonalStatistics(userId, monthStr)
      if (statsRes.data) stats.value = statsRes.data
    }
  } catch (e) {
    console.error('加载统计失败', e)
  }
}

onMounted(() => loadData())
onPullDownRefresh(async () => { await loadData(); uni.stopPullDownRefresh() })
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding: 20rpx 30rpx 40rpx;
}

/* 日历卡片 */
.cal-card {
  background: var(--bg-card);
  border-radius: 24rpx;
  padding: 30rpx;
  border: 1rpx solid var(--border);
  box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.02);
}
.cal-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28rpx;
}
.cal-month {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-title);
}
.cal-arrows {
  display: flex;
  gap: 16rpx;
}
.cal-arrow {
  width: 56rpx;
  height: 56rpx;
  border-radius: 14rpx;
  background: var(--bg-inset);
  border: 1rpx solid var(--border);
  display: flex;
  justify-content: center;
  align-items: center;

  &.disabled { opacity: 0.3; pointer-events: none; }

  text {
    font-size: 36rpx;
    color: var(--text-muted);
    font-weight: 300;
  }
}

/* 日历星期头 */
.cal-week {
  display: flex;
  margin-bottom: 16rpx;

  text {
    flex: 1;
    text-align: center;
    font-size: 20rpx;
    color: var(--text-muted);
    font-weight: 700;
  }
}

/* 日历天数 */
.cal-days {
  display: flex;
  flex-wrap: wrap;
}
.cal-day {
  width: calc(100% / 7);
  height: 80rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;

  .day-num {
    font-size: 24rpx;
    color: var(--text-disabled);
    font-weight: 500;
  }

  &.is-current .day-num { color: var(--text-secondary); }

  &.is-today .day-num {
    background: var(--brand);
    color: var(--text-inverse);
    width: 48rpx;
    height: 48rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 700;
    box-shadow: 0 4rpx 12rpx rgba(20,20,20,0.15);
  }

  &.is-selected .day-num {
    background: var(--border);
    width: 48rpx;
    height: 48rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .day-dot {
    width: 8rpx;
    height: 8rpx;
    border-radius: 50%;
    position: absolute;
    bottom: 4rpx;

    &.ok { background: var(--success); }
    &.late { background: var(--error); }
    &.early { background: var(--warning); }
    &.absent { background: var(--error); }
    &.leave { background: var(--info); }
    &.dayoff { background: var(--purple); }
  }
}

/* 统计概览 */
.stats-row {
  display: flex;
  gap: 12rpx;
  margin: 20rpx 0;
}
.stat-chip {
  flex: 1;
  background: var(--bg-card);
  border-radius: 16rpx;
  padding: 20rpx 0;
  text-align: center;
  border: 1rpx solid var(--border);
  box-shadow: 0 2rpx 6rpx rgba(0,0,0,0.02);

  .stat-val {
    font-size: 36rpx;
    font-weight: 800;
    display: block;

    &.normal { color: var(--success); }
    &.late { color: var(--error); }
    &.absent { color: var(--warning); }
    &.leave { color: var(--info); }
    &.total { color: var(--text-secondary); }
  }

  .stat-lbl {
    font-size: 20rpx;
    color: var(--text-muted);
    font-weight: 700;
    margin-top: 4rpx;
    display: block;
  }
}

/* 区块标题 */
.section-title {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-title);
  margin-bottom: 16rpx;
}

/* 记录卡片 */
.record-card {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 28rpx;
  background: var(--bg-card);
  border-radius: 24rpx;
  border: 1rpx solid var(--border);
  box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.02);
  margin-bottom: 16rpx;
  animation: slideUp 0.3s ease-out both;
}
.record-icon {
  width: 80rpx;
  height: 80rpx;
  border-radius: 20rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  flex-shrink: 0;

  &.ok { background: var(--success-bg); }
  &.late { background: var(--error-bg); }
  &.early { background: var(--warning-bg); }
  &.absent { background: var(--error-bg); }
  &.leave { background: var(--info-bg); }
  &.dayoff { background: var(--purple-bg); }

  .icon-text {
    font-size: 36rpx;
  }
}
.record-body {
  flex: 1;
  overflow: hidden;

  .record-title {
    font-size: 26rpx;
    font-weight: 700;
    color: var(--text-title);
    display: block;
  }

  .record-desc {
    font-size: 22rpx;
    color: var(--text-muted);
    margin-top: 6rpx;
    font-weight: 500;
    display: block;
  }
}

/* 空状态 & 返回全部 */
.empty-tip {
  text-align: center;
  padding: 80rpx 0;
  color: var(--text-muted);
  font-size: 26rpx;
}
.back-all {
  text-align: center;
  padding: 20rpx 0;

  text {
    font-size: 24rpx;
    color: var(--info);
    font-weight: 600;
  }
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20rpx); }
  to { opacity: 1; transform: translateY(0); }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .cal-card, .stat-chip {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }
}
</style>
