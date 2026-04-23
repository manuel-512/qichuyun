<template>
  <div class="app-container">
    <el-card class="mb16">
      <div class="header">
        <div class="title">抖音数据分析</div>
        <div class="subtitle">账号概览、增长快照与视频表现</div>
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
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button v-hasPermi="['publicity:douyin:analysis:sync']" @click="handleSync">同步数据</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-empty v-if="!overview && !loading" description="请先选择并授权抖音账号" />

    <div v-else>
      <el-row :gutter="16" class="mb16">
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-label">粉丝数</div>
            <div class="stat-value">{{ formatNumber(account.fansCount) }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-label">作品数</div>
            <div class="stat-value">{{ formatNumber(account.videoCount) }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-label">获赞数</div>
            <div class="stat-value">{{ formatNumber(account.likeCount) }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="hover" class="stat-card">
            <div class="stat-label">最近同步</div>
            <div class="stat-value">{{ formatTime(account.lastSyncTime) }}</div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16" class="mb16">
        <el-col :span="10">
          <el-card shadow="hover">
            <template #header>
              <span class="card-title">账号概览</span>
            </template>
            <el-descriptions :column="1" size="small" border>
              <el-descriptions-item label="账号名称">{{ account.accountName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="账号ID">{{ account.accountId || '-' }}</el-descriptions-item>
              <el-descriptions-item label="授权范围">{{ account.authScope || '-' }}</el-descriptions-item>
              <el-descriptions-item label="授权时间">{{ formatTime(account.authorizeTime) }}</el-descriptions-item>
              <el-descriptions-item label="Token到期">{{ formatTime(account.tokenExpireTime) }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
        </el-col>
        <el-col :span="14">
          <el-card shadow="hover">
            <template #header>
              <span class="card-title">增长快照（近14天）</span>
            </template>
            <el-table :data="snapshotList" size="small" v-loading="loading">
              <el-table-column label="日期" prop="snapshotDate" width="120" align="center">
                <template #default="scope">
                  {{ formatDate(scope.row.snapshotDate) }}
                </template>
              </el-table-column>
              <el-table-column label="粉丝数" prop="fansCount" width="100" align="center" />
              <el-table-column label="粉丝增量" prop="fansIncrease" width="100" align="center" />
              <el-table-column label="作品数" prop="videoCount" width="100" align="center" />
              <el-table-column label="获赞数" prop="likeCount" min-width="120" align="center" />
            </el-table>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="hover">
        <template #header>
          <span class="card-title">视频表现</span>
        </template>
        <el-table :data="videoList" v-loading="loading">
          <el-table-column label="标题" prop="title" min-width="200" show-overflow-tooltip />
          <el-table-column label="播放量" prop="playCount" width="100" align="center" />
          <el-table-column label="点赞量" prop="likeCount" width="100" align="center" />
          <el-table-column label="评论量" prop="commentCount" width="100" align="center" />
          <el-table-column label="分享量" prop="shareCount" width="100" align="center" />
          <el-table-column label="发布时间" prop="publishTime" width="160" align="center">
            <template #default="scope">
              {{ formatTime(scope.row.publishTime) }}
            </template>
          </el-table-column>
          <el-table-column label="采集时间" prop="collectTime" width="160" align="center">
            <template #default="scope">
              {{ formatTime(scope.row.collectTime) }}
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup name="DouyinAnalysis">
import { computed, getCurrentInstance, ref } from 'vue'
import { listDouyinAccount } from '@/api/publicity/douyinAccount'
import { getDouyinOverview, syncDouyinAnalysis } from '@/api/publicity/douyinAnalysis'

const { proxy } = getCurrentInstance()

const accountOptions = ref([])
const queryParams = ref({
  accountId: undefined
})

const overview = ref(null)
const loading = ref(false)

const account = computed(() => overview.value?.account || {})
const snapshotList = computed(() => overview.value?.snapshots || [])
const videoList = computed(() => overview.value?.videos || [])

function loadAccounts() {
  listDouyinAccount({ pageNum: 1, pageSize: 100 }).then(res => {
    accountOptions.value = res.rows || []
    if (!queryParams.value.accountId && accountOptions.value.length) {
      queryParams.value.accountId = accountOptions.value[0].id
      handleQuery()
    }
  })
}

function handleQuery() {
  if (!queryParams.value.accountId) {
    proxy.$modal.msgError('请先选择抖音账号')
    return
  }
  loading.value = true
  getDouyinOverview(queryParams.value.accountId).then(res => {
    overview.value = res.data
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
    overview.value = res.data
    proxy.$modal.msgSuccess('同步成功')
  }).finally(() => {
    proxy.$modal.closeLoading()
  })
}

function formatTime(value) {
  if (!value) return '-'
  return proxy.parseTime(value, '{y}-{m}-{d} {h}:{i}')
}

function formatDate(value) {
  if (!value) return '-'
  return proxy.parseTime(value, '{y}-{m}-{d}')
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
.stat-card { height: 100%; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { margin-top: 6px; font-size: 20px; font-weight: 600; }
</style>
