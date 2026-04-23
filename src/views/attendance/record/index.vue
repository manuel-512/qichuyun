<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="打卡日期">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
        />
      </el-form-item>
      <el-form-item label="员工姓名" v-hasRole="['general_manager','admin_manager','admin_staff','finance_manager','finance_staff']">
        <el-input v-model="queryParams.employeeName" placeholder="请输入员工姓名" clearable />
      </el-form-item>
      <el-form-item label="考勤状态">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="正常" :value="0" />
          <el-option label="迟到" :value="1" />
          <el-option label="早退" :value="2" />
          <el-option label="缺卡" :value="3" />
          <el-option label="缺勤" :value="4" />
          <el-option label="请假" :value="5" />
          <el-option label="调休" :value="6" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:record:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:record:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['system:record:export']">导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="recordList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="员工姓名" prop="employeeName" />
      <el-table-column label="部门" prop="deptName" />
      <el-table-column label="打卡时间" prop="clockTime" width="180" />
      <el-table-column label="打卡类型" prop="clockType">
        <template #default="scope">
          <span v-if="scope.row.clockType === 1">上班</span>
          <span v-else-if="scope.row.clockType === 2">下班</span>
        </template>
      </el-table-column>
      <el-table-column label="打卡方式" min-width="110">
        <template #default="scope">
          <el-tag :type="getClockModeTagType(scope.row)" effect="light">
            {{ getClockModeText(scope.row) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="考勤状态" prop="status">
        <template #default="scope">
          <el-tag v-if="scope.row.status === 0" type="success">正常</el-tag>
          <el-tag v-else-if="scope.row.status === 1" type="warning">迟到</el-tag>
          <el-tag v-else-if="scope.row.status === 2" type="warning">早退</el-tag>
          <el-tag v-else-if="scope.row.status === 3" type="danger">缺卡</el-tag>
          <el-tag v-else-if="scope.row.status === 4" type="danger">缺勤</el-tag>
          <el-tag v-else-if="scope.row.status === 5" type="info">请假</el-tag>
          <el-tag v-else-if="scope.row.status === 6" type="primary">调休</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="地址" prop="address" show-overflow-tooltip />
      <el-table-column label="现场照片" align="center" min-width="120">
        <template #default="scope">
          <image-preview v-if="scope.row.scenePhoto" :src="scope.row.scenePhoto" :width="60" :height="60" />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:record:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:record:remove']">删除</el-button>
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

    <!-- 修改考勤记录对话框 -->
    <el-dialog title="修改考勤记录" v-model="open" width="500px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="员工姓名">
          <el-input v-model="form.employeeName" disabled />
        </el-form-item>
        <el-form-item label="打卡类型">
          <el-select v-model="form.clockType" disabled>
            <el-option label="上班" :value="1" />
            <el-option label="下班" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="考勤状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态">
            <el-option label="正常" :value="0" />
            <el-option label="迟到" :value="1" />
            <el-option label="早退" :value="2" />
            <el-option label="缺卡" :value="3" />
            <el-option label="缺勤" :value="4" />
            <el-option label="请假" :value="5" />
            <el-option label="调休" :value="6" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="open = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="AttendanceRecord">
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listRecord, getRecord, updateRecord, delRecord } from '@/api/attendance/record'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const recordList = ref([])
const total = ref(0)
const dateRange = ref([])
const open = ref(false)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const showSearch = ref(true)
const form = ref({})
const rules = {
  status: [{ required: true, message: '请选择考勤状态', trigger: 'change' }]
}
const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  employeeName: undefined,
  status: undefined
})

function getClockModeText(row) {
  if (!row) return '-'
  if (Number(row.isFieldWork) === 1 || Number(row.attendanceType) === 2) {
    return '外勤打卡'
  }
  if (Number(row.attendanceType) === 3) {
    return '系统记录'
  }
  return '普通打卡'
}

function getClockModeTagType(row) {
  if (!row) return 'info'
  if (Number(row.isFieldWork) === 1 || Number(row.attendanceType) === 2) {
    return 'warning'
  }
  if (Number(row.attendanceType) === 3) {
    return 'info'
  }
  return 'success'
}

function getList() {
  loading.value = true
  const params = proxy.addDateRange(queryParams.value, dateRange.value)
  listRecord(params).then(response => {
    recordList.value = response.rows
    total.value = response.total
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
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleUpdate(row) {
  const id = row.id || ids.value[0]
  getRecord(id).then(response => {
    form.value = response.data
    open.value = true
  })
}

function submitForm() {
  proxy.$refs['formRef'].validate(valid => {
    if (valid) {
      updateRecord(form.value).then(() => {
        proxy.$modal.msgSuccess('修改成功')
        open.value = false
        getList()
      })
    }
  })
}

function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除选中的考勤记录？').then(() => {
    return delRecord(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  }).catch(() => {})
}

function handleExport() {
  proxy.download('system/record/export', {
    ...queryParams.value
  }, `考勤记录_${new Date().getTime()}.xlsx`)
}

onMounted(() => {
  getList()
})
</script>
