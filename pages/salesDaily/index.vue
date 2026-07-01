<template>
  <view class="page">
    <view class="top">
      <view>
        <text class="title">招商日报</text>
        <text class="subtitle">{{ selectedDate }}</text>
      </view>
      <AppPickerField v-model="selectedDate" type="date" title="切换日报日期" @change="onDateChange">
        <view class="date-btn">切换日期</view>
      </AppPickerField>
    </view>

    <view class="tabs">
      <view class="tab" :class="{ active: activeTab === 'dashboard' }" @click="activeTab = 'dashboard'">日报看板</view>
      <view class="tab" :class="{ active: activeTab === 'mine' }" @click="activeTab = 'mine'">我的日报</view>
    </view>

    <view v-if="activeTab === 'dashboard'">
      <view class="summary">
        <view class="summary-item">
          <text class="summary-value">{{ summary.employeeCount || 0 }}</text>
          <text class="summary-label">招商人员</text>
        </view>
        <view class="summary-item">
          <text class="summary-value">{{ summary.submittedCount || 0 }}</text>
          <text class="summary-label">已提交</text>
        </view>
        <view class="summary-item">
          <text class="summary-value">{{ summary.notSubmittedCount || 0 }}</text>
          <text class="summary-label">未提交</text>
        </view>
      </view>

      <view v-for="card in cards" :key="card.userId" class="report-card" :class="{ muted: !card.needSubmit }">
        <view class="card-head">
          <view class="avatar">{{ avatarText(card.userName) }}</view>
          <view class="person">
            <text class="person-name">{{ card.userName }}</text>
            <text class="person-meta">{{ card.statusLabel }}</text>
          </view>
          <text class="rate">{{ formatRate(card.completionRate) }}</text>
        </view>
        <view class="metric-grid">
          <view v-for="metric in card.metrics" :key="metric.metricCode" class="metric">
            <text class="metric-name">{{ metric.metricName }}</text>
            <text class="metric-value">{{ metric.actualValue || 0 }}/{{ metric.targetValue || 0 }}</text>
          </view>
        </view>
        <view class="situation">
          <text class="situation-label">客情</text>
          <text class="situation-text">{{ card.customerSituation || (card.needSubmit ? '暂无客情内容' : card.statusLabel) }}</text>
        </view>
      </view>
    </view>

    <view v-else>
      <view v-if="!canSubmit" class="notice">
        <text>{{ mineMessage }}</text>
      </view>
      <view v-else class="form">
        <view class="status-row">
          <text>状态：{{ form.status === 'submitted' ? '已提交' : '草稿' }}</text>
          <text v-if="form.attendanceLabel">{{ form.attendanceLabel }}</text>
        </view>
        <view class="paste-panel">
          <view class="paste-head">
            <view>
              <text class="paste-title">粘贴日报识别</text>
              <text class="paste-desc">复制微信群日报格式，自动填充数据和客情</text>
            </view>
            <button class="parse-btn" @click="handleParseText">识别填充</button>
          </view>
          <textarea v-model="importText" class="paste-textarea" maxlength="5000" placeholder="粘贴：2026年5月10日&#10;一、数据：&#10;1、首访：0/3组..." />
        </view>
        <view class="metric-edit" v-for="metric in form.metrics" :key="metric.metricCode">
          <text class="metric-edit-name">{{ metric.metricName }}</text>
          <view class="metric-inputs">
            <input type="number" v-model.number="metric.actualValue" class="num-input" placeholder="完成" :disabled="!canEditForm" />
            <text class="split">/</text>
            <input type="number" v-model.number="metric.targetValue" class="num-input" placeholder="目标" :disabled="!canEditForm" />
          </view>
        </view>
        <view class="situation-editor">
          <text class="editor-label">客情</text>
          <textarea v-model="form.customerSituation" class="textarea" maxlength="3000" placeholder="填写今天的客情段落，可自由书写格式" :disabled="!canEditForm" />
        </view>
        <view class="actions">
          <button class="btn secondary" :loading="saving" :disabled="!canEditForm" @click="handleSave">{{ isSubmitted ? '保存修改' : '保存草稿' }}</button>
          <button class="btn primary" :loading="submitting" :disabled="!canEditForm" @click="handleSubmit">{{ isSubmitted ? '更新提交' : '提交日报' }}</button>
        </view>
        <button v-if="form.id" class="copy-btn" @click="copyWechatText">复制微信群格式</button>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import {
  getSalesDailyToday,
  saveSalesDailyReport,
  submitSalesDailyReport,
  getSalesDailyDashboard,
  getSalesDailyWechatText
} from '@/api/salesDailyReport'

const activeTab = ref('dashboard')
const selectedDate = ref(formatDate(new Date()))
const dashboard = ref({ summary: {}, cards: [] })
const form = ref({ metrics: [], customerSituation: '' })
const canSubmit = ref(false)
const mineMessage = ref('只有招商部人员需要填报招商日报')
const saving = ref(false)
const submitting = ref(false)
const importText = ref('')

const summary = computed(() => dashboard.value.summary || {})
const cards = computed(() => dashboard.value.cards || [])
const isSubmitted = computed(() => form.value.status === 'submitted')
const canEditForm = computed(() => canSubmit.value && form.value.needSubmit !== false)

function formatDate(date) {
  const d = new Date(date)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function avatarText(name) {
  return String(name || '?').slice(0, 1)
}

function formatRate(value) {
  return `${Number(value || 0).toFixed(0)}%`
}

async function loadDashboard() {
  const res = await getSalesDailyDashboard(selectedDate.value)
  dashboard.value = res.data || { summary: {}, cards: [] }
}

async function loadMine() {
  try {
    const res = await getSalesDailyToday(selectedDate.value)
    form.value = normalizeFormForDate(res.data)
    importText.value = ''
    canSubmit.value = form.value.needSubmit !== false
    mineMessage.value = canSubmit.value ? '' : (form.value.attendanceLabel || '今日无需提交招商日报')
  } catch (e) {
    canSubmit.value = false
    mineMessage.value = '当前账号无需填报招商日报'
  }
}

function normalizeFormForDate(data) {
  const current = data || { metrics: [] }
  return {
    ...current,
    reportDate: selectedDate.value,
    customerSituation: current.customerSituation || '',
    metrics: current.metrics || []
  }
}

function buildSubmitPayload() {
  return {
    ...form.value,
    reportDate: selectedDate.value,
    metrics: (form.value.metrics || []).map(metric => ({
      ...metric,
      actualValue: Math.max(0, Number(metric.actualValue || 0)),
      targetValue: Math.max(0, Number(metric.targetValue || 0))
    }))
  }
}

async function reloadAll() {
  await loadDashboard()
  await loadMine()
}

function onDateChange(e) {
  selectedDate.value = e.detail.value
  reloadAll()
}

async function handleParseText() {
  const parsed = parseDailyText(importText.value)
  if (!parsed.hasAny) {
    uni.showToast({ title: '未识别到日报数据', icon: 'none' })
    return
  }
  const pastedText = importText.value
  const shouldSwitchByTextDate = parsed.date && parsed.date !== selectedDate.value && !canEditForm.value
  if (shouldSwitchByTextDate) {
    selectedDate.value = parsed.date
    await loadMine()
    await loadDashboard()
    importText.value = pastedText
  } else if (parsed.date && parsed.date !== selectedDate.value) {
    uni.showToast({ title: `按当前选择的${selectedDate.value}填充`, icon: 'none' })
  }
  if (!canEditForm.value) {
    uni.showToast({ title: '该日期无需提交招商日报', icon: 'none' })
    return
  }
  form.value.reportDate = selectedDate.value
  const metricMap = parsed.metrics
  form.value.metrics = (form.value.metrics || []).map(metric => {
    const value = metricMap[metric.metricCode]
    if (!value) return metric
    return {
      ...metric,
      actualValue: value.actualValue,
      targetValue: value.targetValue
    }
  })
  if (parsed.customerSituation) {
    form.value.customerSituation = parsed.customerSituation
  }
  uni.showToast({ title: '已识别填充', icon: 'success' })
}

function parseDailyText(text) {
  const source = String(text || '').replace(/\r\n/g, '\n').trim()
  const result = {
    date: '',
    metrics: {},
    customerSituation: '',
    hasAny: false
  }
  if (!source) return result

  const dateMatch = source.match(/(\d{4})\s*年\s*(\d{1,2})\s*月\s*(\d{1,2})\s*日/)
  if (dateMatch) {
    result.date = `${dateMatch[1]}-${String(dateMatch[2]).padStart(2, '0')}-${String(dateMatch[3]).padStart(2, '0')}`
  }

  const customerSplit = source.split(/二\s*[、.．]\s*客情\s*[:：]?/)
  if (customerSplit.length > 1) {
    result.customerSituation = customerSplit.slice(1).join('二、客情：').trim()
    result.hasAny = result.hasAny || !!result.customerSituation
  }

  const metricSource = customerSplit[0] || source
  const lines = metricSource.split('\n')
  const metricAliases = {
    '首访': 'first_visit',
    '二访': 'second_visit',
    '拜访': 'visit',
    '回访': 'revisit',
    '陌拜': 'cold_visit',
    '电call': 'outbound_call',
    '电CALL': 'outbound_call',
    '来电': 'inbound_call',
    '贴广告': 'poster',
    '线上推广': 'online_promotion'
  }
  const pairReg = /([^，,、\n:：]+?)\s*[:：]?\s*(\d+)\s*\/\s*(\d+)\s*组?/g
  lines.forEach(line => {
    let match
    while ((match = pairReg.exec(line)) !== null) {
      const rawLabel = match[1].replace(/^\s*\d+\s*[、.．)]\s*/, '').trim()
      let code = metricAliases[rawLabel]
      if (!code && rawLabel === '意向') {
        code = line.includes('来电') ? 'inbound_intention' : 'outbound_intention'
      }
      if (!code) continue
      result.metrics[code] = {
        actualValue: Number(match[2] || 0),
        targetValue: Number(match[3] || 0)
      }
      result.hasAny = true
    }
  })
  return result
}

async function handleSave() {
  if (!canEditForm.value) return
  saving.value = true
  try {
    const res = await saveSalesDailyReport(buildSubmitPayload())
    form.value = normalizeFormForDate(res.data || form.value)
    uni.showToast({ title: isSubmitted.value ? '修改已保存' : '已保存', icon: 'success' })
    await loadDashboard()
  } finally {
    saving.value = false
  }
}

async function handleSubmit() {
  if (!canEditForm.value) return
  submitting.value = true
  try {
    const res = await submitSalesDailyReport(buildSubmitPayload())
    form.value = normalizeFormForDate(res.data || form.value)
    uni.showToast({ title: isSubmitted.value ? '已更新提交' : '已提交', icon: 'success' })
    await loadDashboard()
  } finally {
    submitting.value = false
  }
}

async function copyWechatText() {
  const res = await getSalesDailyWechatText({ reportId: form.value.id })
  uni.setClipboardData({
    data: res.data || '',
    success: () => uni.showToast({ title: '已复制', icon: 'success' })
  })
}

onLoad((options = {}) => {
  if (options.tab === 'mine' || options.tab === 'dashboard') {
    activeTab.value = options.tab
  }
  reloadAll()
})

onPullDownRefresh(async () => {
  await reloadAll()
  uni.stopPullDownRefresh()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 32rpx;
  background: #F6F8FB;
  box-sizing: border-box;
}

.top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24rpx;
  margin-bottom: 24rpx;
}

.title {
  display: block;
  font-size: 44rpx;
  font-weight: 800;
  color: #0F172A;
}

.subtitle {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #64748B;
}

.date-btn {
  height: 68rpx;
  line-height: 68rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: #FFFFFF;
  border: 1rpx solid #E5E7EB;
  color: #0F172A;
  font-size: 26rpx;
}

.tabs {
  display: flex;
  padding: 6rpx;
  margin-bottom: 24rpx;
  border-radius: 14rpx;
  background: #E5E7EB;
}

.tab {
  flex: 1;
  height: 68rpx;
  line-height: 68rpx;
  text-align: center;
  border-radius: 10rpx;
  color: #64748B;
  font-size: 26rpx;
  font-weight: 700;
}

.tab.active {
  background: #FFFFFF;
  color: #0F172A;
}

.summary {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
  margin-bottom: 24rpx;
}

.summary-item {
  padding: 24rpx 18rpx;
  border-radius: 14rpx;
  background: #FFFFFF;
  border: 1rpx solid #E5E7EB;
}

.summary-value {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #0F172A;
}

.summary-label {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #64748B;
}

.report-card,
.form,
.notice {
  margin-bottom: 24rpx;
  padding: 28rpx;
  border-radius: 16rpx;
  background: #FFFFFF;
  border: 1rpx solid #E5E7EB;
  box-shadow: 0 10rpx 24rpx rgba(15, 23, 42, 0.05);
}

.report-card.muted {
  background: #F8FAFC;
}

.card-head {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 22rpx;
}

.avatar {
  width: 76rpx;
  height: 76rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #E0F2FE;
  color: #0369A1;
  font-size: 34rpx;
  font-weight: 800;
}

.person {
  flex: 1;
  min-width: 0;
}

.person-name {
  display: block;
  font-size: 32rpx;
  font-weight: 800;
  color: #0F172A;
}

.person-meta {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #64748B;
}

.rate {
  font-size: 36rpx;
  font-weight: 800;
  color: #2563EB;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14rpx;
}

.metric {
  padding: 18rpx;
  border-radius: 12rpx;
  background: #F8FAFC;
}

.metric-name,
.metric-value {
  display: block;
}

.metric-name {
  font-size: 22rpx;
  color: #64748B;
}

.metric-value {
  margin-top: 6rpx;
  font-size: 30rpx;
  color: #0F172A;
  font-weight: 800;
}

.situation {
  margin-top: 22rpx;
  padding: 20rpx;
  border-radius: 12rpx;
  background: #FCFCFD;
  border: 1rpx solid #E5E7EB;
}

.situation-label {
  display: block;
  margin-bottom: 8rpx;
  font-size: 24rpx;
  font-weight: 800;
  color: #0F172A;
}

.situation-text {
  display: block;
  white-space: pre-wrap;
  line-height: 1.7;
  color: #334155;
  font-size: 26rpx;
}

.notice {
  color: #64748B;
  line-height: 1.6;
}

.status-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20rpx;
  color: #64748B;
  font-size: 24rpx;
}

.paste-panel {
  margin-bottom: 24rpx;
  padding: 22rpx;
  border-radius: 14rpx;
  background: #EFF6FF;
  border: 1rpx solid #BFDBFE;
}

.paste-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18rpx;
  margin-bottom: 18rpx;
}

.paste-title {
  display: block;
  color: #0F172A;
  font-size: 28rpx;
  font-weight: 800;
}

.paste-desc {
  display: block;
  margin-top: 6rpx;
  color: #64748B;
  font-size: 22rpx;
  line-height: 1.4;
}

.parse-btn {
  flex-shrink: 0;
  width: 160rpx;
  height: 64rpx;
  line-height: 64rpx;
  margin: 0;
  padding: 0;
  border-radius: 12rpx;
  background: #2563EB;
  color: #FFFFFF;
  font-size: 24rpx;
  font-weight: 800;
}

.paste-textarea {
  width: 100%;
  height: 220rpx;
  padding: 18rpx;
  border-radius: 12rpx;
  background: #FFFFFF;
  border: 1rpx solid #DBEAFE;
  color: #0F172A;
  font-size: 26rpx;
  line-height: 1.5;
  box-sizing: border-box;
}

.metric-edit {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #EEF2F7;
}

.metric-edit-name {
  width: 150rpx;
  color: #0F172A;
  font-size: 28rpx;
  font-weight: 700;
}

.metric-inputs {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.num-input {
  width: 120rpx;
  height: 68rpx;
  text-align: center;
  border-radius: 12rpx;
  background: #F8FAFC;
  border: 1rpx solid #E5E7EB;
  color: #0F172A;
  font-size: 28rpx;
}

.split {
  color: #94A3B8;
}

.situation-editor {
  margin-top: 28rpx;
}

.editor-label {
  display: block;
  margin-bottom: 12rpx;
  color: #0F172A;
  font-size: 28rpx;
  font-weight: 800;
}

.textarea {
  width: 100%;
  height: 280rpx;
  padding: 20rpx;
  border-radius: 14rpx;
  background: #F8FAFC;
  border: 1rpx solid #E5E7EB;
  color: #0F172A;
  font-size: 28rpx;
  box-sizing: border-box;
}

.actions {
  display: flex;
  gap: 18rpx;
  margin-top: 28rpx;
}

.btn {
  flex: 1;
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 14rpx;
  font-size: 28rpx;
  font-weight: 800;
}

.btn.primary {
  background: #2563EB;
  color: #FFFFFF;
}

.btn.secondary {
  background: #EEF2FF;
  color: #1D4ED8;
}

.copy-btn {
  margin-top: 18rpx;
  height: 82rpx;
  line-height: 82rpx;
  border-radius: 14rpx;
  background: #FFFFFF;
  color: #0F172A;
  border: 1rpx solid #E5E7EB;
  font-size: 26rpx;
}
</style>
