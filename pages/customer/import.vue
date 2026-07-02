<template>
  <view class="page">
    <view class="top">
      <view>
        <text class="title">客户批量导入</text>
        <text class="subtitle">{{ fileName || '未选择文件' }}</text>
      </view>
      <button class="ghost-btn" @click="chooseAndPreview" :disabled="loading">
        {{ loading ? '解析中' : '选择Excel' }}
      </button>
    </view>

    <view v-if="preview" class="summary">
      <view v-for="item in previewStats" :key="item.label" class="summary-item">
        <text class="summary-value">{{ item.value }}</text>
        <text class="summary-label">{{ item.label }}</text>
      </view>
    </view>

    <view v-if="preview" class="panel">
      <view class="panel-head">
        <text class="panel-title">导入预览</text>
        <text class="panel-meta">问题 {{ preview.warningCount || 0 }}/{{ preview.errorCount || 0 }}</text>
      </view>
      <view class="info-row">
        <text>总表客户</text>
        <text>{{ preview.masterRows || 0 }}</text>
      </view>
      <view class="info-row">
        <text>人员分表</text>
        <text>{{ preview.personRows || 0 }}</text>
      </view>
      <view class="info-row">
        <text>预计跟进</text>
        <text>{{ preview.estimatedFollowRecords || 0 }}</text>
      </view>
      <view class="info-row">
        <text>字段冲突</text>
        <text>{{ preview.conflictFieldCount || 0 }}</text>
      </view>
    </view>

    <view v-if="previewIssues.length" class="panel">
      <view class="panel-head">
        <text class="panel-title">待注意</text>
        <text class="panel-meta">{{ previewIssues.length }}条</text>
      </view>
      <view v-for="(item, index) in previewIssues" :key="index" class="issue">
        <view class="issue-top">
          <text class="issue-tag" :class="item.level">{{ item.level === 'error' ? '错误' : '提醒' }}</text>
          <text class="issue-place">{{ item.sheetName || '-' }} 第{{ item.rowNumber || '-' }}行</text>
        </view>
        <text class="issue-message">{{ item.message || item.issueType }}</text>
        <text v-if="item.valueSummary" class="issue-summary">{{ item.valueSummary }}</text>
      </view>
    </view>

    <view v-if="result" class="panel result-panel">
      <view class="panel-head">
        <text class="panel-title">导入结果</text>
        <text class="panel-meta">{{ result.status || '-' }}</text>
      </view>
      <view class="result-grid">
        <view class="result-item">
          <text>{{ result.insertCount || 0 }}</text>
          <text>新增</text>
        </view>
        <view class="result-item">
          <text>{{ result.updateCount || 0 }}</text>
          <text>更新</text>
        </view>
        <view class="result-item">
          <text>{{ result.failureCount || 0 }}</text>
          <text>跳过</text>
        </view>
      </view>
      <text v-if="result.message" class="result-message">{{ result.message }}</text>
    </view>

    <view v-if="!preview" class="empty">
      <text class="empty-title">选择客情台账Excel</text>
      <text class="empty-desc">支持Web端同一套台账导入规则</text>
    </view>

    <view v-if="committing" class="commit-hint">
      <text class="commit-title">正在写入客户数据</text>
      <text class="commit-desc">{{ commitMessage }}</text>
    </view>

    <view class="footer" v-if="preview">
      <button class="secondary-btn" @click="chooseAndPreview" :disabled="loading || committing">重新选择</button>
      <button class="primary-btn" @click="commitImport" :disabled="committing || hasPreviewError">
        {{ committing ? commitButtonText : '正式导入' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { computed, onUnmounted, ref } from 'vue'
import { ledgerImportCommit, ledgerImportPreview, ledgerImportResult } from '@/api/customer'
import { chooseExcelFile, isCancelError } from '@/utils/ExcelFilePicker'

const loading = ref(false)
const committing = ref(false)
const commitElapsed = ref(0)
const commitMessage = ref('大台账可能需要几十秒，请保持当前页面。')
const fileName = ref('')
const preview = ref(null)
const result = ref(null)
let commitTimer = null

const previewStats = computed(() => {
  const data = preview.value || {}
  return [
    { label: '有效客户', value: data.validCustomerRows || 0 },
    { label: '可补字段', value: data.fillableFieldCount || 0 },
    { label: '匹配分表', value: data.mergeMatchedPersonRows || 0 },
    { label: '跟进记录', value: data.estimatedFollowRecords || 0 }
  ]
})

const previewIssues = computed(() => (preview.value?.issues || []).slice(0, 8))
const hasPreviewError = computed(() => Number(preview.value?.errorCount || 0) > 0)
const commitButtonText = computed(() => `导入中 ${commitElapsed.value}s`)

function startCommitTimer() {
  stopCommitTimer()
  commitElapsed.value = 0
  commitMessage.value = '大台账可能需要几十秒，请保持当前页面。'
  commitTimer = setInterval(() => {
    commitElapsed.value += 1
    if (commitElapsed.value >= 20) {
      commitMessage.value = '仍在处理，系统会在响应断开时自动回查导入结果。'
    }
  }, 1000)
}

function stopCommitTimer() {
  if (commitTimer) {
    clearInterval(commitTimer)
    commitTimer = null
  }
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

function batchToResult(batch) {
  if (!batch) return null
  return {
    batchId: batch.batchId,
    token: batch.previewToken,
    status: batch.status,
    issueCount: Number(batch.warningCount || 0) + Number(batch.errorCount || 0),
    warningCount: batch.warningCount || 0,
    errorCount: batch.errorCount || 0,
    successCount: batch.successCount || 0,
    insertCount: batch.insertCount || 0,
    updateCount: batch.updateCount || 0,
    failureCount: batch.failureCount || 0,
    message: batch.status === 'committed' ? '已确认后台完成正式写入' : (batch.remark || '已查询到导入批次')
  }
}

async function refreshCommitResult() {
  if (!preview.value?.token) return false
  const res = await ledgerImportResult(preview.value.token)
  const batch = res.data || null
  if (!batch) return false
  result.value = batchToResult(batch)
  return batch.status === 'committed'
}

async function recoverCommitResult() {
  for (let i = 0; i < 8; i++) {
    try {
      if (await refreshCommitResult()) return true
    } catch (error) {}
    await sleep(1500)
  }
  return false
}

async function chooseAndPreview() {
  if (loading.value || committing.value) return
  loading.value = true
  try {
    const file = await chooseExcelFile()
    const res = await ledgerImportPreview(file.path)
    preview.value = res.data || null
    result.value = null
    fileName.value = file.name
    if (!preview.value) {
      uni.showToast({ title: '未识别到台账数据', icon: 'none' })
    }
  } catch (error) {
    if (!isCancelError(error)) {
      uni.showToast({ title: error?.message || 'Excel解析失败', icon: 'none' })
    }
  } finally {
    loading.value = false
  }
}

async function commitImport() {
  if (!preview.value?.token || committing.value || hasPreviewError.value) return
  const modal = await new Promise(resolve => {
    uni.showModal({
      title: '正式导入',
      content: '将新增未匹配客户，并用Excel非空字段更新已有客户。',
      confirmText: '导入',
      success: resolve,
      fail: () => resolve({ confirm: false })
    })
  })
  if (!modal.confirm) return
  committing.value = true
  startCommitTimer()
  try {
    const res = await ledgerImportCommit({
      token: preview.value.token,
      auditOnly: false,
      mergeConflictStrategy: 'KEEP_MASTER',
      fieldConflictStrategies: {},
      remark: 'APP端客户批量导入正式写入'
    })
    result.value = res.data || null
    uni.showToast({ title: '导入完成', icon: 'success' })
  } catch (error) {
    commitMessage.value = '响应超时，正在回查后台导入结果...'
    const recovered = await recoverCommitResult()
    uni.showToast({
      title: recovered ? '导入已完成' : '导入已提交，请稍后刷新客户列表',
      icon: recovered ? 'success' : 'none'
    })
  } finally {
    stopCommitTimer()
    committing.value = false
  }
}

onUnmounted(stopCommitTimer)
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 28rpx 28rpx 148rpx;
  background: #F5F6FA;
  box-sizing: border-box;
}
.top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 24rpx;
}
.title {
  display: block;
  font-size: 38rpx;
  font-weight: 800;
  color: #0F172A;
}
.subtitle {
  display: block;
  max-width: 420rpx;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #64748B;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ghost-btn,
.secondary-btn,
.primary-btn {
  height: 76rpx;
  border-radius: 16rpx;
  font-size: 26rpx;
  font-weight: 800;
}
.ghost-btn {
  min-width: 180rpx;
  color: #0F766E;
  background: #E6FFFA;
}
.summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16rpx;
  margin-bottom: 18rpx;
}
.summary-item,
.panel,
.empty {
  background: #fff;
  border: 1px solid #E2E8F0;
  border-radius: 16rpx;
}
.summary-item {
  padding: 24rpx;
}
.summary-value {
  display: block;
  font-size: 40rpx;
  font-weight: 900;
  color: #0F766E;
}
.summary-label {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #64748B;
}
.panel {
  margin-top: 18rpx;
  padding: 24rpx;
}
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;
}
.panel-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #0F172A;
}
.panel-meta {
  font-size: 24rpx;
  color: #64748B;
}
.info-row {
  display: flex;
  justify-content: space-between;
  padding: 16rpx 0;
  border-top: 1px solid #F1F5F9;
  font-size: 26rpx;
  color: #334155;
}
.issue {
  padding: 18rpx 0;
  border-top: 1px solid #F1F5F9;
}
.issue-top {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 8rpx;
}
.issue-tag {
  padding: 4rpx 12rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  color: #B45309;
  background: #FEF3C7;
}
.issue-tag.error {
  color: #B91C1C;
  background: #FEE2E2;
}
.issue-place,
.issue-summary {
  font-size: 23rpx;
  color: #64748B;
}
.issue-message {
  display: block;
  font-size: 25rpx;
  color: #334155;
  line-height: 1.5;
}
.issue-summary {
  display: block;
  margin-top: 6rpx;
}
.result-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12rpx;
}
.result-item {
  padding: 18rpx 8rpx;
  border-radius: 14rpx;
  background: #F8FAFC;
  text-align: center;
}
.result-item text:first-child {
  display: block;
  font-size: 34rpx;
  font-weight: 900;
  color: #0F172A;
}
.result-item text:last-child {
  display: block;
  margin-top: 4rpx;
  font-size: 23rpx;
  color: #64748B;
}
.result-message {
  display: block;
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #475569;
  line-height: 1.5;
}
.empty {
  margin-top: 120rpx;
  padding: 56rpx 32rpx;
  text-align: center;
}
.empty-title {
  display: block;
  font-size: 32rpx;
  font-weight: 800;
  color: #0F172A;
}
.empty-desc {
  display: block;
  margin-top: 10rpx;
  font-size: 25rpx;
  color: #64748B;
}
.commit-hint {
  position: fixed;
  left: 28rpx;
  right: 28rpx;
  bottom: 134rpx;
  z-index: 20;
  padding: 22rpx 24rpx;
  border-radius: 16rpx;
  background: #ECFDF5;
  border: 1px solid #A7F3D0;
  box-shadow: 0 16rpx 40rpx rgba(15, 118, 110, 0.14);
}
.commit-title {
  display: block;
  font-size: 27rpx;
  font-weight: 900;
  color: #065F46;
}
.commit-desc {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  line-height: 1.45;
  color: #047857;
}
.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 18rpx;
  padding: 18rpx 28rpx 30rpx;
  background: rgba(255,255,255,0.94);
  border-top: 1px solid #E2E8F0;
  box-sizing: border-box;
}
.secondary-btn {
  flex: 1;
  color: #334155;
  background: #F1F5F9;
}
.primary-btn {
  flex: 1.4;
  color: #fff;
  background: #0F766E;
}
button[disabled] {
  opacity: 0.55;
}
</style>
