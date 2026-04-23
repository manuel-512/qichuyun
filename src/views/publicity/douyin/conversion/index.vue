<template>
  <div class="app-container">
    <el-card class="mb16">
      <div class="header">
        <div class="title">转化率分析</div>
        <div class="subtitle">基于互动、评论与线索的转化漏斗</div>
      </div>
      <el-form :inline="true" :model="queryParams" class="toolbar">
        <el-form-item label="账号">
          <el-select v-model="queryParams.accountId" placeholder="请选择账号" clearable filterable class="account-select">
            <el-option
              v-for="item in accountOptions"
              :key="item.id"
              :label="item.accountName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="统计区间">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button v-hasPermi="['publicity:douyin:analysis:sync']" @click="handleSync">同步数据</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-empty v-if="!funnel && !loading" description="请先选择并授权抖音账号" />

    <div v-else>
      <el-card v-if="funnel" class="mb16" shadow="hover">
        <template #header>
          <span class="card-title">漏斗概览</span>
        </template>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="浏览量">{{ formatNumber(funnel.viewCount) }}</el-descriptions-item>
          <el-descriptions-item label="互动量">{{ formatNumber(funnel.interactionCount) }}</el-descriptions-item>
          <el-descriptions-item label="评论量">{{ formatNumber(funnel.commentCount) }}</el-descriptions-item>
          <el-descriptions-item label="高意向评论">{{ formatNumber(funnel.highIntentionCount) }}</el-descriptions-item>
          <el-descriptions-item label="线索数">{{ formatNumber(funnel.leadCount) }}</el-descriptions-item>
          <el-descriptions-item label="成交数">{{ formatNumber(funnel.convertedCount) }}</el-descriptions-item>
          <el-descriptions-item label="统计日期">{{ formatDate(funnel.statDate) }}</el-descriptions-item>
          <el-descriptions-item label="整体转化率">{{ formatRate(funnel.overallConversionRate) }}%</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-row v-if="funnel" :gutter="16">
        <el-col :span="12" v-for="item in rateItems" :key="item.label">
          <el-card class="rate-card" shadow="hover">
            <div class="rate-title">
              <span>{{ item.label }}</span>
              <span class="rate-value">{{ formatRate(item.value) }}%</span>
            </div>
            <el-progress :percentage="formatRate(item.value)" :stroke-width="8" />
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup name="DouyinConversion">
import { computed, getCurrentInstance, ref } from 'vue'
import { listDouyinAccount } from '@/api/publicity/douyinAccount'
import { getDouyinFunnel, syncDouyinAnalysis } from '@/api/publicity/douyinAnalysis'

const { proxy } = getCurrentInstance()

const accountOptions = ref([])
const queryParams = ref({
  accountId: undefined
})
const dateRange = ref([])
const funnel = ref(null)
const loading = ref(false)

const rateItems = computed(() => [
  { label: '浏览 → 互动', value: funnel.value?.viewToInteractionRate },
  { label: '互动 → 评论', value: funnel.value?.interactionToCommentRate },
  { label: '评论 → 线索', value: funnel.value?.commentToLeadRate },
  { label: '线索 → 成交', value: funnel.value?.leadToConvertedRate }
])

function loadAccounts() {
  listDouyinAccount({ pageNum: 1, pageSize: 100 }).then(res => {
    accountOptions.value = res.rows || []
    if (!queryParams.value.accountId && accountOptions.value.length) {
      queryParams.value.accountId = accountOptions.value[0].id
      handleQuery()
    }
  })
}

function buildParams() {
  const params = { accountId: queryParams.value.accountId }
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginDate = formatDate(dateRange.value[0])
    params.endDate = formatDate(dateRange.value[1])
  }
  return params
}

function handleQuery() {
  if (!queryParams.value.accountId) {
    proxy.$modal.msgError('请先选择抖音账号')
    return
  }
  loading.value = true
  getDouyinFunnel(buildParams()).then(res => {
    funnel.value = res.data
  }).finally(() => {
    loading.value = false
  })
}

function handleSync() {
  if (!queryParams.value.accountId) {
    proxy.$modal.msgError('请先选择抖音账号')
    return
  }
  proxy.$modal.loading('同步中...')
  syncDouyinAnalysis(queryParams.value.accountId).then(res => {
    proxy.$modal.msgSuccess('同步成功')
    handleQuery()
  }).finally(() => {
    proxy.$modal.closeLoading()
  })
}

function formatDate(value) {
  if (!value) return '-'
  return proxy.parseTime(value, '{y}-{m}-{d}')
}

function formatRate(value) {
  if (value === null || value === undefined) return 0
  const num = Number(value)
  if (Number.isNaN(num)) return 0
  return Math.max(0, Math.min(100, Number(num.toFixed(2))))
}

function formatNumber(value) {
  if (value === null || value === undefined) return '-'
  const num = Number(value)
  if (Number.isNaN(num)) return value
  if (num >= 100000000) {
    return (num / 100000000).toFixed(1) + '亿'
  }
  if (num >= 10000) {
    return (num / 10000).toFixed(1) + '万'
  }
  return num
}

loadAccounts()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.header { display: flex; flex-direction: column; gap: 6px; }
.title { font-size: 18px; font-weight: 600; }
.subtitle { color: #909399; font-size: 13px; }
.toolbar { margin-top: 12px; }
.account-select { width: 240px; }
.card-title { font-weight: 600; color: #303133; }
.rate-card { margin-bottom: 16px; }
.rate-title { display: flex; justify-content: space-between; margin-bottom: 8px; font-size: 13px; color: #606266; }
.rate-value { font-weight: 600; color: #303133; }
</style>
