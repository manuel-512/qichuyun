<template>
  <div class="app-container">
    <el-alert
      class="mb12"
      title="默认只展示员工当前主考勤手机。员工用其他手机打卡时，会在考勤记录里留下照片、原因和处理状态。"
      type="info"
      show-icon
      :closable="false"
    />
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="78px">
      <el-form-item label="员工" prop="userName">
        <el-input v-model="queryParams.userName" placeholder="账号或姓名" clearable style="width: 220px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="用户ID" prop="userId">
        <el-input v-model="queryParams.userId" placeholder="请输入用户ID" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="平台" prop="platform">
        <el-select v-model="queryParams.platform" placeholder="全部平台" clearable style="width: 150px">
          <el-option label="Android" value="android" />
          <el-option label="iOS" value="ios" />
          <el-option label="H5" value="h5" />
        </el-select>
      </el-form-item>
      <el-form-item label="处理状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 150px">
          <el-option label="待审核" value="pending" />
          <el-option label="已启用" value="active" />
          <el-option label="需复核" value="review" />
          <el-option label="已拉黑" value="blocked" />
          <el-option label="已替换" value="replaced" />
        </el-select>
      </el-form-item>
      <el-form-item label="主考勤" prop="isPrimary">
        <el-select v-model="queryParams.isPrimary" placeholder="全部" clearable style="width: 120px">
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button plain icon="View" @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? '隐藏高级信息' : '查看高级信息' }}
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="deviceList">
      <el-table-column label="员工" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <div class="employee-cell">
            <span>{{ scope.row.nickName || scope.row.userName || '-' }}</span>
            <small>{{ scope.row.userName || scope.row.userId }}</small>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="部门" prop="deptName" min-width="120" show-overflow-tooltip />
      <el-table-column label="手机号" prop="phonenumber" width="120" />
      <el-table-column label="手机系统" prop="platform" width="100">
        <template #default="scope">
          <el-tag type="info" effect="plain">{{ formatPlatform(scope.row.platform) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="主考勤手机" prop="deviceModel" min-width="170" show-overflow-tooltip />
      <el-table-column label="App版本" prop="appVersion" width="100" />
      <el-table-column label="处理状态" prop="status" width="100">
        <template #default="scope">
          <el-tag :type="statusMeta(scope.row.status).type">{{ statusMeta(scope.row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="主考勤" prop="isPrimary" width="90" align="center">
        <template #default="scope">
          <el-tag v-if="Number(scope.row.isPrimary) === 1" type="success" effect="dark">是</el-tag>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="风险分" prop="riskScore" width="90" align="center">
        <template #default="scope">
          <el-tag :type="riskType(scope.row.riskScore)">{{ scope.row.riskScore || 0 }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="30天设备数" prop="userRecentDeviceCount" width="110" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.userRecentDeviceCount >= 3 ? 'warning' : 'info'" effect="plain">
            {{ scope.row.userRecentDeviceCount || 0 }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="同指纹账号" prop="fingerprintUserCount" width="110" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.fingerprintUserCount > 1 ? 'danger' : 'info'" effect="plain">
            {{ scope.row.fingerprintUserCount || 0 }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="设备ID" prop="deviceId" min-width="220" show-overflow-tooltip />
      <el-table-column v-if="showAdvanced" label="安装ID" prop="installId" min-width="150" show-overflow-tooltip />
      <el-table-column v-if="showAdvanced" label="指纹哈希" prop="deviceFingerprintHash" min-width="180" show-overflow-tooltip />
      <el-table-column v-if="showAdvanced" label="恢复来源" min-width="160" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ formatRecovery(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="系统判断" min-width="220" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ sanitizeTechnicalReason(scope.row.riskReason) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="绑定时间" prop="bindTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.bindTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="最后打卡" prop="lastClockTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.lastClockTime) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="最后活跃" prop="lastSeenTime" width="170">
        <template #default="scope">
          <span>{{ parseTime(scope.row.lastSeenTime) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="showAdvanced" label="IP" min-width="150" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.lastIp || scope.row.bindIp || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" fixed="right" width="100" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:trustedDevice:edit']">删除</el-button>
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

<script setup name="TrustedDevice">
import { getCurrentInstance, ref } from 'vue'
import {
  deleteTrustedDevice,
  listTrustedDevice
} from '@/api/system/trustedDevice'
import { sanitizeTechnicalReason } from '@/utils/attendanceRiskText'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const showSearch = ref(true)
const deviceList = ref([])
const total = ref(0)
const showAdvanced = ref(false)

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  userName: undefined,
  userId: undefined,
  deviceId: undefined,
  deviceFingerprintHash: undefined,
  platform: undefined,
  status: undefined,
  isPrimary: 1
})

function getList() {
  loading.value = true
  listTrustedDevice(buildQueryParams()).then(response => {
    deviceList.value = response.rows || []
    total.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function buildQueryParams() {
  const params = {}
  Object.keys(queryParams.value).forEach(key => {
    const value = queryParams.value[key]
    if (value !== undefined && value !== null && value !== '') {
      params[key] = value
    }
  })
  return params
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

function handleDelete(row = {}) {
  const deviceId = row.deviceId
  if (!deviceId) {
    proxy.$modal.msgError('请选择手机')
    return
  }
  const employeeName = row.nickName || row.userName || row.userId || '该员工'
  proxy.$modal.confirm(`确认解绑 ${employeeName} 的主考勤手机？解绑后员工需要重新绑定主设备。`).then(() => {
    return deleteTrustedDevice(deviceId)
  }).then(() => {
    proxy.$modal.msgSuccess('主设备已解绑')
    getList()
  }).catch(() => {})
}

function statusMeta(status) {
  const map = {
    pending: { label: '待确认', type: 'warning' },
    active: { label: '已启用', type: 'success' },
    review: { label: '待确认', type: 'danger' },
    blocked: { label: '已拉黑', type: 'info' },
    replaced: { label: '已替换', type: 'info' }
  }
  return map[status] || { label: status || '-', type: 'info' }
}

function riskType(score) {
  const value = Number(score || 0)
  if (value >= 80) return 'danger'
  if (value >= 50) return 'warning'
  return 'success'
}

function formatPlatform(platform) {
  if (!platform) return '-'
  const value = String(platform).toLowerCase()
  if (value === 'android') return 'Android'
  if (value === 'ios') return 'iOS'
  if (value === 'h5') return 'H5'
  return platform
}

function formatRecovery(row) {
  if (!row || !row.recoveryType) return '-'
  const source = row.recoverFromDeviceId ? `：${row.recoverFromDeviceId}` : ''
  return `${recoveryText(row.recoveryType)}${source}`
}

function recoveryText(value) {
  return {
  fingerprint_reinstall: '指纹匹配重装恢复'
  }[value] || sanitizeTechnicalReason(value)
}

getList()
</script>

<style scoped>
.employee-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.employee-cell small {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.mb12 {
  margin-bottom: 12px;
}
</style>
