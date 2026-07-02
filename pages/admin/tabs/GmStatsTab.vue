<template>
  <scroll-view scroll-y class="gm-stats-tab" :class="{ 'dark-mode': $isDark }" refresher-enabled :refresher-triggered="refreshing" @refresherrefresh="onRefresh">
    <view class="hero-card">
      <view class="hero-head">
        <view>
          <text class="hero-tag">{{ t.heroTag }}</text>
          <text class="hero-title">{{ t.heroTitle }}</text>
          <text class="hero-subtitle">{{ heroSubtitle }}</text>
        </view>
        <view class="hero-tools">
          <view class="mode-switch">
            <view v-for="item in modeOptions" :key="item.value" class="mode-item" :class="{ active: mode === item.value }" @tap="changeMode(item.value)">
              <text class="mode-text">{{ item.label }}</text>
            </view>
          </view>
          <AppPickerField v-if="isMonthMode" v-model="month" type="month" title="选择统计月份" @change="onMonthChange">
            <view class="picker-pill"><text>{{ periodLabel }}</text></view>
          </AppPickerField>
          <AppPickerField v-else v-model="date" type="date" title="选择统计日期" @change="onDateChange">
            <view class="picker-pill"><text>{{ periodLabel }}</text></view>
          </AppPickerField>
        </view>
      </view>
      <view class="hero-stats">
        <view v-for="item in headlineCards" :key="item.label" class="hero-stat">
          <text class="hero-stat-label">{{ item.label }}</text>
          <text class="hero-stat-value" :class="item.emphasis">{{ item.value }}</text>
        </view>
      </view>
    </view>

    <view class="metric-grid">
      <view v-for="item in metricCards" :key="item.label" class="metric-card" :class="item.tone">
        <text class="metric-label">{{ item.label }}</text>
        <text class="metric-value">{{ item.value }}</text>
        <text class="metric-hint">{{ item.hint }}</text>
      </view>
    </view>

    <view class="section-card">
      <text class="section-title">{{ deptSectionTitle }}</text>
      <text class="section-subtitle">{{ deptSectionSubtitle }}</text>
      <view v-if="departmentCards.length" class="dept-list">
        <view v-for="item in departmentCards" :key="item.name" class="dept-card">
          <text class="dept-name">{{ item.name }}</text>
          <text class="dept-main">{{ item.main }}</text>
          <text class="dept-desc">{{ item.desc }}</text>
        </view>
      </view>
      <view v-else class="empty-card">
        <text class="empty-title">{{ t.emptyData }}</text>
        <text class="empty-desc">{{ t.emptyDataDesc }}</text>
      </view>
    </view>

    <view class="section-card section-last">
      <text class="section-title">{{ employeeSectionTitle }}</text>
      <text class="section-subtitle">{{ employeeSectionSubtitle }}</text>
      <view v-if="employeeCards.length" class="employee-list">
        <view v-for="item in employeeCards" :key="item.employeeId" class="employee-card">
          <view class="avatar">{{ getInitial(item.employeeName) }}</view>
          <view class="employee-body">
            <view class="employee-top">
              <text class="employee-name">{{ item.employeeName }}</text>
              <text class="employee-dept">{{ item.deptName }}</text>
            </view>
            <view class="metric-tags">
              <text v-for="metric in item.metrics" :key="`${item.employeeId}-${metric}`" class="metric-tag">{{ metric }}</text>
            </view>
          </view>
          <text class="badge" :class="item.badgeClass">{{ item.badgeText }}</text>
        </view>
      </view>
      <view v-else class="empty-card">
        <text class="empty-title">{{ t.emptyEmployee }}</text>
        <text class="empty-desc">{{ t.emptyEmployeeDesc }}</text>
      </view>
    </view>
    <AppOverlayHost />
  </scroll-view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getCompanyDailyStatistics, getCompanyStatistics } from '@/api/statistics'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const t = {
  heroTag: '\u603B\u7ECF\u7406\u89C6\u89D2', heroTitle: '\u5168\u5458\u8003\u52E4\u4E00\u89C8', month: '\u6708\u5EA6', day: '\u5355\u65E5',
  emptyData: '\u6682\u65F6\u8FD8\u6CA1\u6709\u7EDF\u8BA1\u6570\u636E', emptyDataDesc: '\u5207\u6362\u65F6\u95F4\u540E\u4F1A\u5728\u8FD9\u91CC\u5C55\u793A\u7ED3\u679C\u3002',
  emptyEmployee: '\u6682\u65E0\u53EF\u5C55\u793A\u5458\u5DE5', emptyEmployeeDesc: '\u5F53\u524D\u65F6\u95F4\u8303\u56F4\u5185\u6CA1\u6709\u6709\u6548\u6570\u636E\u3002',
  unnamed: '\u672A\u547D\u540D\u5458\u5DE5', noDept: '\u672A\u5206\u914D\u90E8\u95E8'
}

const modeOptions = [{ label: t.month, value: 'month' }, { label: t.day, value: 'day' }]
const refreshing = ref(false)
const loading = ref(false)
const mode = ref('month')
const month = ref(defaultMonth())
const date = ref(defaultDate())
const monthly = ref({})
const daily = ref({})

function defaultMonth() { const now = new Date(); return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}` }
function defaultDate() { const now = new Date(); return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}` }
function monthLabel(value) { const [y, m] = String(value || '').split('-'); return y && m ? `${y}\u5E74${Number(m)}\u6708` : '' }
function dateLabel(value) { const [y, m, d] = String(value || '').split('-'); return y && m && d ? `${y}\u5E74${Number(m)}\u6708${Number(d)}\u65E5` : '' }
function getInitial(name) { return String(name || '\u5458').trim().substring(0, 1) }

const isMonthMode = computed(() => mode.value === 'month')
const periodLabel = computed(() => (isMonthMode.value ? monthLabel(month.value) : dateLabel(date.value)))
const heroSubtitle = computed(() => isMonthMode.value ? '\u7528\u6708\u5EA6\u89C6\u89D2\u770B\u56E2\u961F\u51FA\u52E4\u8282\u594F\u548C\u7A33\u5B9A\u5EA6\u3002' : '\u5728\u5355\u65E5\u7EF4\u5EA6\u5FEB\u901F\u67E5\u770B\u6B63\u5E38\u3001\u5F02\u5E38\u548C\u65E0\u8BB0\u5F55\u60C5\u51B5\u3002')

const monthlyEmployees = computed(() => (monthly.value.employeeStatistics || []).map(item => {
  const attendanceDays = Number(item.attendanceDays || 0)
  const lateCount = Number(item.lateCount || 0)
  const absentCount = Number(item.absentCount || 0)
  const leaveDays = Number(item.leaveDays || 0)
  const focusScore = absentCount * 3 + lateCount * 2 + leaveDays
  return { employeeId: item.employeeId, employeeName: item.employeeName || t.unnamed, deptName: item.deptName || t.noDept, focusScore, badgeText: focusScore > 5 ? '\u91CD\u70B9\u5173\u6CE8' : (focusScore > 0 ? '\u8F7B\u5EA6\u6CE2\u52A8' : '\u72B6\u6001\u5E73\u7A33'), badgeClass: focusScore > 5 ? 'danger' : (focusScore > 0 ? 'warning' : 'good'), metrics: [`\u51FA\u52E4 ${attendanceDays}\u5929`, `\u8FDF\u5230 ${lateCount}`, `\u5F02\u5E38 ${absentCount}`, `\u8BF7\u5047 ${leaveDays}`] }
}))

const dailyEmployees = computed(() => (daily.value.employeeStatistics || []).map(item => {
  const status = item.status || 'noRecord'
  const lateCount = Number(item.lateCount || 0)
  const absentCount = Number(item.absentCount || 0)
  const leaveDays = Number(item.leaveDays || 0)
  const focusScore = ({ absent: 10, noRecord: 9, missing: 8, early: 6, late: 5, unpaidLeave: 2, dayoff: 1, dayoffHalf: 1, legalPaidHoliday: 1, paidLeave: 1, normal: 0, rest: 0 }[status] ?? 0)
  const badgeText = item.statusText || ({ normal: '\u6B63\u5E38', late: '\u8FDF\u5230', early: '\u65E9\u9000', missing: '\u7F3A\u5361', absent: '\u7F3A\u52E4', paidLeave: '\u5E26\u85AA\u5047', unpaidLeave: '\u8BF7\u5047', dayoff: '\u8C03\u4F11', dayoffHalf: '\u8C03\u4F11\u534A\u5929', legalPaidHoliday: '\u6CD5\u5B9A\u5E26\u85AA\u5047\u671F', rest: '\u4F11\u606F\u65E5', noRecord: '\u65E0\u6253\u5361\u8BB0\u5F55' }[status] || '\u5F85\u786E\u8BA4')
  const badgeClass = focusScore > 5 ? 'danger' : (focusScore > 0 ? 'warning' : (status === 'normal' ? 'good' : 'soft'))
  const metrics = []
  if (item.clockInTime) metrics.push(`\u4E0A\u73ED ${item.clockInTime}`)
  if (item.clockOutTime) metrics.push(`\u4E0B\u73ED ${item.clockOutTime}`)
  metrics.push(`\u8BA1\u5165 ${Number(item.actualDays || 0)}\u5929`)
  if (leaveDays > 0) metrics.push(`\u5047\u671F ${leaveDays}\u5929`)
  if (lateCount > 0) metrics.push(`\u8FDF\u5230 ${lateCount}`)
  if (absentCount > 0) metrics.push(`\u5F02\u5E38 ${absentCount}`)
  return { employeeId: item.employeeId, employeeName: item.employeeName || t.unnamed, deptName: item.deptName || t.noDept, status, focusScore, badgeText, badgeClass, metrics }
}))

const employees = computed(() => (isMonthMode.value ? monthlyEmployees.value : dailyEmployees.value).slice().sort((a, b) => b.focusScore - a.focusScore || a.employeeName.localeCompare(b.employeeName)))
const headlineCards = computed(() => isMonthMode.value ? [
  { label: '\u56E2\u961F\u4EBA\u6570', value: monthlyEmployees.value.length, emphasis: '' },
  { label: '\u72B6\u6001\u5E73\u7A33', value: monthlyEmployees.value.filter(item => item.focusScore === 0).length, emphasis: '' },
  { label: '\u9700\u8981\u7559\u610F', value: monthlyEmployees.value.filter(item => item.focusScore > 0).length, emphasis: 'danger' }
] : [
  { label: '\u56E2\u961F\u4EBA\u6570', value: dailyEmployees.value.length, emphasis: '' },
  { label: '\u6B63\u5E38\u5230\u5C97', value: dailyEmployees.value.filter(item => item.status === 'normal').length, emphasis: '' },
  { label: '\u5F02\u5E38/\u65E0\u8BB0\u5F55', value: dailyEmployees.value.filter(item => item.focusScore > 0).length, emphasis: 'danger' }
])

const metricCards = computed(() => isMonthMode.value ? [
  { label: '\u5E73\u5747\u51FA\u52E4\u5929\u6570', value: monthlyEmployees.value.length ? (monthlyEmployees.value.reduce((sum, item) => sum + Number((item.metrics[0].match(/\d+(?:\.\d+)?/) || [0])[0]), 0) / monthlyEmployees.value.length).toFixed(1) : '0.0', hint: '\u56E2\u961F\u6708\u5EA6\u8282\u594F', tone: '' },
  { label: '\u8BF7\u5047\u4EBA\u6570', value: monthlyEmployees.value.filter(item => /\u8BF7\u5047 [1-9]/.test(item.metrics[3])).length, hint: '\u542B\u8BF7\u5047\u8BB0\u5F55', tone: 'purple' },
  { label: '\u8FDF\u5230\u6B21\u6570', value: monthlyEmployees.value.reduce((sum, item) => sum + Number((item.metrics[1].match(/\d+/) || [0])[0]), 0), hint: '\u672C\u6708\u5168\u5458\u7D2F\u8BA1', tone: 'amber' },
  { label: '\u5F02\u5E38\u6B21\u6570', value: monthlyEmployees.value.reduce((sum, item) => sum + Number((item.metrics[2].match(/\d+/) || [0])[0]), 0), hint: '\u7F3A\u52E4 / \u7F3A\u5361 / \u65E9\u9000', tone: 'rose' }
] : [
  { label: '\u6B63\u5E38\u5230\u5C97', value: Number(daily.value.normalCount || 0), hint: '\u5F53\u65E5\u6B63\u5E38\u72B6\u6001', tone: '' },
  { label: '\u8FDF\u5230\u4EBA\u6570', value: Number(daily.value.lateCount || 0), hint: '\u9700\u7559\u610F\u8282\u594F\u6CE2\u52A8', tone: 'amber' },
  { label: '\u8BF7\u5047 / \u8C03\u4F11', value: Number(daily.value.leaveCount || 0) + Number(daily.value.dayoffCount || 0), hint: '\u5DF2\u6309\u89C4\u5219\u767B\u8BB0', tone: 'purple' },
  { label: '\u5F85\u8865\u8BB0\u5F55', value: Number(daily.value.noRecordCount || 0) + Math.max(Number(daily.value.abnormalCount || 0) - Number(daily.value.lateCount || 0), 0), hint: '\u65E0\u8BB0\u5F55 / \u7F3A\u5361 / \u7F3A\u52E4', tone: 'rose' }
])

const departmentCards = computed(() => {
  const map = new Map()
  employees.value.forEach(item => {
    const current = map.get(item.deptName) || { name: item.deptName, count: 0, normal: 0, abnormal: 0, leave: 0, noRecord: 0, stable: 0, focus: 0 }
    current.count += 1
    if (isMonthMode.value) {
      if (item.focusScore > 0) current.focus += 1
      else current.stable += 1
      return map.set(item.deptName, current)
    }
    if (item.status === 'normal') current.normal += 1
    else if (item.status === 'paidLeave' || item.status === 'unpaidLeave' || item.status === 'dayoff' || item.status === 'dayoffHalf' || item.status === 'legalPaidHoliday') current.leave += 1
    else if (item.status === 'noRecord') current.noRecord += 1
    else if (item.status !== 'rest') current.abnormal += 1
    map.set(item.deptName, current)
  })
  return Array.from(map.values()).map(item => isMonthMode.value
    ? { name: item.name, main: `${item.count ? Math.round((item.stable / item.count) * 100) : 0}%`, desc: `${item.stable}\u4EBA\u5E73\u7A33\uFF0C${item.focus}\u4EBA\u9700\u7559\u610F`, countText: `${item.count}\u4EBA` }
    : { name: item.name, main: `${item.normal}/${item.count}`, desc: `${item.normal}\u4EBA\u6B63\u5E38\uFF0C${item.abnormal}\u4EBA\u5F02\u5E38\uFF0C${item.leave}\u4EBA\u8BF7\u5047/\u8C03\u4F11\uFF0C${item.noRecord}\u4EBA\u65E0\u8BB0\u5F55`, countText: `${item.count}\u4EBA` }
  ).sort((a, b) => Number(b.countText.replace(/\D/g, '')) - Number(a.countText.replace(/\D/g, '')))
})

const employeeCards = computed(() => employees.value)
const deptSectionTitle = computed(() => isMonthMode.value ? '\u90E8\u95E8\u6C1B\u56F4' : '\u4ECA\u65E5\u90E8\u95E8\u8003\u52E4')
const deptSectionSubtitle = computed(() => isMonthMode.value ? '\u7528\u66F4\u76F4\u89C2\u7684\u65B9\u5F0F\u770B\u6BCF\u4E2A\u90E8\u95E8\u7684\u7A33\u5B9A\u5EA6\u3002' : '\u6309\u90E8\u95E8\u6C47\u603B\u5F53\u65E5\u6B63\u5E38\u3001\u5F02\u5E38\u3001\u8BF7\u5047/\u8C03\u4F11\u548C\u65E0\u8BB0\u5F55\u60C5\u51B5\u3002')
const employeeSectionTitle = computed(() => isMonthMode.value ? '\u5168\u5458\u6708\u5EA6\u753B\u50CF' : '\u5168\u5458\u5F53\u65E5\u72B6\u6001')
const employeeSectionSubtitle = computed(() => isMonthMode.value ? '\u6309\u91CD\u70B9\u7A0B\u5EA6\u6392\u5E8F\uFF0C\u4FBF\u4E8E\u5FEB\u901F\u6A2A\u5411\u6BD4\u8F83\u3002' : '\u4FDD\u7559\u65E5\u7EF4\u5EA6\u5373\u65F6\u6027\uFF0C\u65B9\u4FBF\u76F4\u63A5\u67E5\u770B\u6BCF\u4F4D\u5458\u5DE5\u7684\u8003\u52E4\u72B6\u6001\u3002')

async function loadData() {
  if (loading.value) return
  loading.value = true
  try {
    if (isMonthMode.value) monthly.value = (await getCompanyStatistics(month.value))?.data || {}
    else daily.value = (await getCompanyDailyStatistics(date.value))?.data || {}
  } catch (error) {
    if (isMonthMode.value) monthly.value = {}
    else daily.value = {}
  } finally {
    loading.value = false
  }
}

async function onRefresh() { refreshing.value = true; await loadData(); refreshing.value = false }
function changeMode(value) { if (mode.value === value) return; mode.value = value; loadData() }
function onMonthChange(event) { month.value = event.detail.value; loadData() }
function onDateChange(event) { date.value = event.detail.value; loadData() }
onMounted(() => loadData())
</script>

<style scoped>
.gm-stats-tab{height:100%;padding:20rpx 24rpx calc(88rpx + env(safe-area-inset-bottom));box-sizing:border-box;background:transparent}.hero-card,.metric-card,.section-card,.dept-card,.employee-card{backdrop-filter:blur(20px);-webkit-backdrop-filter:blur(20px)}.hero-card{padding:30rpx;border-radius:32rpx;background:linear-gradient(135deg,rgba(191,162,219,.96),rgba(230,214,242,.92));box-shadow:0 20rpx 60rpx rgba(191,162,219,.18);margin-bottom:24rpx}.hero-head{display:flex;justify-content:space-between;gap:24rpx}.hero-tag,.hero-title,.hero-subtitle,.hero-stat-label,.hero-stat-value,.metric-label,.metric-value,.metric-hint,.section-title,.section-subtitle,.dept-name,.dept-main,.dept-desc,.empty-title,.empty-desc,.employee-name,.employee-dept{display:block}.hero-tag{color:rgba(255,255,255,.86);font-size:22rpx;font-weight:700}.hero-title{margin-top:14rpx;color:#fff;font-size:42rpx;font-weight:800}.hero-subtitle{margin-top:12rpx;color:rgba(255,255,255,.82);font-size:22rpx;line-height:1.7}.hero-tools{display:flex;flex-direction:column;align-items:flex-end;gap:14rpx}.mode-switch{display:flex;padding:8rpx;border-radius:999rpx;background:rgba(255,255,255,.18)}.mode-item{padding:14rpx 20rpx;border-radius:999rpx}.mode-item.active{background:rgba(255,255,255,.92)}.mode-text{color:#fff;font-size:22rpx;font-weight:700}.mode-item.active .mode-text{color:#8c63c9}.picker-pill{padding:16rpx 24rpx;border-radius:999rpx;background:rgba(255,255,255,.18);color:#fff;font-size:22rpx;font-weight:700}.hero-stats{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:16rpx;margin-top:26rpx}.hero-stat{padding:20rpx;border-radius:22rpx;background:rgba(255,255,255,.14)}.hero-stat-label{color:rgba(255,255,255,.78);font-size:20rpx}.hero-stat-value{margin-top:10rpx;color:#fff;font-size:38rpx;font-weight:800}.hero-stat-value.danger{color:#ffe2ea}.metric-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18rpx;margin-bottom:24rpx}.metric-card{padding:24rpx;border-radius:28rpx;background:rgba(255,255,255,.72);border:1rpx solid rgba(255,255,255,.78);box-shadow:0 16rpx 48rpx rgba(191,162,219,.12)}.metric-card.purple{background:linear-gradient(180deg,rgba(191,162,219,.16),rgba(255,255,255,.72))}.metric-card.amber{background:linear-gradient(180deg,rgba(251,191,36,.14),rgba(255,255,255,.72))}.metric-card.rose{background:linear-gradient(180deg,rgba(251,113,133,.14),rgba(255,255,255,.72))}.metric-label{color:#6c5e7a;font-size:22rpx;font-weight:700}.metric-value{margin-top:14rpx;color:#2f2441;font-size:46rpx;font-weight:800}.metric-hint{margin-top:10rpx;color:#9a8ca8;font-size:20rpx;line-height:1.5}.section-card{margin-bottom:24rpx;padding:28rpx;border-radius:32rpx;background:rgba(255,255,255,.72);border:1rpx solid rgba(255,255,255,.78);box-shadow:0 16rpx 48rpx rgba(191,162,219,.12)}.section-last{margin-bottom:20rpx}.section-title{color:#2f2441;font-size:32rpx;font-weight:800}.section-subtitle{margin-top:8rpx;color:#6c5e7a;font-size:22rpx;line-height:1.5}.dept-list,.employee-list{display:flex;flex-direction:column;gap:16rpx;margin-top:20rpx}.dept-card,.employee-card{padding:22rpx;border-radius:24rpx;background:rgba(255,255,255,.46)}.dept-name{color:#2f2441;font-size:24rpx;font-weight:700}.dept-main{margin-top:12rpx;color:#8c63c9;font-size:42rpx;font-weight:800}.dept-desc{margin-top:8rpx;color:#6c5e7a;font-size:20rpx;line-height:1.5}.empty-card{margin-top:20rpx;padding:30rpx;border-radius:24rpx;background:rgba(255,255,255,.46);text-align:center}.empty-title{color:#2f2441;font-size:28rpx;font-weight:700}.empty-desc{margin-top:8rpx;color:#6c5e7a;font-size:22rpx;line-height:1.6}.employee-card{display:flex;align-items:center;gap:18rpx}.avatar{width:72rpx;height:72rpx;border-radius:24rpx;background:linear-gradient(135deg,#8c63c9,#c5a8ee);display:flex;align-items:center;justify-content:center;color:#fff;font-size:30rpx;font-weight:800;flex-shrink:0}.employee-body{flex:1;min-width:0}.employee-top{display:flex;justify-content:space-between;gap:12rpx}.employee-name{color:#2f2441;font-size:26rpx;font-weight:700}.employee-dept{color:#9a8ca8;font-size:20rpx}.metric-tags{display:flex;flex-wrap:wrap;gap:10rpx;margin-top:12rpx}.metric-tag,.badge{padding:8rpx 14rpx;border-radius:999rpx;font-size:20rpx;font-weight:700}.metric-tag{background:rgba(191,162,219,.12);color:#6c5e7a}.badge.good{background:rgba(16,185,129,.14);color:#0f9f70}.badge.warning{background:rgba(251,191,36,.16);color:#c47b00}.badge.danger{background:rgba(251,113,133,.16);color:#d94167}.badge.soft{background:rgba(167,139,250,.16);color:#7c58c7}.dark-mode .metric-card,.dark-mode .section-card,.dark-mode .dept-card,.dark-mode .employee-card,.dark-mode .empty-card{background:rgba(26,22,32,.86);border-color:rgba(201,178,230,.12);box-shadow:inset 0 0 0 1rpx rgba(201,178,230,.02)}.dark-mode .hero-card{background:linear-gradient(135deg,rgba(92,63,143,.92),rgba(132,93,174,.88))}.dark-mode .metric-label,.dark-mode .section-subtitle,.dark-mode .dept-desc,.dark-mode .empty-desc,.dark-mode .employee-dept,.dark-mode .metric-tag{color:#c2b7cf}.dark-mode .metric-value,.dark-mode .section-title,.dark-mode .dept-name,.dark-mode .empty-title,.dark-mode .employee-name{color:#f3edf9}.dark-mode .badge.good{color:#34d399}.dark-mode .badge.warning{color:#fbbf24}.dark-mode .badge.danger{color:#fb7185}.dark-mode .badge.soft{color:#c4b5fd}
</style>
