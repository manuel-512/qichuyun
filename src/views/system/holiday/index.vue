<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="节假日名称" prop="holidayName">
        <el-input
          v-model="queryParams.holidayName"
          placeholder="请输入节假日名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="节假日日期" prop="holidayDate">
        <el-date-picker clearable
          v-model="queryParams.holidayDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择节假日日期">
        </el-date-picker>
      </el-form-item>
      <el-form-item label="年份" prop="year">
        <el-input
          v-model="queryParams.year"
          placeholder="请输入年份"
          clearable
          @keyup.enter="handleQuery"
        />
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
          v-hasPermi="['system:holiday:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:holiday:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:holiday:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:holiday:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="Refresh"
          @click="handleSync"
          v-hasPermi="['system:holiday:sync']"
        >同步节假日</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="RefreshLeft"
          @click="handleResetId"
          v-hasPermi="['system:holiday:remove']"
        >重置ID</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="holidayList" row-key="id" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" />
      <el-table-column label="节假日名称" align="center" prop="holidayName" />
      <el-table-column label="节假日日期" align="center" prop="holidayDate" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.holidayDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型" align="center" prop="holidayType">
        <template #default="scope">
          <span v-if="scope.row.holidayType === 2">法定节假日</span>
          <span v-else-if="scope.row.holidayType === 3">调休工作日</span>
          <span v-else>{{ scope.row.holidayType }}</span>
        </template>
      </el-table-column>
      <el-table-column label="年份" align="center" prop="year" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:holiday:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:holiday:remove']">删除</el-button>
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

    <!-- 同步节假日对话框 -->
    <el-dialog title="同步节假日" v-model="syncOpen" width="400px" append-to-body destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="选择年份">
          <el-date-picker
            v-model="syncYear"
            type="year"
            placeholder="请选择年份"
            value-format="YYYY"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitSync">确 定</el-button>
          <el-button @click="syncOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 添加或修改法定节假日对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body destroy-on-close>
      <el-form ref="holidayRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="节假日名称" prop="holidayName">
          <el-input v-model="form.holidayName" placeholder="请输入节假日名称" />
        </el-form-item>
        <el-form-item label="节假日日期" prop="holidayDate">
          <el-date-picker clearable
            v-model="form.holidayDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择节假日日期">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="年份" prop="year">
          <el-input v-model="form.year" placeholder="请输入年份" />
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

<script setup name="Holiday">
import { listHoliday, getHoliday, delHoliday, addHoliday, updateHoliday, syncHoliday, resetId } from "@/api/system/holiday"

const { proxy } = getCurrentInstance()

const holidayList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeCreateTime = ref([])
const syncOpen = ref(false)
const syncYear = ref(new Date().getFullYear().toString())

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    holidayName: null,
    holidayDate: null,
    holidayType: null,
    year: null,
    createTime: null
  },
  rules: {
    holidayName: [
      { required: true, message: "节假日名称不能为空", trigger: "blur" }
    ],
    holidayDate: [
      { required: true, message: "节假日日期不能为空", trigger: "blur" }
    ],
    holidayType: [
      { required: true, message: "类型不能为空", trigger: "change" }
    ],
    year: [
      { required: true, message: "年份不能为空", trigger: "blur" }
    ],
    createTime: [
      { required: true, message: "创建时间不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询法定节假日列表 */
function getList() {
  loading.value = true
  const params = proxy.addDateRange({ ...queryParams.value }, daterangeCreateTime.value, "CreateTime")
  listHoliday(params).then(response => {
    holidayList.value = response.rows || []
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
    holidayName: null,
    holidayDate: null,
    holidayType: null,
    year: null,
    createTime: null
  }
  proxy.resetForm("holidayRef")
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
  title.value = "添加法定节假日"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getHoliday(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改法定节假日"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["holidayRef"].validate(valid => {
    if (valid) {
      if (form.value.id == null) {
        addHoliday(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      } else {
        updateHoliday(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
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
  proxy.$modal.confirm('是否确认删除法定节假日编号为"' + _ids + '"的数据项？').then(function() {
    return delHoliday(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/holiday/export', {
    ...queryParams.value
  }, `holiday_${Date.now()}.xlsx`)
}

/** 同步按钮操作 */
function handleSync() {
  syncYear.value = new Date().getFullYear().toString()
  syncOpen.value = true
}

/** 提交同步 */
function submitSync() {
  if (!syncYear.value) {
    proxy.$modal.msgError("请选择年份")
    return
  }
  syncHoliday(syncYear.value).then(response => {
    proxy.$modal.msgSuccess(response.msg)
    syncOpen.value = false
    getList()
  })
}

/** 重置ID按钮操作 */
function handleResetId() {
  proxy.$modal.confirm('确认重置主键ID吗?建议先删除所有数据后再重置。').then(function() {
    return resetId()
  }).then(() => {
    proxy.$modal.msgSuccess("ID已重置")
  }).catch(() => {})
}

getList()
</script>
