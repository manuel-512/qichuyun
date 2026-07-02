<template>
  <div class="app-container dingtalk-attendance-page">
    <el-alert
      class="mb12"
      type="info"
      show-icon
      :closable="false"
      title="钉钉负责原生打卡、审批和设备风控；本系统负责原始数据落库、规则解释、报表和轨迹中断审核。"
    />

    <el-card shadow="never" class="sync-card">
      <template #header>
        <div class="card-header">
          <span>同步与解释</span>
          <el-tag type="info" effect="plain">建议按天或按班次窗口执行</el-tag>
        </div>
      </template>
      <el-form :model="syncForm" :inline="true" label-width="76px">
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="syncForm.beginTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择开始时间"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="syncForm.endTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择结束时间"
            style="width: 190px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Refresh" :loading="actionLoading === 'syncAttendance'" @click="runSync('syncAttendance')">
            同步打卡
          </el-button>
          <el-button type="success" icon="Finished" :loading="actionLoading === 'interpretAttendance'" @click="runSync('interpretAttendance')">
            解释打卡
          </el-button>
          <el-button type="primary" plain icon="Refresh" :loading="actionLoading === 'syncApproval'" @click="runSync('syncApproval')">
            同步审批
          </el-button>
          <el-button type="success" plain icon="Finished" :loading="actionLoading === 'interpretApproval'" @click="runSync('interpretApproval')">
            解释审批
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-tabs v-model="activeTab" class="mt12" @tab-change="handleTabChange">
      <el-tab-pane label="用户绑定" name="bindings">
        <el-form :model="bindingQuery" ref="bindingQueryRef" :inline="true" v-show="showSearch" label-width="72px">
          <el-form-item label="员工">
            <el-input v-model="bindingQuery.nickName" placeholder="员工姓名" clearable style="width: 160px" @keyup.enter="getBindingList" />
          </el-form-item>
          <el-form-item label="钉钉用户">
            <el-input v-model="bindingQuery.dingUserId" placeholder="dingUserId" clearable style="width: 180px" @keyup.enter="getBindingList" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="bindingQuery.activeFlag" placeholder="全部" clearable style="width: 120px">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleBindingQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetBindingQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Plus" @click="openBindingDialog()">新增绑定</el-button>
          </el-col>
          <right-toolbar v-model:showSearch="showSearch" @queryTable="getCurrentTabList" />
        </el-row>

        <el-table v-loading="loading" :data="bindingList">
          <el-table-column label="员工ID" prop="userId" width="90" />
          <el-table-column label="账号" prop="userName" min-width="120" show-overflow-tooltip />
          <el-table-column label="姓名" prop="nickName" min-width="120" show-overflow-tooltip />
          <el-table-column label="部门" prop="deptName" min-width="140" show-overflow-tooltip />
          <el-table-column label="钉钉UserId" prop="dingUserId" min-width="180" show-overflow-tooltip />
          <el-table-column label="钉钉姓名" prop="dingName" min-width="120" show-overflow-tooltip />
          <el-table-column label="手机号" prop="mobile" width="130" />
          <el-table-column label="状态" prop="activeFlag" width="90">
            <template #default="scope">
              <el-tag :type="Number(scope.row.activeFlag) === 1 ? 'success' : 'info'">
                {{ Number(scope.row.activeFlag) === 1 ? '启用' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="最后同步" prop="lastSyncTime" width="170" />
          <el-table-column label="操作" width="100" fixed="right" align="center">
            <template #default="scope">
              <el-button link type="primary" icon="Edit" @click="openBindingDialog(scope.row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="bindingTotal > 0"
          :total="bindingTotal"
          v-model:page="bindingQuery.pageNum"
          v-model:limit="bindingQuery.pageSize"
          @pagination="getBindingList"
        />
      </el-tab-pane>

      <el-tab-pane label="打卡Raw" name="attendanceRaw">
        <el-form :model="attendanceRawQuery" :inline="true" v-show="showSearch" label-width="78px">
          <el-form-item label="员工ID">
            <el-input v-model="attendanceRawQuery.userId" placeholder="员工ID" clearable style="width: 130px" @keyup.enter="getAttendanceRawList" />
          </el-form-item>
          <el-form-item label="钉钉用户">
            <el-input v-model="attendanceRawQuery.dingUserId" placeholder="dingUserId" clearable style="width: 170px" @keyup.enter="getAttendanceRawList" />
          </el-form-item>
          <el-form-item label="解释状态">
            <el-select v-model="attendanceRawQuery.interpretStatus" clearable placeholder="全部" style="width: 130px">
              <el-option label="待解释" value="pending" />
              <el-option label="成功" value="success" />
              <el-option label="失败" value="failed" />
            </el-select>
          </el-form-item>
          <el-form-item label="工作日期">
            <el-date-picker
              v-model="attendanceDateRange"
              value-format="YYYY-MM-DD"
              type="daterange"
              range-separator="-"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="width: 260px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleAttendanceRawQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetAttendanceRawQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="loading" :data="attendanceRawList">
          <el-table-column label="本地员工" prop="userId" width="90" />
          <el-table-column label="钉钉用户" prop="dingUserId" min-width="150" show-overflow-tooltip />
          <el-table-column label="打卡类型" prop="checkType" width="100">
            <template #default="scope">{{ checkTypeText(scope.row.checkType) }}</template>
          </el-table-column>
          <el-table-column label="打卡时间" prop="userCheckTime" width="170" />
          <el-table-column label="工作日" prop="workDate" width="120" />
          <el-table-column label="时间结果" prop="timeResult" width="120" />
          <el-table-column label="位置结果" prop="locationResult" width="120" />
          <el-table-column label="来源" prop="sourceType" width="110" />
          <el-table-column label="地址" prop="address" min-width="220" show-overflow-tooltip />
          <el-table-column label="解释状态" prop="interpretStatus" width="100">
            <template #default="scope">
              <el-tag :type="statusTagType(scope.row.interpretStatus)">{{ statusText(scope.row.interpretStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="本地记录" prop="localRecordId" width="100" />
          <el-table-column label="错误" prop="interpretError" min-width="180" show-overflow-tooltip />
          <el-table-column label="操作" width="90" fixed="right" align="center">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="showPayload(scope.row.rawPayload)">Raw</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="attendanceRawTotal > 0"
          :total="attendanceRawTotal"
          v-model:page="attendanceRawQuery.pageNum"
          v-model:limit="attendanceRawQuery.pageSize"
          @pagination="getAttendanceRawList"
        />
      </el-tab-pane>

      <el-tab-pane label="审批Raw" name="approvalRaw">
        <el-form :model="approvalRawQuery" :inline="true" v-show="showSearch" label-width="78px">
          <el-form-item label="员工ID">
            <el-input v-model="approvalRawQuery.userId" placeholder="员工ID" clearable style="width: 130px" @keyup.enter="getApprovalRawList" />
          </el-form-item>
          <el-form-item label="流程编码">
            <el-input v-model="approvalRawQuery.processCode" placeholder="processCode" clearable style="width: 190px" @keyup.enter="getApprovalRawList" />
          </el-form-item>
          <el-form-item label="业务类型">
            <el-select v-model="approvalRawQuery.localBizType" clearable placeholder="全部" style="width: 130px">
              <el-option label="请假" value="leave" />
              <el-option label="调休" value="dayoff" />
              <el-option label="补卡" value="makeup" />
            </el-select>
          </el-form-item>
          <el-form-item label="解释状态">
            <el-select v-model="approvalRawQuery.interpretStatus" clearable placeholder="全部" style="width: 130px">
              <el-option label="待解释" value="pending" />
              <el-option label="成功" value="success" />
              <el-option label="失败" value="failed" />
            </el-select>
          </el-form-item>
          <el-form-item label="发起时间">
            <el-date-picker
              v-model="approvalDateRange"
              value-format="YYYY-MM-DD"
              type="daterange"
              range-separator="-"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="width: 260px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleApprovalRawQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetApprovalRawQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="loading" :data="approvalRawList">
          <el-table-column label="标题" prop="title" min-width="180" show-overflow-tooltip />
          <el-table-column label="员工ID" prop="userId" width="90" />
          <el-table-column label="钉钉用户" prop="dingUserId" min-width="140" show-overflow-tooltip />
          <el-table-column label="流程编码" prop="processCode" min-width="180" show-overflow-tooltip />
          <el-table-column label="状态" prop="status" width="90" />
          <el-table-column label="结果" prop="result" width="90" />
          <el-table-column label="发起时间" prop="startTime" width="170" />
          <el-table-column label="完成时间" prop="finishTime" width="170" />
          <el-table-column label="本地业务" width="120">
            <template #default="scope">{{ bizTypeText(scope.row.localBizType) }}</template>
          </el-table-column>
          <el-table-column label="本地ID" prop="localBizId" width="100" />
          <el-table-column label="解释状态" prop="interpretStatus" width="100">
            <template #default="scope">
              <el-tag :type="statusTagType(scope.row.interpretStatus)">{{ statusText(scope.row.interpretStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="错误" prop="interpretError" min-width="180" show-overflow-tooltip />
          <el-table-column label="操作" width="90" fixed="right" align="center">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="showPayload(scope.row.rawPayload)">Raw</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="approvalRawTotal > 0"
          :total="approvalRawTotal"
          v-model:page="approvalRawQuery.pageNum"
          v-model:limit="approvalRawQuery.pageSize"
          @pagination="getApprovalRawList"
        />
      </el-tab-pane>

      <el-tab-pane label="同步日志" name="logs">
        <el-form :model="logQuery" :inline="true" v-show="showSearch" label-width="78px">
          <el-form-item label="同步类型">
            <el-select v-model="logQuery.syncType" clearable placeholder="全部" style="width: 150px">
              <el-option label="打卡同步" value="attendance" />
              <el-option label="审批同步" value="approval" />
              <el-option label="打卡解释" value="attendance_interpret" />
              <el-option label="审批解释" value="approval_interpret" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="logQuery.status" clearable placeholder="全部" style="width: 120px">
              <el-option label="运行中" value="running" />
              <el-option label="成功" value="success" />
              <el-option label="失败" value="failed" />
            </el-select>
          </el-form-item>
          <el-form-item label="创建时间">
            <el-date-picker
              v-model="logDateRange"
              value-format="YYYY-MM-DD"
              type="daterange"
              range-separator="-"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="width: 260px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleLogQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetLogQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="loading" :data="logList">
          <el-table-column label="类型" prop="syncType" width="150">
            <template #default="scope">{{ syncTypeText(scope.row.syncType) }}</template>
          </el-table-column>
          <el-table-column label="状态" prop="status" width="100">
            <template #default="scope">
              <el-tag :type="statusTagType(scope.row.status)">{{ statusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="窗口开始" prop="windowStart" width="170" />
          <el-table-column label="窗口结束" prop="windowEnd" width="170" />
          <el-table-column label="总数" prop="totalCount" width="80" align="right" />
          <el-table-column label="成功" prop="successCount" width="80" align="right" />
          <el-table-column label="失败" prop="failCount" width="80" align="right" />
          <el-table-column label="错误" prop="errorMessage" min-width="220" show-overflow-tooltip />
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="scope">
              <el-button link type="primary" icon="View" @click="showLog(scope.row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="logTotal > 0"
          :total="logTotal"
          v-model:page="logQuery.pageNum"
          v-model:limit="logQuery.pageSize"
          @pagination="getLogList"
        />
      </el-tab-pane>
    </el-tabs>

    <el-dialog :title="bindingForm.id ? '编辑钉钉用户绑定' : '新增钉钉用户绑定'" v-model="bindingOpen" width="720px" append-to-body>
      <el-form :model="bindingForm" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="本地员工ID">
              <el-input v-model="bindingForm.userId" placeholder="sys_user.user_id" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="本地账号">
              <el-input v-model="bindingForm.userName" placeholder="登录账号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="员工姓名">
              <el-input v-model="bindingForm.nickName" placeholder="员工姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部门名称">
              <el-input v-model="bindingForm.deptName" placeholder="部门名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="钉钉CorpId">
              <el-input v-model="bindingForm.corpId" placeholder="corpId" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="钉钉UserId">
              <el-input v-model="bindingForm.dingUserId" placeholder="userid" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="UnionId">
              <el-input v-model="bindingForm.unionId" placeholder="unionId" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号">
              <el-input v-model="bindingForm.mobile" placeholder="手机号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="钉钉姓名">
              <el-input v-model="bindingForm.dingName" placeholder="钉钉通讯录姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="bindingForm.activeFlag" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="bindingOpen = false">取消</el-button>
        <el-button type="primary" :loading="saveLoading" @click="submitBinding">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog title="原始内容" v-model="payloadOpen" width="900px" append-to-body>
      <el-input v-model="payloadText" type="textarea" :rows="18" readonly />
    </el-dialog>

    <el-dialog title="同步日志详情" v-model="logOpen" width="900px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="类型">{{ syncTypeText(logDetail.syncType) }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusText(logDetail.status) }}</el-descriptions-item>
        <el-descriptions-item label="窗口开始">{{ logDetail.windowStart || '-' }}</el-descriptions-item>
        <el-descriptions-item label="窗口结束">{{ logDetail.windowEnd || '-' }}</el-descriptions-item>
        <el-descriptions-item label="总数">{{ logDetail.totalCount || 0 }}</el-descriptions-item>
        <el-descriptions-item label="失败">{{ logDetail.failCount || 0 }}</el-descriptions-item>
        <el-descriptions-item label="错误" :span="2">{{ logDetail.errorMessage || '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-tabs class="mt12">
        <el-tab-pane label="请求">
          <el-input :model-value="logDetail.requestPayload || ''" type="textarea" :rows="8" readonly />
        </el-tab-pane>
        <el-tab-pane label="响应">
          <el-input :model-value="logDetail.responsePayload || ''" type="textarea" :rows="8" readonly />
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup name="DingTalkAttendance">
import { getCurrentInstance, ref } from 'vue'
import {
  interpretDingTalkApproval,
  interpretDingTalkAttendance,
  listDingTalkApprovalRaw,
  listDingTalkAttendanceRaw,
  listDingTalkBindings,
  listDingTalkSyncLogs,
  saveDingTalkBinding,
  syncDingTalkApproval,
  syncDingTalkAttendance
} from '@/api/system/dingtalkAttendance'

const { proxy } = getCurrentInstance()

const activeTab = ref('bindings')
const showSearch = ref(true)
const loading = ref(false)
const actionLoading = ref('')
const saveLoading = ref(false)

const bindingList = ref([])
const bindingTotal = ref(0)
const attendanceRawList = ref([])
const attendanceRawTotal = ref(0)
const approvalRawList = ref([])
const approvalRawTotal = ref(0)
const logList = ref([])
const logTotal = ref(0)

const attendanceDateRange = ref([])
const approvalDateRange = ref([])
const logDateRange = ref([])

const bindingOpen = ref(false)
const bindingForm = ref({})
const payloadOpen = ref(false)
const payloadText = ref('')
const logOpen = ref(false)
const logDetail = ref({})

const syncForm = ref(defaultSyncForm())

const bindingQuery = ref({
  pageNum: 1,
  pageSize: 10,
  nickName: undefined,
  dingUserId: undefined,
  activeFlag: undefined
})

const attendanceRawQuery = ref({
  pageNum: 1,
  pageSize: 10,
  userId: undefined,
  dingUserId: undefined,
  interpretStatus: undefined
})

const approvalRawQuery = ref({
  pageNum: 1,
  pageSize: 10,
  userId: undefined,
  processCode: undefined,
  localBizType: undefined,
  interpretStatus: undefined
})

const logQuery = ref({
  pageNum: 1,
  pageSize: 10,
  syncType: undefined,
  status: undefined
})

function defaultSyncForm() {
  const end = new Date()
  const begin = new Date()
  begin.setHours(0, 0, 0, 0)
  return {
    beginTime: formatDateTime(begin),
    endTime: formatDateTime(end)
  }
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function formatDateTime(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function ensureSyncWindow() {
  if (!syncForm.value.beginTime || !syncForm.value.endTime) {
    proxy.$modal.msgError('请选择同步/解释时间窗口')
    return false
  }
  return true
}

const actionMap = {
  syncAttendance: { label: '同步打卡', fn: syncDingTalkAttendance },
  interpretAttendance: { label: '解释打卡', fn: interpretDingTalkAttendance },
  syncApproval: { label: '同步审批', fn: syncDingTalkApproval },
  interpretApproval: { label: '解释审批', fn: interpretDingTalkApproval }
}

function runSync(type) {
  if (!ensureSyncWindow()) return
  const action = actionMap[type]
  actionLoading.value = type
  action.fn({ ...syncForm.value }).then((res) => {
    proxy.$modal.msgSuccess(`${action.label}已提交，处理数量：${res.data ?? 0}`)
    getCurrentTabList()
    if (activeTab.value !== 'logs') getLogList()
  }).finally(() => {
    actionLoading.value = ''
  })
}

function handleTabChange() {
  getCurrentTabList()
}

function getCurrentTabList() {
  if (activeTab.value === 'bindings') return getBindingList()
  if (activeTab.value === 'attendanceRaw') return getAttendanceRawList()
  if (activeTab.value === 'approvalRaw') return getApprovalRawList()
  if (activeTab.value === 'logs') return getLogList()
}

function getBindingList() {
  loading.value = true
  listDingTalkBindings(bindingQuery.value).then(response => {
    bindingList.value = response.rows || []
    bindingTotal.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleBindingQuery() {
  bindingQuery.value.pageNum = 1
  getBindingList()
}

function resetBindingQuery() {
  proxy.resetForm('bindingQueryRef')
  bindingQuery.value = { pageNum: 1, pageSize: 10 }
  getBindingList()
}

function openBindingDialog(row = null) {
  bindingForm.value = row ? { ...row } : { activeFlag: 1 }
  bindingOpen.value = true
}

function submitBinding() {
  if (!bindingForm.value.userId || !bindingForm.value.dingUserId) {
    proxy.$modal.msgError('本地员工ID和钉钉UserId不能为空')
    return
  }
  saveLoading.value = true
  saveDingTalkBinding(bindingForm.value).then(() => {
    proxy.$modal.msgSuccess('保存成功')
    bindingOpen.value = false
    getBindingList()
  }).finally(() => {
    saveLoading.value = false
  })
}

function buildAttendanceRawQuery() {
  const params = { ...attendanceRawQuery.value }
  if (attendanceDateRange.value?.length === 2) {
    params.beginWorkDate = attendanceDateRange.value[0]
    params.endWorkDate = attendanceDateRange.value[1]
  }
  return params
}

function getAttendanceRawList() {
  loading.value = true
  listDingTalkAttendanceRaw(buildAttendanceRawQuery()).then(response => {
    attendanceRawList.value = response.rows || []
    attendanceRawTotal.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleAttendanceRawQuery() {
  attendanceRawQuery.value.pageNum = 1
  getAttendanceRawList()
}

function resetAttendanceRawQuery() {
  attendanceDateRange.value = []
  attendanceRawQuery.value = { pageNum: 1, pageSize: 10 }
  getAttendanceRawList()
}

function buildApprovalRawQuery() {
  const params = { ...approvalRawQuery.value }
  if (approvalDateRange.value?.length === 2) {
    params.beginStartTime = approvalDateRange.value[0]
    params.endStartTime = approvalDateRange.value[1]
  }
  return params
}

function getApprovalRawList() {
  loading.value = true
  listDingTalkApprovalRaw(buildApprovalRawQuery()).then(response => {
    approvalRawList.value = response.rows || []
    approvalRawTotal.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleApprovalRawQuery() {
  approvalRawQuery.value.pageNum = 1
  getApprovalRawList()
}

function resetApprovalRawQuery() {
  approvalDateRange.value = []
  approvalRawQuery.value = { pageNum: 1, pageSize: 10 }
  getApprovalRawList()
}

function buildLogQuery() {
  const params = { ...logQuery.value }
  if (logDateRange.value?.length === 2) {
    params.beginCreateTime = logDateRange.value[0]
    params.endCreateTime = logDateRange.value[1]
  }
  return params
}

function getLogList() {
  loading.value = true
  listDingTalkSyncLogs(buildLogQuery()).then(response => {
    logList.value = response.rows || []
    logTotal.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function handleLogQuery() {
  logQuery.value.pageNum = 1
  getLogList()
}

function resetLogQuery() {
  logDateRange.value = []
  logQuery.value = { pageNum: 1, pageSize: 10 }
  getLogList()
}

function showPayload(payload) {
  payloadText.value = prettyJson(payload)
  payloadOpen.value = true
}

function showLog(row) {
  logDetail.value = row || {}
  logOpen.value = true
}

function prettyJson(value) {
  if (!value) return ''
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch (e) {
    return String(value)
  }
}

function statusTagType(status) {
  if (status === 'success') return 'success'
  if (status === 'failed') return 'danger'
  if (status === 'running') return 'warning'
  return 'info'
}

function statusText(status) {
  return ({ pending: '待解释', success: '成功', failed: '失败', running: '运行中' })[status] || status || '-'
}

function checkTypeText(value) {
  return ({ OnDuty: '上班', OffDuty: '下班' })[value] || value || '-'
}

function bizTypeText(value) {
  return ({ leave: '请假', dayoff: '调休', makeup: '补卡' })[value] || value || '-'
}

function syncTypeText(value) {
  return ({
    attendance: '打卡同步',
    approval: '审批同步',
    attendance_interpret: '打卡解释',
    approval_interpret: '审批解释'
  })[value] || value || '-'
}

getBindingList()
</script>

<style scoped>
.dingtalk-attendance-page {
  background: #f6f8fb;
}

.sync-card {
  border-radius: 6px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-weight: 600;
}

.mb12 {
  margin-bottom: 12px;
}

.mt12 {
  margin-top: 12px;
}
</style>
