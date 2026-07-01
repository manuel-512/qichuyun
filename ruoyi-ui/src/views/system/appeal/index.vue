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
      <el-form-item label="申诉日期" prop="appealDate">
        <el-date-picker clearable
          v-model="queryParams.appealDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择申诉日期">
        </el-date-picker>
      </el-form-item>
      <el-form-item label="异常类型" prop="exceptionType">
        <el-select v-model="queryParams.exceptionType" placeholder="请选择异常类型" clearable>
          <el-option
            v-for="dict in exception_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="审批状态" prop="approvalStatus">
        <el-select v-model="queryParams.approvalStatus" placeholder="请选择审批状态" clearable>
          <el-option
            v-for="dict in approval_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="是否已处理" prop="isProcessed">
        <el-select v-model="queryParams.isProcessed" placeholder="请选择是否已处理" clearable>
          <el-option label="否" :value="0" />
          <el-option label="是" :value="1" />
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
          v-hasPermi="['system:appeal:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:appeal:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:appeal:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:appeal:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="appealList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" />
      <el-table-column label="员工ID" align="center" prop="employeeId" />
      <el-table-column label="员工姓名" align="center" prop="employeeName" />
      <el-table-column label="部门ID" align="center" prop="deptId" />
      <el-table-column label="部门名称" align="center" prop="deptName" />
      <el-table-column label="考勤记录ID" align="center" prop="attendanceRecordId" />
      <el-table-column label="申诉日期" align="center" prop="appealDate" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.appealDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="异常类型" align="center" prop="exceptionType">
        <template #default="scope">
          <dict-tag :options="exception_type" :value="scope.row.exceptionType"/>
        </template>
      </el-table-column>
      <el-table-column label="审批人ID" align="center" prop="approverId" />
      <el-table-column label="审批时间" align="center" prop="approvalTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.approvalTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="审批状态" align="center" prop="approvalStatus">
        <template #default="scope">
          <dict-tag :options="approval_status" :value="scope.row.approvalStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="是否已处理" align="center" prop="isProcessed">
        <template #default="scope">
          <dict-tag :options="sys_yes_no" :value="scope.row.isProcessed"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:appeal:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:appeal:remove']">删除</el-button>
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

    <!-- 添加或修改考勤异常申诉对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="appealRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="员工姓名" prop="employeeName">
          <el-select v-if="isAdmin" v-model="form.employeeId" placeholder="请选择员工" @change="handleEmployeeChange" filterable>
            <el-option
              v-for="user in employeeList"
              :key="user.userId"
              :label="user.nickName"
              :value="user.userId"
            />
          </el-select>
          <el-input v-else v-model="form.employeeName" placeholder="员工姓名" readonly />
        </el-form-item>
        <el-form-item label="部门名称" prop="deptName">
          <el-input v-model="form.deptName" placeholder="部门名称" readonly />
        </el-form-item>
        <el-form-item label="申诉日期" prop="appealDate">
          <el-date-picker clearable
            v-model="form.appealDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择申诉日期">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="异常类型" prop="exceptionType">
          <el-radio-group v-model="form.exceptionType">
            <el-radio
              v-for="dict in exception_type"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="申诉原因" prop="appealReason">
          <el-input v-model="form.appealReason" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="证明材料URL" prop="proofFile">
          <file-upload v-model="form.proofFile"/>
        </el-form-item>
        <el-form-item label="审批意见" prop="approvalOpinion">
          <el-input v-model="form.approvalOpinion" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="审批时间" prop="approvalTime">
          <el-date-picker clearable
            v-model="form.approvalTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择审批时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="审批状态" prop="approvalStatus">
          <el-radio-group v-model="form.approvalStatus">
            <el-radio
              v-for="dict in approval_status"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="是否已处理" prop="isProcessed">
          <el-radio-group v-model="form.isProcessed">
            <el-radio
              v-for="dict in sys_yes_no"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="原始考勤状态" prop="originalStatus">
          <el-input v-model="form.originalStatus" placeholder="请输入原始考勤状态" />
        </el-form-item>
        <el-form-item label="新考勤状态" prop="newStatus">
          <el-input v-model="form.newStatus" placeholder="请输入新考勤状态" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Appeal">
import { ref, reactive, toRefs, getCurrentInstance } from 'vue'
import { listAppeal, getAppeal, delAppeal, addAppeal, updateAppeal } from "@/api/system/appeal"
import { listUser } from "@/api/system/user"
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const { approval_status, exception_type, sys_yes_no } = proxy.useDict('approval_status', 'exception_type', 'sys_yes_no')
const userStore = useUserStore()

const appealList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeCreateTime = ref([])
const employeeList = ref([])
const isAdmin = ref(false)

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    employeeId: null,
    employeeName: null,
    deptId: null,
    attendanceRecordId: null,
    appealDate: null,
    exceptionType: null,
    approvalStatus: null,
    isProcessed: null,
    createTime: null,
  },
  rules: {
    id: [
      { required: true, message: "主键ID不能为空", trigger: "blur" }
    ],
    employeeId: [
      { required: true, message: "员工ID不能为空", trigger: "change" }
    ],
    employeeName: [
      { required: true, message: "员工姓名不能为空", trigger: "blur" }
    ],
    attendanceRecordId: [
      { required: true, message: "考勤记录ID不能为空", trigger: "change" }
    ],
    appealDate: [
      { required: true, message: "申诉日期不能为空", trigger: "blur" }
    ],
    exceptionType: [
      { required: true, message: "异常类型不能为空", trigger: "change" }
    ],
    appealReason: [
      { required: true, message: "申诉原因不能为空", trigger: "blur" }
    ],
    approvalStatus: [
      { required: true, message: "审批状态不能为空", trigger: "change" }
    ],
    createTime: [
      { required: true, message: "创建时间不能为空", trigger: "blur" }
    ],
    updateTime: [
      { required: true, message: "更新时间不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询考勤异常申诉列表 */
function getList() {
  loading.value = true
  queryParams.value.params = {}
  if (null != daterangeCreateTime.value && '' != daterangeCreateTime.value) {
    queryParams.value.params["beginCreateTime"] = daterangeCreateTime.value[0]
    queryParams.value.params["endCreateTime"] = daterangeCreateTime.value[1]
  }
  listAppeal(queryParams.value).then(response => {
    appealList.value = response.rows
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
    attendanceRecordId: null,
    appealDate: null,
    exceptionType: null,
    appealReason: null,
    proofFile: null,
    approverId: null,
    approvalOpinion: null,
    approvalTime: null,
    approvalStatus: null,
    isProcessed: null,
    originalStatus: null,
    newStatus: null,
    remark: null,
    createBy: null,
    createTime: null,
    updateBy: null,
    updateTime: null
  }
  proxy.resetForm("appealRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}



/** 重置按钮操作 */
function resetQuery() {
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
  open.value = true
  title.value = "添加考勤异常申诉"

  // 如果不是管理员,自动填充当前用户信息
  if (!isAdmin.value) {
    form.value.employeeId = userStore.userId
    form.value.employeeName = userStore.nickName
    form.value.deptId = userStore.deptId
    form.value.deptName = userStore.dept?.deptName || ''
  }
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getAppeal(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改考勤异常申诉"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["appealRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateAppeal(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addAppeal(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除考勤异常申诉编号为"' + _ids + '"的数据项？').then(function() {
    return delAppeal(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/appeal/export', {
    ...queryParams.value
  }, `appeal_${new Date().getTime()}.xlsx`)
}

/** 获取员工列表 */
function getEmployeeList() {
  listUser().then(response => {
    employeeList.value = response.rows || []
  })
}

/** 员工选择变化 */
function handleEmployeeChange(userId) {
  const selectedUser = employeeList.value.find(u => u.userId === userId)
  if (selectedUser) {
    form.value.employeeName = selectedUser.nickName
    form.value.deptId = selectedUser.deptId
    form.value.deptName = selectedUser.dept?.deptName || ''
  }
}

/** 初始化 */
function init() {
  // 判断是否是管理员(超级管理员、总经理、行政部)
  const roleKeys = userStore.roles || []
  isAdmin.value = roleKeys.some(key => ['admin', 'general_manager', 'admin_manager'].includes(key))

  // 如果是管理员,获取员工列表
  if (isAdmin.value) {
    getEmployeeList()
  }
}

init()
getList()
</script>
