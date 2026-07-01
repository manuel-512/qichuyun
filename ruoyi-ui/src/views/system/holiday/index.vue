<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="82px">
      <el-form-item label="节假日名称" prop="holidayName">
        <el-input
          v-model="queryParams.holidayName"
          placeholder="请输入节假日名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="节假日日期" prop="holidayDate">
        <el-date-picker
          v-model="queryParams.holidayDate"
          clearable
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择节假日日期"
        />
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
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="quota-panel">
      <div class="quota-header">
        <div>
          <div class="quota-title">公司月度法定节假日额度</div>
          <div class="quota-subtitle">同步后按国家法定节假日生成，公司可单独调整每月额度，原始节假日明细不变。</div>
        </div>
        <div class="quota-tools">
          <el-date-picker
            v-model="quotaYear"
            type="year"
            value-format="YYYY"
            placeholder="选择年份"
            @change="getMonthQuota"
          />
          <el-button icon="Refresh" @click="getMonthQuota">刷新</el-button>
        </div>
      </div>
      <el-table v-loading="quotaLoading" :data="monthQuotaList" size="small" class="quota-table">
        <el-table-column label="月份" prop="month" width="90" align="center">
          <template #default="scope">{{ scope.row.month }}月</template>
        </el-table-column>
        <el-table-column label="国家法定额度" prop="nationalHolidayDays" width="130" align="center">
          <template #default="scope">{{ formatDays(scope.row.nationalHolidayDays) }} 天</template>
        </el-table-column>
        <el-table-column label="公司实际额度" min-width="180">
          <template #default="scope">
            <el-input-number
              v-model="scope.row.companyHolidayDays"
              :min="0"
              :max="31"
              :precision="1"
              :step="0.5"
              controls-position="right"
              class="quota-input"
            />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="scope">
            <el-tag v-if="Number(scope.row.customized) === 1" type="warning">已调整</el-tag>
            <el-tag v-else type="success">按国家</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center">
          <template #default="scope">
            <el-button
              link
              type="primary"
              icon="Check"
              :loading="quotaSaving[scope.row.month]"
              @click="saveMonthQuota(scope.row)"
              v-hasPermi="['system:holiday:edit']"
            >保存</el-button>
            <el-button
              link
              icon="RefreshLeft"
              @click="restoreMonthQuota(scope.row)"
              v-hasPermi="['system:holiday:edit']"
            >恢复</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:holiday:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Edit" :disabled="single" @click="handleUpdate" v-hasPermi="['system:holiday:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete" v-hasPermi="['system:holiday:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['system:holiday:export']">导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain icon="Refresh" @click="handleSync" v-hasPermi="['system:holiday:sync']">同步节假日</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="RefreshLeft" @click="handleResetId" v-hasPermi="['system:holiday:remove']">重置ID</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="holidayList" row-key="id" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" width="90" />
      <el-table-column label="节假日名称" align="center" prop="holidayName" />
      <el-table-column label="节假日日期" align="center" prop="holidayDate" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.holidayDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型" align="center" prop="holidayType" width="130">
        <template #default="scope">
          <el-tag v-if="scope.row.holidayType === 2" type="success">法定节假日</el-tag>
          <el-tag v-else-if="scope.row.holidayType === 3" type="warning">调休工作日</el-tag>
          <span v-else>{{ scope.row.holidayType }}</span>
        </template>
      </el-table-column>
      <el-table-column label="年份" align="center" prop="year" width="100" />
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
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog title="同步节假日" v-model="syncOpen" width="400px" append-to-body destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="选择年份">
          <el-date-picker v-model="syncYear" type="year" placeholder="请选择年份" value-format="YYYY" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitSync">确定</el-button>
          <el-button @click="syncOpen = false">取消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog :title="title" v-model="open" width="500px" append-to-body destroy-on-close>
      <el-form ref="holidayRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="节假日名称" prop="holidayName">
          <el-input v-model="form.holidayName" placeholder="请输入节假日名称" />
        </el-form-item>
        <el-form-item label="节假日日期" prop="holidayDate">
          <el-date-picker
            v-model="form.holidayDate"
            clearable
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择节假日日期"
          />
        </el-form-item>
        <el-form-item label="类型" prop="holidayType">
          <el-radio-group v-model="form.holidayType">
            <el-radio :label="2">法定节假日</el-radio>
            <el-radio :label="3">调休工作日</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="年份" prop="year">
          <el-input v-model="form.year" placeholder="请输入年份" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确定</el-button>
          <el-button @click="cancel">取消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Holiday">
import { listHoliday, getHoliday, delHoliday, addHoliday, updateHoliday, syncHoliday, resetId, listMonthQuota, updateMonthQuota } from "@/api/system/holiday"

const { proxy } = getCurrentInstance()

const holidayList = ref([])
const monthQuotaList = ref([])
const open = ref(false)
const loading = ref(true)
const quotaLoading = ref(false)
const quotaSaving = ref({})
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeCreateTime = ref([])
const syncOpen = ref(false)
const syncYear = ref(new Date().getFullYear().toString())
const quotaYear = ref(new Date().getFullYear().toString())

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
    holidayName: [{ required: true, message: "节假日名称不能为空", trigger: "blur" }],
    holidayDate: [{ required: true, message: "节假日日期不能为空", trigger: "change" }],
    holidayType: [{ required: true, message: "类型不能为空", trigger: "change" }],
    year: [{ required: true, message: "年份不能为空", trigger: "blur" }]
  }
})

const { queryParams, form, rules } = toRefs(data)

function getList() {
  loading.value = true
  const params = proxy.addDateRange({ ...queryParams.value }, daterangeCreateTime.value, "CreateTime")
  listHoliday(params).then(response => {
    holidayList.value = response.rows || []
    total.value = response.total
  }).finally(() => {
    loading.value = false
  })
}

function getMonthQuota() {
  if (!quotaYear.value) return
  quotaLoading.value = true
  listMonthQuota(quotaYear.value).then(response => {
    monthQuotaList.value = response.data || []
  }).finally(() => {
    quotaLoading.value = false
  })
}

function formatDays(value) {
  const num = Number(value || 0)
  return Number.isInteger(num) ? num : num.toFixed(1)
}

function saveMonthQuota(row) {
  if (row.companyHolidayDays === null || row.companyHolidayDays === undefined) {
    proxy.$modal.msgError("请输入公司实际额度")
    return
  }
  quotaSaving.value[row.month] = true
  updateMonthQuota({
    year: Number(quotaYear.value),
    month: row.month,
    companyHolidayDays: row.companyHolidayDays
  }).then(() => {
    proxy.$modal.msgSuccess("额度已保存")
    getMonthQuota()
  }).finally(() => {
    quotaSaving.value[row.month] = false
  })
}

function restoreMonthQuota(row) {
  row.companyHolidayDays = row.nationalHolidayDays
  saveMonthQuota(row)
}

function cancel() {
  open.value = false
  reset()
}

function reset() {
  form.value = {
    id: null,
    holidayName: null,
    holidayDate: null,
    holidayType: 2,
    year: new Date().getFullYear(),
    createTime: null
  }
  proxy.resetForm("holidayRef")
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  daterangeCreateTime.value = []
  proxy.resetForm("queryRef")
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

function handleAdd() {
  reset()
  open.value = true
  title.value = "添加法定节假日"
}

function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getHoliday(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改法定节假日"
  })
}

function submitForm() {
  proxy.$refs["holidayRef"].validate(valid => {
    if (!valid) return
    if (form.value.id == null) {
      addHoliday(form.value).then(() => {
        proxy.$modal.msgSuccess("新增成功")
        open.value = false
        getList()
        getMonthQuota()
      })
    } else {
      updateHoliday(form.value).then(() => {
        proxy.$modal.msgSuccess("修改成功")
        open.value = false
        getList()
        getMonthQuota()
      })
    }
  })
}

function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除法定节假日编号为"' + _ids + '"的数据项？').then(function() {
    return delHoliday(_ids)
  }).then(() => {
    getList()
    getMonthQuota()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

function handleExport() {
  proxy.download('system/holiday/export', {
    ...queryParams.value
  }, `holiday_${Date.now()}.xlsx`)
}

function handleSync() {
  syncYear.value = quotaYear.value || new Date().getFullYear().toString()
  syncOpen.value = true
}

function submitSync() {
  if (!syncYear.value) {
    proxy.$modal.msgError("请选择年份")
    return
  }
  syncHoliday(syncYear.value).then(response => {
    proxy.$modal.msgSuccess(response.msg)
    syncOpen.value = false
    quotaYear.value = syncYear.value
    getList()
    getMonthQuota()
  })
}

function handleResetId() {
  proxy.$modal.confirm('确认重置主键ID吗？建议先删除所有数据后再重置。').then(function() {
    return resetId()
  }).then(() => {
    proxy.$modal.msgSuccess("ID已重置")
  }).catch(() => {})
}

getList()
getMonthQuota()
</script>

<style scoped>
.quota-panel {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
  background: #fff;
}

.quota-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}

.quota-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
  line-height: 1.4;
}

.quota-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: #6b7280;
}

.quota-tools {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.quota-table {
  width: 100%;
}

.quota-input {
  width: 160px;
}

@media (max-width: 768px) {
  .quota-header {
    flex-direction: column;
  }

  .quota-tools {
    width: 100%;
    flex-wrap: wrap;
  }
}
</style>
