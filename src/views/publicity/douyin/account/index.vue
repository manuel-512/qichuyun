<template>
  <div class="app-container">
    <el-card class="mb16">
      <div class="header">
        <div class="title">抖音账号授权</div>
        <div class="subtitle">授权后可同步账号数据、视频表现与评论信息</div>
      </div>
      <div class="actions">
        <el-button type="primary" @click="handleAuth" v-hasPermi="['publicity:douyin:account:auth']">授权账号</el-button>
        <el-button @click="getList">刷新列表</el-button>
      </div>
    </el-card>

    <el-table v-loading="loading" :data="accountList">
      <el-table-column label="账号名称" prop="accountName" min-width="160" />
      <el-table-column label="账号ID" prop="accountId" min-width="160" />
      <el-table-column label="粉丝数" prop="fansCount" width="120" />
      <el-table-column label="作品数" prop="videoCount" width="100" />
      <el-table-column label="获赞数" prop="likeCount" width="120" />
      <el-table-column label="最近同步" prop="lastSyncTime" width="170">
        <template #default="scope">
          {{ parseTime(scope.row.lastSyncTime) }}
        </template>
      </el-table-column>
      <el-table-column label="Token到期" prop="tokenExpireTime" width="170">
        <template #default="scope">
          {{ parseTime(scope.row.tokenExpireTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="handleSync(scope.row)" v-hasPermi="['publicity:douyin:account:sync']">同步数据</el-button>
          <el-button link type="primary" @click="handleRefresh(scope.row)" v-hasPermi="['publicity:douyin:account:refresh']">刷新Token</el-button>
        </template>
      </el-table-column>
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

<script setup name="DouyinAccount">
import { getCurrentInstance, ref } from 'vue'
import { listDouyinAccount, getDouyinAuthUrl, syncDouyinAccount, refreshDouyinAccount } from '@/api/publicity/douyinAccount'

const { proxy } = getCurrentInstance()

const accountList = ref([])
const loading = ref(false)
const total = ref(0)

const queryParams = ref({
  pageNum: 1,
  pageSize: 10
})

function getList() {
  loading.value = true
  listDouyinAccount(queryParams.value).then(res => {
    accountList.value = res.rows || []
    total.value = res.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleAuth() {
  getDouyinAuthUrl().then(res => {
    console.log('Auth response:', res)
    if (res.code === 200 && res.data) {
      console.log('Redirecting to:', res.data)
      window.location.replace(res.data)
    } else {
      proxy.$modal.msgError(res.msg || '获取授权链接失败')
    }
  }).catch(err => {
    console.error('Auth error:', err)
    proxy.$modal.msgError('获取授权链接失败: ' + err)
  })
}

function handleSync(row) {
  if (!row?.id) return
  proxy.$modal.loading('同步中...')
  syncDouyinAccount(row.id).then(res => {
    if (res.code === 200) {
      proxy.$modal.msgSuccess('同步成功')
      getList()
    }
  }).finally(() => {
    proxy.$modal.closeLoading()
  })
}

function handleRefresh(row) {
  if (!row?.id) return
  refreshDouyinAccount(row.id).then(res => {
    if (res.code === 200) {
      proxy.$modal.msgSuccess('刷新成功')
      getList()
    }
  })
}

function parseTime(value) {
  if (!value) return '-'
  return proxy.parseTime(value, '{y}-{m}-{d} {h}:{i}')
}

getList()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.header { display: flex; flex-direction: column; gap: 6px; }
.title { font-size: 18px; font-weight: 600; }
.subtitle { color: #909399; font-size: 13px; }
.actions { margin-top: 12px; display: flex; gap: 10px; }
</style>
