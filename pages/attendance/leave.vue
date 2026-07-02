<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 -->
    <view class="top-decor">
      <view class="decor-blob blob-1"></view>
      <view class="decor-blob blob-2"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-icon">
        <uni-icons type="compose" :size="24" color="#ffffff"></uni-icons>
      </view>
      <view class="header-text">
        <text class="header-title">请假申请</text>
        <text class="header-sub">给忙碌的生活留一点空白</text>
      </view>
    </view>

    <!-- 请假类型选择 -->
    <view class="form-card type-card">
      <view class="card-label">请假类型</view>
      <view class="type-grid">
        <view
          v-for="t in leaveTypes"
          :key="t.value"
          class="type-item"
          :class="{ active: form.leaveType === t.value }"
          @click="selectLeaveType(t.value)"
        >
          <view class="type-dot" :style="{ background: t.color }"></view>
          <text class="type-name" :class="{ 'active-name': form.leaveType === t.value }">{{ t.label }}</text>
          <view v-if="form.leaveType === t.value" class="type-check">
            <uni-icons type="checkmarkempty" :size="16" color="#FFFFFF"></uni-icons>
          </view>
        </view>
      </view>
      <!-- 年假余额提示 -->
      <view v-if="form.leaveType === 3 && annualLeaveQuota !== null" class="quota-tip">
        <view class="quota-dot"></view>
        <view class="quota-body">
          <text class="quota-label">年假余额</text>
          <text class="quota-value">{{ annualLeaveQuota.remainingDays }}</text>
          <text class="quota-unit">天</text>
          <text class="quota-total">（共{{ annualLeaveQuota.totalDays }}天）</text>
        </view>
      </view>
    </view>

    <!-- 时间选择 -->
    <view class="form-card time-card">
      <view class="card-label">请假时间</view>
      <view class="time-grid">
        <view class="time-block" :class="{ selected: form.startDate }" @click="openPicker('start')">
          <view class="time-block-header">
            <text class="time-block-label">开始</text>
            <view class="time-block-icon" :class="{ active: form.startDate }">
              <uni-icons type="checkmarkempty" :size="14" :color="form.startDate ? '#FFFFFF' : '#A197A8'"></uni-icons>
            </view>
          </view>
          <text class="time-block-value" :class="{ placeholder: !form.startDate }">
            {{ form.startDate || '选择日期' }}
          </text>
        </view>
        <view class="time-arrow">
          <uni-icons type="arrowright" :size="20" color="#A197A8"></uni-icons>
        </view>
        <view class="time-block" :class="{ selected: form.endDate }" @click="openPicker('end')">
          <view class="time-block-header">
            <text class="time-block-label">结束</text>
            <view class="time-block-icon" :class="{ active: form.endDate }">
              <uni-icons type="checkmarkempty" :size="14" :color="form.endDate ? '#FFFFFF' : '#A197A8'"></uni-icons>
            </view>
          </view>
          <text class="time-block-value" :class="{ placeholder: !form.endDate }">
            {{ form.endDate || '选择日期' }}
          </text>
        </view>
      </view>
      <view class="period-grid">
        <view class="period-row" @click="openPeriodPicker('start')">
          <text class="period-label">开始时段</text>
          <view class="period-value">
            <text>{{ startPeriodLabel }}</text>
            <uni-icons type="arrowright" :size="16" color="#A197A8"></uni-icons>
          </view>
        </view>
        <view class="period-row" @click="openPeriodPicker('end')">
          <text class="period-label">结束时段</text>
          <view class="period-value">
            <text>{{ endPeriodLabel }}</text>
            <uni-icons type="arrowright" :size="16" color="#A197A8"></uni-icons>
          </view>
        </view>
      </view>
      <view v-if="form.startDate && form.endDate" class="days-summary">
        <view class="days-badge">
          <text class="days-num">{{ leaveDays }}</text>
          <text class="days-unit">天</text>
        </view>
        <text class="days-hint">请假天数（以审批结果为准）</text>
      </view>
    </view>

    <!-- 请假原因 -->
    <view class="form-card reason-card">
      <view class="card-label">请假原因</view>
      <view class="reason-wrap">
        <textarea
          v-model="form.reason"
          class="reason-input"
          placeholder="简短描述一下请假的原因..."
          :maxlength="500"
        />
        <view class="reason-footer">
          <text class="char-count" :class="{ warn: (form.reason || '').length > 450 }">
            {{ (form.reason || '').length }}/500
          </text>
        </view>
      </view>
    </view>

    <!-- 提交按钮 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting" :class="{ loading: submitting }">
        <text v-if="!submitting" class="btn-text">提交申请</text>
        <text v-else class="btn-text">提交中...</text>
      </button>
    </view>

    <!-- 自定义日期选择弹窗 -->
    <view class="picker-overlay" v-if="pickerVisible" @click="pickerVisible = false">
      <view class="picker-panel" :class="{ 'dark-mode': $isDark }" @click.stop>
        <!-- 顶部栏 -->
        <view class="picker-header">
          <view class="picker-cancel" @click="pickerVisible = false">取消</view>
          <view class="picker-title">选择日期</view>
          <view class="picker-confirm" @click="confirmPicker">确定</view>
        </view>
        <!-- 月份切换 -->
        <view class="picker-month">
          <view class="month-arrow" @click="changeMonth(-1)">
            <uni-icons type="arrowleft" :size="24" color="#70637A"></uni-icons>
          </view>
          <text class="month-label">{{ pickerYear }}年{{ pickerMonth + 1 }}月</text>
          <view class="month-arrow" @click="changeMonth(1)">
            <uni-icons type="arrowright" :size="24" color="#70637A"></uni-icons>
          </view>
        </view>
        <!-- 星期头 -->
        <view class="picker-week">
          <text v-for="d in ['日','一','二','三','四','五','六']" :key="d" class="week-item">{{ d }}</text>
        </view>
        <!-- 日期网格 -->
        <view class="picker-grid">
          <view
            v-for="(day, idx) in calendarDays"
            :key="idx"
            class="day-cell"
            :class="{
              'is-empty': !day,
              'is-disabled': day && isDisabledDay(day),
              'is-today': day && isToday(day),
              'is-selected': day && isSelected(day),
              'is-range-start': day && isRangeStart(day),
              'is-range-end': day && isRangeEnd(day),
              'is-in-range': day && isInRange(day)
            }"
            @click="day && !isDisabledDay(day) && selectDay(day)"
          >
            <text v-if="day">{{ day }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 时段选择弹窗 -->
    <view class="picker-overlay" v-if="periodPickerVisible" @click="periodPickerVisible = false">
      <view class="period-picker-sheet" :class="{ 'dark-mode': $isDark }" @click.stop>
        <view class="picker-header">
          <view class="picker-cancel" @click="periodPickerVisible = false">取消</view>
          <view class="picker-title">{{ periodPickerMode === 'start' ? '开始时段' : '结束时段' }}</view>
          <view class="picker-confirm" @click="confirmPeriodPicker">确定</view>
        </view>
        <view class="period-options">
          <view
            v-for="opt in periodOptions"
            :key="opt.value"
            class="period-opt"
            :class="{ active: selectedPeriod === opt.value }"
            @click="selectedPeriod = opt.value"
          >
            <view class="opt-indicator"></view>
            <text class="opt-text">{{ opt.label }}</text>
            <uni-icons v-if="selectedPeriod === opt.value" type="checkmarkempty" :size="18" color="#FF8A65"></uni-icons>
          </view>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { addLeave, getOccupiedDates } from '@/api/leave'
import request from '@/utils/request'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()

const submitting = ref(false)
const annualLeaveQuota = ref(null)
const occupiedDates = ref([])
const occupiedDateSet = computed(() => new Set(occupiedDates.value))

// 日期选择器
const pickerVisible = ref(false)
const pickerMode = ref('start') // 'start' | 'end'
const pickerYear = ref(new Date().getFullYear())
const pickerMonth = ref(new Date().getMonth())
const periodPickerVisible = ref(false)
const periodPickerMode = ref('start')
const selectedPeriod = ref(3)

const form = ref({
  leaveType: '',
  startDate: '',
  endDate: '',
  startPeriod: 3,
  endPeriod: 3,
  reason: ''
})

const leaveTypes = [
  { value: 2, label: '事假', color: '#FF8A65' },
  { value: 1, label: '病假', color: '#26C6DA' },
  { value: 3, label: '年假', color: '#66BB6A' },
  { value: 4, label: '婚假', color: '#FF7043' },
  { value: 5, label: '产假', color: '#FFB74D' }
]

const periodOptions = [
  { label: '上午', value: 1 },
  { label: '下午', value: 2 },
  { label: '全天', value: 3 }
]

const startPeriodLabel = computed(() => periodOptions.find(o => o.value === form.value.startPeriod)?.label || '全天')
const endPeriodLabel = computed(() => periodOptions.find(o => o.value === form.value.endPeriod)?.label || '全天')

// 计算当月日历天数
const calendarDays = computed(() => {
  const firstDay = new Date(pickerYear.value, pickerMonth.value, 1).getDay()
  const daysInMonth = new Date(pickerYear.value, pickerMonth.value + 1, 0).getDate()
  const days = []
  // 填充空格子
  for (let i = 0; i < firstDay; i++) days.push(null)
  // 当月日期
  for (let d = 1; d <= daysInMonth; d++) days.push(d)
  return days
})

function openPicker(mode) {
  pickerMode.value = mode
  if (mode === 'start' && form.value.startDate) {
    const [y, m] = form.value.startDate.split('-').map(Number)
    pickerYear.value = y
    pickerMonth.value = m - 1
  } else if (mode === 'end' && form.value.endDate) {
    const [y, m] = form.value.endDate.split('-').map(Number)
    pickerYear.value = y
    pickerMonth.value = m - 1
  } else {
    pickerYear.value = new Date().getFullYear()
    pickerMonth.value = new Date().getMonth()
  }
  pickerVisible.value = true
}

function changeMonth(delta) {
  pickerMonth.value += delta
  if (pickerMonth.value > 11) { pickerMonth.value = 0; pickerYear.value++ }
  if (pickerMonth.value < 0) { pickerMonth.value = 11; pickerYear.value-- }
}

function selectDay(day) {
  const dateStr = `${pickerYear.value}-${String(pickerMonth.value + 1).padStart(2,'0')}-${String(day).padStart(2,'0')}`
  if (pickerMode.value === 'start') {
    // 开始日期不能晚于已选结束日期
    if (form.value.endDate && dateStr > form.value.endDate) {
      form.value.endDate = ''
    }
    form.value.startDate = dateStr
  } else {
    // 结束日期不能早于已开始日期
    if (form.value.startDate && dateStr < form.value.startDate) {
      uni.showToast({ title: '结束日期不能早于开始日期', icon: 'none' })
      return
    }
    form.value.endDate = dateStr
  }
}

function confirmPicker() {
  pickerVisible.value = false
}

function openPeriodPicker(mode) {
  periodPickerMode.value = mode
  selectedPeriod.value = mode === 'start' ? form.value.startPeriod : form.value.endPeriod
  periodPickerVisible.value = true
}

function confirmPeriodPicker() {
  if (periodPickerMode.value === 'start') {
    form.value.startPeriod = selectedPeriod.value
  } else {
    form.value.endPeriod = selectedPeriod.value
  }
  periodPickerVisible.value = false
}

function isDisabledDay(day) {
  if (!day) return false
  const today = new Date()
  today.setHours(0,0,0,0)
  const date = new Date(pickerYear.value, pickerMonth.value, day)
  const dateStr = formatDateToString(date)
  if (date < today) return true
  if (pickerMode.value === 'end' && form.value.startDate && dateStr < form.value.startDate) return true
  return occupiedDateSet.value.has(dateStr)
}

function isToday(day) {
  if (!day) return false
  const today = new Date()
  return pickerYear.value === today.getFullYear()
    && pickerMonth.value === today.getMonth()
    && day === today.getDate()
}

function isSelected(day) {
  if (!day) return false
  const dateStr = `${pickerYear.value}-${String(pickerMonth.value + 1).padStart(2,'0')}-${String(day).padStart(2,'0')}`
  return pickerMode.value === 'start' ? dateStr === form.value.startDate : dateStr === form.value.endDate
}

function isRangeStart(day) {
  if (!day || !form.value.startDate || !form.value.endDate) return false
  const dateStr = `${pickerYear.value}-${String(pickerMonth.value + 1).padStart(2,'0')}-${String(day).padStart(2,'0')}`
  return dateStr === form.value.startDate
}

function isRangeEnd(day) {
  if (!day || !form.value.startDate || !form.value.endDate) return false
  const dateStr = `${pickerYear.value}-${String(pickerMonth.value + 1).padStart(2,'0')}-${String(day).padStart(2,'0')}`
  return dateStr === form.value.endDate
}

function isInRange(day) {
  if (!day || !form.value.startDate || !form.value.endDate) return false
  const dateStr = `${pickerYear.value}-${String(pickerMonth.value + 1).padStart(2,'0')}-${String(day).padStart(2,'0')}`
  return dateStr > form.value.startDate && dateStr < form.value.endDate
}

async function selectLeaveType(type) {
  form.value.leaveType = type
  if (type === 3) {
    await loadAnnualLeaveQuota()
  }
}

async function loadAnnualLeaveQuota() {
  try {
    const year = new Date().getFullYear()
    const res = await request({ url: `/system/annualLeave/quota/${year}`, method: 'get' })
    if (res.code === 200) annualLeaveQuota.value = res.data
  } catch (e) { console.error('获取年假余额失败', e) }
}

function formatDateToString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function normalizeDateString(value) {
  if (!value) return null
  if (value instanceof Date) return formatDateToString(value)
  if (typeof value === 'string') {
    const datePart = value.slice(0, 10)
    if (/^\d{4}-\d{2}-\d{2}$/.test(datePart)) return datePart
    const parsed = new Date(value)
    if (!Number.isNaN(parsed.getTime())) return formatDateToString(parsed)
  }
  return null
}

function normalizeDateList(list) {
  if (!Array.isArray(list)) return []
  const normalized = list.map(normalizeDateString).filter(Boolean)
  return Array.from(new Set(normalized))
}

async function loadOccupiedDates() {
  try {
    const res = await getOccupiedDates()
    const raw = res?.data || res?.rows || []
    occupiedDates.value = normalizeDateList(raw)
  } catch (e) { console.error('加载已占用日期失败', e) }
}

const leaveDays = computed(() => {
  if (!form.value.startDate || !form.value.endDate) return 0
  const start = new Date(form.value.startDate)
  const end = new Date(form.value.endDate)
  const sp = form.value.startPeriod || 3
  const ep = form.value.endPeriod || 3
  const periodVal = (period) => period === 3 ? 1 : 0.5
  const totalDays = Math.floor((end - start) / (1000 * 60 * 60 * 24)) + 1
  if (totalDays <= 0) return 0
  if (totalDays === 1) return sp === ep ? periodVal(sp) : Math.min(periodVal(sp) + periodVal(ep), 1)
  return Math.max(periodVal(sp) + periodVal(ep) + (totalDays - 2), 0)
})

function checkSubmitDeadline() {
  const now = new Date()
  const deadline = new Date(now)
  deadline.setHours(17, 30, 0, 0)
  return now >= deadline
}

async function handleSubmit() {
  if (!form.value.leaveType) { proxy.$modal.msgError('请选择请假类型'); return }
  if (!form.value.startDate || !form.value.endDate) { proxy.$modal.msgError('请选择请假时间'); return }
  if (leaveDays.value <= 0) { proxy.$modal.msgError('结束时间不能早于开始时间'); return }
  if (!form.value.reason || !form.value.reason.trim()) { proxy.$modal.msgError('请输入请假原因'); return }

  if (form.value.leaveType === 3) {
    if (!annualLeaveQuota.value) { proxy.$modal.msgError('无法获取年假余额，请重试'); return }
    if (leaveDays.value > annualLeaveQuota.value.remainingDays) {
      proxy.$modal.msgError(`年假余额不足，剩余${annualLeaveQuota.value.remainingDays}天`); return
    }
  }

  const isAfterSubmitDeadline = checkSubmitDeadline()
  if (isAfterSubmitDeadline) {
    uni.showModal({
      title: '提示',
      content: '当前提交时间已达到当天17:30，本次请假申请将提交给总经理审批。是否确认提交？',
      success: (res) => { if (res.confirm) submitLeaveApplication() }
    })
    return
  }
  submitLeaveApplication()
}

async function submitLeaveApplication() {
  try {
    submitting.value = true
    const res = await addLeave({
      leaveType: form.value.leaveType,
      startTime: form.value.startDate,
      endTime: form.value.endDate,
      startPeriod: form.value.startPeriod,
      endPeriod: form.value.endPeriod,
      reason: form.value.reason,
      leaveDays: leaveDays.value
    })
    if (res.code === 200) {
      proxy.$modal.msgSuccess('申请已发出，等待审批通过~')
      setTimeout(() => uni.navigateBack(), 1500)
    } else {
      proxy.$modal.msgError(res.msg || '提交失败')
    }
  } catch (e) {
    proxy.$modal.msgError('提交失败：' + (e.msg || '网络异常'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => { loadOccupiedDates() })
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding-bottom: env(safe-area-inset-bottom);
  position: relative;
}

/* 顶部装饰光晕 */
.top-decor {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}
.decor-blob { position: absolute; border-radius: 50%; filter: blur(80rpx); }
.blob-1 { width: 300rpx; height: 300rpx; background: rgba(255,138,101,0.12); top: -100rpx; right: -50rpx; }
.blob-2 { width: 250rpx; height: 250rpx; background: rgba(38,198,218,0.08); top: 0; left: -80rpx; }

/* 页面标题 */
.page-header {
  display: flex; align-items: center; gap: 24rpx;
  padding: 40rpx 40rpx 32rpx;
  position: relative; z-index: 1;
}
.header-icon {
  width: 88rpx; height: 88rpx; border-radius: 24rpx;
  background: var(--coral-bg); border: 1rpx solid var(--coral-border);
  display: flex; justify-content: center; align-items: center;
  box-shadow: var(--shadow-warm-sm);
}
.header-text { display: flex; flex-direction: column; gap: 4rpx; }
.header-title { font-size: 44rpx; font-weight: 800; color: var(--text-title); letter-spacing: -0.02em; }
.header-sub { font-size: 24rpx; color: var(--text-muted); font-weight: 500; }

/* 表单卡片 */
.form-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  padding: 32rpx;
  margin: 0 32rpx 24rpx;
  border: 0.5rpx solid var(--border);
  box-shadow: var(--shadow-warm-sm);
  position: relative; overflow: hidden;
}
.card-label { font-size: 28rpx; font-weight: 700; color: var(--text-title); margin-bottom: 24rpx; }

/* 类型选择 */
.type-grid { display: flex; justify-content: space-between; gap: 12rpx; }
.type-item {
  flex: 1; display: flex; flex-direction: column; align-items: center; gap: 10rpx;
  padding: 20rpx 0; border-radius: var(--r-warm-md);
  background: var(--bg-inset); border: 1.5rpx solid transparent;
  transition: all 0.25s ease; position: relative; cursor: pointer;
  &.active { border-color: var(--coral-border); background: var(--coral-bg); }
}
.type-dot { width: 40rpx; height: 40rpx; border-radius: 50%; transition: transform 0.25s ease; }
.type-item.active .type-dot { transform: scale(1.15); box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.15); }
.type-name { font-size: 24rpx; font-weight: 600; color: var(--text-muted); transition: color 0.2s; }
.type-name.active-name { color: var(--coral); }
.type-check {
  position: absolute; top: 8rpx; right: 8rpx;
  width: 32rpx; height: 32rpx; border-radius: 50%;
  background: var(--coral); display: flex; justify-content: center; align-items: center;
  animation: popIn 0.25s cubic-bezier(0.34,1.56,0.64,1);
}
.check-mark { font-size: 18rpx; color: #fff; font-weight: 700; }
@keyframes popIn { 0% { transform: scale(0); opacity: 0; } 100% { transform: scale(1); opacity: 1; } }

/* 年假余额提示 */
.quota-tip {
  margin-top: 24rpx; padding: 20rpx 24rpx;
  background: var(--amber-bg); border-radius: var(--r-warm-md);
  border: 1rpx solid rgba(255,183,77,0.2);
  display: flex; align-items: center; gap: 16rpx;
}
.quota-dot { width: 16rpx; height: 16rpx; border-radius: 50%; background: var(--amber); flex-shrink: 0; }
.quota-body { display: flex; align-items: baseline; gap: 6rpx; flex-wrap: wrap; }
.quota-label { font-size: 26rpx; color: var(--text-secondary); }
.quota-value { font-size: 36rpx; font-weight: 800; color: var(--amber); font-family: var(--font-mono); }
.quota-unit { font-size: 24rpx; color: var(--amber); font-weight: 600; }
.quota-total { font-size: 22rpx; color: var(--text-muted); margin-left: 8rpx; }

/* 时间选择 */
.time-grid { display: flex; align-items: center; gap: 16rpx; }
.time-block {
  flex: 1; background: var(--bg-inset); border-radius: var(--r-warm-md);
  padding: 20rpx 24rpx; border: 1.5rpx solid var(--border);
  transition: all 0.2s; min-height: 120rpx; box-sizing: border-box;
  display: flex; flex-direction: column; justify-content: center;
  cursor: pointer;
  &.selected { border-color: var(--coral); background: var(--coral-bg); }
}
.time-block-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8rpx; }
.time-block-label { font-size: 22rpx; color: var(--text-muted); font-weight: 600; }
.time-block-icon {
  font-size: 20rpx; color: var(--text-disabled); font-weight: 700;
  width: 32rpx; height: 32rpx; border-radius: 50%;
  background: var(--border); display: flex; justify-content: center; align-items: center;
  transition: all 0.2s;
  &.active { background: var(--coral); color: #fff; }
}
.time-block-value { font-size: 28rpx; font-weight: 700; color: var(--text-title); font-family: var(--font-mono); }
.time-block-value.placeholder { color: var(--text-disabled); font-weight: 400; font-size: 26rpx; }
.time-arrow { font-size: 28rpx; color: var(--text-muted); font-weight: 300; flex-shrink: 0; }

/* 时段选择 */
.period-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  margin-top: 16rpx;
}
.period-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 76rpx;
  padding: 0 22rpx;
  background: var(--bg-inset);
  border: 1rpx solid var(--border);
  border-radius: var(--r-warm-md);
  box-sizing: border-box;
}
.period-label { font-size: 24rpx; color: var(--text-muted); font-weight: 600; }
.period-value {
  display: flex;
  align-items: center;
  gap: 6rpx;
  font-size: 26rpx;
  color: var(--text-title);
  font-weight: 700;
}

/* 天数汇总 */
.days-summary { margin-top: 24rpx; display: flex; align-items: center; gap: 16rpx; padding: 16rpx 0; }
.days-badge {
  display: flex; align-items: baseline; gap: 4rpx;
  background: var(--coral-bg); border: 1rpx solid var(--coral-border);
  border-radius: var(--r-warm-md); padding: 8rpx 20rpx;
}
.days-num { font-size: 36rpx; font-weight: 800; color: var(--coral); font-family: var(--font-mono); }
.days-unit { font-size: 24rpx; color: var(--coral); font-weight: 600; }
.days-hint { font-size: 22rpx; color: var(--text-muted); }

/* 原因输入 */
.reason-wrap { position: relative; }
.reason-input {
  width: 100%; height: 200rpx; background: var(--bg-inset);
  border-radius: var(--r-warm-md); padding: 24rpx; font-size: 28rpx;
  color: var(--text-title); box-sizing: border-box;
  border: 1rpx solid var(--border); transition: border-color 0.2s;
  &::placeholder { color: var(--text-disabled); }
  &:focus { border-color: var(--coral-border); background: var(--bg-card); }
}
.reason-footer { display: flex; justify-content: flex-end; margin-top: 8rpx; }
.char-count { font-size: 22rpx; color: var(--text-disabled); &.warn { color: var(--warning); } }

/* 提交按钮 */
.submit-area { padding: 16rpx 32rpx 40rpx; }
.submit-btn {
  width: 100%; height: 100rpx;
  background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
  border-radius: var(--r-warm-xl); border: none;
  display: flex; justify-content: center; align-items: center;
  box-shadow: var(--shadow-warm-btn); transition: all 0.25s ease;
  &.loading { opacity: 0.7; }
  &:active { transform: scale(0.98); box-shadow: var(--shadow-warm-md); }
  &[disabled] { opacity: 0.5; }
}
.btn-text { font-size: 32rpx; font-weight: 700; color: #fff; letter-spacing: 0.02em; }

/* ==================== 自定义日期选择器 ==================== */
.picker-overlay {
  position: fixed; inset: 0; z-index: 999;
  background: rgba(0,0,0,0.4);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
  display: flex; align-items: flex-end;
  animation: fadeIn 0.2s ease;
}
@keyframes fadeIn { from { opacity: 0; } to { opacity: 1; } }

.picker-panel, .period-picker-sheet {
  width: 100%;
  background: var(--bg-card);
  border-radius: 32rpx 32rpx 0 0;
  padding-bottom: env(safe-area-inset-bottom);
  animation: slideUp 0.3s cubic-bezier(0.34,1.56,0.64,1);
  overflow: hidden;
}
@keyframes slideUp { from { transform: translateY(100%); } to { transform: translateY(0); } }

.picker-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 32rpx 40rpx 24rpx;
  border-bottom: 1rpx solid var(--border);
}
.picker-cancel {
  font-size: 28rpx; color: var(--text-muted); font-weight: 600;
  cursor: pointer; padding: 8rpx 0;
}
.picker-title { font-size: 32rpx; font-weight: 700; color: var(--text-title); }
.picker-confirm {
  font-size: 28rpx; color: var(--coral); font-weight: 700;
  cursor: pointer; padding: 8rpx 0;
}

.picker-month {
  display: flex; align-items: center; justify-content: center;
  gap: 40rpx; padding: 32rpx 0 24rpx;
}
.month-arrow {
  width: 64rpx; height: 64rpx; border-radius: 50%;
  background: var(--bg-inset); display: flex; justify-content: center; align-items: center;
  cursor: pointer; transition: all 0.2s;
  &:active { background: var(--border); transform: scale(0.95); }
  text { font-size: 40rpx; color: var(--text-title); font-weight: 300; line-height: 1; }
}
.month-label { font-size: 32rpx; font-weight: 700; color: var(--text-title); min-width: 200rpx; text-align: center; }

.picker-week {
  display: flex; padding: 0 24rpx 16rpx;
}
.week-item {
  flex: 1; text-align: center;
  font-size: 22rpx; font-weight: 700; color: var(--text-muted);
  padding: 8rpx 0;
}

.picker-grid {
  display: flex; flex-wrap: wrap;
  padding: 0 24rpx 32rpx;
  gap: 4rpx;
}
.day-cell {
  width: calc(14.28% - 4rpx);
  aspect-ratio: 1;
  display: flex; justify-content: center; align-items: center;
  border-radius: 50%;
  font-size: 28rpx; font-weight: 600; color: var(--text-title);
  transition: all 0.15s ease;
  cursor: pointer;

  &.is-empty { pointer-events: none; }
  &.is-disabled { color: var(--text-disabled); pointer-events: none; }
  &.is-today {
    color: var(--coral);
    &::after {
      content: '';
      position: absolute;
      width: 64rpx; height: 64rpx;
      border-radius: 50%; border: 2rpx solid var(--coral);
    }
  }
  &.is-selected, &.is-range-start, &.is-range-end {
    background: var(--coral) !important;
    color: #fff !important;
    border-radius: 50%;
  }
  &.is-in-range {
    background: var(--coral-bg);
    border-radius: 0;
    color: var(--coral);
  }
  &:not(.is-empty):not(.is-disabled):not(.is-selected):active {
    background: var(--bg-inset);
    transform: scale(0.9);
  }
}

/* 时段弹层 */
.period-options {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  padding: 28rpx 32rpx calc(env(safe-area-inset-bottom) + 28rpx);
}
.period-opt {
  display: flex;
  align-items: center;
  gap: 16rpx;
  min-height: 92rpx;
  padding: 0 24rpx;
  background: var(--bg-inset);
  border: 1.5rpx solid var(--border);
  border-radius: var(--r-warm-md);
  box-sizing: border-box;
}
.period-opt.active {
  background: var(--coral-bg);
  border-color: var(--coral-border);
}
.opt-indicator {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background: var(--text-disabled);
}
.period-opt.active .opt-indicator { background: var(--coral); }
.opt-text {
  flex: 1;
  font-size: 30rpx;
  color: var(--text-title);
  font-weight: 700;
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .type-card, .time-card, .reason-card { background: var(--bg-elevated); border-color: var(--border); }
  .type-item { background: var(--bg-inset); &.active { background: var(--coral-bg); border-color: var(--coral-border); } }
  .type-dot { background: var(--bg-inset); }
  .time-block, .period-row { background: var(--bg-inset); border-color: var(--border); }
  .time-block-value { color: var(--text-title); }
  .time-block-value.placeholder { color: var(--text-disabled); }
  .time-block-icon { background: var(--border); }
  .time-block-icon.active { background: var(--coral); }
  .reason-input { background: var(--bg-inset); border-color: var(--border); color: var(--text-title); &::placeholder { color: var(--text-disabled); } &:focus { border-color: var(--coral-border); } }
  .quota-tip { background: var(--amber-bg); border-color: rgba(255,213,79,0.2); }
  .days-badge { background: var(--coral-bg); border-color: var(--coral-border); }
  .picker-panel, .period-picker-sheet { background: var(--bg-elevated); }
  .picker-header { border-color: var(--border); }
  .picker-cancel { color: var(--text-muted); }
  .picker-title { color: var(--text-title); }
  .month-arrow { background: var(--bg-inset); text { color: var(--text-title); } }
  .month-label { color: var(--text-title); }
  .week-item { color: var(--text-muted); }
  .day-cell { color: var(--text-title); &.is-disabled { color: var(--text-disabled); } }
  .picker-overlay { background: rgba(0,0,0,0.6); }
  .period-opt { background: var(--bg-inset); border-color: var(--border); }
  .period-opt.active { background: var(--coral-bg); border-color: var(--coral-border); }
}

/* 图标样式 - 已迁移到 uni-icons */
</style>
