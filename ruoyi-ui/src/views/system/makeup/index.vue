<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item v-if="canApprove" label="员工姓名" prop="employeeName">
        <el-input
          v-model="queryParams.employeeName"
          placeholder="请输入员工姓名"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="补卡日期" prop="makeupDate">
        <el-date-picker clearable
          v-model="queryParams.makeupDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择补卡日期">
        </el-date-picker>
      </el-form-item>
      <el-form-item label="打卡类型" prop="clockType">
        <el-select v-model="queryParams.clockType" placeholder="请选择打卡类型" clearable>
          <el-option
            v-for="dict in attendance_clock_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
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
      <el-form-item label="是否申请特批" prop="isSpecialApproval">
        <el-select v-model="queryParams.isSpecialApproval" placeholder="请选择是否申请特批" clearable>
          <el-option
            v-for="dict in sys_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in clock_status"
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
          v-if="showMakeupAdd"
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5" v-if="canApprove">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:makeup:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5" v-if="canApprove">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:makeup:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5" v-if="showExport">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="makeupList" @selection-change="handleSelectionChange">
      <el-table-column v-if="canApprove" type="selection" width="55" align="center" />
      <el-table-column label="员工姓名" align="center" prop="employeeName" />
      <el-table-column label="部门名称" align="center" prop="deptName" />
      <el-table-column label="补卡日期" align="center" prop="makeupDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.makeupDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="补卡时间" align="center" prop="makeupTime" width="100" />
      <el-table-column label="打卡类型" align="center" prop="clockType" width="100">
        <template #default="scope">
          <dict-tag :options="attendance_clock_type" :value="scope.row.clockType"/>
        </template>
      </el-table-column>
      <el-table-column label="申请时间" align="center" prop="applyTime" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.applyTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="当月次数" align="center" prop="monthCount" width="90" />
      <el-table-column label="是否特批" align="center" prop="isSpecialApproval" width="90">
        <template #default="scope">
          <dict-tag :options="sys_yes_no" :value="scope.row.isSpecialApproval"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template #default="scope">
          <dict-tag :options="clock_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column v-if="showOperationColumn" label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template #default="scope">
          <template v-if="canApprove">
            <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:makeup:edit']" v-if="isPendingStatus(scope.row)">修改</el-button>
            <el-button link type="success" icon="Check" @click="handleApprove(scope.row)" v-hasPermi="['system:makeup:approve']" v-if="isPendingStatus(scope.row)">通过</el-button>
            <el-button link type="danger" icon="Close" @click="handleReject(scope.row)" v-hasPermi="['system:makeup:approve']" v-if="isPendingStatus(scope.row)">拒绝</el-button>
            <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:makeup:remove']">删除</el-button>
          </template>
          <template v-else>
            <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-if="canEditOwnRow(scope.row)">修改</el-button>
            <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-if="canDeleteOwnRow(scope.row)">删除</el-button>
            <span v-if="!canEditOwnRow(scope.row) && !canDeleteOwnRow(scope.row)" class="text-muted">仅待审批可修改/删除</span>
          </template>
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

    <!-- 添加或修改补卡申请对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="makeupRef" :model="form" :rules="rules" label-width="110px">
        <!-- 新增：必选异常槽位（日期+上/下班），同一天可各提一条 -->
        <template v-if="!form.id">
          <el-form-item label="补卡异常项" prop="makeupDate">
            <el-select
              v-model="selectedSlotKey"
              placeholder="请选择（已标明上班/下班，无需再猜）"
              filterable
              clearable
              style="width:100%"
              @change="onAbnormalSlotChange"
            >
              <el-option
                v-for="s in abnormalSlots"
                :key="slotOptionValue(s)"
                :label="slotOptionLabel(s)"
                :value="slotOptionValue(s)"
              />
            </el-select>
            <div v-if="abnormalSlotsLoaded && abnormalSlots.length === 0" class="slot-empty-tip">
              本月暂无待补卡的异常打卡，或该异常已存在待审批的补卡申请
            </div>
          </el-form-item>
        </template>
        <!-- 审批人改他人单据：可改日期与类型 -->
        <template v-else-if="canApprove">
          <el-form-item label="补卡日期" prop="makeupDate">
            <el-date-picker clearable
              v-model="form.makeupDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="补卡日期"
              style="width:100%">
            </el-date-picker>
          </el-form-item>
          <el-form-item label="打卡类型" prop="clockType">
            <el-radio-group v-model="form.clockType">
              <el-radio
                v-for="dict in attendance_clock_type"
                :key="dict.value"
                :value="parseInt(dict.value)"
              >{{dict.label}}</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
        <!-- 员工改本人待审批：只读展示 -->
        <template v-else>
          <el-form-item label="补卡异常项">
            <span>{{ slotOptionLabel({ makeupDate: displayMakeupYmd(form.makeupDate), clockType: form.clockType }) }}</span>
          </el-form-item>
        </template>
        <el-form-item label="补卡时间" prop="makeupTime">
          <el-time-picker clearable
            v-model="form.makeupTime"
            value-format="HH:mm:ss"
            placeholder="请选择补卡时间">
          </el-time-picker>
        </el-form-item>
        <el-form-item label="未打卡原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" placeholder="请输入未打卡原因" :rows="3" />
        </el-form-item>
        <el-form-item label="证明材料" prop="attachmentUrl">
          <file-upload v-model="form.attachmentUrl"/>
        </el-form-item>
        <el-form-item label="是否申请特批" prop="isSpecialApproval">
          <el-radio-group v-model="form.isSpecialApproval">
            <el-radio
              v-for="dict in sys_yes_no"
              :key="dict.value"
              :value="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="特批原因" prop="specialReason" v-if="form.isSpecialApproval == 1">
          <el-input v-model="form.specialReason" type="textarea" placeholder="请输入特批原因" :rows="3" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注（选填）" :rows="2" />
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

<script setup name="Makeup">
import { listMakeup, getMakeup, delMakeup, addMakeup, updateMakeup, approveMakeup, rejectMakeup, listAbnormalMakeupSlots } from "@/api/system/makeup"
import useUserStore from '@/store/modules/user'
import { storeToRefs } from 'pinia'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const { permissions, roles } = storeToRefs(userStore)
const { clock_status, sys_yes_no, attendance_clock_type } = proxy.useDict('clock_status', 'sys_yes_no', 'attendance_clock_type')

function hasPerm(perm) {
  const ps = permissions.value || []
  return ps.includes('*:*:*') || ps.includes(perm)
}

/** 待审批（兼容 status 为数字或字符串） */
function isPendingStatus(row) {
  return row != null && Number(row.status) === 0
}

/** 可审批、看全员、批量改删 */
const canApprove = computed(() => hasPerm('system:makeup:approve'))

/** 导出仅分配给超管/总经理/行政部（system:makeup:export） */
const showExport = computed(() => hasPerm('system:makeup:export'))

/** 操作列：审批人一套；其他角色有改删权限时显示本人操作 */
const showOperationColumn = computed(() => {
  if (canApprove.value) {
    return true
  }
  return hasPerm('system:makeup:edit') || hasPerm('system:makeup:remove')
})

/** 总经理不打卡：无新增（超管 role=admin 保留） */
const showMakeupAdd = computed(() => {
  if (!hasPerm('system:makeup:add')) {
    return false
  }
  const rs = roles.value || []
  if (rs.includes('general_manager') && !rs.includes('admin')) {
    return false
  }
  return true
})

function canEditOwnRow(row) {
  return hasPerm('system:makeup:edit') && isPendingStatus(row) && String(row.employeeId) === String(userStore.id)
}

function canDeleteOwnRow(row) {
  return hasPerm('system:makeup:remove') && isPendingStatus(row) && String(row.employeeId) === String(userStore.id)
}

/** 后端返回的可补卡槽位（日期 + 打卡类型） */
const abnormalSlots = ref([])
const abnormalSlotsLoaded = ref(false)
const selectedSlotKey = ref('')

function slotOptionValue(s) {
  return `${s.makeupDate}_${s.clockType}`
}

function slotOptionLabel(s) {
  const dict = attendance_clock_type.value || []
  const hit = dict.find(d => String(d.value) === String(s.clockType))
  const typeLabel = hit ? hit.label : (Number(s.clockType) === 1 ? '上班打卡' : '下班打卡')
  return `${s.makeupDate} ${typeLabel}`
}

function displayMakeupYmd(val) {
  if (!val) return ''
  return proxy.parseTime(val, '{y}-{m}-{d}')
}

function onAbnormalSlotChange(key) {
  if (!key) {
    form.value.makeupDate = null
    form.value.clockType = null
    return
  }
  const i = key.lastIndexOf('_')
  const d = key.slice(0, i)
  const t = Number(key.slice(i + 1))
  form.value.makeupDate = d
  form.value.clockType = Number.isNaN(t) ? null : t
}

const makeupList = ref([])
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
const daterangeApplyTime = ref([])
const daterangeCreateTime = ref([])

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
    makeupDate: null,
    clockType: null,
    applyTime: null,
    isSpecialApproval: null,
    status: null,
    createTime: null,
  },
  rules: {
    makeupDate: [
      { required: true, message: "补卡日期不能为空", trigger: "blur" }
    ],
    makeupTime: [
      { required: true, message: "补卡时间不能为空", trigger: "blur" }
    ],
    clockType: [
      { required: true, message: "打卡类型不能为空", trigger: "change" }
    ],
    reason: [
      { required: true, message: "未打卡原因不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询补卡申请列表 */
function getList() {
  loading.value = true
  queryParams.value.params = {}
  if (null != daterangeApplyTime.value && '' != daterangeApplyTime.value) {
    queryParams.value.params["beginApplyTime"] = daterangeApplyTime.value[0]
    queryParams.value.params["endApplyTime"] = daterangeApplyTime.value[1]
  }
  if (null != daterangeCreateTime.value && '' != daterangeCreateTime.value) {
    queryParams.value.params["beginCreateTime"] = daterangeCreateTime.value[0]
    queryParams.value.params["endCreateTime"] = daterangeCreateTime.value[1]
  }
  listMakeup(queryParams.value).then(response => {
    makeupList.value = response.rows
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
  selectedSlotKey.value = ''
  form.value = {
    id: null,
    employeeId: null,
    employeeName: null,
    deptId: null,
    deptName: null,
    makeupDate: null,
    makeupTime: null,
    clockType: null,
    reason: null,
    attachmentUrl: null,
    applyTime: null,
    monthCount: null,
    isSpecialApproval: 0,
    specialReason: null,
    isApprovedAsSpecial: null,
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
  proxy.resetForm("makeupRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  daterangeApplyTime.value = []
  daterangeCreateTime.value = []
  proxy.resetForm("queryRef")
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  selectedSlotKey.value = ''
  abnormalSlotsLoaded.value = false
  listAbnormalMakeupSlots().then(response => {
    abnormalSlots.value = response.data || []
    abnormalSlotsLoaded.value = true
  })
  open.value = true
  title.value = "添加补卡申请"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  selectedSlotKey.value = ''
  abnormalSlots.value = []
  abnormalSlotsLoaded.value = false
  const _id = row.id || ids.value
  getMakeup(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改补卡申请"
  })
}

/** 提交按钮 */
function submitForm() {
  if (!form.value.id && (!form.value.makeupDate || form.value.clockType == null)) {
    proxy.$modal.msgWarning('请选择补卡异常项（含上班或下班）')
    return
  }
  proxy.$refs["makeupRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateMakeup(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addMakeup(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除补卡申请编号为"' + _ids + '"的数据项？').then(function() {
    return delMakeup(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 审批通过按钮操作 */
function handleApprove(row) {
  approveForm.value = {
    id: row.id,
    approvalComment: ''
  }
  approveOpen.value = true
}

/** 提交审批通过 */
function submitApprove() {
  approveMakeup(approveForm.value.id).then(response => {
    proxy.$modal.msgSuccess("审批通过成功")
    approveOpen.value = false
    getList()
  })
}

/** 审批拒绝按钮操作 */
function handleReject(row) {
  rejectForm.value = {
    id: row.id,
    rejectReason: ''
  }
  rejectOpen.value = true
}

/** 提交审批拒绝 */
function submitReject() {
  proxy.$refs["rejectRef"].validate(valid => {
    if (valid) {
      rejectMakeup(rejectForm.value.id, rejectForm.value.rejectReason).then(response => {
        proxy.$modal.msgSuccess("审批拒绝成功")
        rejectOpen.value = false
        getList()
      })
    }
  })
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/makeup/export', {
    ...queryParams.value
  }, `makeup_${new Date().getTime()}.xlsx`)
}

getList()
</script>

<style scoped>
.slot-empty-tip {
  color: #909399;
  font-size: 12px;
  margin-top: 6px;
  line-height: 1.5;
}
</style>
