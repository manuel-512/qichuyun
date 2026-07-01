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
      <el-form-item label="部门名称" prop="deptName">
        <el-input
          v-model="queryParams.deptName"
          placeholder="请输入部门名称"
          clearable
          @keyup.enter="handleQuery"
        />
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
      <el-form-item label="考勤类型" prop="attendanceType">
        <el-select v-model="queryParams.attendanceType" placeholder="请选择考勤类型" clearable>
          <el-option
            v-for="dict in attendance_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="打卡时间" style="width: 308px">
        <el-date-picker
          v-model="daterangeClockTime"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
      </el-form-item>
      <el-form-item label="是否外勤模式" prop="isFieldWork">
        <el-select v-model="queryParams.isFieldWork" placeholder="请选择是否外勤模式" clearable>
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
            v-for="dict in attendance_record_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="考勤手机" prop="deviceRiskType">
        <el-select v-model="queryParams.deviceRiskType" placeholder="请选择手机异常" clearable>
          <el-option
            v-for="item in deviceRiskOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="处理状态" prop="abnormalProcessStatus">
        <el-select v-model="queryParams.abnormalProcessStatus" placeholder="请选择处理状态" clearable>
          <el-option label="无异常" value="none" />
          <el-option label="待确认" value="pending" />
          <el-option label="已确认有效" value="confirmed" />
          <el-option label="已标记异常" value="rejected" />
          <el-option label="已忽略" value="ignored" />
        </el-select>
      </el-form-item>
      <el-form-item label="是否已申诉" prop="isAppealed">
        <el-select v-model="queryParams.isAppealed" placeholder="请选择是否已申诉" clearable>
          <el-option
            v-for="dict in sys_yes_no"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="申诉状态" prop="appealStatus">
        <el-select v-model="queryParams.appealStatus" placeholder="请选择申诉状态" clearable>
          <el-option
            v-for="dict in appeal_status"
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
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:record:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:record:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:record:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="recordList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" />
      <el-table-column label="员工ID" align="center" prop="employeeId" />
      <el-table-column label="员工姓名" align="center" prop="employeeName" />
      <el-table-column label="部门ID" align="center" prop="deptId" />
      <el-table-column label="部门名称" align="center" prop="deptName" />
      <el-table-column label="打卡类型" align="center" prop="clockType">
        <template #default="scope">
          <dict-tag :options="attendance_clock_type" :value="scope.row.clockType"/>
        </template>
      </el-table-column>
      <el-table-column label="考勤类型" align="center" prop="attendanceType">
        <template #default="scope">
          <dict-tag :options="attendance_type" :value="scope.row.attendanceType"/>
        </template>
      </el-table-column>
      <el-table-column label="打卡时间" align="center" prop="clockTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.clockTime, '{y}-{m}-{d} {h}:{i}:{s}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="详细地址" align="center" prop="address" />
      <el-table-column label="是否外勤模式" align="center" prop="isFieldWork">
        <template #default="scope">
          <dict-tag :options="sys_yes_no" :value="scope.row.isFieldWork"/>
        </template>
      </el-table-column>
      <el-table-column label="外勤地点名称" align="center" prop="fieldLocationName" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <dict-tag :options="attendance_record_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="手机异常" align="center" prop="deviceRiskType" width="180">
        <template #default="scope">
          <el-tag v-if="scope.row.deviceRiskType" type="warning">{{ formatDeviceRisk(scope.row) }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="手机归属" align="center" prop="deviceOwnerName" width="120">
        <template #default="scope">
          <span>{{ scope.row.deviceOwnerName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="继续原因" align="center" prop="abnormalRemark" width="180" show-overflow-tooltip />
      <el-table-column label="现场照片" align="center" width="100">
        <template #default="scope">
          <el-image
            v-if="scope.row.abnormalScenePhoto || scope.row.scenePhoto"
            :src="resolveFileUrl(scope.row.abnormalScenePhoto || scope.row.scenePhoto)"
            :preview-src-list="[resolveFileUrl(scope.row.abnormalScenePhoto || scope.row.scenePhoto)]"
            preview-teleported
            fit="cover"
            style="width: 42px; height: 42px; border-radius: 4px"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="处理状态" align="center" prop="abnormalProcessStatus" width="110">
        <template #default="scope">
          <el-tag v-if="scope.row.abnormalProcessStatus && scope.row.abnormalProcessStatus !== 'none'" type="info">
            {{ formatProcessStatus(scope.row.abnormalProcessStatus) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="是否已申诉" align="center" prop="isAppealed">
        <template #default="scope">
          <dict-tag :options="sys_yes_no" :value="scope.row.isAppealed"/>
        </template>
      </el-table-column>
      <el-table-column label="申诉状态" align="center" prop="appealStatus">
        <template #default="scope">
          <dict-tag :options="appeal_status" :value="scope.row.appealStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:record:edit']">修改</el-button>
          <el-button
            v-if="scope.row.deviceRiskType && scope.row.abnormalProcessStatus === 'pending'"
            link
            type="success"
            @click="handleProcessAbnormal(scope.row, 'confirmed')"
            v-hasPermi="['system:record:edit']"
          >确认正常</el-button>
          <el-button
            v-if="scope.row.deviceRiskType && scope.row.abnormalProcessStatus === 'pending'"
            link
            type="warning"
            @click="handleProcessAbnormal(scope.row, 'rejected')"
            v-hasPermi="['system:record:edit']"
          >标记异常</el-button>
          <el-button
            v-if="scope.row.deviceRiskType && scope.row.abnormalProcessStatus === 'pending'"
            link
            type="info"
            @click="handleProcessAbnormal(scope.row, 'ignored')"
            v-hasPermi="['system:record:edit']"
          >已知晓</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:record:remove']">删除</el-button>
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

    <!-- 添加或修改考勤记录对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="recordRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="员工姓名" prop="employeeName">
          <el-input v-model="form.employeeName" placeholder="请输入员工姓名" />
        </el-form-item>
        <el-form-item label="部门名称" prop="deptName">
          <el-input v-model="form.deptName" placeholder="请输入部门名称" />
        </el-form-item>
        <el-form-item label="打卡类型" prop="clockType">
          <el-radio-group v-model="form.clockType">
            <el-radio
              v-for="dict in attendance_clock_type"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="考勤类型" prop="attendanceType">
          <el-radio-group v-model="form.attendanceType">
            <el-radio
              v-for="dict in attendance_type"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="打卡时间" prop="clockTime">
          <el-date-picker clearable
            v-model="form.clockTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择打卡时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="纬度" prop="gpsLat">
          <el-input v-model="form.gpsLat" placeholder="请输入纬度" />
        </el-form-item>
        <el-form-item label="经度" prop="gpsLng">
          <el-input v-model="form.gpsLng" placeholder="请输入经度" />
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入详细地址" />
        </el-form-item>
        <el-form-item label="人脸照片URL" prop="facePhoto">
          <image-upload v-model="form.facePhoto"/>
        </el-form-item>
        <el-form-item label="现场照片URL" prop="scenePhoto">
          <image-upload v-model="form.scenePhoto"/>
        </el-form-item>
        <el-form-item label="是否外勤模式" prop="isFieldWork">
          <el-radio-group v-model="form.isFieldWork">
            <el-radio
              v-for="dict in sys_yes_no"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="外勤地点名称" prop="fieldLocationName">
          <el-input v-model="form.fieldLocationName" placeholder="请输入外勤地点名称" />
        </el-form-item>
        <el-form-item label="外勤事由" prop="fieldReason">
          <el-input v-model="form.fieldReason" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in attendance_record_status"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="是否已申诉" prop="isAppealed">
          <el-radio-group v-model="form.isAppealed">
            <el-radio
              v-for="dict in sys_yes_no"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="申诉状态" prop="appealStatus">
          <el-radio-group v-model="form.appealStatus">
            <el-radio
              v-for="dict in appeal_status"
              :key="dict.value"
              :label="parseInt(dict.value)"
            >{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="修正原因" prop="correctionReason">
          <el-input v-model="form.correctionReason" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="修正人ID" prop="correctedBy">
          <el-input v-model="form.correctedBy" placeholder="请输入修正人ID" />
        </el-form-item>
        <el-form-item label="修正时间" prop="correctedTime">
          <el-date-picker clearable
            v-model="form.correctedTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择修正时间">
          </el-date-picker>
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

<script setup name="Record">
import { listRecord, getRecord, delRecord, addRecord, updateRecord, processAbnormalRecord } from "@/api/system/record"
import {
  deviceRiskOptions,
  formatAbnormalProcessStatus,
  formatDeviceRisk
} from "@/utils/attendanceRiskText"

const { proxy } = getCurrentInstance()
const { attendance_type, attendance_record_status, appeal_status, sys_yes_no, attendance_clock_type } = proxy.useDict('attendance_type', 'attendance_record_status', 'appeal_status', 'sys_yes_no', 'attendance_clock_type')

const recordList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeClockTime = ref([])
const daterangeCreateTime = ref([])
const baseUrl = import.meta.env.VITE_APP_BASE_API

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    employeeId: null,
    employeeName: null,
    deptId: null,
    deptName: null,
    clockType: null,
    attendanceType: null,
    clockTime: null,
    isFieldWork: null,
    status: null,
    isAppealed: null,
    appealStatus: null,
    deviceRiskType: null,
    abnormalProcessStatus: null,
    deviceOwnerId: null,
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
    clockType: [
      { required: true, message: "打卡类型不能为空", trigger: "change" }
    ],
    attendanceType: [
      { required: true, message: "考勤类型不能为空", trigger: "change" }
    ],
    clockTime: [
      { required: true, message: "打卡时间不能为空", trigger: "blur" }
    ],
    gpsLat: [
      { required: true, message: "纬度不能为空", trigger: "blur" }
    ],
    gpsLng: [
      { required: true, message: "经度不能为空", trigger: "blur" }
    ],
    isFieldWork: [
      { required: true, message: "是否外勤模式不能为空", trigger: "change" }
    ],
    status: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ],
    isAppealed: [
      { required: true, message: "是否已申诉不能为空", trigger: "change" }
    ],
    appealStatus: [
      { required: true, message: "申诉状态不能为空", trigger: "change" }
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

/** 查询考勤记录列表 */
function getList() {
  loading.value = true
  queryParams.value.params = {}
  if (null != daterangeClockTime.value && '' != daterangeClockTime.value) {
    queryParams.value.params["beginClockTime"] = daterangeClockTime.value[0]
    queryParams.value.params["endClockTime"] = daterangeClockTime.value[1]
  }
  if (null != daterangeCreateTime.value && '' != daterangeCreateTime.value) {
    queryParams.value.params["beginCreateTime"] = daterangeCreateTime.value[0]
    queryParams.value.params["endCreateTime"] = daterangeCreateTime.value[1]
  }
  listRecord(queryParams.value).then(response => {
    recordList.value = response.rows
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
    clockType: null,
    attendanceType: null,
    clockTime: null,
    gpsLat: null,
    gpsLng: null,
    address: null,
    facePhoto: null,
    scenePhoto: null,
    isFieldWork: null,
    fieldLocationName: null,
    fieldReason: null,
    clockRequestId: null,
    riskLevel: null,
    riskTypes: null,
    deviceRiskType: null,
    deviceRiskConfirmed: null,
    deviceOwnerId: null,
    deviceOwnerName: null,
    abnormalScenePhoto: null,
    abnormalRemark: null,
    abnormalProcessStatus: null,
    abnormalProcessBy: null,
    abnormalProcessTime: null,
    abnormalProcessRemark: null,
    status: null,
    isAppealed: null,
    appealStatus: null,
    correctionReason: null,
    correctedBy: null,
    correctedTime: null,
    remark: null,
    createTime: null,
    updateTime: null
  }
  proxy.resetForm("recordRef")
}

function formatProcessStatus(value) {
  return formatAbnormalProcessStatus(value)
}

function resolveFileUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return baseUrl + url
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  daterangeClockTime.value = []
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
  title.value = "添加考勤记录"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getRecord(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改考勤记录"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["recordRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateRecord(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addRecord(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除考勤记录编号为"' + _ids + '"的数据项？').then(function() {
    return delRecord(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

function handleProcessAbnormal(row, status) {
  const label = formatProcessStatus(status)
  proxy.$modal.prompt(`请输入处理意见（${label}）`).then(({ value }) => {
    return processAbnormalRecord({
      id: row.id,
      abnormalProcessStatus: status,
      abnormalProcessRemark: value || label
    })
  }).then(() => {
    proxy.$modal.msgSuccess("处理成功")
    getList()
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/record/export', {
    ...queryParams.value
  }, `record_${new Date().getTime()}.xlsx`)
}

getList()
</script>
