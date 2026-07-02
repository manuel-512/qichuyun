<template>
  <div class="employee-page">
    <section class="employee-hero">
      <div>
        <span class="employee-hero__eyebrow">员工档案运营台</span>
        <h2>组织、合同与人事异动统一维护</h2>
        <p>保留原有看板/列表双视图，把合同到期、员工状态和档案维护入口放得更清楚。</p>
      </div>
      <div class="employee-hero__stats">
        <div>
          <span>员工总数</span>
          <strong>{{ total }}</strong>
        </div>
        <div>
          <span>部门分组</span>
          <strong>{{ groupedEmployees.length }}</strong>
        </div>
        <div>
          <span>当前视图</span>
          <strong>{{ activeView === 'list' ? '列表' : '看板' }}</strong>
        </div>
      </div>
    </section>

    <div class="view-tabs">
      <button
        v-for="item in viewTabs"
        :key="item.value"
        class="view-tab"
        :class="{ active: activeView === item.value }"
        @click="switchView(item.value)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.label }}</span>
      </button>
    </div>

    <div class="employee-toolbar">
      <div class="toolbar-left">
        <el-button type="primary" icon="Refresh" @click="syncEmployees">同步员工</el-button>
        <el-button type="warning" plain icon="Bell" @click="handleManualReminder">执行到期提醒</el-button>
        <el-button plain icon="Download">导出</el-button>
      </div>
      <div class="toolbar-right">
        <el-input
          v-model="keyword"
          placeholder="搜索员工姓名/工号/部门"
          clearable
          prefix-icon="Search"
          class="keyword-input"
          @keyup.enter="handleQuery"
          @clear="handleQuery"
        />
        <el-tree-select
          v-model="queryParams.deptId"
          :data="deptOptions"
          :props="{ value: 'id', label: 'label', children: 'children' }"
          value-key="id"
          placeholder="筛选部门"
          clearable
          check-strictly
          class="dept-filter"
          @change="handleQuery"
        />
        <el-select v-model="queryParams.contractStatus" placeholder="合同状态" clearable class="status-filter" @change="handleQuery">
          <el-option label="未上传" value="no_contract" />
          <el-option label="有效" value="valid" />
          <el-option label="30天内到期" value="expiring" />
          <el-option label="已到期" value="expired" />
        </el-select>
      </div>
    </div>

    <div v-if="activeView !== 'list'" v-loading="loading" class="gallery-board">
      <section v-for="group in groupedEmployees" :key="group.name" class="dept-column">
        <header class="dept-header">
          <span>{{ group.name }}</span>
          <b>{{ group.items.length }}</b>
        </header>
        <div class="employee-cards">
          <article v-for="item in group.items" :key="item.id" class="employee-card" @click="handleDetail(item)">
            <div class="card-title">
              <span>{{ item.employeeNo || '-' }}-{{ item.employeeName }}-{{ item.deptName || '未分配部门' }}</span>
            </div>
            <div class="avatar-row">
              <div class="avatar">{{ shortName(item.employeeName) }}</div>
              <div>
                <div class="muted">员工照片</div>
                <el-tag :type="employmentStatusTag(item.employmentStatus)" size="small">{{ employmentStatusText(item.employmentStatus) }}</el-tag>
              </div>
            </div>
            <dl class="card-fields">
              <dt>工号</dt>
              <dd>{{ item.employeeNo || '-' }}</dd>
              <dt>姓名</dt>
              <dd>{{ item.employeeName || '-' }}</dd>
              <dt>部门</dt>
              <dd>{{ item.deptName || '-' }}</dd>
              <dt>岗位</dt>
              <dd>{{ item.postName || '-' }}</dd>
              <dt>合同到期</dt>
              <dd>
                <span :class="{ danger: Number(item.contractDaysLeft) <= 30 && item.contractDaysLeft !== null }">
                  {{ item.latestContractEndDate || contractStatusText(item.contractStatus) }}
                </span>
              </dd>
            </dl>
            <div class="card-actions" @click.stop>
              <el-button size="small" plain icon="View" @click="handleDetail(item)">详情</el-button>
              <el-button size="small" type="primary" plain icon="Edit" @click="handleUpdate(item)">维护</el-button>
            </div>
          </article>
          <button class="add-card" @click="syncEmployees">
            <el-icon><Plus /></el-icon>
            <span>同步员工数据</span>
          </button>
        </div>
      </section>
      <el-empty v-if="!groupedEmployees.length" description="暂无员工数据" />
    </div>

    <div v-else class="list-panel">
      <el-table v-loading="loading" :data="employeeList" border>
        <el-table-column label="员工姓名" min-width="120">
          <template #default="scope">
            <el-button link type="primary" @click="handleDetail(scope.row)">{{ scope.row.employeeName }}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="工号" prop="employeeNo" width="120" />
        <el-table-column label="部门" prop="deptName" min-width="120" show-overflow-tooltip />
        <el-table-column label="岗位" prop="postName" min-width="120" show-overflow-tooltip />
        <el-table-column label="手机号" prop="phone" width="130" />
        <el-table-column label="入职时间" prop="hireDate" width="115" />
        <el-table-column label="在职状态" width="95">
          <template #default="scope">
            <el-tag :type="employmentStatusTag(scope.row.employmentStatus)">{{ employmentStatusText(scope.row.employmentStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="合同到期" prop="latestContractEndDate" width="115" />
        <el-table-column label="合同状态" width="120">
          <template #default="scope">
            <el-tag :type="contractStatusTag(scope.row.contractStatus)">{{ contractStatusText(scope.row.contractStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button link type="primary" icon="View" @click="handleDetail(scope.row)">详情</el-button>
            <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">维护</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <pagination
      v-show="activeView === 'list' && total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" v-model="open" width="720px" append-to-body>
      <el-form ref="employeeRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="员工姓名">
              <el-input v-model="form.employeeName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工号">
              <el-input v-model="form.employeeNo" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部门">
              <el-input v-model="form.deptName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="岗位">
              <el-input v-model="form.postName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="入职时间" prop="hireDate">
              <el-date-picker v-model="form.hireDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择入职时间" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="在职状态">
              <el-select v-model="form.employmentStatus" placeholder="请选择状态">
                <el-option label="试用" :value="0" />
                <el-option label="在职" :value="1" />
                <el-option label="离职" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="转正时间">
              <el-date-picker v-model="form.probationEndDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择转正时间" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="离职时间">
              <el-date-picker v-model="form.leaveDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择离职时间" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailOpen" :title="detailTitle" size="920px" append-to-body>
      <div v-loading="detailLoading" class="detail-body">
        <div class="detail-summary">
          <div class="detail-avatar">{{ shortName(detail.employeeName) }}</div>
          <div>
            <h3>{{ detail.employeeName || '-' }}</h3>
            <p>{{ detail.employeeNo || '-' }} · {{ detail.deptName || '-' }} · {{ detail.postName || '-' }}</p>
          </div>
          <el-tag :type="contractStatusTag(detail.contractStatus)">{{ contractStatusText(detail.contractStatus) }}</el-tag>
        </div>

        <el-tabs v-model="detailTab">
          <el-tab-pane label="基本信息" name="basic">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="工号">{{ detail.employeeNo || '-' }}</el-descriptions-item>
              <el-descriptions-item label="姓名">{{ detail.employeeName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ detail.gender || '-' }}</el-descriptions-item>
              <el-descriptions-item label="手机号">{{ detail.phone || '-' }}</el-descriptions-item>
              <el-descriptions-item label="身份证号">{{ detail.idCardNo || '-' }}</el-descriptions-item>
              <el-descriptions-item label="部门">{{ detail.deptName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="岗位">{{ detail.postName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="入职时间">{{ detail.hireDate || '-' }}</el-descriptions-item>
              <el-descriptions-item label="转正时间">{{ detail.probationEndDate || '-' }}</el-descriptions-item>
              <el-descriptions-item label="在职状态">{{ employmentStatusText(detail.employmentStatus) }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>
          <el-tab-pane label="劳动合同" name="contract">
            <div class="contract-toolbar">
              <el-upload :show-file-list="false" :http-request="handleUploadContract" accept=".doc,.docx,.pdf,.txt">
                <el-button type="primary" plain icon="Upload" :loading="uploading">上传合同并提取</el-button>
              </el-upload>
              <el-button type="success" plain icon="Plus" @click="handleAddContract">手动新增合同</el-button>
            </div>
            <el-table :data="contractList" border>
              <el-table-column label="合同编号" prop="contractNo" min-width="130" show-overflow-tooltip />
              <el-table-column label="签约时间" prop="signDate" width="115" />
              <el-table-column label="开始时间" prop="startDate" width="115" />
              <el-table-column label="到期时间" prop="endDate" width="115" />
              <el-table-column label="剩余天数" prop="daysLeft" width="90" align="right" />
              <el-table-column label="提取状态" width="105">
                <template #default="scope">
                  <el-tag :type="extractStatusTag(scope.row.extractStatus)">{{ extractStatusText(scope.row.extractStatus) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="当前合同" width="90">
                <template #default="scope">
                  <el-tag v-if="scope.row.currentFlag === 1" type="success">当前</el-tag>
                  <span v-else>-</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="260" fixed="right">
                <template #default="scope">
                  <el-button link type="primary" icon="Edit" @click="handleEditContract(scope.row)">编辑</el-button>
                  <el-button link type="primary" icon="Refresh" @click="handleExtract(scope.row)">提取</el-button>
                  <el-button link type="success" icon="Check" @click="handleConfirm(scope.row)">确认</el-button>
                  <el-button v-if="scope.row.fileUrl" link type="primary" icon="Download" @click="openFile(scope.row)">文件</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane label="人事异动记录" name="history">
            <el-empty description="暂无人事异动记录" />
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>

    <el-dialog :title="contractTitle" v-model="contractOpen" width="760px" append-to-body>
      <el-form ref="contractRef" :model="contractForm" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="合同编号"><el-input v-model="contractForm.contractNo" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="合同类型"><el-input v-model="contractForm.contractType" placeholder="固定期限/无固定期限" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="甲方"><el-input v-model="contractForm.partyA" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="乙方"><el-input v-model="contractForm.partyB" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="签约时间"><el-date-picker v-model="contractForm.signDate" type="date" value-format="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="合同开始"><el-date-picker v-model="contractForm.startDate" type="date" value-format="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="合同到期"><el-date-picker v-model="contractForm.endDate" type="date" value-format="YYYY-MM-DD" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="当前合同">
              <el-switch v-model="contractForm.currentFlag" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="岗位"><el-input v-model="contractForm.jobPosition" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="工作地点"><el-input v-model="contractForm.workLocation" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="薪资约定"><el-input v-model="contractForm.salaryText" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="试用期"><el-input v-model="contractForm.probationText" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="合同期限"><el-input v-model="contractForm.termText" type="textarea" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="contractForm.remark" type="textarea" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="contractOpen = false">取消</el-button>
        <el-button type="primary" @click="submitContract">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Employee">
import { computed, ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { deptTreeSelect } from '@/api/system/user'
import { canViewEmployeeArchive } from '@/utils/permission'
import {
  listEmployee,
  getEmployee,
  updateEmployee,
  addEmployeeContract,
  updateEmployeeContract,
  uploadEmployeeContract,
  extractEmployeeContract,
  confirmEmployeeContract,
  remindEmployeeContracts
} from '@/api/system/employee'

const baseUrl = import.meta.env.VITE_APP_BASE_API
const router = useRouter()
const hasEmployeeArchiveAccess = canViewEmployeeArchive()
const loading = ref(false)
const total = ref(0)
const employeeList = ref([])
const deptOptions = ref([])
const keyword = ref('')
const activeView = ref('gallery_all')
const open = ref(false)
const title = ref('')
const form = ref(defaultForm())
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref({})
const detailTab = ref('basic')
const contractList = ref([])
const detailTitle = ref('')
const uploading = ref(false)
const contractOpen = ref(false)
const contractTitle = ref('')
const contractForm = ref(defaultContractForm())

const queryParams = reactive({
  pageNum: 1,
  pageSize: 200,
  employeeName: undefined,
  employeeNo: undefined,
  deptId: undefined,
  employmentStatus: undefined,
  contractStatus: undefined
})

const viewTabs = [
  { label: '员工画廊', value: 'gallery_all', icon: 'Collection' },
  { label: '员工画廊-试用', value: 'probation', icon: 'Flag' },
  { label: '员工画廊-在职', value: 'current', icon: 'UserFilled' },
  { label: '合同待处理', value: 'expiring', icon: 'WarningFilled' },
  { label: '员工列表', value: 'list', icon: 'List' }
]

const rules = {
  hireDate: [{ required: true, message: '入职时间不能为空', trigger: 'change' }]
}

const groupedEmployees = computed(() => {
  const groups = new Map()
  employeeList.value.forEach(item => {
    const name = item.deptName || '未分配部门'
    if (!groups.has(name)) groups.set(name, [])
    groups.get(name).push(item)
  })
  return Array.from(groups.entries()).map(([name, items]) => ({ name, items }))
})

function defaultForm() {
  return {
    id: undefined,
    userId: undefined,
    employeeNo: undefined,
    employeeName: undefined,
    gender: undefined,
    phone: undefined,
    idCardNo: undefined,
    deptId: undefined,
    deptName: undefined,
    postId: undefined,
    postName: undefined,
    hireDate: undefined,
    probationEndDate: undefined,
    employmentStatus: 1,
    leaveDate: undefined,
    remark: undefined
  }
}

function defaultContractForm() {
  return {
    id: undefined,
    employeeId: undefined,
    contractNo: undefined,
    contractType: '固定期限',
    partyA: undefined,
    partyB: undefined,
    signDate: undefined,
    startDate: undefined,
    endDate: undefined,
    termText: undefined,
    jobPosition: undefined,
    workLocation: undefined,
    salaryText: undefined,
    probationText: undefined,
    currentFlag: 1,
    contractStatus: 0,
    reminderDays: 30,
    remark: undefined
  }
}

function getList() {
  loading.value = true
  const params = { ...queryParams }
  const search = keyword.value?.trim()
  params.employeeName = search || undefined
  listEmployee(params).then(response => {
    employeeList.value = response.rows || []
    total.value = response.total || 0
  }).finally(() => {
    loading.value = false
  })
}

function loadDeptTree() {
  deptTreeSelect().then(response => {
    deptOptions.value = response.data || []
  })
}

function switchView(value) {
  activeView.value = value
  queryParams.pageNum = 1
  queryParams.employmentStatus = undefined
  queryParams.contractStatus = undefined
  if (value === 'probation') queryParams.employmentStatus = 0
  if (value === 'current') queryParams.employmentStatus = 1
  if (value === 'expiring') queryParams.contractStatus = 'expiring'
  getList()
}

function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

function syncEmployees() {
  getList()
  ElMessage.success('已同步系统员工名单')
}

function handleUpdate(row) {
  getEmployee(row.id).then(response => {
    form.value = { ...defaultForm(), ...(response.data || {}) }
    title.value = '维护员工档案'
    open.value = true
  })
}

function submitForm() {
  updateEmployee(form.value).then(() => {
    ElMessage.success('保存成功')
    open.value = false
    getList()
    if (detail.value.id === form.value.id) loadDetail(form.value.id)
  })
}

function handleDetail(row) {
  detailOpen.value = true
  detailTab.value = 'basic'
  detailTitle.value = `${row.employeeName} - 员工档案`
  loadDetail(row.id)
}

function loadDetail(id) {
  detailLoading.value = true
  getEmployee(id).then(response => {
    detail.value = response.data || {}
    contractList.value = response.contracts || []
  }).finally(() => {
    detailLoading.value = false
  })
}

function handleUploadContract(options) {
  if (!detail.value.id) return
  uploading.value = true
  uploadEmployeeContract(detail.value.id, options.file).then(response => {
    const contract = response.data || {}
    if (contract.extractStatus === 3) {
      ElMessage.warning(contract.extractError || '合同已上传，自动提取失败，请手动维护字段')
    } else {
      ElMessage.success('合同已上传并完成提取')
    }
    loadDetail(detail.value.id)
    getList()
  }).finally(() => {
    uploading.value = false
  })
}

function handleAddContract() {
  contractForm.value = { ...defaultContractForm(), employeeId: detail.value.id, partyB: detail.value.employeeName, jobPosition: detail.value.postName }
  contractTitle.value = '新增劳动合同'
  contractOpen.value = true
}

function handleEditContract(row) {
  contractForm.value = { ...defaultContractForm(), ...row }
  contractTitle.value = '编辑劳动合同'
  contractOpen.value = true
}

function submitContract() {
  const action = contractForm.value.id ? updateEmployeeContract : addEmployeeContract
  action(contractForm.value).then(() => {
    ElMessage.success('合同保存成功')
    contractOpen.value = false
    loadDetail(detail.value.id)
    getList()
  })
}

function handleExtract(row) {
  extractEmployeeContract(row.id).then(response => {
    const contract = response.data || {}
    if (contract.extractStatus === 3) {
      ElMessage.warning(contract.extractError || '提取失败')
    } else {
      ElMessage.success('提取完成，请核对后确认')
    }
    loadDetail(detail.value.id)
  })
}

function handleConfirm(row) {
  confirmEmployeeContract(row).then(() => {
    ElMessage.success('已确认合同字段')
    loadDetail(detail.value.id)
    getList()
  })
}

function handleManualReminder() {
  remindEmployeeContracts().then(response => {
    ElMessage.success(`已生成/更新 ${response.data || 0} 条合同到期提醒`)
  })
}

function openFile(row) {
  window.open(row.fileUrl?.startsWith('/profile') ? baseUrl + row.fileUrl : row.fileUrl, '_blank')
}

function shortName(name) {
  return name ? name.slice(-2) : '员工'
}

function employmentStatusText(status) {
  return ({ 0: '试用', 1: '在职', 2: '离职' })[Number(status)] || '-'
}

function employmentStatusTag(status) {
  return ({ 0: 'warning', 1: 'success', 2: 'info' })[Number(status)] || 'info'
}

function contractStatusText(status) {
  return ({ no_contract: '未上传', valid: '有效', expiring: '30天内到期', expired: '已到期' })[status] || '-'
}

function contractStatusTag(status) {
  return ({ no_contract: 'info', valid: 'success', expiring: 'warning', expired: 'danger' })[status] || 'info'
}

function extractStatusText(status) {
  return ({ 0: '待提取', 1: '提取中', 2: '已提取', 3: '提取失败' })[Number(status)] || '-'
}

function extractStatusTag(status) {
  return ({ 0: 'info', 1: 'warning', 2: 'success', 3: 'danger' })[Number(status)] || 'info'
}

onMounted(() => {
  if (!hasEmployeeArchiveAccess) {
    ElMessage.warning('暂无员工档案访问权限')
    router.replace('/401')
    return
  }
  loadDeptTree()
  getList()
})
</script>

<style scoped>
.employee-page {
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

.view-tabs {
  display: flex;
  align-items: center;
  gap: 18px;
  height: 44px;
  padding: 0 16px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
}

.view-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 44px;
  padding: 0 2px;
  color: #334155;
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  cursor: pointer;
  font-weight: 600;
}

.view-tab.active {
  color: #14b8a6;
  border-bottom-color: #14b8a6;
}

.employee-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.keyword-input {
  width: 260px;
}

.dept-filter,
.status-filter {
  width: 160px;
}

.gallery-board {
  display: flex;
  gap: 14px;
  min-height: calc(100vh - 154px);
  padding: 14px;
  overflow-x: auto;
}

.dept-column {
  flex: 0 0 272px;
  min-height: 520px;
  padding: 12px;
  background: #eef0f3;
  border-radius: 6px;
}

.dept-header {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  color: #1f2937;
  font-weight: 700;
}

.dept-header b {
  color: #64748b;
}

.employee-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.employee-card {
  padding: 16px;
  background: #fff;
  border: 1px solid #edf0f4;
  border-radius: 6px;
  cursor: pointer;
}

.employee-card:hover {
  border-color: #99f6e4;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.08);
}

.card-title {
  color: #0f172a;
  font-size: 16px;
  font-weight: 700;
  line-height: 22px;
  word-break: break-all;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 14px 0;
}

.avatar,
.detail-avatar {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  color: #fff;
  background: #14b8a6;
  border-radius: 6px;
  font-weight: 700;
}

.muted {
  margin-bottom: 6px;
  color: #64748b;
  font-size: 12px;
}

.card-fields {
  display: grid;
  grid-template-columns: 72px 1fr;
  row-gap: 9px;
  margin: 0;
  color: #334155;
}

.card-fields dt {
  color: #6b7280;
}

.card-fields dd {
  margin: 0;
  font-weight: 600;
  word-break: break-all;
}

.danger {
  color: #ef4444;
}

.card-actions {
  display: flex;
  gap: 8px;
  margin-top: 14px;
}

.add-card {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 42px;
  color: #475569;
  border: 0;
  border-radius: 6px;
  background: #f8fafc;
  cursor: pointer;
}

.list-panel {
  padding: 14px;
}

.detail-body {
  padding: 0 4px 20px;
}

.detail-summary {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 14px;
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
}

.detail-summary h3 {
  margin: 0 0 4px;
  color: #0f172a;
}

.detail-summary p {
  margin: 0;
  color: #64748b;
}

.detail-summary .el-tag {
  margin-left: auto;
}

.contract-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.employee-hero {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 18px;
  padding: 22px 24px;
  margin: 16px 16px 0;
  border: 1px solid #e8e5f1;
  border-radius: 18px;
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 58%, #f1fff9 100%);
  box-shadow: 0 12px 32px rgba(49, 39, 83, 0.055);
}

.employee-hero__eyebrow {
  display: inline-flex;
  margin-bottom: 8px;
  color: #7656e8;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.employee-hero h2 {
  margin: 0;
  color: #262033;
  font-size: 24px;
  line-height: 1.35;
}

.employee-hero p {
  max-width: 620px;
  margin: 8px 0 0;
  color: #746d80;
  font-size: 14px;
  line-height: 1.8;
}

.employee-hero__stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(100px, 1fr));
  gap: 10px;
  min-width: 390px;
}

.employee-hero__stats div {
  padding: 14px;
  border: 1px solid rgba(118, 86, 232, 0.12);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.76);
}

.employee-hero__stats span {
  display: block;
  color: #82788e;
  font-size: 12px;
}

.employee-hero__stats strong {
  display: block;
  margin-top: 8px;
  color: #2f2451;
  font-size: 22px;
  line-height: 1.2;
}

.employee-page {
  background:
    radial-gradient(circle at 10% 0%, rgba(118, 86, 232, 0.08), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f5f5f8 100%);
}

.view-tabs,
.employee-toolbar,
.list-panel :deep(.el-table) {
  border-color: #e8e5f1;
  box-shadow: 0 8px 22px rgba(49, 39, 83, 0.04);
}

.view-tabs {
  height: auto;
  min-height: 52px;
  margin: 14px 16px 0;
  border: 1px solid #e8e5f1;
  border-radius: 16px 16px 0 0;
}

.view-tab {
  height: 52px;
}

.view-tab.active {
  color: #7656e8;
  border-bottom-color: #7656e8;
}

.employee-toolbar {
  margin: 0 16px;
  border: 1px solid #e8e5f1;
  border-top: 0;
  border-radius: 0 0 16px 16px;
}

.dept-column {
  border: 1px solid #e8e5f1;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.64);
}

.employee-card {
  border-color: #ece8f5;
  border-radius: 14px;
  box-shadow: 0 5px 14px rgba(49, 39, 83, 0.035);
}

.employee-card:hover {
  border-color: rgba(118, 86, 232, 0.28);
  box-shadow: 0 12px 28px rgba(49, 39, 83, 0.08);
}

.avatar,
.detail-avatar {
  background: linear-gradient(135deg, #7656e8 0%, #33c7a1 100%);
  border-radius: 12px;
}

.add-card {
  border: 1px dashed rgba(118, 86, 232, 0.24);
  border-radius: 14px;
  background: #fbfaff;
  color: #7656e8;
}

@media (max-width: 960px) {
  .employee-hero,
  .employee-toolbar {
    flex-direction: column;
  }

  .employee-hero__stats {
    min-width: 0;
    grid-template-columns: 1fr;
  }

  .toolbar-left,
  .toolbar-right {
    flex-wrap: wrap;
  }
}
</style>
