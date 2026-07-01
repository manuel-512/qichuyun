<template>
  <div class="park-entry-page">
    <section class="entry-toolbar">
      <div>
        <h2>成交档案</h2>
        <p>一个入口管理成交客户资料、合同、开户、电力和办结</p>
      </div>
      <div class="toolbar-actions">
        <el-input
          v-model="queryParams.searchKeyword"
          clearable
          placeholder="搜索企业、电话、单号"
          class="search-input"
          :prefix-icon="Search"
          @keyup.enter="handleQuery"
        />
        <el-select v-model="queryParams.status" clearable placeholder="状态" class="status-select">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button :icon="Refresh" @click="handleQuery">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate" v-hasPermi="['system:parkEntry:add']">新建成交单</el-button>
      </div>
    </section>

    <section class="metric-strip">
      <div v-for="item in metrics" :key="item.label" class="metric-item">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <main class="entry-layout">
      <section class="entry-list" v-loading="loading">
        <div class="list-head">
          <div>
            <h3>流程队列</h3>
            <span>按成交单跟进当前办理状态</span>
          </div>
          <strong>{{ total }}</strong>
        </div>

        <div class="order-card-list">
          <button
            v-for="row in orderList"
            :key="row.id"
            type="button"
            class="order-card"
            :class="{ active: detail?.id === row.id }"
            @click="selectOrder(row)"
          >
            <span class="order-card__bar" :class="`status-${row.status || 'draft'}`"></span>
            <div class="order-card__top">
              <div class="order-card__title">
                <strong>{{ row.companyName }}</strong>
                <span>{{ row.orderNo }}</span>
              </div>
              <el-tag :type="statusTag(row.status)" effect="plain" round>{{ statusLabel(row.status) }}</el-tag>
            </div>
            <div class="order-card__meta">
              <span>{{ row.parkName || '未选园区' }}</span>
              <span>招商 {{ row.salesSpecialistName || '未分配' }}</span>
              <span>{{ roomSummary(row) }}</span>
              <span>{{ formatMoney(row.totalHousePayment) }}</span>
              <span>{{ stepLabel(row.currentStep) }}</span>
            </div>
            <div class="order-card__foot">
              <span>截止 {{ row.deadlineTime || '未设置' }}</span>
              <el-tag v-if="row.overdueDays > 0" type="danger" size="small">超期{{ row.overdueDays }}天</el-tag>
              <el-tag v-else type="success" size="small" effect="plain">正常</el-tag>
            </div>
          </button>
          <el-empty v-if="!loading && !orderList.length" description="暂无成交单" :image-size="90" />
        </div>

        <pagination
          v-show="total > 0"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          :total="total"
          layout="total, prev, pager, next"
          :pager-count="5"
          @pagination="getList"
        />
      </section>

      <section class="entry-workbench" v-loading="detailLoading">
        <template v-if="detail">
          <div class="detail-header">
            <div>
              <h3>{{ detail.companyName }}</h3>
              <p>{{ detail.parkName || '未选择园区' }} · 招商专员 {{ detail.salesSpecialistName || '未分配' }} · {{ roomSummary(detail) }} · 总房款 {{ formatMoney(detail.totalHousePayment) }}</p>
            </div>
            <div class="detail-actions">
              <el-tag :type="statusTag(detail.status)" size="large">{{ statusLabel(detail.status) }}</el-tag>
              <el-button :icon="Edit" :disabled="!canEditCurrentOrder" @click="openEdit" v-hasPermi="['system:parkEntry:edit']">编辑基础信息</el-button>
              <el-button type="danger" plain :icon="Delete" @click="deleteCurrentOrder" v-hasPermi="['system:parkEntry:remove']">删除客户</el-button>
            </div>
          </div>

          <el-alert
            v-if="detail.overdueDays > 0"
            class="risk-alert"
            type="error"
            show-icon
            :title="`当前流程已超期 ${detail.overdueDays} 天，请优先处理 ${stepLabel(detail.currentStep)} 节点。`"
          />

          <el-steps :active="activeStepIndex" finish-status="success" process-status="process" class="entry-steps">
            <el-step
              v-for="step in detail.steps"
              :key="step.stepCode"
              :title="step.stepName"
              :description="isStepLocked(step) ? '待前置完成' : ''"
              :status="stepStatusForSteps(step)"
              :class="{ 'is-step-locked': isStepLocked(step) }"
              @click="handleStepClick(step)"
            />
          </el-steps>

          <div class="workbench-grid">
            <section class="step-panel">
              <header>
                <div>
                  <h4>{{ activeStep?.stepName || '节点详情' }}</h4>
                  <span>{{ activeStep?.deadlineTime ? '截止 ' + activeStep.deadlineTime : '暂无截止时间' }}</span>
                  <span v-if="activeStepParticipantText">{{ activeStepParticipantText }}</span>
                </div>
                <el-tag :type="stepStatusTag(activeStep?.status)">{{ stepStatusLabel(activeStep?.status) }}</el-tag>
              </header>

              <el-alert
                v-if="activeStepOperationNotice"
                class="operation-notice"
                :title="activeStepOperationNotice.title"
                :description="activeStepOperationNotice.description"
                type="warning"
                show-icon
                :closable="false"
              />

              <el-form v-if="activeStep" label-width="112px">
                <div class="required-field-panel" v-if="requiredFieldItems.length">
                  <div class="required-field-title">关键字段</div>
                  <el-row :gutter="12">
                    <el-col v-for="item in requiredFieldItems" :key="item.prop" :span="item.span || 12">
                      <el-form-item :label="item.label" :required="item.required">
                        <el-date-picker
                          v-if="item.type === 'date'"
                          v-model="detail[item.prop]"
                          value-format="YYYY-MM-DD"
                          type="date"
                          :placeholder="`选择${item.label}`"
                          :disabled="!canEditActiveStep"
                          style="width: 100%"
                          @change="scheduleAutoSaveStep"
                        />
                        <el-select
                          v-else-if="item.type === 'select'"
                          v-model="detail[item.prop]"
                          :placeholder="`请选择${item.label}`"
                          :disabled="!canEditActiveStep || item.readonly"
                          style="width: 100%"
                          @change="scheduleAutoSaveStep"
                        >
                          <el-option v-for="option in item.options || []" :key="option" :label="option" :value="option" />
                        </el-select>
                        <el-input-number
                          v-else-if="item.type === 'number' && !item.displayFormatter"
                          v-model="detail[item.prop]"
                          :min="0"
                          :precision="item.precision ?? 2"
                          controls-position="right"
                          :disabled="!canEditActiveStep || item.readonly"
                          style="width: 100%"
                          @change="scheduleAutoSaveStep"
                        />
                        <el-input
                          v-else-if="item.displayFormatter"
                          :model-value="item.displayFormatter(detail[item.prop])"
                          :placeholder="`请输入${item.label}`"
                          disabled
                        />
                        <el-input
                          v-else-if="item.type === 'textarea'"
                          v-model="detail[item.prop]"
                          type="textarea"
                          :rows="item.rows || 3"
                          :placeholder="item.placeholder || `请输入${item.label}`"
                          :disabled="!canEditActiveStep || item.readonly"
                          @input="scheduleAutoSaveStep"
                          @change="scheduleAutoSaveStep"
                        />
                        <el-input
                          v-else
                          v-model="detail[item.prop]"
                          :placeholder="`请输入${item.label}`"
                          :disabled="!canEditActiveStep || item.readonly"
                          @input="scheduleAutoSaveStep"
                          @change="scheduleAutoSaveStep"
                        />
                      </el-form-item>
                    </el-col>
                  </el-row>
                </div>
                <div class="required-field-panel approval-panel" v-if="activeStep.stepCode === 'registration'">
                  <div class="required-field-title">工商注册前置确认</div>
                  <el-checkbox v-model="registrationApprovalChecked" :disabled="!canEditActiveStep" @change="scheduleAutoSaveStep">
                    开发区已审核同意并签字
                  </el-checkbox>
                  <p>未确认前不能完成工商注册流程。</p>
                </div>
                <div class="required-field-panel bank-account-panel" v-if="activeStep.stepCode === 'bank_account'">
                  <div class="required-field-title">银行开户小流程</div>
                  <el-steps :active="bankAccountStageIndex" finish-status="success" process-status="process" simple class="bank-sub-steps">
                    <el-step title="基本户" />
                    <el-step title="一般户" />
                  </el-steps>
                  <div class="bank-sub-actions">
                    <span>{{ bankAccountStageHint }}</span>
                    <el-button
                      v-if="bankAccountStage === 'basic'"
                      type="primary"
                      plain
                      size="small"
                      :disabled="!canEnterGeneralAccount"
                      @click="enterGeneralAccount"
                    >
                      进入一般户
                    </el-button>
                  </div>
                </div>
              </el-form>

              <div class="step-actions" v-if="activeStep">
                <el-button :icon="DocumentChecked" :disabled="!canEditActiveStep" @click="saveStep" v-hasPermi="['system:parkEntry:step']">保存节点</el-button>
                <el-button type="warning" plain :icon="Back" :disabled="!canRejectActiveStep" @click="rejectStep" v-hasPermi="['system:parkEntry:step']">退回补资料</el-button>
                <el-tooltip :content="completeDisabledReason" :disabled="canCompleteActiveStep">
                  <span>
                    <el-button type="primary" :icon="Right" :disabled="!canCompleteActiveStep" @click="completeStep" v-hasPermi="['system:parkEntry:step']">{{ completeButtonLabel }}</el-button>
                  </span>
                </el-tooltip>
              </div>
            </section>

            <section class="risk-panel">
              <h4>流程提醒</h4>
              <div class="risk-item danger" v-if="missingRequiredMaterials.length">
                <strong>缺材料</strong>
                <span>{{ missingRequiredMaterials.length }} 份必传材料未上传</span>
              </div>
              <div class="risk-item danger" v-if="missingRequiredFields.length">
                <strong>缺字段</strong>
                <span>{{ missingRequiredFields.join('、') }}</span>
              </div>
              <div class="risk-item warning" v-if="activeStep?.deadlineTime">
                <strong>节点时限</strong>
                <span>{{ activeStep.deadlineTime }}</span>
              </div>
              <div class="risk-item warning" v-if="detail.processDeadlineTime">
                <strong>总时限</strong>
                <span>{{ detail.processDeadlineTime }}</span>
              </div>
              <div class="risk-item normal" v-if="canCompleteActiveStep && !detail.overdueDays">
                <strong>当前正常</strong>
                <span>暂无缺件或超期风险</span>
              </div>
            </section>
          </div>

          <section class="material-section" v-if="activeMaterials.length">
            <header>
              <h4>{{ activeStep?.stepName || '' }}材料清单</h4>
              <span>上传后自动记录时间并完成材料提交。</span>
            </header>
            <el-table :data="activeMaterials" border>
              <el-table-column label="上传时间" width="160">
                <template #default="{ row }">
                  <span>{{ formatUploadTime(effectiveMaterial(row).uploadTime) }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="materialName" label="材料名称" min-width="180" show-overflow-tooltip />
              <el-table-column label="要求" width="80" align="center">
                <template #default="{ row }">
                  <el-tag v-if="isMaterialRequired(row)" type="danger" effect="plain">必传</el-tag>
                  <el-tag v-else-if="row.materialName === '基本户开户许可证'" type="warning" effect="plain">一般户</el-tag>
                  <el-tag v-else effect="plain">选传</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="文件" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">
                  <el-link v-if="effectiveMaterial(row).filePath" type="primary" @click="previewMaterial(row)">
                    {{ effectiveMaterial(row).fileName || effectiveMaterial(row).filePath }}
                  </el-link>
                  <span v-else class="muted-text">未上传</span>
                  <el-tag v-if="isMaterialReused(row)" class="reuse-tag" type="success" effect="plain">沿用</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <el-upload
                    class="inline-upload"
                    :action="uploadUrl"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :disabled="!canUploadMaterial(row)"
                    :before-upload="() => beforeMaterialUpload(row)"
                    :on-success="(res, file) => handleUploadSuccess(res, file, row)"
                    :on-error="handleUploadError"
                  >
                    <el-button size="small" :icon="Upload" :disabled="!canUploadMaterial(row)" v-hasPermi="['system:parkEntry:step']">上传</el-button>
                  </el-upload>
                  <el-button size="small" type="primary" plain :icon="Download" :disabled="!effectiveMaterial(row).filePath" @click="downloadMaterial(row)">下载</el-button>
                </template>
              </el-table-column>
            </el-table>
          </section>
        </template>

        <el-empty v-else description="请选择或新建一条成交单" />
      </section>
    </main>

    <material-preview
      v-model="previewVisible"
      :file-url="previewFile.url"
      :file-name="previewFile.name"
    />

    <el-dialog v-model="formVisible" :title="form.id ? '编辑成交单' : '新建成交单'" width="860px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="112px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="企业名称" prop="companyName">
              <el-input v-model="form.companyName" placeholder="请输入企业名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input v-model="form.contactPhone" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="法人姓名" prop="legalPerson">
              <el-input v-model="form.legalPerson" placeholder="请输入法人姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="下定日期" prop="depositDate">
              <el-date-picker v-model="form.depositDate" value-format="YYYY-MM-DD" type="date" placeholder="选择下定日期" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="园区" prop="parkName">
              <el-select v-model="form.parkName" placeholder="请选择园区" style="width: 100%">
                <el-option v-for="item in parkOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="厂房/房源号" prop="factoryRoomNo">
              <el-input v-model="form.factoryRoomNo" placeholder="请输入厂房/房源号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="宿舍/房源号" prop="dormitoryRoomNo">
              <el-input v-model="form.dormitoryRoomNo" placeholder="请输入宿舍/房源号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="面积" prop="area">
              <el-input-number v-model="form.area" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总房款" prop="totalHousePayment">
              <el-input-number v-model="form.totalHousePayment" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="首付款金额" prop="firstPaymentAmount">
              <el-input-number v-model="form.firstPaymentAmount" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="首付款比例" prop="firstPaymentRatio">
              <el-input :model-value="formatPercentage(form.firstPaymentRatio)" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="贷款金额" prop="loanAmount">
              <el-input-number v-model="form.loanAmount" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年利率" prop="annualInterestRate">
              <el-input-number v-model="form.annualInterestRate" :min="0" :precision="4" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="银行" prop="bankName">
              <el-input v-model="form.bankName" placeholder="请输入银行" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="补充说明" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup name="ParkEntry">
import { computed, getCurrentInstance, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Back, Delete, DocumentChecked, Download, Edit, Plus, Refresh, Right, Search, Upload } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import { getToken } from '@/utils/auth'
import useUserStore from '@/store/modules/user'
import MaterialPreview from './components/MaterialPreview.vue'
import {
  addParkEntry,
  completeParkEntryStep,
  delParkEntry,
  getParkEntry,
  getParkEntryStatistics,
  listParkEntry,
  rejectParkEntryStep,
  saveParkEntryMaterial,
  saveParkEntryStep,
  updateParkEntry
} from '@/api/park/entry'

const baseUrl = import.meta.env.VITE_APP_BASE_API
const uploadUrl = `${baseUrl}/common/upload`
const uploadHeaders = { Authorization: 'Bearer ' + getToken() }
const userStore = useUserStore()
const route = useRoute()
const { proxy } = getCurrentInstance()
const SALES_DEPT_ID = 102
const FINANCE_DEPT_ID = 103
const AUTO_SAVE_DELAY = 600
const salesStepCodes = ['intention', 'access', 'contract']
const financeStepCodes = ['registration', 'bank_account', 'bank_limit', 'bank_loan', 'power']

const loading = ref(false)
const detailLoading = ref(false)
const submitLoading = ref(false)
const orderList = ref([])
const total = ref(0)
const statistics = ref({})
const detail = ref(null)
const activeStepCode = ref('')
const formVisible = ref(false)
const formRef = ref()
const previewVisible = ref(false)
const previewFile = reactive({
  url: '',
  name: ''
})
let autoSaveTimer = null
let autoSavePromise = Promise.resolve()
let lastAutoSaveErrorAt = 0
let autoSaveDirty = false

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  searchKeyword: '',
  status: ''
})

const form = reactive({
  id: null,
  companyName: '',
  contactPhone: '',
  legalPerson: '',
  depositDate: '',
  parkName: '',
  factoryRoomNo: '',
  dormitoryRoomNo: '',
  area: null,
  totalHousePayment: null,
  firstPaymentAmount: null,
  firstPaymentRatio: null,
  loanAmount: null,
  loanDisbursementAmount: null,
  annualInterestRate: null,
  bankName: '',
  remark: ''
})

const parkOptions = ['龙泉1', '龙泉2', '松阳']

const requiredMessage = label => [{ required: true, message: `${label}不能为空`, trigger: ['blur', 'change'] }]

const rules = {
  companyName: requiredMessage('企业名称'),
  contactPhone: requiredMessage('联系电话'),
  legalPerson: requiredMessage('法人姓名'),
  depositDate: requiredMessage('下定日期'),
  parkName: requiredMessage('园区'),
  factoryRoomNo: requiredMessage('厂房/房源号'),
  dormitoryRoomNo: requiredMessage('宿舍/房源号'),
  area: requiredMessage('面积'),
  totalHousePayment: requiredMessage('总房款'),
  firstPaymentAmount: requiredMessage('首付款金额'),
  firstPaymentRatio: requiredMessage('首付款比例'),
  loanAmount: requiredMessage('贷款金额'),
  annualInterestRate: requiredMessage('年利率'),
  bankName: requiredMessage('银行')
}

const stepOptions = [
  { value: 'intention', label: '意向金缴纳' },
  { value: 'access', label: '准入材料' },
  { value: 'registration', label: '工商注册' },
  { value: 'contract', label: '签约' },
  { value: 'bank_account', label: '银行开户' },
  { value: 'bank_limit', label: '银行提额' },
  { value: 'bank_loan', label: '银行放款' },
  { value: 'power', label: '电力开户' }
]

const statusOptions = [
  { value: 'processing', label: '办理中' },
  { value: 'waiting_material', label: '待补资料' },
  { value: 'overdue', label: '已超期' },
  { value: 'completed', label: '已办结' },
  { value: 'terminated', label: '已终止' }
]

const isAdminUser = computed(() => Array.isArray(userStore.roles) && userStore.roles.includes('admin'))
const isGeneralManager = computed(() => Array.isArray(userStore.roles) && userStore.roles.includes('general_manager'))
const isSalesDept = computed(() => Number(userStore.deptId) === SALES_DEPT_ID)
const isFinanceDept = computed(() => Number(userStore.deptId) === FINANCE_DEPT_ID)

const bankAccountMaterialBase = ['法人身份证', '公司章程（电子版）', '公司章程', '营业执照正副本原件', '公章', '印鉴', '委托书']
const bankAccountLicenseName = '基本户开户许可证'
const materialAliases = {
  法人身份证: '法人身份证',
  法人身份证复印件: '法人身份证',
  '公司章程（电子版）': '公司章程',
  公司章程: '公司章程',
  营业执照正副本原件: '营业执照',
  营业执照复印件: '营业执照',
  商品房买卖合同: '商品房买卖合同',
  购房买卖合同: '商品房买卖合同'
}

const metrics = computed(() => [
  { label: '全部成交单', value: statistics.value.totalCount || 0 },
  { label: '办理中', value: statistics.value.processingCount || 0 },
  { label: '待补资料', value: statistics.value.waitingMaterialCount || 0 },
  { label: '已超期', value: statistics.value.overdueCount || 0 },
  { label: '已办结', value: statistics.value.completedCount || 0 }
])

const activeStep = computed(() => {
  return detail.value?.steps?.find(item => item.stepCode === activeStepCode.value) || detail.value?.steps?.[0]
})

const currentStepName = computed(() => {
  return detail.value?.steps?.find(item => item.stepCode === detail.value?.currentStep)?.stepName || '当前节点'
})

const activeStepIndex = computed(() => {
  const index = detail.value?.steps?.findIndex(item => item.stepCode === activeStep.value?.stepCode)
  return index === undefined || index < 0 ? 0 : index
})

const currentStepIndex = computed(() => {
  const index = detail.value?.steps?.findIndex(item => item.stepCode === detail.value?.currentStep)
  return index === undefined || index < 0 ? 0 : index
})

const activeMaterials = computed(() => {
  return (detail.value?.materials || []).filter(item => item.stepCode === activeStep.value?.stepCode)
})

const reusableMaterials = computed(() => {
  return (detail.value?.materials || []).filter(item => item.filePath)
})

const requiredFieldItems = computed(() => {
  const stepCode = activeStep.value?.stepCode
  const map = {
    intention: [
      { prop: 'companyName', label: '企业名称', required: true },
      { prop: 'contactPhone', label: '联系电话', required: true },
      { prop: 'legalPerson', label: '法人姓名', required: true },
      { prop: 'depositDate', label: '意向金缴纳日期', type: 'date', required: true },
      { prop: 'parkName', label: '园区', type: 'select', options: parkOptions, required: true },
      { prop: 'factoryRoomNo', label: '厂房/房源号', required: true },
      { prop: 'dormitoryRoomNo', label: '宿舍/房源号', required: true },
      { prop: 'area', label: '面积', type: 'number', required: true },
      { prop: 'totalHousePayment', label: '总房款', type: 'number', required: true },
      { prop: 'firstPaymentAmount', label: '首付款金额', type: 'number', required: true },
      { prop: 'firstPaymentRatio', label: '首付款比例', type: 'number', displayFormatter: formatPercentage, readonly: true, required: true },
      { prop: 'loanAmount', label: '贷款金额', type: 'number', required: true },
      { prop: 'annualInterestRate', label: '年利率', type: 'number', precision: 4, required: true },
      { prop: 'bankName', label: '银行', required: true }
    ],
    access: [
      { prop: 'accessDate', label: '准入日期', type: 'date', required: true }
    ],
    registration: [
      { prop: 'legalPerson', label: '法人姓名', required: true }
    ],
    contract: [
      { prop: 'contractDate', label: '签约日期', type: 'date', required: true }
    ],
    bank_loan: [
      { prop: 'loanDate', label: '放款日期', type: 'date', required: true },
      { prop: 'loanDisbursementAmount', label: '放款金额', type: 'number', required: true }
    ],
    power: [
      { prop: 'powerLegalName', label: '法人姓名', required: true },
      { prop: 'powerLegalPhone', label: '法人联系电话', required: true },
      { prop: 'powerFinanceName', label: '财务姓名', required: true },
      { prop: 'powerFinancePhone', label: '财务联系电话', required: true },
      { prop: 'powerElectricName', label: '电气姓名', required: true },
      { prop: 'powerElectricPhone', label: '电气联系电话', required: true }
    ]
  }
  return map[stepCode] || []
})

const missingRequiredFields = computed(() => {
  const fields = requiredFieldItems.value
    .filter(item => item.required && !hasRequiredValue(detail.value?.[item.prop]))
    .map(item => item.label)
  if (activeStep.value?.stepCode === 'registration' && !registrationApprovalChecked.value) {
    fields.push('开发区已审核同意并签字')
  }
  if (activeStep.value?.stepCode === 'bank_account' && bankAccountStage.value !== 'general') {
    fields.push('一般户开户')
  }
  return fields
})

const missingRequiredMaterials = computed(() => {
  return activeMaterials.value.filter(item => isMaterialRequired(item) && !effectiveMaterial(item).filePath)
})

const isActiveStepCompleted = computed(() => activeStep.value?.status === 'completed')

const isActiveStepCurrent = computed(() => activeStep.value?.stepCode === detail.value?.currentStep && detail.value?.status !== 'completed')

const isOwnSalesOrder = computed(() => Number(detail.value?.salesSpecialistId) === Number(userStore.id))

const canOperateActiveStep = computed(() => canOperateStep(activeStep.value?.stepCode))

const canEditActiveStep = computed(() => isActiveStepCurrent.value && !isActiveStepCompleted.value && canOperateActiveStep.value)

const canEditCurrentOrder = computed(() => {
  return !!detail.value && detail.value.status !== 'completed' && canOperateStep(detail.value.currentStep)
})

const activeStepParticipantText = computed(() => {
  if (!activeStep.value) return ''
  const names = activeStep.value.participantNames || activeStep.value.handlerName
  if (!names) return ''
  const label = financeStepCodes.includes(activeStep.value.stepCode) ? '财务专员' : '办理人员'
  return `${label} ${names}`
})

const previousStep = computed(() => {
  if (!detail.value?.steps?.length || activeStepIndex.value <= 0) return null
  return detail.value.steps[activeStepIndex.value - 1]
})

const canRejectActiveStep = computed(() => canEditActiveStep.value && !!previousStep.value)

const registrationApprovalChecked = computed({
  get() {
    return readStepForm(activeStep.value).developmentZoneApproved === true
  },
  set(value) {
    if (!activeStep.value) return
    const formData = readStepForm(activeStep.value)
    formData.developmentZoneApproved = value
    formData.developmentZoneApprovalText = value ? '开发区已审核同意并签字' : ''
    activeStep.value.formJson = JSON.stringify(formData)
  }
})

const bankAccountStage = computed({
  get() {
    const formData = readStepForm(activeStep.value)
    return formData.bankAccountStage || formData.bankAccountType || 'basic'
  },
  set(value) {
    if (!activeStep.value) return
    const formData = readStepForm(activeStep.value)
    formData.bankAccountStage = value
    formData.bankAccountStageName = value === 'general' ? '一般户' : '基本户'
    activeStep.value.formJson = JSON.stringify(formData)
  }
})

const bankAccountStageIndex = computed(() => bankAccountStage.value === 'general' ? 1 : 0)

const canEnterGeneralAccount = computed(() => {
  return canEditActiveStep.value && bankAccountStage.value === 'basic' && bankAccountBaseMaterialsCompleted.value
})

const bankAccountBaseMaterialsCompleted = computed(() => {
  return activeMaterials.value
    .filter(item => bankAccountMaterialBase.includes(item.materialName))
    .every(item => effectiveMaterial(item).filePath)
})

const bankAccountStageHint = computed(() => {
  if (bankAccountStage.value === 'general') {
    return '一般户阶段：请上传基本户开户许可证，其他重复材料会自动沿用。'
  }
  return '基本户阶段：请先上传基础材料；基本户开户许可证到一般户阶段才可上传。'
})

const canCompleteActiveStep = computed(() => {
  if (!activeStep.value || !canEditActiveStep.value) return false
  return missingRequiredFields.value.length === 0 && missingRequiredMaterials.value.length === 0
})

const completeButtonLabel = computed(() => {
  if (!detail.value?.steps?.length || !activeStep.value) return '完成并流转'
  return activeStepIndex.value === detail.value.steps.length - 1 ? '完成办理' : '完成并流转'
})

const completeDisabledReason = computed(() => {
  if (isActiveStepCompleted.value) return '该节点已完成，不能重复流转'
  if (!isActiveStepCurrent.value) return '请按流程顺序办理，只能流转当前节点'
  if (!canOperateActiveStep.value) return stepOperateDisabledReason(activeStep.value?.stepCode)
  if (missingRequiredFields.value.length) return `关键字段未填写：${missingRequiredFields.value.join('、')}`
  if (missingRequiredMaterials.value.length) return `还有 ${missingRequiredMaterials.value.length} 份必传材料未上传`
  return ''
})

const activeStepOperationNotice = computed(() => {
  if (!activeStep.value || isActiveStepCompleted.value || canEditActiveStep.value) {
    return null
  }
  if (!isActiveStepCurrent.value) {
    return {
      title: '当前仅可查看',
      description: `请按流程顺序办理，当前正在办理「${currentStepName.value}」。`
    }
  }
  return {
    title: '当前账号不能办理该节点',
    description: stepOperateDisabledReason(activeStep.value.stepCode)
  }
})

watch(
  () => [form.firstPaymentAmount, form.totalHousePayment],
  () => syncPaymentRatio(form)
)

watch(
  () => [detail.value?.firstPaymentAmount, detail.value?.totalHousePayment],
  () => {
    if (detail.value) {
      syncPaymentRatio(detail.value)
    }
  }
)

watch(
  () => route.query.orderId,
  value => {
    const orderId = Number(value)
    if (orderId && Number(detail.value?.id) !== orderId) {
      selectOrder({ id: orderId })
    }
  }
)

onMounted(() => {
  getList()
  loadStatistics()
})

function hasRequiredValue(value) {
  return value !== null && value !== undefined && value !== ''
}

function canOperateStep(stepCode) {
  if (!stepCode) return false
  if (isAdminUser.value) return true
  if (isGeneralManager.value) return false
  if (isSalesDept.value) {
    return isOwnSalesOrder.value && salesStepCodes.includes(stepCode)
  }
  if (isFinanceDept.value) {
    return financeStepCodes.includes(stepCode)
  }
  return false
}

function stepOperateDisabledReason(stepCode) {
  if (isGeneralManager.value) return '总经理仅可查看成交档案，不能办理流程'
  if (isSalesDept.value && !isOwnSalesOrder.value) return '招商部只能办理自己创建的成交客户'
  if (isSalesDept.value && financeStepCodes.includes(stepCode)) return '该节点由财务部办理'
  if (isFinanceDept.value && salesStepCodes.includes(stepCode)) return '该节点由招商部办理'
  return '当前账号不能办理该节点'
}

function syncPaymentRatio(target) {
  if (!target) return
  const firstPaymentAmount = Number(target.firstPaymentAmount)
  const totalHousePayment = Number(target.totalHousePayment)
  if (!Number.isFinite(firstPaymentAmount) || !Number.isFinite(totalHousePayment) || totalHousePayment <= 0) {
    target.firstPaymentRatio = null
    return
  }
  target.firstPaymentRatio = Number(((firstPaymentAmount / totalHousePayment) * 100).toFixed(2))
}

function formatMoney(value) {
  if (!hasRequiredValue(value)) return '未填写'
  const amount = Number(value)
  if (!Number.isFinite(amount)) return value
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatPercentage(value) {
  if (!hasRequiredValue(value)) return ''
  return `${Number(value).toFixed(2)}%`
}

function roomSummary(row) {
  if (!row) return '未填写房源'
  const rooms = [
    row.factoryRoomNo ? `厂房 ${row.factoryRoomNo}` : '',
    row.dormitoryRoomNo ? `宿舍 ${row.dormitoryRoomNo}` : ''
  ].filter(Boolean)
  return rooms.length ? rooms.join(' / ') : '未填写房源'
}

function getList() {
  loading.value = true
  listParkEntry(queryParams).then(res => {
    orderList.value = res.rows || []
    total.value = res.total || 0
    const routeOrderId = Number(route.query.orderId)
    if (!detail.value && routeOrderId) {
      selectOrder({ id: routeOrderId })
    } else if (!detail.value && orderList.value.length) {
      selectOrder(orderList.value[0])
    }
  }).finally(() => {
    loading.value = false
  })
}

function loadStatistics() {
  getParkEntryStatistics().then(res => {
    statistics.value = res.data || {}
  })
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
  loadStatistics()
}

function selectOrder(row) {
  if (!row?.id) return
  const loadDetail = () => {
    detailLoading.value = true
    getParkEntry(row.id).then(res => {
      detail.value = res.data
      activeStepCode.value = detail.value?.currentStep || detail.value?.steps?.[0]?.stepCode || ''
      autoSaveDirty = false
    }).finally(() => {
      detailLoading.value = false
    })
  }
  if (autoSaveDirty && canEditActiveStep.value) {
    flushAutoSaveStep().finally(loadDetail)
    return
  }
  loadDetail()
}

function handleStepClick(step) {
  if (!step) return
  if (isStepLocked(step)) {
    ElMessage.warning('请先完成前置流程，再查看后续节点')
    return
  }
  const switchStep = () => {
    activeStepCode.value = step.stepCode
  }
  if (autoSaveDirty && canEditActiveStep.value) {
    flushAutoSaveStep().finally(switchStep)
    return
  }
  switchStep()
}

function readStepForm(step) {
  if (!step?.formJson) return {}
  try {
    const parsed = JSON.parse(step.formJson)
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch (e) {
    const fallback = {}
    if (step.formJson.includes('开发区已审核同意并签字')) fallback.developmentZoneApproved = true
    if (step.formJson.includes('入园合同')) fallback.parkContractSigned = true
    if (step.formJson.includes('商品房买卖合同')) fallback.houseContractSigned = true
    if (step.formJson.includes('一般户')) {
      fallback.bankAccountStage = 'general'
    } else if (step.formJson.includes('基本户')) {
      fallback.bankAccountStage = 'basic'
    }
    return fallback
  }
}

function isMaterialRequired(material) {
  if (!material) return false
  if (activeStep.value?.stepCode !== 'bank_account') {
    return material.requiredFlag === '1'
  }
  if (bankAccountMaterialBase.includes(material.materialName)) {
    return true
  }
  if (material.materialName === bankAccountLicenseName) {
    return bankAccountStage.value === 'general'
  }
  return material.requiredFlag === '1'
}

function canonicalMaterialName(materialName) {
  return materialAliases[materialName] || materialName || ''
}

function effectiveMaterial(material) {
  if (!material || material.filePath) return material || {}
  const canonicalName = canonicalMaterialName(material.materialName)
  return reusableMaterials.value.find(item => canonicalMaterialName(item.materialName) === canonicalName) || material
}

function isMaterialReused(material) {
  const effective = effectiveMaterial(material)
  return !!material && !!effective.filePath && effective.id !== material.id
}

function canUploadMaterial(material) {
  if (!canEditActiveStep.value) return false
  return !(activeStep.value?.stepCode === 'bank_account'
    && bankAccountStage.value === 'basic'
    && material?.materialName === bankAccountLicenseName)
}

function beforeMaterialUpload(material) {
  if (!canUploadMaterial(material)) {
    ElMessage.warning(activeStepOperationNotice.value?.description || '请按流程顺序办理，只能上传当前节点材料')
    return false
  }
  return flushAutoSaveStep().then(() => true).catch(() => {
    ElMessage.error('当前节点信息自动保存失败，请先手动保存后再上传')
    return false
  })
}

function enterGeneralAccount() {
  if (!activeStep.value || !canEnterGeneralAccount.value) return
  bankAccountStage.value = 'general'
  saveParkEntryStep(activeStep.value).then(() => {
    ElMessage.success('已进入一般户开户阶段')
    selectOrder(detail.value)
  })
}

function openCreate() {
  resetForm()
  formVisible.value = true
}

function openEdit() {
  if (!detail.value) return
  resetForm()
  Object.assign(form, {
    id: detail.value.id,
    companyName: detail.value.companyName,
    contactPhone: detail.value.contactPhone,
    legalPerson: detail.value.legalPerson,
    depositDate: detail.value.depositDate,
    parkName: detail.value.parkName,
    factoryRoomNo: detail.value.factoryRoomNo,
    dormitoryRoomNo: detail.value.dormitoryRoomNo,
    area: detail.value.area,
    totalHousePayment: detail.value.totalHousePayment,
    firstPaymentAmount: detail.value.firstPaymentAmount,
    firstPaymentRatio: detail.value.firstPaymentRatio,
    loanAmount: detail.value.loanAmount,
    loanDisbursementAmount: detail.value.loanDisbursementAmount,
    annualInterestRate: detail.value.annualInterestRate,
    bankName: detail.value.bankName,
    remark: detail.value.remark
  })
  formVisible.value = true
}

function deleteCurrentOrder() {
  if (!detail.value?.id) return
  const companyName = detail.value.companyName || '该成交客户'
  ElMessageBox.confirm(
    `确认删除「${companyName}」吗？删除后该客户的成交单、流程节点、材料记录、办理日志、提醒记录及已上传材料文件都会被删除，且不可恢复。`,
    '删除成交客户',
    {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    }
  ).then(() => {
    delParkEntry(detail.value.id).then(() => {
      ElMessage.success('删除成功')
      detail.value = null
      activeStepCode.value = ''
      getList()
      loadStatistics()
    })
  })
}

function resetForm() {
  Object.assign(form, {
    id: null,
    companyName: '',
    contactPhone: '',
    legalPerson: '',
    depositDate: '',
    parkName: '',
    factoryRoomNo: '',
    dormitoryRoomNo: '',
    area: null,
    totalHousePayment: null,
    firstPaymentAmount: null,
    firstPaymentRatio: null,
    loanAmount: null,
    loanDisbursementAmount: null,
    annualInterestRate: null,
    bankName: '',
    remark: ''
  })
}

function submitForm() {
  syncPaymentRatio(form)
  formRef.value.validate(valid => {
    if (!valid) return
    submitLoading.value = true
    const request = form.id ? updateParkEntry(form) : addParkEntry(form)
    request.then(res => {
      ElMessage.success('保存成功')
      formVisible.value = false
      getList()
      loadStatistics()
      const id = form.id || res.data
      if (id) {
        selectOrder({ id })
      }
    }).finally(() => {
      submitLoading.value = false
    })
  })
}

function saveStep() {
  if (!activeStep.value) return
  if (!canEditActiveStep.value) {
    ElMessage.warning(activeStepOperationNotice.value?.description || '请按流程顺序办理，只能编辑当前节点')
    return
  }
  clearPendingAutoSave()
  enqueueAutoSave(() => persistCurrentStep()).then(() => {
      autoSaveDirty = false
      ElMessage.success('节点已保存')
      selectOrder(detail.value)
  })
}

function completeStep() {
  if (!activeStep.value) return
  if (!canCompleteActiveStep.value) {
    ElMessage.warning(completeDisabledReason.value)
    return
  }
  const confirmText = completeButtonLabel.value === '完成办理'
    ? `确认完成「${activeStep.value.stepName}」并办结该成交单？`
    : `确认完成「${activeStep.value.stepName}」并流转下一步？`
  ElMessageBox.confirm(confirmText, '流程流转', { type: 'warning' }).then(() => {
    clearPendingAutoSave()
    enqueueAutoSave(() => persistCurrentStep()).then(() => completeParkEntryStep(activeStep.value)).then(() => {
        autoSaveDirty = false
        ElMessage.success('已流转到下一节点')
        getList()
        loadStatistics()
        selectOrder(detail.value)
    })
  })
}

function rejectStep() {
  if (!activeStep.value) return
  if (!canRejectActiveStep.value) {
    ElMessage.warning(previousStep.value ? '请按流程顺序办理，只能退回当前节点' : '当前已是第一个流程，不能退回上一步')
    return
  }
  ElMessageBox.confirm(`确认退回到「${previousStep.value.stepName}」补材料吗？`, '退回补材料', {
    type: 'warning',
    confirmButtonText: '确认退回',
    cancelButtonText: '取消'
  }).then(() => {
    rejectParkEntryStep({ ...activeStep.value, auditComment: '' }).then(() => {
      ElMessage.success(`已退回到${previousStep.value.stepName}补材料`)
      getList()
      loadStatistics()
      selectOrder(detail.value)
    })
  })
}

function handleUploadSuccess(res, file, row) {
  if (!canUploadMaterial(row)) {
    ElMessage.warning(activeStepOperationNotice.value?.description || '请按流程顺序办理，只能上传当前节点材料')
    selectOrder(detail.value)
    return
  }
  if (res.code !== 200) {
    ElMessage.error(res.msg || '上传失败')
    return
  }
  saveParkEntryMaterial({
    id: row.id,
    orderId: row.orderId,
    stepCode: row.stepCode,
    materialName: row.materialName,
    fileName: res.originalFilename || file.name,
    filePath: res.fileName,
    fileSize: file.size,
    auditStatus: 'approved'
  }).then(() => {
    ElMessage.success('材料已上传，已自动完成')
    selectOrder(detail.value)
  })
}

function handleUploadError() {
  ElMessage.error('材料上传失败')
}

function scheduleAutoSaveStep() {
  if (!canEditActiveStep.value) return
  autoSaveDirty = true
  clearPendingAutoSave()
  autoSaveTimer = window.setTimeout(() => {
    autoSaveTimer = null
    persistCurrentStepQuietly().catch(handleAutoSaveError)
  }, AUTO_SAVE_DELAY)
}

function clearPendingAutoSave() {
  if (autoSaveTimer) {
    window.clearTimeout(autoSaveTimer)
    autoSaveTimer = null
  }
}

function flushAutoSaveStep() {
  clearPendingAutoSave()
  return persistCurrentStepQuietly()
}

function persistCurrentStepQuietly() {
  if (!activeStep.value || !canEditActiveStep.value) {
    return Promise.resolve()
  }
  return enqueueAutoSave(() => persistCurrentStep().then(result => {
    autoSaveDirty = false
    return result
  }))
}

function enqueueAutoSave(task) {
  autoSavePromise = autoSavePromise.catch(() => {}).then(task)
  return autoSavePromise
}

function persistCurrentStep() {
  const stepPayload = { ...activeStep.value }
  return saveOrderSnapshot().then(() => saveParkEntryStep(stepPayload))
}

function handleAutoSaveError() {
  const now = Date.now()
  if (now - lastAutoSaveErrorAt > 5000) {
    lastAutoSaveErrorAt = now
    ElMessage.error('自动保存失败，请稍后重试或手动保存')
  }
}

function saveOrderSnapshot() {
  if (!detail.value?.id) return Promise.resolve()
  syncPaymentRatio(detail.value)
  return updateParkEntry({
    id: detail.value.id,
    companyName: detail.value.companyName,
    contactPhone: detail.value.contactPhone,
    legalPerson: detail.value.legalPerson,
    parkName: detail.value.parkName,
    factoryRoomNo: detail.value.factoryRoomNo,
    dormitoryRoomNo: detail.value.dormitoryRoomNo,
    area: detail.value.area,
    totalHousePayment: detail.value.totalHousePayment,
    firstPaymentAmount: detail.value.firstPaymentAmount,
    firstPaymentRatio: detail.value.firstPaymentRatio,
    loanAmount: detail.value.loanAmount,
    loanDisbursementAmount: detail.value.loanDisbursementAmount,
    annualInterestRate: detail.value.annualInterestRate,
    bankName: detail.value.bankName,
    powerLegalName: detail.value.powerLegalName,
    powerLegalPhone: detail.value.powerLegalPhone,
    powerFinanceName: detail.value.powerFinanceName,
    powerFinancePhone: detail.value.powerFinancePhone,
    powerElectricName: detail.value.powerElectricName,
    powerElectricPhone: detail.value.powerElectricPhone,
    currentStep: detail.value.currentStep,
    status: detail.value.status,
    depositDate: detail.value.depositDate,
    accessDate: detail.value.accessDate,
    contractDate: detail.value.contractDate,
    firstPaymentDate: detail.value.firstPaymentDate,
    loanDate: detail.value.loanDate,
    remark: detail.value.remark
  })
}

function fileHref(filePath) {
  if (!filePath) return ''
  return filePath.startsWith('http') ? filePath : baseUrl + filePath
}

function previewMaterial(row) {
  const material = effectiveMaterial(row)
  if (!material.filePath) return
  previewFile.url = fileHref(material.filePath)
  previewFile.name = material.fileName || material.filePath
  previewVisible.value = true
}

function downloadMaterial(row) {
  const material = effectiveMaterial(row)
  if (!material.filePath) return
  if (material.filePath.startsWith('http')) {
    window.open(material.filePath, '_blank')
    return
  }
  proxy?.$download?.resource(material.filePath)
}

function formatUploadTime(value) {
  if (!value) return '未上传'
  return String(value).replace('T', ' ').slice(0, 16)
}

function stepLabel(value) {
  return stepOptions.find(item => item.value === value)?.label || value || '-'
}

function statusLabel(value) {
  return statusOptions.find(item => item.value === value)?.label || (value === 'draft' ? '草稿' : value || '-')
}

function statusTag(value) {
  const map = { processing: 'primary', waiting_material: 'warning', overdue: 'danger', completed: 'success', terminated: 'info' }
  return map[value] || 'info'
}

function stepStatusLabel(value) {
  const map = { pending: '未开始', processing: '进行中', waiting_audit: '待审核', rejected: '已退回', completed: '已完成', overdue: '已超期' }
  return map[value] || '-'
}

function stepStatusTag(value) {
  const map = { pending: 'info', processing: 'primary', waiting_audit: 'warning', rejected: 'danger', completed: 'success', overdue: 'danger' }
  return map[value] || 'info'
}

function stepStatusForSteps(step) {
  if (step.status === 'completed') return 'success'
  if (isStepLocked(step)) return 'wait'
  if (step.status === 'rejected' || step.status === 'overdue') return 'error'
  if (step.stepCode === activeStep.value?.stepCode) return 'process'
  return 'wait'
}

function isStepLocked(step) {
  if (!detail.value?.steps?.length || !step) return false
  const index = detail.value.steps.findIndex(item => item.stepCode === step.stepCode)
  if (index < 0) return false
  return index > currentStepIndex.value
}

</script>

<style scoped lang="scss">
.park-entry-page {
  --entry-primary: #2f6fed;
  --entry-primary-weak: #eef4ff;
  --entry-text: #172033;
  --entry-sub: #667085;
  --entry-border: #e6eaf0;
  --entry-bg: #f5f7fa;
  --entry-panel: #ffffff;
  --entry-success: #12a980;
  --entry-warning: #d99018;
  --entry-danger: #e5484d;

  padding: 16px;
  background: var(--entry-bg);
  min-height: calc(100vh - 84px);
  color: var(--entry-text);
}

.entry-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
  padding: 16px 18px;
  background: var(--entry-panel);
  border: 1px solid var(--entry-border);
  border-radius: 10px;

  h2 {
    margin: 0 0 6px;
    font-size: 22px;
    font-weight: 700;
    color: var(--entry-text);
  }

  p {
    margin: 0;
    color: var(--entry-sub);
    font-size: 13px;
  }
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;

  :deep(.el-input__wrapper),
  :deep(.el-select__wrapper) {
    border-radius: 6px;
    box-shadow: 0 0 0 1px var(--entry-border) inset;
  }

  :deep(.el-button) {
    border-radius: 6px;
  }
}

.search-input {
  width: 280px;
}

.status-select {
  width: 140px;
}

.metric-strip {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.metric-item {
  position: relative;
  overflow: hidden;
  min-height: 76px;
  padding: 14px 16px;
  background: var(--entry-panel);
  border: 1px solid var(--entry-border);
  border-radius: 10px;

  &::before {
    content: '';
    position: absolute;
    left: 16px;
    right: 16px;
    bottom: 0;
    height: 3px;
    border-radius: 3px 3px 0 0;
    background: var(--entry-primary);
  }

  &::after {
    display: none;
  }

  &:nth-child(2)::before {
    background: var(--entry-primary);
  }

  &:nth-child(3)::before {
    background: var(--entry-warning);
  }

  &:nth-child(4)::before {
    background: var(--entry-danger);
  }

  &:nth-child(5)::before {
    background: var(--entry-success);
  }

  span {
    display: block;
    color: var(--entry-sub);
    font-size: 13px;
  }

  strong {
    display: block;
    margin-top: 10px;
    font-size: 25px;
    line-height: 1;
    color: var(--entry-text);
    font-weight: 700;
  }
}

.entry-layout {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: 12px;
  align-items: start;
}

.entry-list,
.entry-workbench,
.step-panel,
.risk-panel,
.material-section,
.log-section {
  background: var(--entry-panel);
  border: 1px solid var(--entry-border);
  border-radius: 10px;
}

.entry-list {
  position: sticky;
  top: 84px;
  padding: 12px;

  :deep(.pagination-container) {
    margin-top: 10px;
    padding: 10px 0 0;
    background: transparent;
    border-top: 1px solid var(--entry-border);
  }

  :deep(.el-pagination) {
    justify-content: center;
    gap: 4px;
    --el-pagination-button-width: 28px;
    --el-pagination-button-height: 28px;
    --el-pagination-font-size: 12px;
  }

  :deep(.el-pagination .el-pagination__total) {
    margin-right: 6px;
    color: var(--entry-sub);
  }
}

.list-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  padding: 2px 2px 10px;
  border-bottom: 1px solid var(--entry-border);

  h3 {
    margin: 0 0 4px;
    font-size: 15px;
    font-weight: 700;
  }

  span {
    color: var(--entry-sub);
    font-size: 12px;
  }

  strong {
    min-width: 32px;
    height: 28px;
    padding: 0 9px;
    border-radius: 14px;
    background: var(--entry-primary-weak);
    color: var(--entry-primary);
    line-height: 28px;
    text-align: center;
    font-size: 14px;
  }
}

.order-card-list {
  display: grid;
  gap: 8px;
  max-height: 620px;
  overflow: auto;
  padding-right: 2px;
}

.order-card {
  position: relative;
  width: 100%;
  padding: 12px 12px 11px 14px;
  border: 1px solid var(--entry-border);
  border-radius: 9px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease, box-shadow 0.16s ease;

  &:hover {
    border-color: #b9cff8;
    background: #fbfdff;
  }

  &.active {
    border-color: var(--entry-primary);
    background: #f7faff;
    box-shadow: 0 0 0 2px rgba(47, 111, 237, 0.08);
  }
}

.order-card__bar {
  position: absolute;
  left: 0;
  top: 12px;
  bottom: 12px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #b8c0cc;
}

.order-card__bar.status-processing {
  background: var(--entry-primary);
}

.order-card__bar.status-waiting_material {
  background: var(--entry-warning);
}

.order-card__bar.status-overdue {
  background: var(--entry-danger);
}

.order-card__bar.status-completed {
  background: var(--entry-success);
}

.order-card__top,
.order-card__foot {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.order-card__title {
  min-width: 0;

  strong {
    display: block;
    overflow: hidden;
    color: var(--entry-text);
    font-size: 14px;
    font-weight: 700;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  span {
    display: block;
    margin-top: 4px;
    color: #98a2b3;
    font-size: 12px;
  }
}

.order-card__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin: 10px 0;
  color: var(--entry-sub);
  font-size: 12px;

  span + span::before {
    content: '';
    display: inline-block;
    width: 4px;
    height: 4px;
    margin-right: 8px;
    border-radius: 50%;
    background: #c7ced8;
    vertical-align: middle;
  }
}

.order-card__foot {
  align-items: center;
  color: #98a2b3;
  font-size: 12px;
}

.entry-workbench {
  padding: 14px;
  min-height: 710px;
}

.detail-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
  padding: 4px 2px 14px;
  border-bottom: 1px solid var(--entry-border);

  h3 {
    margin: 0 0 6px;
    font-size: 20px;
    color: var(--entry-text);
    font-weight: 700;
  }

  p {
    margin: 0;
    color: var(--entry-sub);
    font-size: 13px;
  }
}

.detail-actions {
  display: flex;
  align-items: center;
  gap: 10px;

  :deep(.el-button) {
    border-radius: 6px;
  }
}

.risk-alert {
  margin-bottom: 14px;
}

.entry-steps {
  margin: 18px 2px 20px;
  padding: 16px 14px;
  border-radius: 9px;
  background: #f8fafc;
  border: 1px solid var(--entry-border);

  :deep(.el-step__title) {
    font-size: 12px;
    font-weight: 600;
  }

  :deep(.el-step__head.is-process .el-step__icon) {
    background: var(--entry-primary);
    border-color: var(--entry-primary);
    color: #fff;
    box-shadow: 0 8px 18px rgba(37, 99, 235, 0.22);
  }

  :deep(.el-step__icon) {
    cursor: pointer;
  }

  :deep(.is-step-locked .el-step__icon),
  :deep(.is-step-locked .el-step__title),
  :deep(.is-step-locked .el-step__description) {
    color: #a0a8b5;
    cursor: not-allowed;
  }

  :deep(.is-step-locked .el-step__icon) {
    background: #eef1f5;
    border-color: #d9dee7;
  }
}

.workbench-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 12px;
}

.step-panel,
.risk-panel,
.material-section,
.log-section {
  padding: 14px;
}

.step-panel header,
.material-section header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;

  h4 {
    margin: 0 0 4px;
    color: var(--entry-text);
    font-size: 15px;
    font-weight: 700;
  }

  span {
    color: var(--entry-sub);
    font-size: 13px;
  }
}

.required-field-panel {
  margin-bottom: 8px;
  padding: 12px 12px 0;
  border-radius: 8px;
  background: #f8fafc;
  border: 1px solid var(--entry-border);
}

.operation-notice {
  margin-bottom: 12px;
  border-radius: 8px;
}

.approval-panel {
  padding-bottom: 12px;
  background: #fff7ed;
  border-color: #fed7aa;
}

.approval-panel p {
  margin: 6px 0 0;
  color: #9a3412;
  font-size: 12px;
}

.bank-account-panel {
  padding-bottom: 12px;
  background: #f8fbff;
  border-color: #cfe0ff;
}

.bank-sub-steps {
  margin-bottom: 12px;
}

.bank-sub-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;

  span {
    color: #42618f;
    font-size: 12px;
    line-height: 1.6;
  }
}

.required-field-title {
  margin-bottom: 12px;
  color: var(--entry-text);
  font-size: 13px;
  font-weight: 700;
}

.contract-panel {
  padding-bottom: 12px;
  background: linear-gradient(135deg, #ffffff 0%, #f8fbff 100%);
}

.contract-doc-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.contract-doc-card {
  position: relative;
  padding: 14px;
  overflow: hidden;
  border: 1px solid #dbe5f2;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.05);

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 3px;
    background: linear-gradient(90deg, #2f6fed, #9bbcff);
  }

  &.signed::before {
    background: linear-gradient(90deg, #12a980, #8ee0c6);
  }

  p {
    min-height: 40px;
    margin: 10px 0;
    color: #526071;
    font-size: 13px;
    line-height: 1.6;
  }
}

.contract-doc-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;

  span {
    display: block;
    margin-bottom: 4px;
    color: #8a95a6;
    font-size: 12px;
  }

  strong {
    color: var(--entry-text);
    font-size: 16px;
  }
}

.contract-doc-card__meta {
  display: grid;
  gap: 4px;
  margin-bottom: 12px;
  color: #8a95a6;
  font-size: 12px;
}

.contract-panel-tip {
  margin: 10px 2px 0;
  color: #667085;
  font-size: 12px;
}

.contract-dialog :deep(.el-dialog) {
  border-radius: 14px;
}

.contract-dialog-body {
  max-height: 68vh;
  overflow: auto;
  padding-right: 4px;
}

.contract-sign-status {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
  padding: 14px 16px;
  border: 1px solid #fed7aa;
  border-radius: 10px;
  background: #fff7ed;

  &.signed {
    border-color: #bbf7d0;
    background: #f0fdf4;
  }

  strong {
    display: block;
    margin-bottom: 4px;
    color: var(--entry-text);
  }

  span {
    color: #667085;
    font-size: 13px;
  }
}

.contract-paper {
  padding: 28px 34px;
  border: 1px solid #d7deea;
  border-radius: 12px;
  background:
    linear-gradient(90deg, rgba(47, 111, 237, 0.04) 1px, transparent 1px),
    linear-gradient(#fff, #fff);
  background-size: 28px 28px, auto;
  color: #1f2937;

  header {
    margin-bottom: 22px;
    text-align: center;

    span {
      color: #8a95a6;
      font-size: 12px;
      letter-spacing: 0.08em;
      text-transform: uppercase;
    }

    h2 {
      margin: 8px 0;
      font-size: 24px;
      letter-spacing: 0.12em;
    }

    p {
      margin: 0;
      color: #667085;
      font-size: 13px;
    }
  }

  section {
    margin-bottom: 18px;

    h4 {
      margin: 0 0 8px;
      color: #172033;
      font-size: 15px;
    }

    p {
      margin: 0 0 7px;
      color: #344054;
      font-size: 14px;
      line-height: 1.85;
    }
  }
}

.contract-sign-block {
  display: grid;
  grid-template-columns: 1fr 1fr 110px;
  gap: 16px;
  align-items: center;
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px dashed #cbd5e1;

  span {
    display: block;
    margin-bottom: 8px;
    color: #8a95a6;
    font-size: 12px;
  }

  strong {
    color: #172033;
  }
}

.contract-seal {
  width: 86px;
  height: 86px;
  border: 2px solid #cbd5e1;
  border-radius: 50%;
  color: #94a3b8;
  display: grid;
  place-items: center;
  font-weight: 700;
  transform: rotate(-12deg);

  &.active {
    border-color: #e5484d;
    color: #e5484d;
    background: rgba(229, 72, 77, 0.04);
  }
}

.step-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;

  :deep(.el-button) {
    border-radius: 6px;
  }
}

.risk-panel {
  h4 {
    margin: 0 0 12px;
    color: var(--entry-text);
    font-size: 15px;
    font-weight: 700;
  }
}

.risk-item {
  position: relative;
  border-left: 0;
  background: #f8fafc;
  padding: 12px 12px 12px 14px;
  margin-bottom: 10px;
  border-radius: 8px;
  border: 1px solid var(--entry-border);

  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 12px;
    bottom: 12px;
    width: 3px;
    border-radius: 999px;
    background: #cbd5e1;
  }

  strong {
    display: block;
    color: var(--entry-text);
  }

  span {
    display: block;
    margin-top: 4px;
    color: var(--entry-sub);
    font-size: 13px;
  }
}

.risk-item.danger::before {
  background: var(--entry-danger);
}

.risk-item.warning::before {
  background: var(--entry-warning);
}

.risk-item.normal::before {
  background: var(--entry-success);
}

.material-section,
.log-section {
  margin-top: 14px;
}

.material-section {
  :deep(.el-table) {
    overflow: hidden;
    border-radius: 8px;
    --el-table-header-bg-color: #f8fafc;
    --el-table-row-hover-bg-color: #f8fafc;
  }

  :deep(.el-table th.el-table__cell) {
    color: #475569;
    font-weight: 700;
  }
}

.inline-upload {
  display: inline-block;
  margin-right: 8px;
}

.reuse-tag {
  margin-left: 8px;
}

.muted-text {
  color: #94a3b8;
}

.log-section {
  h4 {
    margin: 0 0 14px;
    color: var(--entry-text);
    font-size: 15px;
    font-weight: 700;
  }

  :deep(.el-timeline-item__content) {
    display: flex;
    flex-direction: column;
    gap: 4px;
    color: var(--entry-sub);

    strong {
      color: var(--entry-text);
    }
  }

  :deep(.el-timeline-item__node) {
    background-color: var(--entry-primary);
  }
}

@media (max-width: 1280px) {
  .entry-layout {
    grid-template-columns: 1fr;
  }

  .entry-list {
    position: static;
  }

  .order-card-list {
    max-height: none;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .park-entry-page {
    padding: 12px;
  }

  .entry-toolbar {
    align-items: flex-start;
    flex-direction: column;
    padding: 14px;

    h2 {
      font-size: 20px;
    }
  }

  .metric-strip,
  .workbench-grid,
  .order-card-list,
  .contract-doc-grid,
  .contract-sign-block {
    grid-template-columns: 1fr;
  }

  .search-input,
  .status-select {
    width: 100%;
  }

  .toolbar-actions,
  .detail-actions,
  .step-actions {
    width: 100%;
  }

  .toolbar-actions :deep(.el-button),
  .detail-actions :deep(.el-button),
  .step-actions :deep(.el-button) {
    flex: 1;
  }

  .detail-header {
    flex-direction: column;
  }

  .contract-paper {
    padding: 20px;
  }
}
</style>
