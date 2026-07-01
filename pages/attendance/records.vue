<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 blobs -->
    <view class="top-deco">
      <view class="glow-orb orb-1"></view>
      <view class="glow-orb orb-2"></view>
      <view class="glow-orb orb-3"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-glow"></view>
      <view class="header-icon">
        <uni-icons type="bars" :size="24" color="#ffffff"></uni-icons>
      </view>
      <view class="header-text">
        <text class="header-title">考勤打卡</text>
        <text class="header-sub">每一次准时，都是认真的自己</text>
      </view>
    </view>

    <!-- 日历卡片 -->
    <view class="cal-card">
      <!-- 卡片顶部光效 -->
      <view class="cal-card-glow"></view>

      <view class="cal-head">
        <text class="cal-month">{{ year }}年 {{ month }}月</text>
        <view class="cal-arrows">
          <view class="cal-arrow" @click="changeMonth(-1)">
            <uni-icons type="arrowleft" :size="20" color="#70637A"></uni-icons>
          </view>
          <view class="cal-arrow" :class="{ disabled: isFutureMonth }" @click="!isFutureMonth && changeMonth(1)">
            <uni-icons type="arrowright" :size="20" color="#70637A"></uni-icons>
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
            'is-selected': day.dateStr === selectedDate,
            'has-record': day.status
          }"
          @click="day.isCurrentMonth && selectDay(day)"
        >
          <view class="day-inner" :class="day.status">
            <text class="day-num">{{ day.day }}</text>
          </view>
          <view v-if="day.status && day.isCurrentMonth" class="day-dot" :class="day.status"></view>
        </view>
      </view>
    </view>

    <!-- 统计概览 - 艺术化展示 -->
    <view class="stats-row">
      <view class="stat-chip" v-for="(stat, idx) in statItems" :key="idx" :class="stat.type">
        <view class="stat-glow" :class="stat.type"></view>
        <text class="stat-val" :class="stat.type">{{ stats[stat.key] || 0 }}</text>
        <text class="stat-lbl">{{ stat.label }}</text>
      </view>
    </view>

    <!-- 近期记录标题 -->
    <view class="section-title">
      {{ selectedDate ? formatDateCN(selectedDate) + ' 打卡详情' : '近期打卡记录' }}
    </view>

    <!-- 空状态 -->
    <view v-if="displayRecords.length === 0" class="empty-state">
      <view class="empty-illustration">
        <uni-icons type="checkmarkempty" :size="48" color="rgba(255, 138, 101, 0.6)"></uni-icons>
      </view>
      <text class="empty-title">暂无打卡记录</text>
      <text class="empty-desc">{{ selectedDate ? '当天无需打卡' : '准时到达，开启美好一天' }}</text>
    </view>

    <!-- 记录卡片 -->
    <view
      v-for="(item, index) in displayRecords"
      :key="index"
      class="art-card"
      :class="'status-' + item.statusClass"
      :style="{ animationDelay: index * 0.05 + 's' }"
    >
      <!-- 顶部渐变条 -->
      <view class="card-top-bar" :class="item.statusClass"></view>

      <view class="card-body">
        <!-- 左侧艺术区 -->
        <view class="card-art">
          <view class="art-circle" :class="item.statusClass">
            <!-- 状态图标 -->
            <uni-icons v-if="item.statusClass === 'ok'" type="checkmarkempty" :size="24" color="#66BB6A"></uni-icons>
            <view v-else-if="item.statusClass === 'late'" class="icon-clock-circle"></view>
            <uni-icons v-else-if="item.statusClass === 'early'" type="close" :size="20" color="#FFB74D"></uni-icons>
            <uni-icons v-else-if="item.statusClass === 'absent'" type="close" :size="20" color="#EF4444"></uni-icons>
            <view v-else class="icon-clock-circle"></view>
          </view>
          <!-- 环形脉冲 -->
          <view class="art-ring" :class="item.statusClass"></view>
        </view>

        <!-- 中间内容 -->
        <view class="card-content">
          <view class="record-top">
            <text class="record-date">{{ item.dateCN }}</text>
            <view class="status-ring" :class="item.statusClass">
              <text class="ring-text">{{ item.statusText }}</text>
            </view>
          </view>

          <view class="record-times">
            <view class="time-block">
              <text class="time-label">上班</text>
              <text class="time-value">{{ item.clockInTime || '--:--' }}</text>
            </view>
            <view class="time-arrow">
              <uni-icons type="arrowright" :size="16" color="#A197A8"></uni-icons>
            </view>
            <view class="time-block">
              <text class="time-label">下班</text>
              <text class="time-value">{{ item.clockOutTime || '--:--' }}</text>
            </view>
            <view class="duration-badge" v-if="item.duration" :class="item.statusClass">
              <text>{{ item.duration }}</text>
            </view>
          </view>

          <view class="record-details">
            <view v-if="item.clockInRecord" class="detail-row">
              <text class="detail-label">上班方式</text>
              <view class="mode-tag" :class="getAttendanceModeClass(item.clockInRecord)">
                <text>{{ getAttendanceModeText(item.clockInRecord) }}</text>
              </view>
            </view>
            <view v-if="item.clockOutRecord" class="detail-row">
              <text class="detail-label">下班方式</text>
              <view class="mode-tag" :class="getAttendanceModeClass(item.clockOutRecord)">
                <text>{{ getAttendanceModeText(item.clockOutRecord) }}</text>
              </view>
            </view>

            <view v-if="isFieldRecord(item.clockInRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">上班外勤</text>
              </view>
              <text class="field-text">地点：{{ getFieldLocation(item.clockInRecord) }}</text>
              <text class="field-text">事由：{{ getFieldReason(item.clockInRecord) }}</text>
              <image
                v-if="item.clockInRecord.scenePhoto"
                class="scene-photo"
                :src="getScenePhotoUrl(item.clockInRecord.scenePhoto)"
                mode="aspectFill"
                @click="previewScenePhoto(item.clockInRecord.scenePhoto, item)"
              />
            </view>

            <view v-if="isLateRecord(item.clockInRecord)" class="field-section late-section">
              <view class="field-header">
                <text class="field-title">迟到说明</text>
              </view>
              <text class="field-text">原因：{{ getLateReason(item.clockInRecord) }}</text>
              <image
                v-if="item.clockInRecord.lateScenePhoto"
                class="scene-photo"
                :src="getScenePhotoUrl(item.clockInRecord.lateScenePhoto)"
                mode="aspectFill"
                @click="previewLateScenePhoto(item.clockInRecord.lateScenePhoto, item)"
              />
              <text v-else class="field-text">现场照片：历史记录未填写</text>
            </view>

            <view v-if="isDeviceProofRecord(item.clockInRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">{{ deviceProofTitle }}</text>
              </view>
              <text class="field-text">异常原因：{{ getDeviceRiskName(item.clockInRecord) }}</text>
              <text class="field-text" v-if="item.clockInRecord.deviceOwnerName">疑似归属：{{ item.clockInRecord.deviceOwnerName }}</text>
              <text class="field-text" v-if="item.clockInRecord.abnormalRemark">备注：{{ item.clockInRecord.abnormalRemark }}</text>
              <text class="field-text">处理状态：{{ getAbnormalProcessName(item.clockInRecord.abnormalProcessStatus) }}</text>
              <text class="field-text" v-if="item.clockInRecord.abnormalProcessRemark">处理意见：{{ item.clockInRecord.abnormalProcessRemark }}</text>
              <text class="field-text" v-if="item.clockInRecord.abnormalProcessTime">处理时间：{{ item.clockInRecord.abnormalProcessTime }}</text>
              <image
                class="scene-photo"
                :src="getScenePhotoUrl(item.clockInRecord.abnormalScenePhoto || item.clockInRecord.scenePhoto)"
                mode="aspectFill"
                @click="previewScenePhoto(item.clockInRecord.abnormalScenePhoto || item.clockInRecord.scenePhoto, item)"
              />
            </view>

            <view v-if="isLocationRiskRecord(item.clockInRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">位置环境风险</text>
              </view>
              <text class="field-text">异常结论：{{ getLocationRiskSummary(item.clockInRecord) }}</text>
            </view>

            <view v-if="isFieldRecord(item.clockOutRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">下班外勤</text>
              </view>
              <text class="field-text">地点：{{ getFieldLocation(item.clockOutRecord) }}</text>
              <text class="field-text">事由：{{ getFieldReason(item.clockOutRecord) }}</text>
              <image
                v-if="item.clockOutRecord.scenePhoto"
                class="scene-photo"
                :src="getScenePhotoUrl(item.clockOutRecord.scenePhoto)"
                mode="aspectFill"
                @click="previewScenePhoto(item.clockOutRecord.scenePhoto, item)"
              />
            </view>

            <view v-if="isDeviceProofRecord(item.clockOutRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">{{ deviceProofTitle }}</text>
              </view>
              <text class="field-text">异常原因：{{ getDeviceRiskName(item.clockOutRecord) }}</text>
              <text class="field-text" v-if="item.clockOutRecord.deviceOwnerName">疑似归属：{{ item.clockOutRecord.deviceOwnerName }}</text>
              <text class="field-text" v-if="item.clockOutRecord.abnormalRemark">备注：{{ item.clockOutRecord.abnormalRemark }}</text>
              <text class="field-text">处理状态：{{ getAbnormalProcessName(item.clockOutRecord.abnormalProcessStatus) }}</text>
              <text class="field-text" v-if="item.clockOutRecord.abnormalProcessRemark">处理意见：{{ item.clockOutRecord.abnormalProcessRemark }}</text>
              <text class="field-text" v-if="item.clockOutRecord.abnormalProcessTime">处理时间：{{ item.clockOutRecord.abnormalProcessTime }}</text>
              <image
                class="scene-photo"
                :src="getScenePhotoUrl(item.clockOutRecord.abnormalScenePhoto || item.clockOutRecord.scenePhoto)"
                mode="aspectFill"
                @click="previewScenePhoto(item.clockOutRecord.abnormalScenePhoto || item.clockOutRecord.scenePhoto, item)"
              />
            </view>

            <view v-if="isLocationRiskRecord(item.clockOutRecord)" class="field-section">
              <view class="field-header">
                <text class="field-title">位置环境风险</text>
              </view>
              <text class="field-text">异常结论：{{ getLocationRiskSummary(item.clockOutRecord) }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 选中日期时显示返回全部 -->
    <view v-if="selectedDate" class="back-all" @click="selectedDate = ''">
      <view class="back-btn">
        <uni-icons type="arrowleft" :size="16" color="#70637A"></uni-icons>
        <text>返回全部记录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { ref, computed, onMounted } from 'vue'
import { getMyMonthRecord } from '@/api/attendance'
import { getPersonalStatistics } from '@/api/statistics'
import { useUserStore } from '@/store/modules/user'
import config from '@/config'
import {
  formatAbnormalProcessStatus,
  formatDeviceRisk,
  formatLocationRiskConclusion
} from '@/utils/attendanceRiskText'

const userStore = useUserStore()
const weekDays = ['日', '一', '二', '三', '四', '五', '六']

const year = ref(new Date().getFullYear())
const month = ref(new Date().getMonth() + 1)
const stats = ref({})
const monthRecords = ref([])
const selectedDate = ref('')
const deviceProofTitle = '手机异常打卡'

const statItems = [
  { key: 'attendanceDays', label: '出勤', type: 'ok' },
  { key: 'lateCount', label: '迟到', type: 'late' },
  { key: 'absentCount', label: '异常', type: 'absent' },
  { key: 'leaveDays', label: '请假', type: 'leave' },
  { key: 'totalRecords', label: '总记录', type: 'total' }
]

const isFutureMonth = computed(() => {
  const now = new Date()
  return year.value > now.getFullYear() || (year.value === now.getFullYear() && month.value >= now.getMonth() + 1)
})

// 状态优先级: 缺勤>缺卡>迟到>早退>补卡>请假>调休>正常
const statusPriority = { 4: 7, 3: 6, 1: 5, 2: 4, makeup: 3.5, 5: 3, 6: 2, 0: 1 }
const statusTextMap = { 0: '正常', 1: '迟到', 2: '早退', 3: '缺卡', 4: '缺勤', 5: '请假', 6: '调休', makeup: '补卡' }
const statusClassMap = { 0: 'ok', 1: 'late', 2: 'early', 3: 'absent', 4: 'absent', 5: 'leave', 6: 'dayoff', makeup: 'makeup' }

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

function getRecordStatusKey(record) {
  if (!record) return 0
  return record.displayStatus === 'makeup' || record.makeupCorrected ? 'makeup' : Number(record.status)
}

function resolveStatusClass(status, records = []) {
  if (Number(status) === 6 && records.some(isLegalPaidHolidayRecord)) return 'legalPaidHoliday'
  return statusClassMap[status] || 'ok'
}

function resolveStatusText(status, records = []) {
  if (status === 'makeup') return '补卡'
  if (Number(status) === 6 && records.some(isLegalPaidHolidayRecord)) return '法定带薪假期'
  return statusTextMap[status] || '正常'
}

function isFieldRecord(record) {
  if (!record) return false
  return Number(record.isFieldWork) === 1 || Number(record.attendanceType) === 2
}

function isDeviceProofRecord(record) {
  if (!record || isFieldRecord(record)) return false
  if (record.deviceRiskType) return true
  return !!record.scenePhoto && String(record.remark || '').includes('deviceMismatch=1')
}

function isLocationRiskRecord(record) {
  if (!record) return false
  return String(record.riskTypes || '').split(',').includes('LOCATION_RISK')
}

function getLocationRiskSummary(record) {
  return formatLocationRiskConclusion(record)
}

function getDeviceRiskName(record) {
  return formatDeviceRisk(record, '手机异常打卡')
}

function getAbnormalProcessName(status) {
  return formatAbnormalProcessStatus(status)
}

function isExternalUrl(url) {
  return /^https?:\/\//i.test(url)
}

function getScenePhotoUrl(url) {
  if (!url) return ''
  if (isExternalUrl(url)) return url
  return `${config.baseUrl}${url}`
}

function collectScenePhotoUrls(item) {
  const urls = []
  const records = [item?.clockInRecord, item?.clockOutRecord]
  records.forEach(record => {
    if (record?.scenePhoto) {
      urls.push(getScenePhotoUrl(record.scenePhoto))
    }
  })
  return [...new Set(urls)]
}

function previewScenePhoto(scenePhoto, item) {
  const current = getScenePhotoUrl(scenePhoto)
  if (!current) return
  const urls = collectScenePhotoUrls(item)
  uni.previewImage({
    current,
    urls: urls.length ? urls : [current]
  })
}

function previewLateScenePhoto(scenePhoto, item) {
  previewScenePhoto(scenePhoto, item)
}

function isLateRecord(record) {
  return Number(record?.clockType) === 1 && Number(record?.status) === 1
}

function getLateReason(record) {
  if (!record) return '历史记录未填写'
  return record.lateReason || '历史记录未填写'
}

function getAttendanceModeText(record) {
  if (!record) return ''
  if (isFieldRecord(record)) return '外勤打卡'
  if (Number(record.attendanceType) === 3) return '系统记录'
  return '普通打卡'
}

function getAttendanceModeClass(record) {
  if (!record) return ''
  if (isFieldRecord(record)) return 'field'
  if (Number(record.attendanceType) === 3) return 'system'
  return 'normal'
}

function getFieldLocation(record) {
  if (!record) return '未记录地点'
  return record.fieldLocationName || record.address || '未记录地点'
}

function getFieldReason(record) {
  if (!record) return '未填写外勤事由'
  return record.fieldReason || '未填写外勤事由'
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
    const slotStatuses = slotRecords.map(getRecordStatusKey)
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
      const slotStatuses = slotRecords.map(getRecordStatusKey)
      const s = slotStatuses.length
        ? slotStatuses.reduce((worst, st) => (statusPriority[st] || 0) > (statusPriority[worst] || 0) ? st : worst, slotStatuses[0])
        : 0
      const inTime = data.clockIn ? formatTime(data.clockIn.clockTime) : null
      const outTime = data.clockOut ? formatTime(data.clockOut.clockTime) : null
      return {
        dateStr: date,
        dateCN: formatDateCN(date),
        clockInTime: inTime,
        clockOutTime: outTime,
        clockInRecord: data.clockIn,
        clockOutRecord: data.clockOut,
        duration: calcDuration(inTime, outTime),
        statusText: resolveStatusText(s, slotRecords),
        statusClass: resolveStatusClass(s, slotRecords)
      }
    })
})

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
  position: relative;
  overflow: hidden;
}

/* 顶部装饰 */
.top-deco {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}

.glow-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80rpx);
}

.orb-1 {
  width: 400rpx; height: 400rpx;
  background: #FF8A65;
  top: -100rpx; right: -100rpx;
  opacity: 0.12;
  animation: orbFloat 8s ease-in-out infinite;
}

.orb-2 {
  width: 300rpx; height: 300rpx;
  background: #FFB74D;
  top: -50rpx; left: -150rpx;
  opacity: 0.1;
  animation: orbFloat 10s ease-in-out infinite 1s;
}

.orb-3 {
  width: 250rpx; height: 250rpx;
  background: #FF7043;
  top: 200rpx; left: 30%;
  opacity: 0.06;
  animation: orbFloat 12s ease-in-out infinite 2s;
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 10rpx) 4rpx 16rpx;
  position: relative;

  .header-glow {
    position: absolute;
    width: 120rpx; height: 120rpx;
    background: radial-gradient(circle, rgba(255, 138, 101, 0.25) 0%, transparent 70%);
    top: calc(var(--status-bar-height) - 10rpx);
    left: 30rpx;
    border-radius: 50%;
    animation: pulse 3s ease-in-out infinite;
    pointer-events: none;
  }

  .header-icon {
    width: 88rpx; height: 88rpx;
    background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
    border-radius: 24rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: 0 8rpx 24rpx rgba(255, 138, 101, 0.25);
    position: relative;
    z-index: 1;
  }

  .header-text {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  .header-title {
    font-size: 36rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .header-sub {
    font-size: 22rpx;
    color: var(--text-muted);
  }
}

/* 日历卡片 */
.cal-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  padding: 30rpx;
  border: 1rpx solid var(--border);
  box-shadow: var(--shadow-warm-sm);
  position: relative;
  overflow: hidden;

  .cal-card-glow {
    position: absolute;
    top: -60rpx; right: -60rpx;
    width: 200rpx; height: 200rpx;
    background: radial-gradient(circle, rgba(255, 138, 101, 0.1) 0%, transparent 70%);
    border-radius: 50%;
    pointer-events: none;
  }
}

.cal-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24rpx;
}

.cal-month {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--text-title);
}

.cal-arrows {
  display: flex;
  gap: 16rpx;
}

.cal-arrow {
  width: 64rpx;
  height: 64rpx;
  border-radius: 16rpx;
  background: var(--bg-inset);
  border: 1rpx solid var(--border);
  display: flex;
  justify-content: center;
  align-items: center;
  transition: all 0.2s;

  &.disabled { opacity: 0.3; pointer-events: none; }
  &:active:not(.disabled) { transform: scale(0.92); }
}

.cal-week {
  display: flex;
  margin-bottom: 12rpx;

  text {
    flex: 1;
    text-align: center;
    font-size: 20rpx;
    color: var(--text-muted);
    font-weight: 700;
  }
}

.cal-days {
  display: flex;
  flex-wrap: wrap;
}

.cal-day {
  width: calc(100% / 7);
  height: 88rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;

  .day-inner {
    width: 60rpx; height: 60rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all 0.2s;

    &.ok { background: rgba(102, 187, 106, 0.1); }
    &.makeup { background: rgba(124, 58, 237, 0.12); }
    &.late { background: rgba(255, 138, 101, 0.1); }
    &.early { background: rgba(255, 183, 77, 0.1); }
    &.absent { background: rgba(239, 68, 68, 0.1); }
    &.leave { background: rgba(78, 208, 178, 0.1); }
    &.dayoff { background: rgba(167, 139, 250, 0.1); }
    &.legalPaidHoliday { background: rgba(249, 115, 22, 0.12); }
  }

  .day-num {
    font-size: 26rpx;
    color: var(--text-disabled);
    font-weight: 500;
    transition: color 0.2s;
  }

  &.is-current .day-num { color: var(--text-secondary); }

  &.is-today {
    .day-inner {
      background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%) !important;
      box-shadow: 0 4rpx 20rpx rgba(255, 138, 101, 0.3);
    }
    .day-num {
      color: #fff !important;
      font-weight: 700;
    }
  }

  &.is-selected:not(.is-today) {
    .day-inner {
      background: var(--border);
    }
  }

  .day-dot {
    width: 8rpx;
    height: 8rpx;
    border-radius: 50%;
    position: absolute;
    bottom: 6rpx;

    &.ok { background: var(--success-warm); }
    &.makeup { background: #7C3AED; }
    &.late { background: var(--coral); }
    &.early { background: var(--amber); }
    &.absent { background: var(--error); }
    &.leave { background: var(--mint); }
    &.dayoff { background: #A78BFA; }
    &.legalPaidHoliday { background: #F97316; }
  }
}

/* 统计概览 */
.stats-row {
  display: flex;
  gap: 10rpx;
  margin: 20rpx 0;
}

.stat-chip {
  flex: 1;
  background: var(--bg-card);
  border-radius: var(--r-warm-md);
  padding: 18rpx 0;
  text-align: center;
  border: 1rpx solid var(--border);
  box-shadow: var(--shadow-warm-sm);
  transition: transform 0.2s;
  position: relative;
  overflow: hidden;

  &:active { transform: scale(0.96); }

  .stat-glow {
    position: absolute;
    top: 50%; left: 50%;
    width: 100rpx; height: 100rpx;
    transform: translate(-50%, -50%);
    border-radius: 50%;
    filter: blur(30rpx);
    opacity: 0.15;
    pointer-events: none;

    &.ok { background: var(--success-warm); }
    &.late { background: var(--coral); }
    &.absent { background: var(--amber); }
    &.leave { background: var(--mint); }
    &.total { background: var(--text-secondary); }
  }

  .stat-val {
    font-size: 34rpx;
    font-weight: 800;
    display: block;
    font-variant-numeric: tabular-nums;
    line-height: 1;
    position: relative;
    z-index: 1;

    &.ok { color: var(--success-warm); }
    &.late { color: var(--coral); }
    &.absent { color: var(--amber); }
    &.leave { color: var(--mint); }
    &.total { color: var(--text-secondary); }
  }

  .stat-lbl {
    font-size: 18rpx;
    color: var(--text-muted);
    font-weight: 700;
    margin-top: 6rpx;
    display: block;
    position: relative;
    z-index: 1;
  }
}

/* 区块标题 */
.section-title {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-title);
  margin-bottom: 16rpx;
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 0;
  animation: fadeIn 0.5s ease-out;

  .empty-illustration {
    position: relative;
    width: 200rpx;
    height: 200rpx;
    margin-bottom: 24rpx;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .empty-title {
    font-size: 30rpx;
    font-weight: 600;
    color: var(--text-title);
    margin-bottom: 8rpx;
  }

  .empty-desc {
    font-size: 24rpx;
    color: var(--text-muted);
    text-align: center;
  }
}

/* 艺术卡片 */
.art-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  margin-bottom: 16rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  overflow: hidden;
  animation: cardReveal 0.4s cubic-bezier(0.4, 0, 0.2, 1) both;
  transition: transform 0.2s;
  position: relative;

  &:active { transform: scale(0.98); }

  &.status-ok { --accent: var(--success-warm); --accent-rgb: 102, 187, 106; }
  &.status-makeup { --accent: #7C3AED; --accent-rgb: 124, 58, 237; }
  &.status-late { --accent: var(--coral); --accent-rgb: 255, 138, 101; }
  &.status-early { --accent: var(--amber); --accent-rgb: 255, 183, 77; }
  &.status-absent { --accent: var(--error); --accent-rgb: 239, 68, 68; }
  &.status-leave { --accent: var(--mint); --accent-rgb: 78, 208, 178; }
  &.status-dayoff { --accent: #A78BFA; --accent-rgb: 167, 139, 250; }
  &.status-legalPaidHoliday { --accent: #F97316; --accent-rgb: 249, 115, 22; }
}

.card-top-bar {
  height: 6rpx;
  background: linear-gradient(90deg, var(--accent) 0%, rgba(var(--accent-rgb), 0.4) 100%);
  opacity: 0.8;
}

.card-body {
  display: flex;
  align-items: stretch;
  padding: 20rpx 20rpx 20rpx 0;
}

.card-art {
  position: relative;
  width: 100rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  .art-circle {
    width: 72rpx; height: 72rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(var(--accent-rgb), 0.12);
    position: relative;
    z-index: 2;

    &.ok { background: rgba(102, 187, 106, 0.12); }
    &.makeup { background: rgba(124, 58, 237, 0.12); }
    &.late { background: rgba(255, 138, 101, 0.12); }
    &.early { background: rgba(255, 183, 77, 0.12); }
    &.absent { background: rgba(239, 68, 68, 0.12); }
    &.leave { background: rgba(78, 208, 178, 0.12); }
    &.dayoff { background: rgba(167, 139, 250, 0.12); }
    &.legalPaidHoliday { background: rgba(249, 115, 22, 0.12); }
  }

  .art-ring {
    position: absolute;
    width: 90rpx; height: 90rpx;
    border-radius: 50%;
    border: 2rpx solid var(--accent);
    opacity: 0;
    z-index: 1;
    animation: ringPulse 2.5s ease-out infinite;

    &.ok { border-color: var(--success-warm); }
    &.makeup { border-color: #7C3AED; }
    &.late { border-color: var(--coral); }
    &.early { border-color: var(--amber); }
    &.absent { border-color: var(--error); }
    &.leave { border-color: var(--mint); }
    &.dayoff { border-color: #A78BFA; }
    &.legalPaidHoliday { border-color: #F97316; }
  }
}

.card-content {
  flex: 1;
  padding-left: 8rpx;
}

.record-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}

.record-date {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-title);
}

.status-ring {
  width: 72rpx; height: 72rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  flex-shrink: 0;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: 50%;
    background: inherit;
    filter: blur(8rpx);
    opacity: 0.4;
  }

  .ring-text {
    font-size: 18rpx;
    font-weight: 700;
    position: relative;
    z-index: 1;
    text-align: center;
    line-height: 1.2;
  }

  &.ok {
    background: var(--success-warm-bg);
    color: var(--success-warm);
    &::before { background: var(--success-warm); }
  }
  &.makeup {
    background: rgba(124, 58, 237, 0.12);
    color: #7C3AED;
    &::before { background: #7C3AED; }
  }
  &.late {
    background: var(--coral-bg);
    color: var(--coral);
    &::before { background: var(--coral); }
  }
  &.early {
    background: var(--amber-bg);
    color: #E69500;
    &::before { background: var(--amber); }
  }
  &.absent {
    background: var(--status-rejected-bg);
    color: var(--error);
    &::before { background: var(--error); }
  }
  &.leave {
    background: var(--mint-bg);
    color: var(--mint);
    &::before { background: var(--mint); }
  }
  &.dayoff {
    background: rgba(167, 139, 250, 0.12);
    color: #A78BFA;
    &::before { background: #A78BFA; }
  }
  &.legalPaidHoliday {
    width: 132rpx;
    border-radius: 999rpx;
    background: rgba(249, 115, 22, 0.12);
    color: #F97316;
    &::before { background: #F97316; }
  }
}

.record-times {
  display: flex;
  align-items: center;
  gap: 10rpx;

  .time-block {
    display: flex;
    flex-direction: column;
    gap: 2rpx;

    .time-label {
      font-size: 18rpx;
      color: var(--text-muted);
    }

    .time-value {
      font-size: 26rpx;
      font-weight: 700;
      color: var(--text-title);
      font-variant-numeric: tabular-nums;
    }
  }

  .time-arrow {
    margin-top: 14rpx;
    color: var(--text-disabled);
  }

  .duration-badge {
    margin-left: auto;
    font-size: 20rpx;
    padding: 4rpx 12rpx;
    background: var(--bg-inset);
    border-radius: 8rpx;
    font-weight: 600;
    color: var(--text-muted);
    margin-top: 14rpx;

    &.ok { color: var(--success-warm); background: var(--success-warm-bg); }
    &.makeup { color: #7C3AED; background: rgba(124, 58, 237, 0.12); }
    &.late { color: var(--coral); background: var(--coral-bg); }
    &.early { color: #E69500; background: var(--amber-bg); }
    &.absent { color: var(--error); background: var(--status-rejected-bg); }
    &.leave { color: var(--mint); background: var(--mint-bg); }
    &.dayoff { color: #A78BFA; background: rgba(167, 139, 250, 0.12); }
    &.legalPaidHoliday { color: #F97316; background: rgba(249, 115, 22, 0.12); }
  }
}

.record-details {
  margin-top: 18rpx;
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.detail-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.detail-label {
  font-size: 22rpx;
  color: var(--text-muted);
}

.mode-tag {
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  font-size: 20rpx;
  font-weight: 600;
  line-height: 1;

  &.normal {
    color: #2563EB;
    background: rgba(37, 99, 235, 0.12);
  }

  &.field {
    color: var(--coral);
    background: var(--coral-bg);
  }

  &.system {
    color: #7C3AED;
    background: rgba(124, 58, 237, 0.12);
  }
}

.field-section {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 18rpx;
  border-radius: 20rpx;
  background: var(--bg-inset);
}

.field-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.field-title {
  font-size: 22rpx;
  font-weight: 700;
  color: var(--text-title);
}

.field-text {
  font-size: 22rpx;
  color: var(--text-secondary);
  line-height: 1.5;
}

.scene-photo {
  width: 100%;
  height: 220rpx;
  border-radius: 18rpx;
  background: rgba(15, 23, 42, 0.06);
}

/* 返回全部 */
.back-all {
  display: flex;
  justify-content: center;
  padding: 20rpx 0 40rpx;

  .back-btn {
    display: flex;
    align-items: center;
    gap: 8rpx;
    font-size: 26rpx;
    color: var(--coral);
    font-weight: 600;
  }
}

/* 动画 */
@keyframes orbFloat {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-20rpx) scale(1.05); }
}

@keyframes pulse {
  0%, 100% { opacity: 0.6; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.1); }
}

@keyframes ringPulse {
  0% { opacity: 0.6; transform: scale(0.9); }
  50% { opacity: 0.2; transform: scale(1.1); }
  100% { opacity: 0; transform: scale(1.3); }
}

@keyframes twinkle {
  0%, 100% { opacity: 0.4; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.3); }
}

@keyframes cardReveal {
  from { opacity: 0; transform: translateY(16rpx); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes breathe {
  0%, 100% { transform: scale(1); opacity: 0.8; }
  50% { transform: scale(1.03); opacity: 1; }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes drawCheck {
  from { stroke-dashoffset: 100; opacity: 0; }
  to { stroke-dashoffset: 0; opacity: 1; }
}

/* 暗色模式 */
.dark-mode {
  .orb-1 { opacity: 0.06; }
  .orb-2 { opacity: 0.05; }
  .orb-3 { opacity: 0.03; }

  .header-glow {
    background: radial-gradient(circle, rgba(255, 138, 101, 0.15) 0%, transparent 70%);
  }

  .cal-card, .stat-chip {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .art-card {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .art-circle.ok { background: rgba(102, 187, 106, 0.18); }
  .art-circle.makeup { background: rgba(124, 58, 237, 0.18); }
  .art-circle.late { background: rgba(255, 138, 101, 0.18); }
  .art-circle.early { background: rgba(255, 183, 77, 0.18); }
  .art-circle.absent { background: rgba(239, 68, 68, 0.18); }
  .art-circle.leave { background: rgba(78, 208, 178, 0.18); }
  .art-circle.dayoff { background: rgba(167, 139, 250, 0.18); }

  .duration-badge {
    background: rgba(255, 255, 255, 0.05);
  }
}

/* 图标样式 - 已迁移到 uni-icons */
.icon-clock-circle {
  width: 28rpx;
  height: 28rpx;
  border: 3rpx solid #26C6DA;
  border-radius: 50%;
  position: relative;
}
.icon-clock-circle::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 2rpx;
  height: 8rpx;
  background: #26C6DA;
  transform: translate(-50%, -100%);
}
.icon-clock-circle::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 2rpx;
  height: 6rpx;
  background: #26C6DA;
  transform: translate(-50%, -50%) rotate(90deg);
}
</style>
