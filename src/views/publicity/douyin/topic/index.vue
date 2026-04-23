<template>
  <div class="app-container">
    <el-card class="mb16">
      <div style="font-size: 18px; font-weight: bold; margin-bottom: 10px;">抖音热门话题分析</div>
      <div style="color: #909399;">实时监控抖音平台热门话题，把握营销热点</div>
    </el-card>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="topicList">
      <el-table-column label="排名" type="index" width="60" align="center" />
      <el-table-column label="话题名称" prop="topicName" min-width="200" />
      <el-table-column label="话题标签" prop="topicTag" width="100" align="center" />
      <el-table-column label="浏览量" prop="viewCount" width="120" align="center">
        <template #default="scope">
          {{ formatNumber(scope.row.viewCount) }}
        </template>
      </el-table-column>
      <el-table-column label="视频数" prop="videoCount" width="100" align="center" />
      <el-table-column label="热度分数" prop="heatScore" width="100" align="center">
        <template #default="scope">
          <el-tag :type="getScoreType(scope.row.heatScore)">{{ scope.row.heatScore }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="趋势" prop="trendType" width="120" align="center">
        <template #default="scope">
          <el-tag v-if="scope.row.trendType === 'rising'" type="success">
            ↑ {{ scope.row.trendRate }}%
          </el-tag>
          <el-tag v-else-if="scope.row.trendType === 'falling'" type="danger">
            ↓ {{ scope.row.trendRate }}%
          </el-tag>
          <el-tag v-else type="info">→ {{ scope.row.trendRate }}%</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="采集时间" prop="collectTime" width="160" align="center">
        <template #default="scope">
          {{ parseTime(scope.row.collectTime) }}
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

<script setup name="DouyinHotTopic">
import { listHotTopic } from '@/api/publicity/topic'

const { proxy } = getCurrentInstance()

const topicList = ref([])
const loading = ref(true)
const total = ref(0)

const queryParams = ref({
  pageNum: 1,
  pageSize: 10
})

function getList() {
  loading.value = true
  listHotTopic(queryParams.value).then(response => {
    topicList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

function formatNumber(num) {
  if (num >= 100000000) {
    return (num / 100000000).toFixed(1) + '亿'
  } else if (num >= 10000) {
    return (num / 10000).toFixed(1) + '万'
  }
  return num
}

function getScoreType(score) {
  if (score >= 90) return 'danger'
  if (score >= 80) return 'warning'
  return 'success'
}

getList()
</script>
