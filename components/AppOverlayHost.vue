<template>
  <view class="app-overlay-host">
    <view v-if="pickerVisible" class="app-overlay-root" :style="rootStyle" @click="cancel">
      <view class="app-overlay-sheet" :class="{ compact: normalizedType === 'select' }" :style="sheetStyle" @click.stop>
        <view class="app-overlay-handle"></view>
        <view class="app-overlay-head">
          <text class="app-overlay-cancel" @click="cancel">取消</text>
          <text class="app-overlay-title">{{ titleText }}</text>
          <text class="app-overlay-confirm" @click="confirm">确定</text>
        </view>

        <view v-if="normalizedType === 'select'" class="app-overlay-options">
          <view
            v-for="(item, index) in normalizedOptions"
            :key="item.value ?? index"
            class="app-overlay-option"
            :class="{ active: isOptionActive(item) }"
            @click="selectedOption = item"
          >
            <text>{{ item.label }}</text>
            <text v-if="isOptionActive(item)" class="app-overlay-check">✓</text>
          </view>
        </view>

        <view v-else-if="normalizedType === 'month'" class="app-overlay-body">
          <view class="app-overlay-nav">
            <text class="app-overlay-nav-btn" @click="changeYear(-1)">‹</text>
            <text class="app-overlay-nav-title">{{ draftYear }}年</text>
            <text class="app-overlay-nav-btn" @click="changeYear(1)">›</text>
          </view>
          <view class="app-month-grid">
            <view
              v-for="month in 12"
              :key="month"
              class="app-month-cell"
              :class="{ active: draftMonth === month }"
              @click="draftMonth = month"
            >
              <text>{{ month }}月</text>
            </view>
          </view>
        </view>

        <view v-else-if="normalizedType === 'time'" class="app-overlay-body">
          <view class="app-time-grid">
            <view class="app-time-column">
              <text class="app-time-label">小时</text>
              <scroll-view scroll-y class="app-time-scroll">
                <view
                  v-for="hour in 24"
                  :key="hour"
                  class="app-time-item"
                  :class="{ active: draftHour === hour - 1 }"
                  @click="draftHour = hour - 1"
                >
                  {{ pad(hour - 1) }}
                </view>
              </scroll-view>
            </view>
            <view class="app-time-column">
              <text class="app-time-label">分钟</text>
              <scroll-view scroll-y class="app-time-scroll">
                <view
                  v-for="minute in minuteOptions"
                  :key="minute"
                  class="app-time-item"
                  :class="{ active: draftMinute === minute }"
                  @click="draftMinute = minute"
                >
                  {{ pad(minute) }}
                </view>
              </scroll-view>
            </view>
          </view>
        </view>

        <view v-else class="app-overlay-body">
          <view class="app-overlay-nav">
            <text class="app-overlay-nav-btn" @click="changeMonth(-1)">‹</text>
            <text class="app-overlay-nav-title">{{ draftYear }}年{{ draftMonth }}月</text>
            <text class="app-overlay-nav-btn" @click="changeMonth(1)">›</text>
          </view>
          <view class="app-week-row">
            <text v-for="item in weekLabels" :key="item">{{ item }}</text>
          </view>
          <view class="app-day-grid">
            <view
              v-for="(cell, index) in calendarCells"
              :key="index"
              class="app-day-cell"
              :class="{ empty: !cell.day, today: cell.isToday, active: cell.date === draftDate, disabled: cell.disabled }"
              @click="cell.day && !cell.disabled && (draftDate = cell.date)"
            >
              <text>{{ cell.day || '' }}</text>
            </view>
          </view>

          <view v-if="normalizedType === 'datetime'" class="app-datetime-time">
            <text>时间</text>
            <view class="app-datetime-actions">
              <text class="app-mini-step" @click="adjustTime(-60)">-1h</text>
              <text class="app-mini-step" @click="adjustTime(-minuteStepValue)">-{{ minuteStepValue }}m</text>
              <text class="app-time-value">{{ pad(draftHour) }}:{{ pad(draftMinute) }}</text>
              <text class="app-mini-step" @click="adjustTime(minuteStepValue)">+{{ minuteStepValue }}m</text>
              <text class="app-mini-step" @click="adjustTime(60)">+1h</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <view v-if="toastVisible" class="app-toast" :class="toastClass" :style="toastStyle">
      <text v-if="toastIcon" class="app-toast-icon">{{ toastIcon }}</text>
      <text class="app-toast-text">{{ toastContent }}</text>
    </view>

    <view v-if="loadingVisible" class="app-feedback-root" :style="rootStyle">
      <view class="app-loading-box">
        <view class="app-loading-spinner"></view>
        <text class="app-loading-text">{{ loadingContent }}</text>
      </view>
    </view>

    <view v-if="dialogVisible" class="app-feedback-root" :style="rootStyle">
      <view class="app-dialog-card">
        <text class="app-dialog-title">{{ dialogTitle }}</text>
        <text class="app-dialog-content">{{ dialogContent }}</text>
        <view class="app-dialog-actions" :class="{ single: !dialogShowCancel }">
          <button v-if="dialogShowCancel" class="app-dialog-btn ghost" @click="cancelDialog">{{ dialogCancelText }}</button>
          <button class="app-dialog-btn primary" @click="confirmDialog">{{ dialogConfirmText }}</button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import {
  cancelOverlayPicker,
  overlayState,
  registerOverlayHost,
  resolveOverlayDialog,
  resolveOverlayPicker
} from '@/utils/AppOverlayBus'

let unregister = null
const systemInfo = ref(getSystemInfo())
const draftYear = ref(new Date().getFullYear())
const draftMonth = ref(new Date().getMonth() + 1)
const draftDate = ref('')
const draftHour = ref(new Date().getHours())
const draftMinute = ref(0)
const selectedOption = ref(null)
const weekLabels = ['日', '一', '二', '三', '四', '五', '六']

const pickerVisible = computed(() => overlayState.picker.visible)
const config = computed(() => overlayState.picker.config || {})
const normalizedType = computed(() => config.value.fields === 'month' ? 'month' : (config.value.type || 'select'))
const minuteStepValue = computed(() => Math.max(1, Number(config.value.minuteStep || 5)))
const titleText = computed(() => config.value.title || ({
  select: '请选择',
  date: '选择日期',
  month: '选择月份',
  datetime: '选择时间',
  time: '选择时间'
}[normalizedType.value] || '请选择'))
const toastVisible = computed(() => overlayState.feedback.toast.visible)
const toastContent = computed(() => overlayState.feedback.toast.content)
const toastClass = computed(() => `app-toast--${overlayState.feedback.toast.type || 'none'}`)
const toastIcon = computed(() => ({
  success: '✓',
  error: '!',
  fail: '!',
  loading: ''
}[overlayState.feedback.toast.type] || ''))
const toastStyle = computed(() => {
  const top = (systemInfo.value.safeAreaInsets?.top || systemInfo.value.statusBarHeight || 0) + 14
  return { top: `${top}px` }
})
const loadingVisible = computed(() => overlayState.feedback.loading.visible)
const loadingContent = computed(() => overlayState.feedback.loading.content)
const dialogVisible = computed(() => overlayState.feedback.dialog.visible)
const dialogTitle = computed(() => overlayState.feedback.dialog.title)
const dialogContent = computed(() => overlayState.feedback.dialog.content)
const dialogShowCancel = computed(() => overlayState.feedback.dialog.showCancel)
const dialogCancelText = computed(() => overlayState.feedback.dialog.cancelText)
const dialogConfirmText = computed(() => overlayState.feedback.dialog.confirmText)

const rootStyle = computed(() => ({
  width: `${systemInfo.value.windowWidth}px`,
  height: `${systemInfo.value.windowHeight}px`
}))

const sheetStyle = computed(() => {
  const bottom = systemInfo.value.safeAreaInsets?.bottom || 0
  return {
    paddingBottom: `${18 + bottom}px`
  }
})

const normalizedOptions = computed(() => (config.value.options || []).map((item, index) => {
  if (typeof item === 'string' || typeof item === 'number') {
    return { label: String(item), value: item, raw: item, index }
  }
  const rangeKey = config.value.rangeKey || 'label'
  const valueKey = config.value.valueKey || 'value'
  return {
    label: String(item?.[rangeKey] ?? item?.label ?? item?.name ?? item?.value ?? ''),
    value: item?.[valueKey] ?? item?.value ?? item?.id ?? index,
    raw: item,
    index
  }
}))

const minuteOptions = computed(() => {
  const list = []
  for (let value = 0; value < 60; value += minuteStepValue.value) list.push(value)
  return list
})

const calendarCells = computed(() => {
  const year = draftYear.value
  const month = draftMonth.value
  const first = new Date(year, month - 1, 1)
  const total = new Date(year, month, 0).getDate()
  const today = formatDate(new Date())
  const end = config.value.end || ''
  const cells = []
  for (let i = 0; i < first.getDay(); i += 1) cells.push({ day: 0 })
  for (let day = 1; day <= total; day += 1) {
    const date = `${year}-${pad(month)}-${pad(day)}`
    cells.push({ day, date, isToday: date === today, disabled: !!end && date > end })
  }
  return cells
})

watch(() => overlayState.picker.requestId, () => {
  if (overlayState.picker.visible) {
    systemInfo.value = getSystemInfo()
    syncDraft()
  }
})

onMounted(() => {
  unregister = registerOverlayHost()
})

onBeforeUnmount(() => {
  if (unregister) unregister()
})

function syncDraft() {
  const value = String(config.value.modelValue || '')
  if (normalizedType.value === 'select') {
    selectedOption.value = normalizedOptions.value.find(item => String(item.value) === String(value)) || null
    return
  }
  if (normalizedType.value === 'time') {
    const match = value.match(/^(\d{1,2}):(\d{1,2})/)
    draftHour.value = match ? Number(match[1]) : new Date().getHours()
    draftMinute.value = match ? Number(match[2]) : 0
    return
  }
  const parsed = parseDateValue(value)
  draftYear.value = parsed.year
  draftMonth.value = parsed.month
  draftDate.value = parsed.date
  draftHour.value = parsed.hour
  draftMinute.value = parsed.minute
}

function confirm() {
  const value = resolveDraftValue()
  resolveOverlayPicker(buildPayload(value))
}

function cancel() {
  cancelOverlayPicker()
}

function confirmDialog() {
  resolveOverlayDialog(true)
}

function cancelDialog() {
  resolveOverlayDialog(false)
}

function isOptionActive(item) {
  const target = selectedOption.value?.value ?? config.value.modelValue
  return String(item.value) === String(target)
}

function changeMonth(delta) {
  let month = draftMonth.value + delta
  let year = draftYear.value
  if (month < 1) {
    month = 12
    year -= 1
  } else if (month > 12) {
    month = 1
    year += 1
  }
  draftYear.value = year
  draftMonth.value = month
}

function changeYear(delta) {
  draftYear.value += delta
}

function adjustTime(deltaMinutes) {
  const total = draftHour.value * 60 + draftMinute.value + deltaMinutes
  const next = ((total % 1440) + 1440) % 1440
  draftHour.value = Math.floor(next / 60)
  draftMinute.value = next % 60
}

function resolveDraftValue() {
  switch (normalizedType.value) {
    case 'select':
      return selectedOption.value?.value ?? ''
    case 'month':
      return `${draftYear.value}-${pad(draftMonth.value)}`
    case 'time':
      return `${pad(draftHour.value)}:${pad(draftMinute.value)}`
    case 'datetime':
      return `${draftDate.value || formatDate(new Date(draftYear.value, draftMonth.value - 1, 1))} ${pad(draftHour.value)}:${pad(draftMinute.value)}:00`
    default:
      return draftDate.value || formatDate(new Date(draftYear.value, draftMonth.value - 1, 1))
  }
}

function buildPayload(value) {
  if (normalizedType.value === 'select') {
    return {
      value,
      item: selectedOption.value?.raw,
      index: selectedOption.value?.index ?? 0,
      event: { detail: { value: selectedOption.value?.index ?? 0 } }
    }
  }
  return { value, event: { detail: { value } } }
}

function parseDateValue(value) {
  const now = new Date()
  const match = value.match(/^(\d{4})-(\d{1,2})(?:-(\d{1,2}))?(?:[ T](\d{1,2}):(\d{1,2}))?/)
  const year = match ? Number(match[1]) : now.getFullYear()
  const month = match ? Number(match[2]) : now.getMonth() + 1
  const day = match && match[3] ? Number(match[3]) : now.getDate()
  const hour = match && match[4] ? Number(match[4]) : now.getHours()
  const minute = match && match[5] ? Number(match[5]) : 0
  return { year, month, date: `${year}-${pad(month)}-${pad(day)}`, hour, minute }
}

function formatDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function getSystemInfo() {
  try {
    return uni.getSystemInfoSync()
  } catch (e) {
    return { windowWidth: 375, windowHeight: 667, safeAreaInsets: { bottom: 0 } }
  }
}
</script>

<style lang="scss" scoped>
.app-overlay-host {
  position: fixed;
  left: 0;
  top: 0;
  width: 0;
  height: 0;
  pointer-events: none;
  z-index: 99999;
}

.app-overlay-root {
  position: fixed;
  left: 0;
  top: 0;
  z-index: 99999;
  display: flex;
  align-items: flex-end;
  background: rgba(15, 23, 42, 0.46);
  pointer-events: auto;
}

.app-toast {
  position: fixed;
  left: 50%;
  z-index: 100002;
  max-width: 620rpx;
  min-height: 72rpx;
  padding: 0 26rpx;
  border-radius: 999rpx;
  background: rgba(15, 23, 42, 0.92);
  box-shadow: 0 18rpx 42rpx rgba(15, 23, 42, 0.18);
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  pointer-events: none;
}

.app-toast--success {
  background: rgba(22, 101, 52, 0.94);
}

.app-toast--error,
.app-toast--fail {
  background: rgba(185, 28, 28, 0.94);
}

.app-toast-icon {
  width: 34rpx;
  height: 34rpx;
  border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
  font-size: 24rpx;
  font-weight: 900;
  line-height: 34rpx;
  text-align: center;
  flex-shrink: 0;
}

.app-toast-text {
  min-width: 0;
  color: #fff;
  font-size: 25rpx;
  font-weight: 800;
  line-height: 1.45;
  text-align: center;
  word-break: break-all;
}

.app-feedback-root {
  position: fixed;
  left: 0;
  top: 0;
  z-index: 100001;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 36rpx;
  box-sizing: border-box;
  pointer-events: auto;
}

.app-loading-box {
  min-width: 220rpx;
  min-height: 180rpx;
  padding: 34rpx 38rpx;
  border-radius: 28rpx;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 24rpx 60rpx rgba(15, 23, 42, 0.18);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 22rpx;
}

.app-loading-spinner {
  width: 52rpx;
  height: 52rpx;
  border-radius: 999rpx;
  border: 6rpx solid #dbeafe;
  border-top-color: #2563eb;
  animation: appOverlaySpin 0.9s linear infinite;
}

.app-loading-text {
  color: #111827;
  font-size: 26rpx;
  font-weight: 800;
  line-height: 1.4;
}

.app-dialog-card {
  width: 100%;
  max-width: 640rpx;
  padding: 34rpx 30rpx 26rpx;
  border-radius: 30rpx;
  background: #fff;
  box-shadow: 0 24rpx 72rpx rgba(15, 23, 42, 0.22);
  box-sizing: border-box;
}

.app-dialog-title {
  display: block;
  color: #111827;
  font-size: 32rpx;
  font-weight: 900;
  line-height: 1.35;
  text-align: center;
}

.app-dialog-content {
  display: block;
  margin-top: 18rpx;
  color: #475467;
  font-size: 27rpx;
  font-weight: 600;
  line-height: 1.65;
  text-align: center;
  word-break: break-all;
}

.app-dialog-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16rpx;
  margin-top: 30rpx;
}

.app-dialog-actions.single {
  grid-template-columns: 1fr;
}

.app-dialog-btn {
  height: 80rpx;
  line-height: 80rpx;
  border-radius: 20rpx;
  border: none;
  font-size: 27rpx;
  font-weight: 900;
}

.app-dialog-btn::after {
  display: none;
}

.app-dialog-btn.ghost {
  background: #f2f4f7;
  color: #475467;
}

.app-dialog-btn.primary {
  background: #2563eb;
  color: #fff;
}

@keyframes appOverlaySpin {
  to {
    transform: rotate(360deg);
  }
}

.app-overlay-sheet {
  width: 100%;
  max-height: 86vh;
  padding: 16rpx 28rpx 18px;
  border-radius: 30rpx 30rpx 0 0;
  background: #fff;
  box-sizing: border-box;
  box-shadow: 0 -16rpx 44rpx rgba(15, 23, 42, 0.14);
}

.app-overlay-sheet.compact {
  max-height: 72vh;
}

.app-overlay-handle {
  width: 72rpx;
  height: 8rpx;
  margin: 0 auto 18rpx;
  border-radius: 999rpx;
  background: #d0d5dd;
}

.app-overlay-head,
.app-overlay-nav,
.app-datetime-time,
.app-datetime-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
}

.app-overlay-head {
  height: 70rpx;
}

.app-overlay-title {
  color: #111827;
  font-size: 30rpx;
  font-weight: 900;
}

.app-overlay-cancel,
.app-overlay-confirm {
  min-width: 84rpx;
  color: #667085;
  font-size: 25rpx;
  font-weight: 800;
}

.app-overlay-confirm {
  color: #2563eb;
  text-align: right;
}

.app-overlay-body,
.app-overlay-options {
  margin-top: 14rpx;
}

.app-overlay-options {
  max-height: 58vh;
  overflow-y: auto;
}

.app-overlay-option {
  min-height: 88rpx;
  padding: 0 20rpx;
  border-bottom: 1rpx solid #f1f5f9;
  color: #111827;
  font-size: 27rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.app-overlay-option.active {
  color: #2563eb;
  background: #eff6ff;
}

.app-overlay-check {
  color: #2563eb;
  font-size: 28rpx;
  font-weight: 900;
}

.app-overlay-nav {
  height: 76rpx;
}

.app-overlay-nav-title {
  color: #111827;
  font-size: 29rpx;
  font-weight: 900;
}

.app-overlay-nav-btn {
  width: 72rpx;
  height: 60rpx;
  border-radius: 16rpx;
  background: #f2f4f7;
  color: #344054;
  font-size: 42rpx;
  line-height: 54rpx;
  text-align: center;
}

.app-week-row,
.app-day-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
}

.app-week-row {
  margin-top: 12rpx;
  color: #98a2b3;
  font-size: 22rpx;
  font-weight: 800;
  text-align: center;
}

.app-day-grid {
  gap: 8rpx;
  margin-top: 12rpx;
}

.app-day-cell {
  height: 68rpx;
  border-radius: 16rpx;
  color: #111827;
  font-size: 25rpx;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.app-day-cell.today {
  color: #2563eb;
  background: #eff6ff;
}

.app-day-cell.active {
  color: #fff;
  background: #2563eb;
}

.app-day-cell.disabled {
  color: #d0d5dd;
  background: #f8fafc;
}

.app-month-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14rpx;
  margin-top: 22rpx;
}

.app-month-cell {
  height: 86rpx;
  border: 1rpx solid #e5e7eb;
  border-radius: 18rpx;
  background: #f8fafc;
  color: #344054;
  font-size: 26rpx;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.app-month-cell.active {
  border-color: #2563eb;
  background: #eff6ff;
  color: #2563eb;
}

.app-time-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18rpx;
}

.app-time-label {
  display: block;
  margin-bottom: 10rpx;
  color: #667085;
  font-size: 22rpx;
  font-weight: 900;
  text-align: center;
}

.app-time-scroll {
  height: 420rpx;
  border: 1rpx solid #e5e7eb;
  border-radius: 18rpx;
  background: #f8fafc;
}

.app-time-item {
  height: 68rpx;
  color: #344054;
  font-size: 28rpx;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.app-time-item.active {
  color: #2563eb;
  background: #eff6ff;
}

.app-datetime-time {
  margin-top: 18rpx;
  padding: 18rpx;
  border-radius: 18rpx;
  background: #f8fafc;
  color: #667085;
  font-size: 24rpx;
  font-weight: 800;
}

.app-mini-step,
.app-time-value {
  min-width: 70rpx;
  height: 56rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.app-mini-step {
  background: #fff;
  color: #2563eb;
}

.app-time-value {
  color: #111827;
  font-size: 28rpx;
}
</style>
