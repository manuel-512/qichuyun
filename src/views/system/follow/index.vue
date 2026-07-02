<template>
  <div class="app-container follow-page">
    <section class="follow-hero">
      <div>
        <span class="follow-hero__eyebrow">客户跟进闭环</span>
        <h2>跟进记录运营台</h2>
        <p>沉淀拜访、电话、下次触达与 AI 分析，让每一次跟进都能被复盘和延续。</p>
      </div>
      <div class="follow-hero__stats">
        <div>
          <span>总记录</span>
          <strong>{{ total }}</strong>
        </div>
        <div>
          <span>当前列表</span>
          <strong>{{ followList.length }}</strong>
        </div>
        <div>
          <span>筛选时间</span>
          <strong>{{ dateRange && dateRange.length ? '已限定' : '全部' }}</strong>
        </div>
      </div>
    </section>
    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="客户名称" prop="customerId">
        <el-input v-model="queryParams['params[customerName]']" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="招商专员" prop="createBy">
        <el-select v-model="queryParams.createBy" placeholder="请选择招商专员" clearable style="width: 160px">
          <el-option v-for="item in createByList" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向" prop="intention">
        <el-select v-model="queryParams.intention" placeholder="请选择意向" clearable style="width: 130px">
          <el-option label="高" value="高" />
          <el-option label="一般" value="一般" />
          <el-option label="无" value="无" />
          <el-option label="非本案客户" value="非本案客户" />
        </el-select>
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
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['system:follow:export']">导出</el-button>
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
      <el-table-column label="归属人员" align="center" width="110">
        <template #default="scope">
          {{ scope.row.ownerName || scope.row.createByRealName || scope.row.createBy || scope.row.followerSnapshot || scope.row.followBy || '-' }}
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
      <el-form ref="formRef" v-loading="agentTodoLoading" :model="form" :rules="rules" label-width="120px">
        <el-alert
          v-if="agentTodoMode"
          class="agent-prefill-alert"
          type="success"
          show-icon
          :closable="false"
          title="已带入 Agent 跟进草稿，确认新增后该待办会自动完成。"
        />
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
          <el-input v-model="form.followContent" type="textarea" :rows="agentTodoMode ? 8 : 4" placeholder="请输入跟进内容" />
        </el-form-item>
        <el-form-item label="跟进时间" prop="followTime">
          <el-date-picker
            v-model="form.followTime"
            type="datetime"
            placeholder="选择跟进时间"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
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
            <el-card shadow="hover" class="follow-detail-card">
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
              <div v-if="detailAiLoading && !getFollowAnalysis(item.id)" class="follow-ai-card follow-ai-card--loading">
                <div class="follow-ai-title">
                  <span class="follow-ai-dot"></span>
                  AI跟进分析
                </div>
                <div class="follow-ai-loading">
                  <el-icon class="is-loading"><Loading /></el-icon>
                  <span>AI分析加载中...</span>
                </div>
              </div>
              <div v-else-if="getFollowAnalysis(item.id)" class="follow-ai-card">
                <div class="follow-ai-title">
                  <span class="follow-ai-dot"></span>
                  AI跟进分析
                </div>
                <div class="follow-ai-metrics">
                  <div class="follow-ai-metric">
                    <span class="follow-ai-label">意向评分</span>
                    <strong>{{ getFollowAnalysis(item.id).score ?? '-' }}</strong>
                    <span v-if="getFollowAnalysis(item.id).score != null">分</span>
                  </div>
                  <div class="follow-ai-metric" v-if="getFollowAnalysis(item.id).stage">
                    <span class="follow-ai-label">当前阶段</span>
                    <strong>{{ getFollowAnalysis(item.id).stage }}</strong>
                  </div>
                  <div class="follow-ai-metric" v-if="getFollowAnalysis(item.id).emotion">
                    <span class="follow-ai-label">客户情绪</span>
                    <strong>{{ getFollowAnalysis(item.id).emotion }}</strong>
                  </div>
                </div>
                <el-progress
                  v-if="getFollowAnalysis(item.id).score != null"
                  class="follow-ai-progress"
                  :percentage="normalizeScore(getFollowAnalysis(item.id).score)"
                  :show-text="false"
                />
                <div v-if="getFollowAnalysis(item.id).key_info?.length" class="follow-ai-section">
                  <div class="follow-ai-section-title">关键信息提取</div>
                  <div class="follow-ai-tags">
                    <el-tag v-for="(kv, ki) in getFollowAnalysis(item.id).key_info" :key="ki" size="small" effect="plain">
                      {{ kv.label }}：{{ kv.value }}
                    </el-tag>
                  </div>
                </div>
                <div v-if="getFollowAnalysis(item.id).next_action" class="follow-ai-section">
                  <div class="follow-ai-section-title">行动建议</div>
                  <div class="follow-ai-next">
                    <span>{{ getFollowAnalysis(item.id).next_action.action || '-' }}</span>
                    <span v-if="getFollowAnalysis(item.id).next_action.deadline">截止时间：{{ getFollowAnalysis(item.id).next_action.deadline }}</span>
                    <span v-if="getFollowAnalysis(item.id).next_action.priority">优先级：{{ getPriorityText(getFollowAnalysis(item.id).next_action.priority) }}</span>
                  </div>
                </div>
                <div v-if="getFollowAnalysis(item.id).suggestion" class="follow-ai-section">
                  <div class="follow-ai-section-title">AI建议</div>
                  <div class="follow-ai-suggestion">{{ getFollowAnalysis(item.id).suggestion }}</div>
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
import { listLatestFollow, listCustomerFollow, getFollow, addFollow, updateFollow, delFollow, getFollowTrend } from '@/api/system/follow'
import { getFollowAiList } from '@/api/system/customerAi'
import { ref, reactive, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getEcharts } from '@/utils/lazy-loaders'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getToken } from '@/utils/auth'
import { parseFuzzyDate, extractFirstDate } from '@/utils/fuzzyDateParser'
import { getSalesAgentFollowPrefill } from '@/api/system/salesAgent'
import { getCustomerStatistics } from '@/api/system/customer'
import { download } from '@/utils/request'

const route = useRoute()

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
const detailAiLoading = ref(false)
const detailFollowAiMap = ref({})

// 编辑跟进记录弹窗
const editOpen = ref(false)
const editForm = ref({})

// 附件上传
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + '/system/follow/upload')
const uploadHeaders = ref({ Authorization: 'Bearer ' + getToken() })
const fileList = ref([])

// 从列表行「新增」时锁定客户，避免改错客户
const customerFieldLocked = ref(false)
const agentTodoMode = ref(false)
const agentTodoLoading = ref(false)
const handledAgentTodoKey = ref('')
const createByList = ref([])

// 查询参数
const dateRange = ref([])
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  'params[customerName]': undefined,
  createBy: undefined,
  intention: undefined,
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
  queryParams.createBy = undefined
  queryParams.intention = undefined
  queryParams.followType = undefined
  dateRange.value = []
  handleQuery()
}

function loadSalesAgentOptions() {
  getCustomerStatistics().then(response => {
    createByList.value = ((response.data || {}).salesAgentOptions || []).map(item => ({
      value: item.value,
      label: item.label || item.value
    }))
  }).catch(() => {
    createByList.value = []
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  customerFieldLocked.value = false
  agentTodoMode.value = false
  agentTodoLoading.value = false
  form.value = {
    id: undefined,
    customerId: undefined,
    customerName: undefined,
    followType: 0,
    followContent: undefined,
    followTime: formatDateTime(new Date()),
    nextFollowTime: undefined,
    attachmentUrl: undefined,
    agentTodoId: undefined,
    agentActionLogId: undefined,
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

function openAgentTodoFollowEditor(query = route.query) {
  if (query.openAgentTodo !== '1' || !query.customerId) {
    return
  }
  const customerId = Number(query.customerId)
  if (!customerId) {
    return
  }
  const todoId = toNumberOrUndefined(query.todoId)
  const key = `${customerId}-${todoId || ''}-${query.customerName || ''}`
  if (handledAgentTodoKey.value === key && open.value) {
    return
  }
  handledAgentTodoKey.value = key

  reset()
  agentTodoMode.value = true
  agentTodoLoading.value = true
  customerFieldLocked.value = true
  title.value = '完成 Agent 跟进待办'
  form.value.customerId = customerId
  form.value.customerName = normalizeQueryText(query.customerName) || `客户${customerId}`
  form.value.agentTodoId = todoId
  form.value.followType = 0
  form.value.followTime = formatDateTime(new Date())
  open.value = true

  getSalesAgentFollowPrefill({ customerId, todoId }).then(response => {
    const data = response.data || {}
    if (data.success === false) {
      ElMessage.warning(data.errorMessage || '未能读取Agent草稿，请手动补充跟进内容')
      return
    }
    form.value.customerName = data.customerName || form.value.customerName
    form.value.agentTodoId = data.todoId || form.value.agentTodoId
    form.value.agentActionLogId = data.actionLogId
    form.value.followType = data.followType ?? form.value.followType
    form.value.followContent = buildAgentPrefillContent(data.followContent || data.todoContent || '')
    if (!form.value.nextFollowTime) {
      const extractedDate = extractFirstDate(form.value.followContent || '')
      if (extractedDate) {
        form.value.nextFollowTime = extractedDate + ' 09:00:00'
      }
    }
  }).catch(() => {
    ElMessage.warning('未能读取Agent草稿，请手动补充跟进内容')
  }).finally(() => {
    agentTodoLoading.value = false
  })
}

function buildAgentPrefillContent(value) {
  const text = String(value || '').trim()
  if (!text) {
    return ''
  }
  return text
}

function normalizeQueryText(value) {
  if (Array.isArray(value)) {
    return String(value[0] || '').trim()
  }
  return String(value || '').trim()
}

function toNumberOrUndefined(value) {
  const text = normalizeQueryText(value)
  if (!text) return undefined
  const number = Number(text)
  return Number.isFinite(number) && number > 0 ? number : undefined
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
      const completedAgentTodo = agentTodoMode.value
      ElMessage.success(completedAgentTodo ? '跟进记录已新增，Agent待办已完成' : '新增成功')
      const cid = form.value.customerId
      open.value = false
      reset()
      getList()
      if (detailOpen.value && String(currentDetailCustomerId.value) === String(cid) && cid != null) {
        loadDetailFollows(cid)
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
  const { pageNum, pageSize, ...params } = queryParams
  if (dateRange.value && dateRange.value.length === 2) {
    params['params[beginFollowTime]'] = dateRange.value[0]
    params['params[endFollowTime]'] = dateRange.value[1]
  }
  download('system/follow/export', params, `跟进记录_${new Date().getTime()}.xlsx`)
}

/** 查看客户跟进详情 */
function handleViewDetail(row) {
  detailTitle.value = row.customerName + ' - 跟进记录'
  currentDetailCustomerId.value = row.customerId
  detailOpen.value = true
  loadDetailFollows(row.customerId)
}

function loadDetailFollows(customerId) {
  if (!customerId) return Promise.resolve()
  detailLoading.value = true
  detailFollowAiMap.value = {}
  return listCustomerFollow(customerId).then(followRes => {
    if (String(currentDetailCustomerId.value) !== String(customerId)) return
    detailList.value = followRes.rows || followRes.data || []
  }).catch(() => {
    if (String(currentDetailCustomerId.value) === String(customerId)) detailList.value = []
  }).finally(() => {
    if (String(currentDetailCustomerId.value) === String(customerId)) detailLoading.value = false
    loadDetailFollowAi(customerId)
  })
}

function loadDetailFollowAi(customerId) {
  if (!customerId) return Promise.resolve()
  detailAiLoading.value = true
  return getFollowAiList(customerId).then(aiRes => {
    if (String(currentDetailCustomerId.value) !== String(customerId)) return
    const map = {}
    ;(aiRes.data || []).forEach(item => {
      const key = item.followId ?? item.follow_id
      if (key !== undefined && key !== null) {
        map[key] = item
        map[String(key)] = item
      }
    })
    detailFollowAiMap.value = map
  }).catch(() => {
    if (String(currentDetailCustomerId.value) === String(customerId)) detailFollowAiMap.value = {}
  }).finally(() => {
    if (String(currentDetailCustomerId.value) === String(customerId)) detailAiLoading.value = false
  })
}

function parseJsonArray(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  if (typeof value === 'string') {
    try {
      const parsed = JSON.parse(value)
      return Array.isArray(parsed) ? parsed : []
    } catch (error) {
      return []
    }
  }
  return []
}

function parseJsonObject(value) {
  if (!value) return null
  if (typeof value === 'object') return value
  if (typeof value === 'string') {
    try {
      const parsed = JSON.parse(value)
      return parsed && typeof parsed === 'object' ? parsed : null
    } catch (error) {
      return null
    }
  }
  return null
}

function getFollowAnalysis(followId) {
  const raw = detailFollowAiMap.value[followId] || detailFollowAiMap.value[String(followId)]
  if (!raw) return null
  return {
    ...raw,
    key_info: parseJsonArray(raw.key_info ?? raw.keyInfo),
    next_action: parseJsonObject(raw.next_action ?? raw.nextAction)
  }
}

function normalizeScore(score) {
  const value = Number(score)
  if (Number.isNaN(value)) return 0
  return Math.max(0, Math.min(100, Math.round(value)))
}

function getPriorityText(priority) {
  if (priority === 'high') return '高'
  if (priority === 'medium') return '中'
  if (priority === 'low') return '低'
  return priority || '-'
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
  loadSalesAgentOptions()
  loadTrendData()
  openAgentTodoFollowEditor()
})

watch(() => route.query, value => {
  openAgentTodoFollowEditor(value)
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
      loadDetailFollows(currentDetailCustomerId.value)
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
      loadDetailFollows(currentDetailCustomerId.value)
    }
    // 刷新主列表
    getList()
  })
}

function formatDateTime(date) {
  const d = date instanceof Date ? date : new Date(date)
  if (Number.isNaN(d.getTime())) {
    return ''
  }
  const pad = value => String(value).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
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
.follow-detail-card {
  border-radius: 10px;
}
.follow-ai-card {
  margin-top: 14px;
  padding: 14px 16px;
  border: 1px solid #e8f0ff;
  border-radius: 8px;
  background: linear-gradient(180deg, #f8fbff 0%, #ffffff 100%);
}
.follow-ai-card--loading {
  color: #909399;
}
.follow-ai-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.follow-ai-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #409eff;
  box-shadow: 0 0 0 4px rgba(64, 158, 255, 0.12);
}
.follow-ai-loading {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 12px;
  font-size: 13px;
}
.follow-ai-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 12px;
}
.follow-ai-metric {
  min-width: 0;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #edf2f7;
  color: #606266;
}
.follow-ai-metric strong {
  margin: 0 4px;
  color: #303133;
  font-size: 16px;
}
.follow-ai-label {
  display: block;
  margin-bottom: 4px;
  color: #909399;
  font-size: 12px;
}
.follow-ai-progress {
  margin-top: 12px;
}
.follow-ai-section {
  margin-top: 12px;
}
.follow-ai-section-title {
  margin-bottom: 8px;
  color: #606266;
  font-size: 13px;
  font-weight: 600;
}
.follow-ai-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.follow-ai-next {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}
.follow-ai-suggestion {
  color: #303133;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}
.agent-prefill-alert {
  margin-bottom: 16px;
}

.follow-page {
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 84px);
  background:
    radial-gradient(circle at 12% 0%, rgba(118, 86, 232, 0.08), transparent 30%),
    linear-gradient(180deg, #f7f6fb 0%, #f5f5f8 100%);
  color: #2f2a3b;
}

.follow-hero {
  order: 1;
}

.follow-hero {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 16px;
  padding: 22px 24px;
  overflow: hidden;
  border: 1px solid #e8e5f1;
  border-radius: 18px;
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 58%, #f3efff 100%);
  box-shadow: 0 12px 32px rgba(49, 39, 83, 0.06);
}

.follow-hero__eyebrow {
  display: inline-flex;
  margin-bottom: 8px;
  color: #7656e8;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.follow-hero h2 {
  margin: 0;
  color: #262033;
  font-size: 24px;
  line-height: 1.35;
}

.follow-hero p {
  max-width: 560px;
  margin: 8px 0 0;
  color: #746d80;
  font-size: 14px;
  line-height: 1.8;
}

.follow-hero__stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(96px, 1fr));
  gap: 10px;
  min-width: 360px;
}

.follow-hero__stats div {
  padding: 14px;
  border: 1px solid rgba(118, 86, 232, 0.12);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.74);
}

.follow-hero__stats span {
  display: block;
  color: #82788e;
  font-size: 12px;
}

.follow-hero__stats strong {
  display: block;
  margin-top: 8px;
  color: #2f2451;
  font-size: 22px;
  line-height: 1.2;
}

.follow-page > .el-form,
.follow-page .chart-row :deep(.el-card),
.follow-page > .el-table {
  border: 1px solid #e8e5f1;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(49, 39, 83, 0.045);
}

.follow-page > .el-form {
  order: 2;
  padding: 16px 16px 0;
  margin-bottom: 14px;
}

.follow-page .mb8 {
  order: 3;
  padding: 12px 14px;
  margin-bottom: 14px;
  border: 1px solid #ece8f5;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.72);
}

.follow-page .chart-row {
  order: 6;
  margin-top: 2px;
}

.follow-page .chart-row :deep(.el-card__header) {
  border-bottom-color: #efedf4;
}

.follow-page > .el-table {
  order: 4;
  overflow: hidden;
}

.follow-page > :deep(.pagination-container) {
  order: 5;
  margin: 12px 0 18px;
}

@media (max-width: 768px) {
  .follow-hero {
    flex-direction: column;
  }

  .follow-hero__stats {
    min-width: 0;
    grid-template-columns: 1fr;
  }

  .chart-title { font-size: 14px; }
  .detail-content { font-size: 13px; }
  .follow-ai-metrics { grid-template-columns: 1fr; }
}
</style>
