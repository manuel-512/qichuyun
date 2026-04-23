<template>
  <div class="app-container">
    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="客户名称" prop="customerId">
        <el-input v-model="queryParams['params[customerName]']" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="跟进方式" prop="followType">
        <el-select v-model="queryParams.followType" placeholder="请选择跟进方式" clearable>
          <el-option label="电话" :value="0" />
          <el-option label="拜访" :value="1" />
          <el-option label="其他" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="跟进时间" prop="dateRange">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增跟进</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport">导出</el-button>
      </el-col>
    </el-row>

    <!-- 趋势图 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span class="chart-title">每日新增客户量</span></template>
          <div ref="newCustomerChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span class="chart-title">客户维护更新率</span></template>
          <div ref="maintenanceRateChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 意向分布饼图 + 转化率趋势折线图 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span class="chart-title">客户意向分布</span></template>
          <div ref="intentionPieChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span class="chart-title">AB类客户转化率趋势</span></template>
          <div ref="conversionRateChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="followList">
      <el-table-column label="客户名称" align="center" prop="customerName" width="150">
        <template #default="scope">
          <el-button link type="primary" @click="handleViewDetail(scope.row)">{{ scope.row.customerName }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="联系人" align="center" prop="contactPerson" width="100" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
      <el-table-column label="跟进内容" align="center" :show-overflow-tooltip="true">
        <template #default="scope">
          <span>{{ parseFuzzyDate(scope.row.customerSituation || scope.row.followContent || '-', scope.row.createTime || scope.row.followTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="意向" align="center" prop="intention" width="80">
        <template #default="scope">
          <span v-if="scope.row.intention">{{ scope.row.intention }}</span>
          <span v-else style="color: #c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="跟进方式" align="center" prop="followType" width="100">
        <template #default="scope">
          <span v-if="scope.row.followType != null">{{ followTypeMap[scope.row.followType] || '未知' }}</span>
          <span v-else style="color: #c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="跟进时间" align="center" prop="followTime" width="180" />
      <el-table-column label="下次跟进" align="center" prop="nextFollowTime" width="120">
        <template #default="scope">
          <span v-if="scope.row.nextFollowTime">{{ scope.row.nextFollowTime }}</span>
          <span v-else style="color: #c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)">详情</el-button>
          <el-button link type="success" icon="Plus" @click="handleAddFollowForCustomer(scope.row)">新增</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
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

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="客户名称" prop="customerName">
          <el-input v-model="form.customerName" placeholder="请输入客户名称" :disabled="customerFieldLocked" />
        </el-form-item>
        <el-form-item label="跟进方式" prop="followType">
          <el-select v-model="form.followType" placeholder="请选择跟进方式">
            <el-option label="电话" :value="0" />
            <el-option label="拜访" :value="1" />
            <el-option label="其他" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进内容" prop="followContent">
          <el-input v-model="form.followContent" type="textarea" :rows="4" placeholder="请输入跟进内容" />
        </el-form-item>
        <el-form-item label="下次跟进时间" prop="nextFollowTime">
          <el-date-picker
            v-model="form.nextFollowTime"
            type="datetime"
            placeholder="选择下次跟进时间"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="附件" prop="attachmentUrl">
          <el-upload
            class="follow-upload"
            :action="uploadUrl"
            :headers="uploadHeaders"
            :on-success="handleUploadSuccess"
            :on-remove="handleUploadRemove"
            :file-list="fileList"
            :limit="3"
            :on-exceed="handleExceed"
          >
            <el-button type="primary" plain size="small">点击上传</el-button>
            <template #tip>
              <div class="el-upload__tip">支持图片、文档等，最多3个文件</div>
            </template>
          </el-upload>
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

    <!-- 跟进记录详情弹窗 -->
    <el-dialog :title="detailTitle" v-model="detailOpen" width="700px" append-to-body>
      <div v-loading="detailLoading">
        <div v-if="detailList.length === 0" style="text-align: center; color: #999; padding: 40px 0;">
          暂无跟进记录
        </div>
        <el-timeline v-else>
          <el-timeline-item
            v-for="item in detailList"
            :key="item.id"
            :timestamp="item.followTime"
            placement="top"
          >
            <el-card shadow="hover">
              <div style="display: flex; justify-content: space-between; align-items: flex-start;">
                <div style="flex: 1;">
                  <div class="detail-content">{{ parseFuzzyDate(item.customerSituation || item.followContent || '无内容', item.createTime || item.followTime) }}</div>
                  <div class="detail-meta">
                    <span v-if="item.followType != null">跟进方式：{{ followTypeMap[item.followType] || '未知' }}</span>
                    <span v-if="item.intention" style="margin-left: 12px;">意向：{{ item.intention }}</span>
                    <span v-if="item.nextFollowTime" style="margin-left: 12px;">下次跟进：{{ item.nextFollowTime }}</span>
                  </div>
                  <div class="detail-meta" v-if="item.followerSnapshot || item.followBy">跟进人（招商专员快照）：{{ item.followerSnapshot || item.followBy || '—' }}</div>
                </div>
                <div style="display: flex; gap: 8px;">
                  <el-button link type="primary" icon="Edit" @click="handleEditRecord(item)">修改</el-button>
                  <el-button link type="danger" icon="Delete" @click="handleDeleteRecord(item)">删除</el-button>
                </div>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-dialog>

    <!-- 编辑跟进记录弹窗 -->
    <el-dialog title="修改跟进记录" v-model="editOpen" width="600px" append-to-body>
      <el-form ref="editFormRef" :model="editForm" label-width="120px">
        <el-form-item label="客情">
          <el-input v-model="editForm.customerSituation" type="textarea" :rows="4" placeholder="请输入客情" />
        </el-form-item>
        <el-form-item label="意向">
          <el-select v-model="editForm.intention" placeholder="请选择意向" clearable>
            <el-option label="A类客户" value="A类客户" />
            <el-option label="B类客户" value="B类客户" />
            <el-option label="C类客户" value="C类客户" />
            <el-option label="D类客户" value="D类客户" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进方式">
          <el-select v-model="editForm.followType" placeholder="请选择跟进方式" clearable>
            <el-option label="电话" :value="0" />
            <el-option label="拜访" :value="1" />
            <el-option label="其他" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进时间">
          <el-date-picker
            v-model="editForm.followTime"
            type="datetime"
            placeholder="选择跟进时间"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="下次跟进时间">
          <el-date-picker
            v-model="editForm.nextFollowTime"
            type="date"
            placeholder="选择下次跟进时间"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitEditForm">确 定</el-button>
          <el-button @click="editOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Follow">
import { listLatestFollow, listCustomerFollow, getFollow, addFollow, updateFollow, delFollow, exportFollow, getFollowTrend } from '@/api/system/follow'
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { getEcharts } from '@/utils/lazy-loaders'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getToken } from '@/utils/auth'
import { parseFuzzyDate, extractFirstDate } from '@/utils/fuzzyDateParser'

// 图表相关
const newCustomerChartRef = ref(null)
const maintenanceRateChartRef = ref(null)
const intentionPieChartRef = ref(null)
const conversionRateChartRef = ref(null)
let newCustomerChart = null
let maintenanceRateChart = null
let intentionPieChart = null
let conversionRateChart = null
let echarts = null

async function ensureEcharts() {
  if (!echarts) {
    echarts = await getEcharts()
  }
}

// 跟进方式映射
/** 0 电话 1 拜访 2 其他 */
const followTypeMap = { 0: '电话', 1: '拜访', 2: '其他' }

// 遮罩层
const loading = ref(true)
// 总条数
const total = ref(0)
// 跟进记录列表数据
const followList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)

// 详情弹窗
const detailOpen = ref(false)
const detailTitle = ref('')
const detailLoading = ref(false)
const detailList = ref([])
const currentDetailCustomerId = ref(null)

// 编辑跟进记录弹窗
const editOpen = ref(false)
const editForm = ref({})

// 附件上传
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + '/system/follow/upload')
const uploadHeaders = ref({ Authorization: 'Bearer ' + getToken() })
const fileList = ref([])

// 从列表行「新增」时锁定客户，避免改错客户
const customerFieldLocked = ref(false)

// 查询参数
const dateRange = ref([])
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  'params[customerName]': undefined,
  followType: undefined
})

// 表单参数
const form = ref({})
// 表单校验
const rules = {
  customerName: [{ required: true, message: '客户名称不能为空', trigger: 'blur' }],
  followType: [{ required: true, message: '跟进方式不能为空', trigger: 'change' }],
  followContent: [{ required: true, message: '跟进内容不能为空', trigger: 'blur' }]
}

/** 查询跟进记录列表 */
function getList() {
  loading.value = true
  const params = { ...queryParams }
  if (dateRange.value && dateRange.value.length === 2) {
    params['params[beginFollowTime]'] = dateRange.value[0]
    params['params[endFollowTime]'] = dateRange.value[1]
  }
  listLatestFollow(params).then(response => {
    followList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams['params[customerName]'] = undefined
  queryParams.followType = undefined
  dateRange.value = []
  handleQuery()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  customerFieldLocked.value = false
  form.value = {
    id: undefined,
    customerId: undefined,
    customerName: undefined,
    followType: 0,
    followContent: undefined,
    nextFollowTime: undefined,
    attachmentUrl: undefined,
    remark: undefined
  }
  fileList.value = []
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加跟进记录'
}

/** 已有客户：新增一条跟进（列表仍由 latestList 展示该客户最新一条） */
function handleAddFollowForCustomer(row) {
  reset()
  customerFieldLocked.value = true
  form.value.customerId = row.customerId
  form.value.customerName = row.customerName
  open.value = true
  title.value = '新增跟进记录'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id
  getFollow(id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改跟进记录'
  })
}

/** 提交按钮 */
function submitForm() {
  // 自动从跟进内容中提取下次跟进时间
  if (!form.value.nextFollowTime) {
    const content = form.value.followContent || ''
    const extractedDate = extractFirstDate(content)
    if (extractedDate) {
      form.value.nextFollowTime = extractedDate + ' 09:00:00'
    }
  }

  if (form.value.id) {
    updateFollow(form.value).then(() => {
      ElMessage.success('修改成功')
      open.value = false
      reset()
      getList()
    })
  } else {
    addFollow(form.value).then(() => {
      ElMessage.success('新增成功')
      const cid = form.value.customerId
      open.value = false
      reset()
      getList()
      if (detailOpen.value && currentDetailCustomerId.value === cid && cid != null) {
        listCustomerFollow(cid).then(res => {
          detailList.value = res.rows || []
        })
      }
    })
  }
}

/** 删除按钮操作 */
function handleDelete(row) {
  ElMessageBox.confirm('是否确认删除该跟进记录?', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return delFollow(row.id)
  }).then(() => {
    getList()
    ElMessage.success('删除成功')
  })
}

/** 导出按钮操作 */
function handleExport() {
  exportFollow(queryParams)
}

/** 查看客户跟进详情 */
function handleViewDetail(row) {
  detailTitle.value = row.customerName + ' - 跟进记录'
  currentDetailCustomerId.value = row.customerId
  detailOpen.value = true
  detailLoading.value = true
  listCustomerFollow(row.customerId).then(response => {
    detailList.value = response.rows
    detailLoading.value = false
  })
}

/** 加载趋势图数据 */
function loadTrendData() {
  getFollowTrend(30).then(response => {
    const data = response.data
    initNewCustomerChart(data.dailyNewCustomer || [])
    initMaintenanceRateChart(data.dailyMaintenanceRate || [])
    initIntentionPieChart(data.intentionDistribution || [])
    initConversionRateChart(data.monthlyConversionRate || [])
  })
}

/** 初始化每日新增客户量图表 */
async function initNewCustomerChart(data) {
  await ensureEcharts()
  if (!newCustomerChartRef.value) return
  if (!newCustomerChart) {
    newCustomerChart = echarts.init(newCustomerChartRef.value)
  }
  const dates = data.map(item => item.date)
  const counts = data.map(item => Number(item.count || 0))
  newCustomerChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: dates, axisLabel: { rotate: 45, fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      name: '新增客户',
      type: 'bar',
      data: counts,
      itemStyle: { color: '#409EFF', borderRadius: [4, 4, 0, 0] },
      barMaxWidth: 30
    }]
  })
}

/** 初始化客户维护更新率图表 */
async function initMaintenanceRateChart(data) {
  await ensureEcharts()
  if (!maintenanceRateChartRef.value) return
  if (!maintenanceRateChart) {
    maintenanceRateChart = echarts.init(maintenanceRateChartRef.value)
  }
  const dates = data.map(item => item.date)
  const rates = data.map(item => {
    const total = Number(item.totalCount || 0)
    const maintained = Number(item.maintainedCount || 0)
    return total > 0 ? Number((maintained / total * 100).toFixed(1)) : 0
  })
  maintenanceRateChart.setOption({
    tooltip: { trigger: 'axis', formatter: '{b}<br/>{a}: {c}%' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: dates, axisLabel: { rotate: 45, fontSize: 11 } },
    yAxis: { type: 'value', axisLabel: { formatter: '{value}%' } },
    series: [{
      name: '维护更新率',
      type: 'line',
      data: rates,
      smooth: true,
      itemStyle: { color: '#67C23A' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(103,194,58,0.3)' },
        { offset: 1, color: 'rgba(103,194,58,0.05)' }
      ])}
    }]
  })
}

/** 初始化客户意向分布饼图 */
async function initIntentionPieChart(data) {
  await ensureEcharts()
  if (!intentionPieChartRef.value) return
  if (!intentionPieChart) {
    intentionPieChart = echarts.init(intentionPieChartRef.value)
  }
  const colorMap = {
    'A类客户': '#67C23A',
    'B类客户': '#409EFF',
    'C类客户': '#E6A23C',
    'D类客户': '#F56C6C',
    '未设置': '#909399'
  }
  const pieData = data.map(item => ({
    name: item.name,
    value: Number(item.value || 0),
    itemStyle: { color: colorMap[item.name] || undefined }
  }))
  intentionPieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, left: 'center' },
    series: [{
      type: 'pie',
      radius: ['40%', '65%'],
      center: ['50%', '45%'],
      avoidLabelOverlap: true,
      label: { formatter: '{b}\n{d}%' },
      data: pieData
    }]
  })
}

/** 初始化AB类客户转化率趋势图 */
async function initConversionRateChart(data) {
  await ensureEcharts()
  if (!conversionRateChartRef.value) return
  if (!conversionRateChart) {
    conversionRateChart = echarts.init(conversionRateChartRef.value)
  }
  const months = data.map(item => item.month)
  const rates = data.map(item => {
    const total = Number(item.totalCount || 0)
    const ab = Number(item.abCount || 0)
    return total > 0 ? Number((ab / total * 100).toFixed(1)) : 0
  })
  conversionRateChart.setOption({
    tooltip: { trigger: 'axis', formatter: '{b}<br/>转化率: {c}%' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: months, axisLabel: { rotate: 45, fontSize: 11 } },
    yAxis: { type: 'value', axisLabel: { formatter: '{value}%' } },
    series: [{
      name: '转化率',
      type: 'line',
      data: rates,
      smooth: true,
      itemStyle: { color: '#E6A23C' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(230,162,60,0.3)' },
        { offset: 1, color: 'rgba(230,162,60,0.05)' }
      ])}
    }]
  })
}

// 页面加载时执行
onMounted(() => {
  getList()
  loadTrendData()
})

/** 附件上传成功 */
function handleUploadSuccess(response) {
  if (response.code === 200) {
    const urls = form.value.attachmentUrl ? form.value.attachmentUrl.split(',') : []
    urls.push(response.msg)
    form.value.attachmentUrl = urls.join(',')
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

/** 附件移除 */
function handleUploadRemove(file) {
  if (file.response && file.response.msg) {
    const urls = form.value.attachmentUrl ? form.value.attachmentUrl.split(',') : []
    const idx = urls.indexOf(file.response.msg)
    if (idx > -1) {
      urls.splice(idx, 1)
      form.value.attachmentUrl = urls.join(',')
    }
  }
}

/** 附件超出限制 */
function handleExceed() {
  ElMessage.warning('最多上传3个附件')
}

/** 编辑跟进记录 */
function handleEditRecord(item) {
  editForm.value = {
    id: item.id,
    customerId: item.customerId,
    customerSituation: item.customerSituation,
    intention: item.intention,
    followType: item.followType,
    followTime: item.followTime,
    nextFollowTime: item.nextFollowTime
  }
  editOpen.value = true
}

/** 删除跟进记录 */
function handleDeleteRecord(item) {
  ElMessageBox.confirm('是否确认删除该跟进记录?', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return delFollow(item.id)
  }).then(() => {
    ElMessage.success('删除成功')
    // 刷新详情列表
    if (currentDetailCustomerId.value) {
      listCustomerFollow(currentDetailCustomerId.value).then(response => {
        detailList.value = response.rows
      })
    }
    // 刷新主列表
    getList()
  })
}

/** 提交编辑跟进记录 */
function submitEditForm() {
  // 自动从客情中提取下次跟进时间
  if (!editForm.value.nextFollowTime) {
    const content = editForm.value.customerSituation || ''
    const extractedDate = extractFirstDate(content)
    if (extractedDate) {
      editForm.value.nextFollowTime = extractedDate
    }
  }

  updateFollow(editForm.value).then(() => {
    ElMessage.success('修改成功')
    editOpen.value = false
    // 刷新详情列表
    if (currentDetailCustomerId.value) {
      listCustomerFollow(currentDetailCustomerId.value).then(response => {
        detailList.value = response.rows
      })
    }
    // 刷新主列表
    getList()
  })
}

/** 窗口大小变化时重绘图表 */
function handleResize() {
  newCustomerChart && newCustomerChart.resize()
  maintenanceRateChart && maintenanceRateChart.resize()
  intentionPieChart && intentionPieChart.resize()
  conversionRateChart && conversionRateChart.resize()
}
window.addEventListener('resize', handleResize)

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  newCustomerChart && newCustomerChart.dispose()
  maintenanceRateChart && maintenanceRateChart.dispose()
  intentionPieChart && intentionPieChart.dispose()
  conversionRateChart && conversionRateChart.dispose()
})
</script>

<style scoped>
.chart-row {
  margin-bottom: 16px;
}
.chart-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.detail-content {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
}
.detail-meta {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

@media (max-width: 768px) {
  .chart-title { font-size: 14px; }
  .detail-content { font-size: 13px; }
}
</style>
