<template>
  <div class="app-container attendance-track-page">
    <el-alert
      class="mb12"
      type="warning"
      show-icon
      :closable="false"
      title="轨迹采集依赖员工打开钉钉 H5 微应用；进程被杀后无法继续上传，系统通过心跳超时标记为中断并进入审核。"
    />

    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="78px">
      <el-form-item label="员工">
        <el-input v-model="queryParams.employeeName" placeholder="员工姓名" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="员工ID">
        <el-input v-model="queryParams.employeeId" placeholder="员工ID" clearable style="width: 130px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="轨迹状态">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
          <el-option label="采集中" value="tracking" />
          <el-option label="已暂停" value="paused" />
          <el-option label="已中断" value="interrupted" />
          <el-option label="已关闭" value="closed" />
          <el-option label="已豁免" value="exempt" />
        </el-select>
      </el-form-item>
      <el-form-item label="处理状态">
        <el-select v-model="queryParams.processStatus" placeholder="全部" clearable style="width: 140px">
          <el-option label="待处理" value="pending" />
          <el-option label="已核实" value="confirmed" />
          <el-option label="误报" value="ignored" />
          <el-option label="已处理" value="processed" />
        </el-select>
      </el-form-item>
      <el-form-item label="轨迹日期">
        <el-date-picker
          v-model="dateRange"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Warning" :loading="scanLoading" @click="handleInterruptScan">扫描中断</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="CircleCheck" :disabled="single" @click="handleProcess('confirmed')">已核实</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain icon="Remove" :disabled="single" @click="handleProcess('ignored')">误报</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Finished" :disabled="single" @click="handleProcess('processed')">已处理</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="sessionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="员工" min-width="130" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.employeeName || scope.row.employeeId }}</template>
      </el-table-column>
      <el-table-column label="部门" prop="deptName" min-width="140" show-overflow-tooltip />
      <el-table-column label="日期" prop="trackDate" width="120" />
      <el-table-column label="状态" prop="status" width="100">
        <template #default="scope">
          <el-tag :type="sessionStatusType(scope.row.status)">{{ sessionStatusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="处理" prop="processStatus" width="100">
        <template #default="scope">
          <el-tag :type="processStatusType(scope.row.processStatus)" effect="plain">{{ processStatusText(scope.row.processStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="开始时间" prop="startTime" width="170" />
      <el-table-column label="最后心跳" prop="lastHeartbeatTime" width="170" />
      <el-table-column label="结束时间" prop="endTime" width="170" />
      <el-table-column label="预期结束" prop="expectedEndTime" width="170" />
      <el-table-column label="超时秒数" prop="heartbeatTimeoutSeconds" width="100" align="right" />
      <el-table-column label="点位" prop="pointCount" width="80" align="right" />
      <el-table-column label="来源" prop="source" width="130" />
      <el-table-column label="中断原因" prop="interruptReason" min-width="220" show-overflow-tooltip />
      <el-table-column label="处理备注" prop="processRemark" min-width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="220" fixed="right" align="center">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="openDetail(scope.row)">详情</el-button>
          <el-button link type="success" icon="CircleCheck" @click="handleProcess('confirmed', scope.row)">核实</el-button>
          <el-button link type="info" icon="Remove" @click="handleProcess('ignored', scope.row)">误报</el-button>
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

    <el-dialog title="轨迹 Session 详情" v-model="detailOpen" width="980px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="员工">{{ detail.employeeName || detail.employeeId }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ detail.deptName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="日期">{{ detail.trackDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ sessionStatusText(detail.status) }}</el-descriptions-item>
        <el-descriptions-item label="开始">{{ detail.startTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="结束">{{ detail.endTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="最后心跳">{{ detail.lastHeartbeatTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="预期结束">{{ detail.expectedEndTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="点位数">{{ detail.pointCount || 0 }}</el-descriptions-item>
        <el-descriptions-item label="心跳超时">{{ detail.heartbeatTimeoutSeconds || '-' }} 秒</el-descriptions-item>
        <el-descriptions-item label="开始原因">{{ detail.startReason || '-' }}</el-descriptions-item>
        <el-descriptions-item label="关闭原因">{{ detail.closeReason || '-' }}</el-descriptions-item>
        <el-descriptions-item label="中断原因" :span="2">{{ detail.interruptReason || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理备注" :span="2">{{ detail.processRemark || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-table class="mt12" v-loading="pointLoading" :data="pointList" max-height="360">
        <el-table-column label="时间" prop="recordTime" width="170" />
        <el-table-column label="纬度" prop="gpsLat" width="120" />
        <el-table-column label="经度" prop="gpsLng" width="120" />
        <el-table-column label="精度" prop="accuracy" width="90">
          <template #default="scope">{{ formatMeters(scope.row.accuracy) }}</template>
        </el-table-column>
        <el-table-column label="速度" prop="speed" width="90" />
        <el-table-column label="来源" prop="provider" width="110" />
        <el-table-column label="网络" prop="networkType" width="100" />
        <el-table-column label="平台" prop="appPlatform" width="100" />
        <el-table-column label="异常标记" prop="abnormalFlags" min-width="160" show-overflow-tooltip />
        <el-table-column label="地址" prop="address" min-width="220" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup name="AttendanceTrack">
import { getCurrentInstance, ref } from 'vue'
import {
  getAttendanceTrackSession,
  listAttendanceTrackPoints,
  listAttendanceTrackSessions,
  processAttendanceTrackSession,
  scanInterruptedTrackSessions
} from '@/api/system/attendanceTrack'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const pointLoading = ref(false)
const scanLoading = ref(false)
const showSearch = ref(true)
const single = ref(true)
const multiple = ref(true)
const ids = ref([])
const sessionList = ref([])
const total = ref(0)
const dateRange = ref([])
const detailOpen = ref(false)
const detail = ref({})
const pointList = ref([])

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  employeeName: undefined,
  employeeId: undefined,
  status: undefined,
  processStatus: undefined
})

function buildQueryParams() {
  const params = { ...queryParams.value }
  if (dateRange.value?.length === 2) {
    params.beginTrackDate = dateRange.value[0]
    params.endTrackDate = dateRange.value[1]
  }
  return params
}

function getList() {
  loading.value = true
  listAttendanceTrackSessions(buildQueryParams()).then(response => {
    sessionList.value = response.rows || []
    total.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  dateRange.value = []
  proxy.resetForm('queryRef')
  queryParams.value = { pageNum: 1, pageSize: 10 }
  getList()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function selectedId(row) {
  return row?.id || ids.value[0]
}

function handleInterruptScan() {
  scanLoading.value = true
  scanInterruptedTrackSessions().then(response => {
    proxy.$modal.msgSuccess(`扫描完成，标记中断：${response.data ?? 0}`)
    getList()
  }).finally(() => {
    scanLoading.value = false
  })
}

function handleProcess(status, row = null) {
  const id = selectedId(row)
  if (!id) {
    proxy.$modal.msgError('请选择一条轨迹 Session')
    return
  }
  const label = processStatusText(status)
  proxy.$modal.prompt(`请输入处理备注（${label}）`).then(({ value }) => {
    return processAttendanceTrackSession(id, {
      processStatus: status,
      remark: value || label
    })
  }).then(() => {
    proxy.$modal.msgSuccess('处理成功')
    getList()
    if (detailOpen.value && detail.value?.id === id) {
      openDetail({ id })
    }
  }).catch(() => {})
}

function openDetail(row) {
  const id = row.id
  detailOpen.value = true
  pointLoading.value = true
  getAttendanceTrackSession(id).then(response => {
    detail.value = response.data || {}
  })
  listAttendanceTrackPoints({
    pageNum: 1,
    pageSize: 500,
    sessionId: id
  }).then(response => {
    pointList.value = response.rows || []
  }).finally(() => {
    pointLoading.value = false
  })
}

function sessionStatusText(status) {
  return ({
    tracking: '采集中',
    paused: '已暂停',
    interrupted: '已中断',
    closed: '已关闭',
    exempt: '已豁免'
  })[status] || status || '-'
}

function sessionStatusType(status) {
  if (status === 'interrupted') return 'danger'
  if (status === 'tracking') return 'success'
  if (status === 'paused') return 'warning'
  return 'info'
}

function processStatusText(status) {
  return ({
    pending: '待处理',
    confirmed: '已核实',
    ignored: '误报',
    processed: '已处理'
  })[status] || status || '待处理'
}

function processStatusType(status) {
  if (status === 'confirmed') return 'danger'
  if (status === 'ignored') return 'info'
  if (status === 'processed') return 'success'
  return 'warning'
}

function formatMeters(value) {
  const num = Number(value)
  if (!Number.isFinite(num) || num <= 0) return '-'
  return `${Math.round(num)}m`
}

getList()
</script>

<style scoped>
.attendance-track-page {
  background: #f6f8fb;
}

.mb12 {
  margin-bottom: 12px;
}

.mt12 {
  margin-top: 12px;
}
</style>
