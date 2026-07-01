<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 blobs -->
    <view class="top-deco">
      <view class="deco-blob blob-1"></view>
      <view class="deco-blob blob-2"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-icon">
        <uni-icons type="refresh" :size="24" color="#ffffff"></uni-icons>
      </view>
      <view class="header-text">
        <text class="header-title">调休申请</text>
        <text class="header-sub">忙碌中的小憩，也要好好安排</text>
      </view>
    </view>

    <!-- 调休时间卡片 -->
    <view class="form-card">
      <view class="form-title">调休时间</view>

      <view class="quota-type-row">
        <view class="quota-option" :class="{ active: form.quotaType === 1 }" @click="setQuotaType(1)">
          <text>普通调休</text>
        </view>
        <view class="quota-option legal" :class="{ active: form.quotaType === 2 }" @click="setQuotaType(2)">
          <text>法定带薪假期</text>
        </view>
      </view>

      <view class="quota-summary" :class="{ legal: form.quotaType === 2 }">
        <view class="quota-main">
          <text class="quota-label">{{ selectedQuota.label }}</text>
          <text class="quota-month">{{ selectedQuotaMonth }}</text>
        </view>
        <view class="quota-values" v-if="!quotaLoading">
          <view class="quota-value-block">
            <text class="quota-num">{{ formatQuota(selectedQuota.remainingDays) }}</text>
            <text class="quota-unit">天可用</text>
          </view>
          <text class="quota-meta">已用 {{ formatQuota(selectedQuota.usedDays) }} 天 / 共 {{ formatQuota(selectedQuota.quotaDays) }} 天</text>
        </view>
        <text v-else class="quota-loading">额度加载中...</text>
      </view>

      <!-- 开始日期 -->
      <view class="date-row" @click="showStartPicker = true">
        <view class="date-label-wrap">
          <view class="date-dot start"></view>
          <text class="date-label">开始</text>
        </view>
        <view class="date-picker-display">
          <text class="date-value" :class="{ placeholder: !form.dayOffDate }">
            {{ form.dayOffDate || '选择日期' }}
          </text>
          <uni-icons type="arrowright" :size="20" color="#A197A8"></uni-icons>
        </view>
      </view>

      <view class="period-row" @click="showStartPeriodPicker = true">
        <text class="period-label">时段</text>
        <view class="period-value">
          <text>{{ startPeriodLabel }}</text>
          <uni-icons type="arrowright" :size="16" color="#A197A8"></uni-icons>
        </view>
      </view>

      <view class="divider">
        <view class="divider-line"></view>
        <view class="divider-icon">
          <uni-icons type="refresh" :size="20" color="#D4CEDA"></uni-icons>
        </view>
        <view class="divider-line"></view>
      </view>

      <!-- 结束日期 -->
      <view class="date-row" @click="showEndPicker = true">
        <view class="date-label-wrap">
          <view class="date-dot end"></view>
          <text class="date-label">结束</text>
        </view>
        <view class="date-picker-display">
          <text class="date-value" :class="{ placeholder: !form.dayOffEndDate }">
            {{ form.dayOffEndDate || '选择日期' }}
          </text>
          <uni-icons type="arrowright" :size="20" color="#A197A8"></uni-icons>
        </view>
      </view>

      <view class="period-row" @click="showEndPeriodPicker = true">
        <text class="period-label">时段</text>
        <view class="period-value">
          <text>{{ endPeriodLabel }}</text>
          <uni-icons type="arrowright" :size="16" color="#A197A8"></uni-icons>
        </view>
      </view>

      <!-- 天数展示 -->
      <view class="days-display" v-if="dayOffDays > 0">
        <view class="days-badge">
          <text class="days-num">{{ dayOffDays }}</text>
          <text class="days-unit">天调休</text>
        </view>
        <text class="days-hint">好好享受这段休息时光</text>
      </view>
    </view>

    <!-- 调休原因卡片 -->
    <view class="form-card">
      <view class="form-title">调休原因 <text class="required">*</text></view>
      <textarea
        v-model="form.reason"
        class="reason-input"
        placeholder="请输入申请原因，如：处理个人事务"
        :maxlength="500"
      />
      <text class="char-count">{{ (form.reason || '').length }}<text class="char-total">/500</text></text>
    </view>

    <!-- 提交按钮 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        <view class="btn-inner" v-if="!submitting">
          <uni-icons type="arrowup" :size="20" color="#FFFFFF"></uni-icons>
          <text>提交申请</text>
        </view>
        <view class="btn-inner" v-else>
          <view class="btn-loading">
            <view class="bdot"></view><view class="bdot"></view><view class="bdot"></view>
          </view>
          <text>提交中...</text>
        </view>
      </button>
    </view>

    <!-- 自定义日期选择器弹窗 -->
    <view class="picker-overlay" v-if="showStartPicker || showEndPicker" @click="closeDatePickers">
      <view class="date-picker-sheet" @click.stop>
        <view class="sheet-header">
          <text class="sheet-cancel" @click="closeDatePickers">取消</text>
          <text class="sheet-title">{{ showStartPicker ? '选择开始日期' : '选择结束日期' }}</text>
          <text class="sheet-confirm" @click="confirmDate">确定</text>
        </view>
        <view class="sheet-body">
          <view class="month-nav">
            <view class="nav-arrow" @click="changeCalMonth(-1)">
              <uni-icons type="arrowleft" :size="24" color="#70637A"></uni-icons>
            </view>
            <text class="cal-month-label">{{ calYear }}年{{ calMonth }}月</text>
            <view class="nav-arrow" @click="changeCalMonth(1)">
              <uni-icons type="arrowright" :size="24" color="#70637A"></uni-icons>
            </view>
          </view>
          <view class="weekday-row">
            <text v-for="w in ['日','一','二','三','四','五','六']" :key="w" class="weekday-cell">{{ w }}</text>
          </view>
          <view class="cal-grid">
            <view
              v-for="(cell, idx) in calCells"
              :key="idx"
              class="cal-cell"
              :class="{
                empty: !cell.day,
                disabled: cell.disabled,
                selected: cell.dateStr === (showStartPicker ? form.dayOffDate : form.dayOffEndDate),
                today: cell.isToday,
                conflict: cell.conflict
              }"
              @click="cell.day && !cell.disabled && selectCalDate(cell)"
            >
              <text class="cell-text">{{ cell.day || '' }}</text>
              <view v-if="cell.conflict" class="conflict-dot"></view>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 时段选择器弹窗 -->
    <view class="picker-overlay" v-if="showStartPeriodPicker || showEndPeriodPicker" @click="closePeriodPickers">
      <view class="period-picker-sheet" @click.stop>
        <view class="sheet-header">
          <text class="sheet-cancel" @click="closePeriodPickers">取消</text>
          <text class="sheet-title">{{ showStartPeriodPicker ? '开始时段' : '结束时段' }}</text>
          <text class="sheet-confirm" @click="confirmPeriod">确定</text>
        </view>
        <view class="sheet-body">
          <view class="period-options">
            <view
              v-for="opt in (showStartPeriodPicker ? startPeriodOptions : endPeriodOptions)"
              :key="opt.value"
              class="period-opt"
              :class="{ active: (showStartPeriodPicker ? selectedStartPeriod : selectedEndPeriod) === opt.value }"
              @click="showStartPeriodPicker ? (selectedStartPeriod = opt.value) : (selectedEndPeriod = opt.value)"
            >
              <view class="opt-indicator"></view>
              <text class="opt-text">{{ opt.label }}</text>
              <uni-icons v-if="(showStartPeriodPicker ? selectedStartPeriod : selectedEndPeriod) === opt.value" type="checkmarkempty" :size="18" color="#66BB6A"></uni-icons>
            </view>
          </view>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { addDayoff, getDayoffQuota } from '@/api/dayoff'
import { getOccupiedDates } from '@/api/leave'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const submitting = ref(false)
const occupiedDates = ref([])
const occupiedDateSet = computed(() => new Set(occupiedDates.value))
const dayOffQuota = ref({})
const quotaLoading = ref(false)

const form = ref({
  dayOffDate: '',
  dayOffEndDate: '',
  quotaType: 1,
  startPeriod: 3,
  endPeriod: 3,
  reason: ''
})

const startPeriodOptions = [
  { label: '上午', value: 1 },
  { label: '下午', value: 2 },
  { label: '全天', value: 3 }
]

const endPeriodOptions = [
  { label: '上午', value: 1 },
  { label: '下午', value: 2 },
  { label: '全天', value: 3 }
]

const showStartPicker = ref(false)
const showEndPicker = ref(false)
const showStartPeriodPicker = ref(false)
const showEndPeriodPicker = ref(false)
const calYear = ref(new Date().getFullYear())
const calMonth = ref(new Date().getMonth() + 1)
const selectedStartPeriod = ref(3)
const selectedEndPeriod = ref(3)

const startPeriodLabel = computed(() => startPeriodOptions.find(o => o.value === form.value.startPeriod)?.label || '全天')
const endPeriodLabel = computed(() => endPeriodOptions.find(o => o.value === form.value.endPeriod)?.label || '全天')
const selectedQuotaMonth = computed(() => (form.value.dayOffDate || todayStr.value).slice(0, 7))
const selectedQuota = computed(() => {
  const quota = dayOffQuota.value || {}
  if (form.value.quotaType === 2) {
    return {
      label: '法定带薪假期额度',
      quotaDays: quota.legalHolidayQuotaDays,
      usedDays: quota.legalHolidayUsedDays,
      remainingDays: quota.legalHolidayRemainingDays
    }
  }
  return {
    label: '普通调休额度',
    quotaDays: quota.normalQuotaDays,
    usedDays: quota.normalUsedDays,
    remainingDays: quota.normalRemainingDays
  }
})

const dayOffDays = computed(() => {
  if (!form.value.dayOffDate || !form.value.dayOffEndDate) return 0
  const start = new Date(form.value.dayOffDate)
  const end = new Date(form.value.dayOffEndDate)
  const sp = form.value.startPeriod || 3
  const ep = form.value.endPeriod || 3
  const pv = (p) => p === 3 ? 1 : 0.5
  const totalDays = Math.floor((end - start) / (1000 * 60 * 60 * 24)) + 1
  if (totalDays === 1) return sp === ep ? pv(sp) : Math.min(pv(sp) + pv(ep), 1)
  return Math.max(pv(sp) + pv(ep) + (totalDays - 2), 0)
})

const todayStr = computed(() => {
  const t = new Date()
  return `${t.getFullYear()}-${String(t.getMonth()+1).padStart(2,'0')}-${String(t.getDate()).padStart(2,'0')}`
})

const calCells = computed(() => {
  const year = calYear.value
  const month = calMonth.value
  const firstDay = new Date(year, month - 1, 1).getDay()
  const daysInMonth = new Date(year, month, 0).getDate()
  const cells = []
  for (let i = 0; i < firstDay; i++) cells.push({ day: 0, dateStr: '', disabled: true })
  for (let d = 1; d <= daysInMonth; d++) {
    const dateStr = `${year}-${String(month).padStart(2,'0')}-${String(d).padStart(2,'0')}`
    const isPast = dateStr < todayStr.value
    const isBeforeStart = showEndPicker.value && form.value.dayOffDate && dateStr < form.value.dayOffDate
    const isLegalCrossMonth = showEndPicker.value && form.value.quotaType === 2
      && form.value.dayOffDate && dateStr.slice(0, 7) !== form.value.dayOffDate.slice(0, 7)
    const isConflict = occupiedDateSet.value.has(dateStr)
    cells.push({
      day: d,
      dateStr,
      disabled: isPast || isConflict || isBeforeStart || isLegalCrossMonth,
      isToday: dateStr === todayStr.value,
      conflict: isConflict
    })
  }
  return cells
})

function changeCalMonth(delta) {
  calMonth.value += delta
  if (calMonth.value > 12) { calMonth.value = 1; calYear.value++ }
  if (calMonth.value < 1) { calMonth.value = 12; calYear.value-- }
}

function selectCalDate(cell) {
  if (showStartPicker.value) {
    if (form.value.dayOffEndDate && cell.dateStr > form.value.dayOffEndDate) {
      form.value.dayOffEndDate = ''
    }
    form.value.dayOffDate = cell.dateStr
    if (form.value.quotaType === 2 && form.value.dayOffEndDate
      && form.value.dayOffEndDate.slice(0, 7) !== form.value.dayOffDate.slice(0, 7)) {
      form.value.dayOffEndDate = ''
    }
    showStartPicker.value = false
    loadDayoffQuota()
  } else {
    if (form.value.dayOffDate && cell.dateStr < form.value.dayOffDate) {
      uni.showToast({ title: '结束日期不能早于开始日期', icon: 'none' })
      return
    }
    if (form.value.quotaType === 2 && form.value.dayOffDate
      && cell.dateStr.slice(0, 7) !== form.value.dayOffDate.slice(0, 7)) {
      uni.showToast({ title: '法定带薪假期调休暂不支持跨月', icon: 'none' })
      return
    }
    form.value.dayOffEndDate = cell.dateStr
    showEndPicker.value = false
  }
}

function setQuotaType(type) {
  form.value.quotaType = type
  if (type === 2 && form.value.dayOffDate && form.value.dayOffEndDate
    && form.value.dayOffDate.slice(0, 7) !== form.value.dayOffEndDate.slice(0, 7)) {
    form.value.dayOffEndDate = ''
  }
  loadDayoffQuota()
}

function closeDatePickers() { showStartPicker.value = false; showEndPicker.value = false }
function closePeriodPickers() { showStartPeriodPicker.value = false; showEndPeriodPicker.value = false }

function confirmDate() { closeDatePickers() }
function confirmPeriod() {
  if (showStartPeriodPicker.value) form.value.startPeriod = selectedStartPeriod.value
  else form.value.endPeriod = selectedEndPeriod.value
  closePeriodPickers()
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

function formatQuota(value) {
  if (value === null || value === undefined || value === '') return '0'
  return value
}

function quotaToNumber(value) {
  const numberValue = Number(value)
  return Number.isFinite(numberValue) ? numberValue : 0
}

async function loadDayoffQuota() {
  try {
    quotaLoading.value = true
    const res = await getDayoffQuota(selectedQuotaMonth.value)
    dayOffQuota.value = res?.data || {}
  } catch (e) {
    console.error('获取调休额度失败', e)
    dayOffQuota.value = {}
  } finally {
    quotaLoading.value = false
  }
}

function validateQuotaBalance() {
  const remainingDays = quotaToNumber(selectedQuota.value.remainingDays)
  if (dayOffDays.value > remainingDays) {
    proxy.$modal.msgError(`${selectedQuota.value.label}不足，剩余${formatQuota(selectedQuota.value.remainingDays)}天`)
    return false
  }
  return true
}

async function handleSubmit() {
  if (!form.value.dayOffDate) { proxy.$modal.msgError('请选择开始日期'); return }
  if (!form.value.dayOffEndDate) { proxy.$modal.msgError('请选择结束日期'); return }
  if (form.value.quotaType === 2 && form.value.dayOffDate.slice(0, 7) !== form.value.dayOffEndDate.slice(0, 7)) {
    proxy.$modal.msgError('法定带薪假期调休暂不支持跨月，请按月份拆分提交')
    return
  }
  if (dayOffDays.value <= 0) { proxy.$modal.msgError('结束日期不能早于开始日期'); return }
  await loadDayoffQuota()
  if (!validateQuotaBalance()) return
  if (!form.value.reason || !form.value.reason.trim()) { proxy.$modal.msgError('请输入调休原因'); return }
  try {
    submitting.value = true
    const data = {
      dayOffDate: form.value.dayOffDate,
      dayOffEndDate: form.value.dayOffEndDate,
      quotaType: form.value.quotaType,
      startPeriod: form.value.startPeriod,
      endPeriod: form.value.endPeriod,
      dayOffDays: dayOffDays.value,
      reason: form.value.reason.trim()
    }
    const res = await addDayoff(data)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('调休申请提交成功')
      setTimeout(() => uni.navigateBack(), 1500)
    } else { proxy.$modal.msgError(res.msg || '提交失败') }
  } catch (e) { proxy.$modal.msgError(e.msg || e.message || '提交失败') }
  finally { submitting.value = false }
}

onMounted(() => {
  loadOccupiedDates()
  loadDayoffQuota()
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding: 20rpx 30rpx 40rpx;
  position: relative;
  overflow: hidden;
}

.top-deco {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}
.deco-blob { position: absolute; border-radius: 50%; filter: blur(80rpx); }
.blob-1 {
  width: 350rpx; height: 350rpx;
  background: #66BB6A;
  top: -80rpx; right: -80rpx;
  opacity: 0.1;
}
.blob-2 {
  width: 280rpx; height: 280rpx;
  background: #26C6DA;
  top: -60rpx; left: -120rpx;
  opacity: 0.08;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 10rpx) 4rpx 16rpx;
  position: relative;

  .header-icon {
    width: 88rpx; height: 88rpx;
    background: linear-gradient(135deg, #66BB6A 0%, #26C6DA 100%);
    border-radius: 24rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: 0 8rpx 24rpx rgba(102, 187, 106, 0.2);
  }

  .header-text {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  .header-title { font-size: 36rpx; font-weight: 700; color: var(--text-title); }
  .header-sub { font-size: 22rpx; color: var(--text-muted); }
}

.form-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  padding: 32rpx;
  margin-bottom: 20rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  animation: slideInUp 0.3s ease-out both;
  position: relative;

  .form-title {
    font-size: 30rpx;
    font-weight: 700;
    color: var(--text-title);
    margin-bottom: 24rpx;
    display: flex;
    align-items: center;
    gap: 4rpx;

    .required { color: var(--coral); font-size: 28rpx; }
  }
}

.quota-type-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16rpx;
  margin-bottom: 20rpx;
}

.quota-option {
  height: 72rpx;
  border-radius: var(--r-warm-md);
  border: 1rpx solid var(--border);
  background: rgba(255, 255, 255, 0.6);
  color: var(--text-secondary);
  font-size: 26rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;

  &.active {
    border-color: rgba(102, 187, 106, 0.55);
    background: rgba(102, 187, 106, 0.12);
    color: var(--success-warm);
  }

  &.legal.active {
    border-color: rgba(255, 138, 101, 0.55);
    background: rgba(255, 138, 101, 0.12);
    color: var(--coral);
  }
}

.quota-summary {
  margin-bottom: 20rpx;
  padding: 22rpx 24rpx;
  border-radius: var(--r-warm-md);
  border: 1rpx solid rgba(102, 187, 106, 0.16);
  background: rgba(102, 187, 106, 0.08);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;

  &.legal {
    border-color: rgba(255, 138, 101, 0.18);
    background: rgba(255, 138, 101, 0.08);

    .quota-num,
    .quota-unit {
      color: var(--coral);
    }
  }

  .quota-main {
    display: flex;
    flex-direction: column;
    gap: 6rpx;
    min-width: 0;
  }

  .quota-label {
    font-size: 26rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .quota-month,
  .quota-meta,
  .quota-loading {
    font-size: 22rpx;
    color: var(--text-muted);
  }

  .quota-values {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 6rpx;
    min-width: 210rpx;
  }

  .quota-value-block {
    display: flex;
    align-items: baseline;
    gap: 6rpx;
  }

  .quota-num {
    font-size: 42rpx;
    line-height: 1;
    font-weight: 800;
    color: var(--success-warm);
    font-variant-numeric: tabular-nums;
  }

  .quota-unit {
    font-size: 22rpx;
    color: var(--success-warm);
    font-weight: 700;
  }
}

.date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 0;

  .date-label-wrap {
    display: flex;
    align-items: center;
    gap: 12rpx;

    .date-dot {
      width: 16rpx; height: 16rpx;
      border-radius: 50%;

      &.start { background: var(--success-warm); box-shadow: 0 0 8rpx rgba(102, 187, 106, 0.3); }
      &.end { background: var(--coral); box-shadow: 0 0 8rpx rgba(255, 138, 101, 0.3); }
    }

    .date-label { font-size: 28rpx; color: var(--text-secondary); }
  }

  .date-picker-display {
    display: flex;
    align-items: center;
    gap: 8rpx;

    .date-value {
      font-size: 28rpx;
      color: var(--text-title);
      font-weight: 600;

      &.placeholder { color: var(--text-muted); font-weight: 400; }
    }

    .icon-chevron { color: #A197A8; }
  }
}

.period-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12rpx 0 12rpx 28rpx;

  .period-label { font-size: 24rpx; color: var(--text-muted); }

  .period-value {
    display: flex;
    align-items: center;
    gap: 8rpx;
    font-size: 26rpx;
    color: var(--text-secondary);
    font-weight: 500;

    .icon-chevron-sm { color: #A197A8; font-size: 24rpx; }
  }
}

.divider {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 8rpx 0 8rpx 28rpx;

  .divider-line { flex: 1; height: 1rpx; background: var(--border); }

  .divider-icon {
    color: #D4CEDA;
  }
}

.days-display {
  margin-top: 20rpx;
  padding: 20rpx;
  background: linear-gradient(135deg, rgba(102, 187, 106, 0.08) 0%, rgba(38, 198, 218, 0.08) 100%);
  border-radius: var(--r-warm-md);
  border: 1rpx solid rgba(102, 187, 106, 0.15);
  display: flex;
  align-items: center;
  justify-content: space-between;

  .days-badge {
    display: flex;
    align-items: baseline;
    gap: 6rpx;

    .days-num {
      font-size: 56rpx;
      font-weight: 800;
      color: var(--success-warm);
      font-variant-numeric: tabular-nums;
      line-height: 1;
    }

    .days-unit { font-size: 26rpx; color: var(--success-warm); font-weight: 500; }
  }

  .days-hint { font-size: 22rpx; color: var(--text-muted); }
}

.reason-input {
  width: 100%;
  height: 160rpx;
  background: var(--bg-inset);
  border-radius: var(--r-warm-md);
  padding: 24rpx;
  font-size: 28rpx;
  color: var(--text-title);
  box-sizing: border-box;
  border: 1rpx solid transparent;
  transition: border-color 0.2s;

  &:focus { border-color: var(--coral-border); }
}

.char-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: var(--text-muted);
  margin-top: 8rpx;

  .char-total { color: var(--text-disabled); }
}

.submit-area {
  padding: 10rpx 0 40rpx;

  .submit-btn {
    width: 100%;
    height: 100rpx;
    background: linear-gradient(135deg, #66BB6A 0%, #26C6DA 100%);
    border-radius: 50rpx;
    border: none;
    box-shadow: 0 8rpx 24rpx rgba(102, 187, 106, 0.2);
    display: flex;
    justify-content: center;
    align-items: center;

    &[disabled] { opacity: 0.6; }

    .btn-inner {
      display: flex;
      align-items: center;
      gap: 12rpx;

      text { font-size: 32rpx; font-weight: 700; color: #fff; }
    }

    .btn-loading {
      display: flex;
      gap: 6rpx;

      .bdot {
        width: 10rpx; height: 10rpx;
        background: rgba(255, 255, 255, 0.8);
        border-radius: 50%;
        animation: bounce 1s infinite;

        &:nth-child(2) { animation-delay: 0.2s; }
        &:nth-child(3) { animation-delay: 0.4s; }
      }
    }
  }
}

/* 日期选择器弹窗 */
.picker-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 999;
  display: flex;
  align-items: flex-end;
  animation: fadeIn 0.2s ease;

  .date-picker-sheet, .period-picker-sheet {
    width: 100%;
    background: var(--bg-card);
    border-radius: 32rpx 32rpx 0 0;
    padding-bottom: calc(env(safe-area-inset-bottom) + 20rpx);
    box-shadow: 0 -8rpx 40rpx rgba(0, 0, 0, 0.15);
    animation: slideUpSheet 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .sheet-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 28rpx 40rpx 20rpx;
    border-bottom: 1rpx solid var(--border);

    .sheet-cancel { font-size: 28rpx; color: var(--text-muted); }
    .sheet-title { font-size: 30rpx; font-weight: 700; color: var(--text-title); }
    .sheet-confirm { font-size: 28rpx; color: var(--success-warm); font-weight: 700; }
  }

  .sheet-body { padding: 24rpx 40rpx 40rpx; }
}

.month-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;

  .nav-arrow {
    width: 64rpx; height: 64rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    border-radius: 16rpx;
    background: var(--bg-inset);
    color: #70637A;
  }

  .cal-month-label { font-size: 32rpx; font-weight: 700; color: var(--text-title); }
}

.weekday-row {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 8rpx;

  .weekday-cell {
    text-align: center;
    font-size: 20rpx;
    color: var(--text-muted);
    padding: 8rpx 0;
    font-weight: 600;
  }
}

.cal-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4rpx;
}

.cal-cell {
  height: 80rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-radius: 16rpx;
  position: relative;
  transition: all 0.2s;

  &.empty { visibility: hidden; }
  &.disabled .cell-text { color: var(--text-disabled); }
  &.selected {
    background: linear-gradient(135deg, #66BB6A 0%, #26C6DA 100%);
    box-shadow: 0 4rpx 16rpx rgba(102, 187, 106, 0.25);
    .cell-text { color: #fff; font-weight: 700; }
  }
  &.today:not(.selected) {
    border: 2rpx solid var(--success-warm);
    .cell-text { color: var(--success-warm); font-weight: 600; }
  }
  &.conflict .conflict-dot {
    width: 6rpx; height: 6rpx;
    background: var(--coral);
    border-radius: 50%;
    position: absolute;
    bottom: 8rpx;
  }

  .cell-text { font-size: 26rpx; color: var(--text-secondary); font-weight: 500; }
}

/* 时段选择器 */
.period-options {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.period-opt {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 24rpx;
  background: var(--bg-inset);
  border-radius: var(--r-warm-md);
  border: 2rpx solid transparent;
  transition: all 0.2s;

  &.active {
    border-color: var(--success-warm);
    background: var(--success-warm-bg);
  }

  .opt-indicator {
    width: 20rpx; height: 20rpx;
    border-radius: 50%;
    border: 2rpx solid var(--border);
    transition: all 0.2s;
  }

  &.active .opt-indicator {
    border-color: var(--success-warm);
    background: var(--success-warm);
  }

  .opt-text { flex: 1; font-size: 28rpx; color: var(--text-title); font-weight: 500; }
}

/* 动画 */
@keyframes slideInUp {
  from { opacity: 0; transform: translateY(20rpx); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes slideUpSheet {
  from { transform: translateY(100%); }
  to { transform: translateY(0); }
}
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.5; }
  40% { transform: scale(1); opacity: 1; }
}

/* 暗色模式 */
.dark-mode {
  .blob-1 { opacity: 0.05; }
  .blob-2 { opacity: 0.04; }

  .form-card {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .days-display {
    background: linear-gradient(135deg, rgba(102, 187, 106, 0.08) 0%, rgba(38, 198, 218, 0.06) 100%);
    border-color: rgba(102, 187, 106, 0.12);
  }

  .date-picker-sheet, .period-picker-sheet {
    background: rgba(30, 41, 59, 0.95);
    backdrop-filter: blur(24px);
  }

  .month-nav .nav-arrow { background: rgba(255,255,255,0.05); }
  .period-opt { background: rgba(255,255,255,0.05); }
}

/* 图标样式 - 已迁移到 uni-icons */
</style>
