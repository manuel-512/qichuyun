<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item v-if="isAdmin" label="员工姓名" prop="employeeName">
        <el-input v-model="queryParams.employeeName" placeholder="请输入员工姓名" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="调休天数" prop="dayOffDays">
        <el-select v-model="queryParams.dayOffDays" placeholder="请选择" clearable>
          <el-option label="半天" :value="0.5" />
          <el-option label="1天" :value="1" />
          <el-option label="1.5天" :value="1.5" />
          <el-option label="2天" :value="2" />
          <el-option label="3天及以上" value="gte3" />
        </el-select>
      </el-form-item>
      <el-form-item label="审批状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择" clearable>
          <el-option label="待审批" :value="0" />
          <el-option label="已通过" :value="1" />
          <el-option label="已拒绝" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="额度类型" prop="quotaType">
        <el-select v-model="queryParams.quotaType" placeholder="请选择" clearable>
          <el-option label="普通调休" :value="1" />
          <el-option label="法定带薪假期" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="调休日期" style="width: 308px">
        <el-date-picker v-model="dateRange" value-format="YYYY-MM-DD" type="daterange"
          range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row v-if="showDayOffQuota" :gutter="10" class="mb8">
      <el-col :span="24">
        <el-alert type="info" :closable="false" show-icon>
          <template #title>本月调休额度</template>
          <template #default>
            <span>总额度 {{ formatQuota(dayOffQuota.quotaDays) }} 天，可用 {{ formatQuota(dayOffQuota.remainingDays) }} 天；普通调休剩余 {{ formatQuota(dayOffQuota.normalRemainingDays) }} 天；法定带薪假期剩余 {{ formatQuota(dayOffQuota.legalHolidayRemainingDays) }} 天</span>
          </template>
        </el-alert>
      </el-col>
    </el-row>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:dayoff:add']">员工申请</el-button>
      </el-col>
      <el-col :span="1.5" v-if="isAdmin">
        <el-button type="success" plain icon="Plus" @click="handleAssign" v-hasPermi="['system:dayoff:add']">安排调休</el-button>
      </el-col>
      <el-col :span="1.5" v-if="isAdmin">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:dayoff:remove']">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <!-- 列表 -->
    <el-table v-loading="loading" :data="dayOffList" @selection-change="handleSelectionChange">
      <el-table-column v-if="isAdmin" type="selection" width="55" align="center" />
      <el-table-column label="员工姓名" prop="employeeName" align="center" />
      <el-table-column label="部门" prop="deptName" align="center" />
      <el-table-column label="调休日期" align="center" width="200">
        <template #default="scope">
          <span>{{ scope.row.dayOffDate }}</span>
          <span v-if="scope.row.dayOffEndDate && scope.row.dayOffEndDate !== scope.row.dayOffDate"> ~ {{ scope.row.dayOffEndDate }}</span>
        </template>
      </el-table-column>
      <el-table-column label="调休天数" prop="dayOffDays" align="center" width="90">
        <template #default="scope">
          <span>{{ scope.row.dayOffDays || (scope.row.dayOffType === 2 ? 0.5 : 1) }}天</span>
        </template>
      </el-table-column>
      <el-table-column label="额度类型" prop="quotaType" align="center" width="120">
        <template #default="scope">
          <el-tag :type="quotaTypeTagType(scope.row.quotaType)">
            {{ quotaTypeText(scope.row.quotaType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="申请方式" prop="applyType" align="center" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.applyType === 1 ? '' : 'success'">
            {{ scope.row.applyType === 1 ? '员工申请' : '管理员安排' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批状态" prop="status" align="center" width="90">
        <template #default="scope">
          <el-tag :type="scope.row.status === 0 ? 'warning' : scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 0 ? '待审批' : scope.row.status === 1 ? '已通过' : '已拒绝' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="申请原因" prop="reason" align="center" show-overflow-tooltip />
      <el-table-column label="审批人" prop="approverName" align="center" width="90" />
      <el-table-column label="创建时间" prop="createTime" align="center" width="160" />
      <el-table-column v-if="isAdmin" label="操作" align="center" width="200" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button v-if="isAdmin && scope.row.status === 0 && canApproveDayOff(scope.row)" link type="primary" icon="Check" @click="handleApprove(scope.row)" v-hasPermi="['system:dayoff:edit']">通过</el-button>
          <el-button v-if="isAdmin && scope.row.status === 0 && canApproveDayOff(scope.row)" link type="danger" icon="Close" @click="handleReject(scope.row)" v-hasPermi="['system:dayoff:edit']">拒绝</el-button>
          <el-button v-if="isAdmin" link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:dayoff:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 员工申请对话框 -->
    <el-dialog :title="'提交调休申请'" v-model="addOpen" width="500px" append-to-body>
      <el-form ref="addRef" :model="addForm" :rules="addRules" label-width="80px">
        <el-form-item v-if="isAdmin" label="员工" prop="employeeId">
          <el-select v-model="addForm.employeeId" placeholder="请选择员工" filterable @change="onEmployeeChange">
            <el-option v-for="u in userList" :key="u.userId" :label="u.nickName" :value="u.userId" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="申请人">
          <el-input :value="userStore.nickName" disabled />
        </el-form-item>
        <el-form-item label="额度类型" prop="quotaType">
          <el-radio-group v-model="addForm.quotaType" @change="onQuotaTypeChange(addForm)">
            <el-radio-button :label="1">普通调休</el-radio-button>
            <el-radio-button :label="2">法定带薪假期</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="额度余额">
          <el-alert :type="isLegalQuota(addForm) ? 'warning' : 'success'" :closable="false" show-icon>
            <template #title>{{ formQuotaTitle(addForm, addQuota) }}</template>
            <template #default>
              <span v-if="addQuotaLoading">额度加载中...</span>
              <span v-else>{{ formQuotaDescription(addForm, addQuota) }}</span>
            </template>
          </el-alert>
        </el-form-item>
        <el-form-item label="开始日期" prop="dayOffDate">
          <el-date-picker v-model="addForm.dayOffDate" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" style="width:150px" :key="'add-start-' + addDatePickerKey" :disabled-date="addFormDisabledDate" @change="onAddDateChange" />
          <el-select v-model="addForm.startPeriod" style="width:90px;margin-left:8px">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="结束日期" prop="dayOffEndDate">
          <el-date-picker v-model="addForm.dayOffEndDate" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" style="width:150px" :key="'add-end-' + addDatePickerKey" :disabled-date="addFormDisabledEndDate" @change="onAddDateChange" />
          <el-select v-model="addForm.endPeriod" style="width:90px;margin-left:8px">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="调休天数">
          <span>{{ calcDays(addForm) }}天</span>
        </el-form-item>
        <el-form-item label="申请原因" prop="reason">
          <el-input v-model="addForm.reason" type="textarea" placeholder="请输入申请原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitAdd">确 定</el-button>
        <el-button @click="addOpen = false">取 消</el-button>
      </template>
    </el-dialog>

    <!-- 管理员安排调休对话框 -->
    <el-dialog title="安排调休" v-model="assignOpen" width="500px" append-to-body>
      <el-form ref="assignRef" :model="assignForm" :rules="assignRules" label-width="80px">
        <el-form-item label="员工" prop="employeeId">
          <el-select v-model="assignForm.employeeId" placeholder="请选择员工" filterable @change="onAssignEmployeeChange">
            <el-option v-for="u in userList" :key="u.userId" :label="u.nickName" :value="u.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="额度类型" prop="quotaType">
          <el-radio-group v-model="assignForm.quotaType" @change="onQuotaTypeChange(assignForm)">
            <el-radio-button :label="1">普通调休</el-radio-button>
            <el-radio-button :label="2">法定带薪假期</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="额度余额">
          <el-alert :type="isLegalQuota(assignForm) ? 'warning' : 'success'" :closable="false" show-icon>
            <template #title>{{ formQuotaTitle(assignForm, assignQuota) }}</template>
            <template #default>
              <span v-if="assignQuotaLoading">额度加载中...</span>
              <span v-else>{{ formQuotaDescription(assignForm, assignQuota) }}</span>
            </template>
          </el-alert>
        </el-form-item>
        <el-form-item label="开始日期" prop="dayOffDate">
          <el-date-picker v-model="assignForm.dayOffDate" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" style="width:150px" :key="'assign-start-' + assignDatePickerKey" :disabled-date="assignFormDisabledDate" @change="onAssignDateChange" />
          <el-select v-model="assignForm.startPeriod" style="width:90px;margin-left:8px">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="结束日期" prop="dayOffEndDate">
          <el-date-picker v-model="assignForm.dayOffEndDate" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" style="width:150px" :key="'assign-end-' + assignDatePickerKey" :disabled-date="assignFormDisabledEndDate" @change="onAssignDateChange" />
          <el-select v-model="assignForm.endPeriod" style="width:90px;margin-left:8px">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="调休天数">
          <span>{{ calcDays(assignForm) }}天</span>
        </el-form-item>
        <el-form-item label="备注" prop="reason">
          <el-input v-model="assignForm.reason" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitAssign">确 定</el-button>
        <el-button @click="assignOpen = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="DayOff">
import { listDayOff, addDayOff, assignDayOff, approveDayOff, rejectDayOff, delDayOff, getDayOffQuota, getDayOffEmployeeList } from '@/api/system/dayoff'
import { getOccupiedDates } from '@/api/system/leave'
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

/** 管理角色判断：拥有 system:dayoff:edit 权限或超级管理员 */
const isAdmin = computed(() => {
  return userStore.permissions.includes('system:dayoff:edit') || userStore.permissions.includes('*:*:*')
})
const isGeneralManager = computed(() => {
  return Array.isArray(userStore.roles) && userStore.roles.includes('general_manager')
})
const showDayOffQuota = computed(() => !isGeneralManager.value)

function canApproveDayOff(row) {
  const roles = Array.isArray(userStore.roles) ? userStore.roles : []
  if (needsGeneralManagerApproval(row)) {
    return roles.includes('admin') || roles.includes('general_manager')
  }
  return roles.includes('admin') || roles.includes('admin_manager')
}

function needsGeneralManagerApproval(row) {
  const value = row?.needGeneralManagerApproval
  if (value === true || value === 'true' || value === 1 || value === '1') return true
  if (value === false || value === 'false' || value === 0 || value === '0') return false
  const days = Number(row?.dayOffDays || (row?.dayOffType === 2 ? 0.5 : 1))
  return Number.isFinite(days) && days >= 3
}

const dayOffList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const multiple = ref(true)
const total = ref(0)
const addOpen = ref(false)
const assignOpen = ref(false)
const dateRange = ref([])
const userList = ref([])
const dayOffQuota = ref({})
const addQuota = ref({})
const assignQuota = ref({})
const addQuotaLoading = ref(false)
const assignQuotaLoading = ref(false)

function formatQuota(value) {
  if (value === null || value === undefined || value === '') return '0'
  return value
}

function quotaTypeText(value) {
  return Number(value || 1) === 2 ? '法定带薪假期' : '普通调休'
}

function quotaTypeTagType(value) {
  return Number(value || 1) === 2 ? 'warning' : ''
}

function quotaToNumber(value) {
  const numberValue = Number(value)
  return Number.isFinite(numberValue) ? numberValue : 0
}

function formQuotaMonth(form) {
  return String(form?.dayOffDate || '').slice(0, 7) || undefined
}

function selectedFormQuota(form, quota) {
  const source = quota || {}
  if (isLegalQuota(form)) {
    return {
      label: '法定带薪假期额度',
      quotaDays: source.legalHolidayQuotaDays,
      usedDays: source.legalHolidayUsedDays,
      remainingDays: source.legalHolidayRemainingDays
    }
  }
  return {
    label: '普通调休额度',
    quotaDays: source.normalQuotaDays,
    usedDays: source.normalUsedDays,
    remainingDays: source.normalRemainingDays
  }
}

function formQuotaTitle(form, quota) {
  const selected = selectedFormQuota(form, quota)
  const month = formQuotaMonth(form) || '本月'
  return `${selected.label}：剩余 ${formatQuota(selected.remainingDays)} 天（${month}）`
}

function formQuotaDescription(form, quota) {
  if (isAdmin.value && !form?.employeeId) return '请选择员工后查看该员工对应额度'
  const selected = selectedFormQuota(form, quota)
  return `已用 ${formatQuota(selected.usedDays)} 天 / 共 ${formatQuota(selected.quotaDays)} 天`
}

function loadFormDayOffQuota(form, targetRef, loadingRef) {
  if (isAdmin.value && !form?.employeeId) {
    targetRef.value = {}
    return Promise.resolve()
  }
  const params = {}
  const month = formQuotaMonth(form)
  if (month) params.month = month
  if (form?.employeeId) params.employeeId = form.employeeId
  loadingRef.value = true
  return getDayOffQuota(params).then(response => {
    targetRef.value = response.data || {}
  }).catch(() => {
    targetRef.value = {}
  }).finally(() => {
    loadingRef.value = false
  })
}

function validateFormQuotaBalance(form, quota) {
  const selected = selectedFormQuota(form, quota)
  if (calcDays(form) > quotaToNumber(selected.remainingDays)) {
    proxy.$modal.msgError(`${selected.label}不足，剩余${formatQuota(selected.remainingDays)}天`)
    return false
  }
  return true
}

// 员工申请对话框的已占用日期（后端返回，包含请假+调休）
const addOccupiedDates = ref([])
// 管理员安排对话框的已占用日期
const assignOccupiedDates = ref([])
const addOccupiedDateSet = computed(() => new Set(addOccupiedDates.value))
const assignOccupiedDateSet = computed(() => new Set(assignOccupiedDates.value))
// 用于强制日历组件在禁用日期数据变化时重新渲染
const addDatePickerKey = computed(() => addOccupiedDates.value.slice().sort().join('|'))
const assignDatePickerKey = computed(() => assignOccupiedDates.value.slice().sort().join('|'))

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  employeeName: undefined,
  dayOffType: undefined,
  dayOffDays: undefined,
  quotaType: undefined,
  status: undefined
})

const addForm = ref({})
const assignForm = ref({})

const baseRules = {
  dayOffDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  dayOffEndDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }],
  quotaType: [{ required: true, message: '请选择额度类型', trigger: 'change' }]
}

/** 员工申请表单校验：管理员需选员工，其他角色不需要 */
const addRules = computed(() => {
  if (isAdmin.value) {
    return { employeeId: [{ required: true, message: '请选择员工', trigger: 'change' }], ...baseRules }
  }
  return baseRules
})

/** 安排调休表单校验：始终需要选员工 */
const assignRules = { employeeId: [{ required: true, message: '请选择员工', trigger: 'change' }], ...baseRules }

/** 查询列表 */
function getList() {
  loading.value = true
  const params = proxy.addDateRange(queryParams.value, dateRange.value, 'DayOffDate')
  listDayOff(params).then(response => {
    dayOffList.value = response.rows
    total.value = response.total
    loading.value = false
    loadDayOffQuota()
  })
}

function loadDayOffQuota() {
  if (!showDayOffQuota.value) return
  getDayOffQuota().then(response => {
    dayOffQuota.value = response.data || {}
  }).catch(() => {})
}

/** 加载用户列表 */
function loadUserList() {
  getDayOffEmployeeList().then(response => {
    userList.value = response.data || []
  })
}

/** 加载员工已占用日期，存入指定的 targetRef（统一调用后端接口） */
function loadOccupiedDates(employeeId, targetRef) {
  if (!employeeId) {
    targetRef.value = []
    return Promise.resolve()
  }
  return getOccupiedDates(employeeId).then(response => {
    targetRef.value = normalizeDateList(response.data)
  }).catch(err => {
    console.error('加载已占用日期失败:', err)
    targetRef.value = []
  })
}

/** 将 Date 对象转换为 YYYY-MM-DD 格式（本地时区） */
function formatDateToString(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function normalizeDateString(value) {
  if (!value) return null
  if (value instanceof Date) return formatDateToString(value)
  if (typeof value === 'string') {
    const datePart = value.slice(0, 10)
    if (/^\d{4}-\d{2}-\d{2}$/.test(datePart)) return datePart
    const parsed = new Date(value)
    if (!Number.isNaN(parsed.getTime())) return formatDateToString(parsed)
  }
  return null
}

function normalizeDateList(list) {
  if (!Array.isArray(list)) return []
  const normalized = list.map(normalizeDateString).filter(Boolean)
  return Array.from(new Set(normalized))
}

/** 禁用过去及已占用的日期（员工申请对话框） */
function addFormDisabledDate(date) {
  const dateStr = formatDateToString(date)
  return date < new Date(new Date().setHours(0, 0, 0, 0))
    || addOccupiedDateSet.value.has(dateStr)
}

/** 结束日期禁用（员工申请对话框） */
function addFormDisabledEndDate(date) {
  const dateStr = formatDateToString(date)
  if (date < new Date(new Date().setHours(0, 0, 0, 0))) return true
  if (addForm.value.dayOffDate && dateStr < addForm.value.dayOffDate) return true
  if (isLegalQuota(addForm.value) && addForm.value.dayOffDate && dateStr.slice(0, 7) !== addForm.value.dayOffDate.slice(0, 7)) return true
  return addOccupiedDateSet.value.has(dateStr)
}

/** 禁用过去及已占用的日期（管理员安排对话框） */
function assignFormDisabledDate(date) {
  const dateStr = formatDateToString(date)
  return date < new Date(new Date().setHours(0, 0, 0, 0))
    || assignOccupiedDateSet.value.has(dateStr)
}

/** 结束日期禁用（管理员安排对话框） */
function assignFormDisabledEndDate(date) {
  const dateStr = formatDateToString(date)
  if (date < new Date(new Date().setHours(0, 0, 0, 0))) return true
  if (assignForm.value.dayOffDate && dateStr < assignForm.value.dayOffDate) return true
  if (isLegalQuota(assignForm.value) && assignForm.value.dayOffDate && dateStr.slice(0, 7) !== assignForm.value.dayOffDate.slice(0, 7)) return true
  return assignOccupiedDateSet.value.has(dateStr)
}

/** 搜索 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置 */
function resetQuery() {
  dateRange.value = []
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 多选 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  multiple.value = !selection.length
}

/** 员工选择回调 - 管理员为他人申请调休时，需要重新加载该员工的占用日期 */
async function onEmployeeChange(userId) {
  const user = userList.value.find(u => u.userId === userId)
  if (user) {
    addForm.value.employeeName = user.nickName
    addForm.value.deptId = user.deptId
    addForm.value.deptName = user.dept ? user.dept.deptName : ''
  }
  addForm.value.dayOffDate = null
  addForm.value.dayOffEndDate = null
  await loadOccupiedDates(userId, addOccupiedDates)
  await loadFormDayOffQuota(addForm.value, addQuota, addQuotaLoading)
}

async function onAssignEmployeeChange(userId) {
  const user = userList.value.find(u => u.userId === userId)
  if (user) {
    assignForm.value.employeeName = user.nickName
    assignForm.value.deptId = user.deptId
    assignForm.value.deptName = user.dept ? user.dept.deptName : ''
  }
  assignForm.value.dayOffDate = null
  assignForm.value.dayOffEndDate = null
  await loadOccupiedDates(userId, assignOccupiedDates)
  await loadFormDayOffQuota(assignForm.value, assignQuota, assignQuotaLoading)
}

/** 员工申请 */
async function handleAdd() {
  addForm.value = { quotaType: 1, startPeriod: 3, endPeriod: 3 }
  // 等待后端返回占用日期后再打开对话框，确保日历组件初次渲染就能正确禁用
  await loadOccupiedDates(userStore.id, addOccupiedDates)
  await loadFormDayOffQuota(addForm.value, addQuota, addQuotaLoading)
  addOpen.value = true
  if (isAdmin.value) {
    loadUserList()
  }
}

/** 管理员安排 */
function handleAssign() {
  assignForm.value = { quotaType: 1, startPeriod: 3, endPeriod: 3 }
  assignOccupiedDates.value = []
  assignQuota.value = {}
  assignOpen.value = true
  loadUserList()
}

/** 计算调休天数（用于实时显示） */
function calcDays(form) {
  if (!form.dayOffDate || !form.dayOffEndDate) return 0
  const start = new Date(form.dayOffDate)
  const end = new Date(form.dayOffEndDate)
  const sp = form.startPeriod || 3
  const ep = form.endPeriod || 3
  const periodVal = (p) => p === 3 ? 1 : 0.5
  const totalDays = Math.floor((end - start) / (1000 * 60 * 60 * 24)) + 1
  if (totalDays === 1) {
    return sp === ep ? periodVal(sp) : Math.min(periodVal(sp) + periodVal(ep), 1)
  }
  let days = periodVal(sp) + periodVal(ep) + (totalDays - 2)
  return days > 0 ? days : 0
}

function isLegalQuota(form) {
  return Number(form && form.quotaType) === 2
}

function isCrossMonth(form) {
  if (!form || !form.dayOffDate || !form.dayOffEndDate) return false
  return String(form.dayOffDate).slice(0, 7) !== String(form.dayOffEndDate).slice(0, 7)
}

function onQuotaTypeChange(form) {
  if (isLegalQuota(form) && isCrossMonth(form)) {
    form.dayOffEndDate = null
  }
  if (form === addForm.value) {
    loadFormDayOffQuota(addForm.value, addQuota, addQuotaLoading)
  } else if (form === assignForm.value) {
    loadFormDayOffQuota(assignForm.value, assignQuota, assignQuotaLoading)
  }
}

function onAddDateChange() {
  onQuotaTypeChange(addForm.value)
}

function onAssignDateChange() {
  onQuotaTypeChange(assignForm.value)
}

function validateLegalQuotaMonth(form) {
  if (isLegalQuota(form) && isCrossMonth(form)) {
    proxy.$modal.msgError('法定带薪假期调休暂不支持跨月，请按月份拆分提交')
    return false
  }
  return true
}

/** 提交员工申请 */
function submitAdd() {
  proxy.$refs['addRef'].validate(valid => {
    if (valid && validateLegalQuotaMonth(addForm.value)) {
      loadFormDayOffQuota(addForm.value, addQuota, addQuotaLoading).then(() => {
        if (!validateFormQuotaBalance(addForm.value, addQuota.value)) return
        addDayOff(addForm.value).then(() => {
          proxy.$modal.msgSuccess('申请提交成功')
          addOpen.value = false
          getList()
        }).catch(err => {
          proxy.$modal.msgError(err.msg || '提交失败')
        })
      })
    }
  })
}

/** 提交管理员安排 */
function submitAssign() {
  proxy.$refs['assignRef'].validate(valid => {
    if (valid && validateLegalQuotaMonth(assignForm.value)) {
      loadFormDayOffQuota(assignForm.value, assignQuota, assignQuotaLoading).then(() => {
        if (!validateFormQuotaBalance(assignForm.value, assignQuota.value)) return
        assignDayOff(assignForm.value).then(() => {
          proxy.$modal.msgSuccess('调休安排成功')
          assignOpen.value = false
          getList()
        }).catch(err => {
          proxy.$modal.msgError(err.msg || '安排失败')
        })
      })
    }
  })
}

/** 审批通过 */
function handleApprove(row) {
  proxy.$modal.confirm('确认通过该调休申请？').then(() => {
    return approveDayOff(row.id, {})
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('审批通过')
  }).catch(() => {})
}

/** 审批拒绝 */
function handleReject(row) {
  proxy.$modal.confirm('确认拒绝该调休申请？').then(() => {
    return rejectDayOff(row.id, {})
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('已拒绝')
  }).catch(() => {})
}

/** 删除 */
function handleDelete(row) {
  const delIds = row.id ? [row.id] : ids.value
  proxy.$modal.confirm('确认删除选中的调休申请？').then(() => {
    return delDayOff(delIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  }).catch(() => {})
}

getList()
</script>
