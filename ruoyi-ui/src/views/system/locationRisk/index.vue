<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="78px">
      <el-form-item label="员工" prop="employeeName">
        <el-input v-model="queryParams.employeeName" placeholder="请输入员工姓名" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="员工ID" prop="employeeId">
        <el-input v-model="queryParams.employeeId" placeholder="请输入员工ID" clearable style="width: 150px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="风险等级" prop="riskLevel">
        <el-select v-model="queryParams.riskLevel" placeholder="全部等级" clearable style="width: 140px">
          <el-option label="低" value="low" />
          <el-option label="中" value="medium" />
          <el-option label="高" value="high" />
        </el-select>
      </el-form-item>
      <el-form-item label="决策" prop="decision">
        <el-select v-model="queryParams.decision" placeholder="全部决策" clearable style="width: 140px">
          <el-option label="观察" value="observe" />
          <el-option label="通过" value="pass" />
          <el-option label="复核" value="review" />
          <el-option label="拦截" value="block" />
        </el-select>
      </el-form-item>
      <el-form-item label="处理状态" prop="processStatus">
        <el-select v-model="queryParams.processStatus" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="待处理" value="pending" />
          <el-option label="已忽略" value="ignored" />
          <el-option label="已确认" value="confirmed" />
        </el-select>
      </el-form-item>
      <el-form-item label="打卡日期" style="width: 308px">
        <el-date-picker
          v-model="dateRange"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="success" plain icon="CircleCheck" :disabled="single" @click="handleIgnore" v-hasPermi="['system:locationRisk:edit']">忽略</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Warning" :disabled="single" @click="handleConfirm" v-hasPermi="['system:locationRisk:edit']">确认异常</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Refresh" :disabled="single" @click="handlePending" v-hasPermi="['system:locationRisk:edit']">恢复待处理</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:locationRisk:remove']">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="riskList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="员工" min-width="130" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.employeeName || scope.row.employeeId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="部门" prop="deptName" min-width="120" show-overflow-tooltip />
      <el-table-column label="打卡时间" prop="clockTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.clockTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="风险分" prop="riskScore" width="90" align="center">
        <template #default="scope">
          <el-tag :type="riskScoreType(scope.row.riskScore)">{{ scope.row.riskScore || 0 }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="等级" prop="riskLevel" width="90">
        <template #default="scope">
          <el-tag :type="riskLevelType(scope.row.riskLevel)">{{ riskLevelText(scope.row.riskLevel) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="决策" prop="decision" width="90">
        <template #default="scope">
          <el-tag type="info" effect="plain">{{ decisionText(scope.row.decision) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="处理" prop="processStatus" width="100">
        <template #default="scope">
          <el-tag :type="processType(scope.row.processStatus)">{{ processText(scope.row.processStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="定位精度" prop="gpsAccuracy" width="110">
        <template #default="scope">
          <span>{{ formatMeters(scope.row.gpsAccuracy) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="距公司" prop="distanceToCompany" width="110">
        <template #default="scope">
          <span>{{ formatMeters(scope.row.distanceToCompany) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="网络" prop="networkType" width="90">
        <template #default="scope">
          <span>{{ scope.row.networkType || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="Wi-Fi" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.wifiSsid || scope.row.wifiBssid || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="客户端IP" prop="clientIp" min-width="130" show-overflow-tooltip />
      <el-table-column label="时间偏差" prop="clockSkewSeconds" width="110">
        <template #default="scope">
          <span>{{ formatSeconds(scope.row.clockSkewSeconds) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="采样" prop="sampleCount" width="80" align="center" />
      <el-table-column label="跳点" prop="maxJumpDistance" width="100">
        <template #default="scope">
          <span>{{ formatMeters(scope.row.maxJumpDistance) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="风险标记" prop="riskFlags" min-width="190" show-overflow-tooltip />
      <el-table-column label="风险原因" prop="riskReason" min-width="230" show-overflow-tooltip />
      <el-table-column label="设备ID" prop="trustedDeviceId" min-width="170" show-overflow-tooltip />
      <el-table-column label="平台" prop="appPlatform" width="90" />
      <el-table-column label="操作" align="center" fixed="right" width="260" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleDetail(scope.row)">详情</el-button>
          <el-button link type="success" icon="CircleCheck" @click="handleIgnore(scope.row)" v-hasPermi="['system:locationRisk:edit']">忽略</el-button>
          <el-button link type="warning" icon="Warning" @click="handleConfirm(scope.row)" v-hasPermi="['system:locationRisk:edit']">异常</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:locationRisk:remove']">删除</el-button>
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

    <el-dialog title="位置环境风险详情" v-model="detailOpen" width="820px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="员工">{{ detail.employeeName || detail.employeeId }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ detail.deptName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="风险分">{{ detail.riskScore || 0 }}</el-descriptions-item>
        <el-descriptions-item label="风险等级">{{ riskLevelText(detail.riskLevel) }}</el-descriptions-item>
        <el-descriptions-item label="模拟定位">{{ yesNo(detail.clientMocked) }}</el-descriptions-item>
        <el-descriptions-item label="开发者模式">{{ yesNo(detail.developerMode) }}</el-descriptions-item>
        <el-descriptions-item label="允许模拟位置">{{ yesNo(detail.mockLocationEnabled) }}</el-descriptions-item>
        <el-descriptions-item label="定位来源">{{ detail.provider || '-' }}</el-descriptions-item>
        <el-descriptions-item label="坐标">{{ detail.gpsLat }}, {{ detail.gpsLng }}</el-descriptions-item>
        <el-descriptions-item label="地址">{{ detail.address || '-' }}</el-descriptions-item>
        <el-descriptions-item label="网络类型">{{ detail.networkType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="Wi-Fi">{{ detail.wifiSsid || detail.wifiBssid || '-' }}</el-descriptions-item>
        <el-descriptions-item label="客户端IP">{{ detail.clientIp || '-' }}</el-descriptions-item>
        <el-descriptions-item label="办公IP命中">{{ yesNo(detail.officeIpMatched) }}</el-descriptions-item>
        <el-descriptions-item label="设备时间偏差">{{ formatSeconds(detail.clockSkewSeconds) }}</el-descriptions-item>
        <el-descriptions-item label="处理意见">{{ detail.processRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-input v-model="detail.clientPayload" type="textarea" :rows="8" readonly class="mt16" />
    </el-dialog>
  </div>
</template>

<script setup name="LocationRisk">
import { getCurrentInstance, ref } from 'vue'
import {
  confirmLocationRisk,
  delLocationRisk,
  getLocationRisk,
  ignoreLocationRisk,
  listLocationRisk,
  pendingLocationRisk
} from '@/api/system/locationRisk'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const showSearch = ref(true)
const single = ref(true)
const multiple = ref(true)
const ids = ref([])
const riskList = ref([])
const total = ref(0)
const dateRange = ref([])
const detailOpen = ref(false)
const detail = ref({})

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  employeeName: undefined,
  employeeId: undefined,
  riskLevel: undefined,
  decision: undefined,
  processStatus: undefined
})

function getList() {
  loading.value = true
  listLocationRisk(buildQueryParams()).then(response => {
    riskList.value = response.rows || []
    total.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function buildQueryParams() {
  const params = { ...queryParams.value }
  if (dateRange.value && dateRange.value.length === 2) {
    params.beginClockTime = dateRange.value[0]
    params.endClockTime = dateRange.value[1]
  }
  return params
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  dateRange.value = []
  proxy.resetForm('queryRef')
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function selectedId(row) {
  return row.id || ids.value[0]
}

function runProcess(row, label, action) {
  const id = selectedId(row)
  if (!id) {
    proxy.$modal.msgError('请选择记录')
    return
  }
  proxy.$modal.prompt(`请输入处理意见（${label}）`).then(({ value }) => {
    return action(id, { remark: value || label })
  }).then(() => {
    proxy.$modal.msgSuccess('操作成功')
    getList()
  }).catch(() => {})
}

function handleIgnore(row = {}) {
  runProcess(row, '忽略', ignoreLocationRisk)
}

function handleConfirm(row = {}) {
  runProcess(row, '确认位置环境异常', confirmLocationRisk)
}

function handlePending(row = {}) {
  runProcess(row, '恢复待处理', pendingLocationRisk)
}

function handleDetail(row) {
  getLocationRisk(row.id).then(response => {
    detail.value = response.data || {}
    detailOpen.value = true
  })
}

function handleDelete(row = {}) {
  const _ids = row.id || ids.value
  if (!_ids || (Array.isArray(_ids) && !_ids.length)) {
    proxy.$modal.msgError('请选择记录')
    return
  }
  proxy.$modal.confirm('是否确认删除定位风险编号为"' + _ids + '"的数据项？').then(function() {
    return delLocationRisk(_ids)
  }).then(() => {
    proxy.$modal.msgSuccess('删除成功')
    getList()
  }).catch(() => {})
}

function riskScoreType(score) {
  const value = Number(score || 0)
  if (value >= 100) return 'danger'
  if (value >= 70) return 'warning'
  return 'success'
}

function riskLevelType(level) {
  if (level === 'high') return 'danger'
  if (level === 'medium') return 'warning'
  return 'success'
}

function riskLevelText(level) {
  return ({ low: '低', medium: '中', high: '高' })[level] || '-'
}

function decisionText(value) {
  return ({ observe: '观察', pass: '通过', review: '复核', block: '拦截' })[value] || value || '-'
}

function processText(value) {
  return ({ pending: '待处理', ignored: '已忽略', confirmed: '已确认' })[value] || value || '-'
}

function processType(value) {
  if (value === 'confirmed') return 'danger'
  if (value === 'ignored') return 'success'
  return 'warning'
}

function yesNo(value) {
  if (value === undefined || value === null || value === '') return '-'
  return Number(value) === 1 ? '是' : '否'
}

function formatMeters(value) {
  const num = Number(value)
  if (!Number.isFinite(num) || num <= 0) return '-'
  return num >= 1000 ? `${(num / 1000).toFixed(2)}km` : `${Math.round(num)}m`
}

function formatSeconds(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return '-'
  const abs = Math.abs(num)
  return `${num > 0 ? '+' : num < 0 ? '-' : ''}${abs}s`
}

getList()
</script>

<style scoped>
.mt16 {
  margin-top: 16px;
}
</style>
