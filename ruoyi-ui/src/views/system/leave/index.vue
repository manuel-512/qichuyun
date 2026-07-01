<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="员工姓名" prop="employeeName">
        <el-input
          v-model="queryParams.employeeName"
          placeholder="请输入员工姓名"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="请假类型" prop="leaveType">
        <el-select v-model="queryParams.leaveType" placeholder="请选择请假类型" clearable>
          <el-option
            v-for="dict in leave_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="请假开始时间" style="width: 308px">
        <el-date-picker
          v-model="daterangeStartTime"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="申请时间" style="width: 308px">
        <el-date-picker
          v-model="daterangeApplyTime"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in leave_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="创建时间" style="width: 308px">
        <el-date-picker
          v-model="daterangeCreateTime"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['system:leave:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:leave:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:leave:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:leave:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="leaveList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="员工姓名" align="center" prop="employeeName" />
      <el-table-column label="部门名称" align="center" prop="deptName" />
      <el-table-column label="请假类型" align="center" prop="leaveType">
        <template #default="scope">
          <dict-tag :options="leave_type" :value="scope.row.leaveType"/>
          <el-tag v-if="scope.row.leaveType === 3" type="warning" size="small" style="margin-left: 8px;">带薪</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="请假开始时间" align="center" prop="startTime" width="150">
        <template #default="scope">
          <span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d}') }} {{ periodLabel(scope.row.startPeriod) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="请假结束时间" align="center" prop="endTime" width="150">
        <template #default="scope">
          <span>{{ parseTime(scope.row.endTime, '{y}-{m}-{d}') }} {{ periodLabel(scope.row.endPeriod) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="请假天数" align="center" prop="leaveDays" />
      <el-table-column label="申请时间" align="center" prop="applyTime" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.applyTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="审批时间" align="center" prop="approveTime" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.approveTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="leave_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="审批级别" align="center" prop="approvalLevel">
        <template #default="scope">
          <el-tag v-if="scope.row.status == 0 && needsGeneralManagerApproval(scope.row)" type="primary">待总经理审批</el-tag>
          <el-tag v-else-if="scope.row.status == 0" type="warning">待行政部审批</el-tag>
          <el-tag v-else type="success">审批完成</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:leave:edit']" v-if="scope.row.status == 0">修改</el-button>
          <el-button link type="success" icon="Check" @click="handleApprove(scope.row)" v-hasPermi="['system:leave:approve']" v-if="scope.row.status == 0 && canApproveLeave(scope.row)">通过</el-button>
          <el-button link type="danger" icon="Close" @click="handleReject(scope.row)" v-hasPermi="['system:leave:approve']" v-if="scope.row.status == 0 && canApproveLeave(scope.row)">拒绝</el-button>
          <el-button link type="warning" icon="RefreshLeft" @click="handleCancel(scope.row)" v-hasPermi="['system:leave:cancel']" v-if="scope.row.status == 0">撤销</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:leave:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改请假申请对话框 -->
    <el-dialog :title="title" v-model="open" width="560px" append-to-body>
      <el-form ref="leaveRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="请假类型" prop="leaveType">
          <el-radio-group v-model="form.leaveType" @change="handleLeaveTypeChange">
            <el-radio
              v-for="dict in leave_type"
              :key="dict.value"
              :value="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.leaveType === 3 && annualLeaveQuota" label="年假余额">
          <el-tag type="warning" size="large">
            剩余 {{ annualLeaveQuota.remainingDays }} 天 / 共 {{ annualLeaveQuota.totalDays }} 天
          </el-tag>
        </el-form-item>
        <el-form-item label="请假开始时间" prop="startTime">
          <el-date-picker clearable
            v-model="form.startTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择请假开始时间"
            style="width: 180px"
            :key="'start-' + datePickerKey"
            :disabled-date="disabledDate"
            @change="calculateLeaveDays">
          </el-date-picker>
          <el-select v-model="form.startPeriod" style="width: 92px; margin-left: 8px" @change="calculateLeaveDays">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="请假结束时间" prop="endTime">
          <el-date-picker clearable
            v-model="form.endTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择请假结束时间"
            style="width: 180px"
            :key="'end-' + datePickerKey"
            :disabled-date="disabledEndDate"
            @change="calculateLeaveDays">
          </el-date-picker>
          <el-select v-model="form.endPeriod" style="width: 92px; margin-left: 8px" @change="calculateLeaveDays">
            <el-option label="上午" :value="1" />
            <el-option label="下午" :value="2" />
            <el-option label="全天" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="请假天数" prop="leaveDays">
          <el-input v-model="form.leaveDays" placeholder="自动计算" readonly />
          <span style="margin-left: 10px; color: #999; font-size: 12px;">实际天数以审批结果为准(自动扣除节假日)</span>
        </el-form-item>
        <el-form-item label="请假事由" prop="reason">
          <el-input v-model="form.reason" type="textarea" placeholder="请输入请假事由" />
        </el-form-item>
        <el-form-item label="证明材料" prop="attachmentUrl">
          <file-upload v-model="form.attachmentUrl"/>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 审批通过对话框 -->
    <el-dialog title="审批通过" v-model="approveOpen" width="500px" append-to-body>
      <el-form ref="approveRef" :model="approveForm" label-width="100px">
        <el-form-item label="审批意见" prop="approvalComment">
          <el-input v-model="approveForm.approvalComment" type="textarea" placeholder="请输入审批意见（选填）" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitApprove">确 定</el-button>
          <el-button @click="approveOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 审批拒绝对话框 -->
    <el-dialog title="审批拒绝" v-model="rejectOpen" width="500px" append-to-body>
      <el-form ref="rejectRef" :model="rejectForm" :rules="rejectRules" label-width="100px">
        <el-form-item label="拒绝原因" prop="rejectReason">
          <el-input v-model="rejectForm.rejectReason" type="textarea" placeholder="请输入拒绝原因" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitReject">确 定</el-button>
          <el-button @click="rejectOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Leave">
import { listLeave, getLeave, delLeave, addLeave, updateLeave, approveLeave, rejectLeave, cancelLeave, getHolidays, getOccupiedDates } from "@/api/system/leave"
import request from '@/utils/request'
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const { leave_status, leave_type } = proxy.useDict('leave_status', 'leave_type')

const leaveList = ref([])
const open = ref(false)
const approveOpen = ref(false)
const rejectOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeStartTime = ref([])
const daterangeApplyTime = ref([])
const daterangeCreateTime = ref([])
const holidays = ref([])
const annualLeaveQuota = ref(null)
// 统一的已占用日期列表（后端返回，包含请假+调休，待审批+已通过）
const occupiedDates = ref([])
const occupiedDateSet = computed(() => new Set(occupiedDates.value))
// 用于强制日历组件在禁用日期数据变化时重新渲染
const datePickerKey = computed(() => occupiedDates.value.slice().sort().join('|'))

function canApproveLeave(row) {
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
  const days = Number(row?.leaveDays)
  return Number.isFinite(days) && days >= 3
}

function periodLabel(period) {
  if (Number(period) === 1) return '上午'
  if (Number(period) === 2) return '下午'
  return '全天'
}

const approveForm = ref({
  id: null,
  approvalComment: ''
})

const rejectForm = ref({
  id: null,
  rejectReason: ''
})

const rejectRules = ref({
  rejectReason: [
    { required: true, message: "拒绝原因不能为空", trigger: "blur" }
  ]
})

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    employeeId: null,
    employeeName: null,
    deptId: null,
    leaveType: null,
    startTime: null,
    applyTime: null,
    status: null,
    createTime: null,
  },
  rules: {
    leaveType: [
      { required: true, message: "请假类型不能为空", trigger: "change" }
    ],
    startTime: [
      { required: true, message: "请假开始时间不能为空", trigger: "blur" }
    ],
    endTime: [
      { required: true, message: "请假结束时间不能为空", trigger: "blur" }
    ],
    leaveDays: [
      { required: true, message: "请假天数不能为空", trigger: "blur" }
    ],
    reason: [
      { required: true, message: "请假事由不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询请假申请列表 */
function getList() {
  loading.value = true
  queryParams.value.params = {}
  if (null != daterangeStartTime.value && '' != daterangeStartTime.value) {
    queryParams.value.params["beginStartTime"] = daterangeStartTime.value[0]
    queryParams.value.params["endStartTime"] = daterangeStartTime.value[1]
  }
  if (null != daterangeApplyTime.value && '' != daterangeApplyTime.value) {
    queryParams.value.params["beginApplyTime"] = daterangeApplyTime.value[0]
    queryParams.value.params["endApplyTime"] = daterangeApplyTime.value[1]
  }
  if (null != daterangeCreateTime.value && '' != daterangeCreateTime.value) {
    queryParams.value.params["beginCreateTime"] = daterangeCreateTime.value[0]
    queryParams.value.params["endCreateTime"] = daterangeCreateTime.value[1]
  }
  listLeave(queryParams.value).then(response => {
    leaveList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    id: null,
    employeeId: null,
    employeeName: null,
    deptId: null,
    deptName: null,
    leaveType: null,
    startTime: null,
    endTime: null,
    leaveDays: null,
    startPeriod: 3,
    endPeriod: 3,
    reason: null,
    attachmentUrl: null,
    applyTime: null,
    approverId: null,
    approveTime: null,
    status: null,
    rejectReason: null,
    remark: null,
    createBy: null,
    createTime: null,
    updateBy: null,
    updateTime: null
  }
  proxy.resetForm("leaveRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  daterangeStartTime.value = []
  daterangeApplyTime.value = []
  daterangeCreateTime.value = []
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 获取法定节假日 */
function loadHolidays() {
  const year = new Date().getFullYear()
  getHolidays(year).then(response => {
    holidays.value = response.data.map(date => new Date(date).toISOString().split('T')[0])
  })
}

/** 加载员工已占用日期（统一调用后端接口，包含请假+调休的待审批和已通过记录） */
function loadOccupiedDates(employeeId, excludeId) {
  if (!employeeId) {
    occupiedDates.value = []
    return Promise.resolve()
  }
  return getOccupiedDates(employeeId, excludeId).then(response => {
    occupiedDates.value = normalizeDateList(response.data)
  }).catch(err => {
    console.error('加载已占用日期失败:', err)
    occupiedDates.value = []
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

/** 禁用过去的日期及已占用的日期 */
function disabledDate(date) {
  const dateStr = formatDateToString(date)
  return date < new Date(new Date().setHours(0, 0, 0, 0))
    || occupiedDateSet.value.has(dateStr)
}

/** 禁用过去的日期、开始日期之前的日期及已占用的日期 */
function disabledEndDate(date) {
  const dateStr = formatDateToString(date)
  const today = new Date(new Date().setHours(0, 0, 0, 0))
  if (date < today) return true
  // 用字符串比较避免时区偏差，允许同一天
  if (form.value.startTime && dateStr < form.value.startTime) return true
  return occupiedDateSet.value.has(dateStr)
}

/** 计算请假天数 */
function calculateLeaveDays() {
  if (form.value.startTime && form.value.endTime) {
    const start = new Date(form.value.startTime)
    const end = new Date(form.value.endTime)
    const sp = form.value.startPeriod || 3
    const ep = form.value.endPeriod || 3
    const periodVal = (period) => period === 3 ? 1 : 0.5
    const totalDays = Math.floor((end - start) / (1000 * 60 * 60 * 24)) + 1
    if (totalDays <= 0) {
      form.value.leaveDays = 0
      return
    }
    if (totalDays === 1) {
      form.value.leaveDays = sp === ep ? periodVal(sp) : Math.min(periodVal(sp) + periodVal(ep), 1)
      return
    }
    const days = periodVal(sp) + periodVal(ep) + (totalDays - 2)
    form.value.leaveDays = days > 0 ? days : 0
  } else {
    form.value.leaveDays = null
  }
}

/** 请假类型变化时处理 */
function handleLeaveTypeChange(value) {
  if (value === 3) {
    loadAnnualLeaveQuota()
  } else {
    annualLeaveQuota.value = null
  }
}

/** 加载年假余额 */
function loadAnnualLeaveQuota() {
  const year = new Date().getFullYear()
  request({
    url: `/system/annualLeave/quota/${year}`,
    method: 'get'
  }).then(res => {
    if (res.code === 200) {
      annualLeaveQuota.value = res.data
    }
  }).catch(err => {
    console.error('获取年假余额失败', err)
  })
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
async function handleAdd() {
  reset()
  // 等待后端返回已占用日期后再打开对话框，确保日历组件初次渲染就能正确禁用
  await loadOccupiedDates(userStore.id)
  open.value = true
  title.value = "添加请假申请"
}

/** 修改按钮操作 */
async function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  const response = await getLeave(_id)
  form.value = response.data
  form.value.startPeriod = form.value.startPeriod || 3
  form.value.endPeriod = form.value.endPeriod || 3
  calculateLeaveDays()
  // excludeId 传入当前记录ID，避免自身日期被禁用
  await loadOccupiedDates(response.data.employeeId, response.data.id)
  open.value = true
  title.value = "修改请假申请"
}

/** 检查提交时刻是否达到当天17:30审批分流线 */
function checkSubmitDeadline() {
  const now = new Date()
  const deadline = new Date(now)
  deadline.setHours(17, 30, 0, 0)
  return now >= deadline
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["leaveRef"].validate(valid => {
    if (valid) {
      // 年假余额检查
      if (form.value.leaveType === 3) {
        if (!annualLeaveQuota.value) {
          proxy.$modal.msgError("无法获取年假余额，请重试")
          return
        }
        if (form.value.leaveDays > annualLeaveQuota.value.remainingDays) {
          proxy.$modal.msgError(`年假余额不足，剩余${annualLeaveQuota.value.remainingDays}天`)
          return
        }
      }

      // 17:30按提交申请的当前时间判断，和请假天数>=3天的规则独立并行
      const isAfterSubmitDeadline = checkSubmitDeadline()

      if (isAfterSubmitDeadline && form.value.id == null) {
        proxy.$modal.confirm('当前提交时间已达到当天17:30，本次请假申请将提交给总经理审批。是否确认提交？').then(() => {
          submitLeaveApplication()
        }).catch(() => {})
      } else {
        submitLeaveApplication()
      }
    }
  })
}

/** 实际提交请假申请 */
function submitLeaveApplication() {
  if (form.value.id != null) {
    updateLeave(form.value).then(response => {
      proxy.$modal.msgSuccess("修改成功")
      open.value = false
      getList()
    })
  } else {
    addLeave(form.value).then(response => {
      proxy.$modal.msgSuccess("新增成功")
      open.value = false
      getList()
    })
  }
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除请假申请编号为"' + _ids + '"的数据项？').then(function() {
    return delLeave(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/leave/export', {
    ...queryParams.value
  }, `leave_${new Date().getTime()}.xlsx`)
}

/** 审批通过按钮操作 */
function handleApprove(row) {
  approveForm.value.id = row.id
  approveForm.value.approvalComment = ''
  approveOpen.value = true
}

/** 提交审批通过 */
function submitApprove() {
  approveLeave(approveForm.value.id, approveForm.value.approvalComment).then(response => {
    proxy.$modal.msgSuccess("审批通过")
    approveOpen.value = false
    getList()
  })
}

/** 审批拒绝按钮操作 */
function handleReject(row) {
  rejectForm.value.id = row.id
  rejectForm.value.rejectReason = ''
  rejectOpen.value = true
}

/** 提交拒绝 */
function submitReject() {
  proxy.$refs["rejectRef"].validate(valid => {
    if (valid) {
      rejectLeave(rejectForm.value.id, rejectForm.value.rejectReason).then(response => {
        proxy.$modal.msgSuccess("审批拒绝成功")
        rejectOpen.value = false
        getList()
      })
    }
  })
}

/** 撤销请假按钮操作 */
function handleCancel(row) {
  proxy.$modal.confirm('是否确认撤销该请假申请？').then(function() {
    return cancelLeave(row.id)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("撤销成功")
  }).catch(() => {})
}

getList()
loadHolidays()
</script>
