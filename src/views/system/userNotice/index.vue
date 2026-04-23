<template>
  <div class="app-container">
    <el-table v-loading="loading" :data="noticeList">
      <el-table-column label="标题" align="center" prop="title" />
      <el-table-column label="内容" align="center" prop="content" :show-overflow-tooltip="true" />
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.status == '0'" type="warning">未读</el-tag>
          <el-tag v-else type="success">已读</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150">
        <template #default="scope">
          <el-button link type="primary" @click="handleRead(scope.row)" v-if="scope.row.status == '0'">标记已读</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup name="UserNotice">
import { listUserNotice, markAsRead } from "@/api/system/userNotice"

const { proxy } = getCurrentInstance()
const noticeList = ref([])
const loading = ref(true)

function getList() {
  loading.value = true
  listUserNotice().then(response => {
    noticeList.value = response.rows || response.data || []
    loading.value = false
  })
}

function handleRead(row) {
  markAsRead(row.noticeId).then(() => {
    proxy.$modal.msgSuccess("已标记为已读")
    getList()
  })
}

getList()
</script>
