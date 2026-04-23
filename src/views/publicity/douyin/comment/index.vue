<template>
  <div class="app-container">
    <el-card class="mb16">
      <div class="header">
        <div class="title">抖音视频评论</div>
        <div class="subtitle">同步评论并查看分析状态</div>
      </div>
      <el-form :inline="true" :model="queryParams" class="toolbar">
        <el-form-item label="账号">
          <el-select v-model="selectedAccountId" placeholder="请选择账号" clearable filterable class="account-select">
            <el-option
              v-for="item in accountOptions"
              :key="item.id"
              :label="item.accountName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="视频ID">
          <el-input v-model="queryParams.videoId" placeholder="可选" clearable class="input-narrow" />
        </el-form-item>
        <el-form-item label="分析状态">
          <el-select v-model="queryParams.isAnalyzed" placeholder="全部" clearable class="input-narrow">
            <el-option label="未分析" value="0" />
            <el-option label="已分析" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="同步数量">
          <el-input-number v-model="syncLimit" :min="10" :max="200" controls-position="right" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button v-hasPermi="['publicity:douyin:comment:sync']" type="success" @click="handleSync">同步评论</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-table v-loading="loading" :data="commentList">
      <el-table-column label="用户" min-width="160">
        <template #default="scope">
          <div class="user-cell">
            <el-avatar v-if="scope.row.userAvatar" :src="scope.row.userAvatar" size="small" />
            <span>{{ scope.row.userName || scope.row.userId }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="评论内容" prop="commentContent" min-width="260" show-overflow-tooltip />
      <el-table-column label="点赞" prop="likeCount" width="80" align="center" />
      <el-table-column label="回复" prop="replyCount" width="80" align="center" />
      <el-table-column label="分析状态" prop="isAnalyzed" width="100" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.isAnalyzed === '1' ? 'success' : 'info'">
            {{ scope.row.isAnalyzed === '1' ? '已分析' : '未分析' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="评论时间" prop="commentTime" width="160" align="center">
        <template #default="scope">
          {{ formatTime(scope.row.commentTime) }}
        </template>
      </el-table-column>
      <el-table-column label="视频ID" prop="videoId" min-width="160" show-overflow-tooltip />
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup name="DouyinComment">
import { getCurrentInstance, ref } from 'vue'
import { listDouyinAccount } from '@/api/publicity/douyinAccount'
import { listDouyinComment, syncDouyinComment } from '@/api/publicity/douyinComment'

const { proxy } = getCurrentInstance()

const accountOptions = ref([])
const selectedAccountId = ref()
const syncLimit = ref(50)

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  accountId: '',
  videoId: '',
  isAnalyzed: ''
})

const commentList = ref([])
const total = ref(0)
const loading = ref(false)

function loadAccounts() {
  listDouyinAccount({ pageNum: 1, pageSize: 100 }).then(res => {
    accountOptions.value = res.rows || []
    if (!selectedAccountId.value && accountOptions.value.length) {
      selectedAccountId.value = accountOptions.value[0].id
      syncAccountFilter()
      getList()
    }
  })
}

function syncAccountFilter() {
  const account = accountOptions.value.find(item => item.id === selectedAccountId.value)
  queryParams.value.accountId = account ? account.accountId : ''
}

function getList() {
  loading.value = true
  listDouyinComment(queryParams.value).then(res => {
    commentList.value = res.rows || []
    total.value = res.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  syncAccountFilter()
  if (!queryParams.value.accountId) {
    proxy.$modal.msgError('请先选择抖音账号')
    return
  }
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  queryParams.value.videoId = ''
  queryParams.value.isAnalyzed = ''
  queryParams.value.pageNum = 1
  syncAccountFilter()
  getList()
}

function handleSync() {
  if (!selectedAccountId.value) {
    proxy.$modal.msgError('请先选择抖音账号')
    return
  }
  proxy.$modal.loading('同步中...')
  syncDouyinComment({
    accountId: selectedAccountId.value,
    videoId: queryParams.value.videoId,
    limit: syncLimit.value
  }).then(res => {
    proxy.$modal.msgSuccess(`同步完成：${res.data || 0} 条`)
    handleQuery()
  }).finally(() => {
    proxy.$modal.closeLoading()
  })
}

function formatTime(value) {
  if (!value) return '-'
  return proxy.parseTime(value, '{y}-{m}-{d} {h}:{i}')
}

loadAccounts()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.header { display: flex; flex-direction: column; gap: 6px; }
.title { font-size: 18px; font-weight: 600; }
.subtitle { color: #909399; font-size: 13px; }
.toolbar { margin-top: 12px; }
.account-select { width: 220px; }
.input-narrow { width: 180px; }
.user-cell { display: flex; align-items: center; gap: 8px; }
</style>
