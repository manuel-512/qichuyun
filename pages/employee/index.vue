<template>
  <view class="employee-page" :class="{ 'dark-mode': themeStore.isDark }">
    <view class="page-header-wrap">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="page-header">
        <view class="header-left">
          <view class="back-btn" @click="goBack">
            <uni-icons type="left" size="20" color="var(--text-title)"></uni-icons>
          </view>
          <view>
            <text class="page-title">员工档案</text>
            <text class="page-subtitle">{{ total }} 名员工 · {{ activeTabLabel }}</text>
          </view>
        </view>
        <view class="header-action" @click="handleReminder">
          <uni-icons type="notification-filled" size="18" color="#0f766e"></uni-icons>
        </view>
      </view>
    </view>

    <view v-if="canList" class="search-area">
      <view class="search-box">
        <uni-icons type="search" size="18" color="#94a3b8"></uni-icons>
        <input
          v-model="keyword"
          class="search-input"
          placeholder="搜索姓名、工号、部门"
          confirm-type="search"
          @confirm="refreshList"
        />
        <view v-if="keyword" class="clear-btn" @click="clearSearch">
          <uni-icons type="clear" size="18" color="#94a3b8"></uni-icons>
        </view>
      </view>
      <view class="refresh-btn" @click="refreshList">
        <uni-icons type="refresh" size="18" color="#2563eb"></uni-icons>
      </view>
    </view>

    <view v-if="canList" class="tab-wrap">
      <scroll-view scroll-x class="tab-scroll">
        <view
          v-for="tab in tabs"
          :key="tab.value"
          class="tab-chip"
          :class="{ active: activeTab === tab.value }"
          @click="switchTab(tab.value)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </scroll-view>
    </view>

    <view v-if="!canList" class="permission-card">
      <uni-icons type="locked-filled" size="38" color="#94a3b8"></uni-icons>
      <text class="permission-title">暂无访问权限</text>
      <text class="permission-desc">仅超级管理员、总经理和行政部可查看</text>
    </view>

    <view v-else class="content">
      <view class="summary-grid">
        <view class="summary-card">
          <text class="summary-value">{{ total }}</text>
          <text class="summary-label">员工总数</text>
        </view>
        <view class="summary-card">
          <text class="summary-value success">{{ countByContract('valid') }}</text>
          <text class="summary-label">合同有效</text>
        </view>
        <view class="summary-card">
          <text class="summary-value warning">{{ countByContract('expiring') }}</text>
          <text class="summary-label">即将到期</text>
        </view>
        <view class="summary-card">
          <text class="summary-value danger">{{ countByContract('expired') }}</text>
          <text class="summary-label">已到期</text>
        </view>
      </view>

      <view v-if="list.length === 0 && !loading" class="empty-card">
        <uni-icons type="staff-filled" size="42" color="#cbd5e1"></uni-icons>
        <text class="empty-title">暂无员工档案</text>
        <text class="empty-desc">可先在 Web 端同步系统员工后再维护档案</text>
      </view>

      <view
        v-for="item in list"
        :key="item.id"
        class="employee-card"
        @click="openDetail(item)"
      >
        <view class="card-main">
          <view class="avatar">{{ shortName(item.employeeName) }}</view>
          <view class="employee-info">
            <view class="name-row">
              <text class="employee-name">{{ item.employeeName || '-' }}</text>
              <text class="status-tag" :class="employmentStatusClass(item.employmentStatus)">
                {{ employmentStatusText(item.employmentStatus) }}
              </text>
            </view>
            <text class="employee-meta">{{ item.employeeNo || '-' }} · {{ item.deptName || '未分配部门' }}</text>
            <text class="employee-meta">{{ item.postName || '暂无岗位' }} · {{ item.phone || '暂无手机号' }}</text>
          </view>
        </view>
        <view class="contract-row">
          <text class="contract-tag" :class="contractStatusClass(item.contractStatus)">
            {{ contractStatusText(item.contractStatus) }}
          </text>
          <text class="contract-date">{{ item.latestContractEndDate || '暂无合同到期日' }}</text>
          <uni-icons type="right" size="16" color="#cbd5e1"></uni-icons>
        </view>
      </view>

      <view v-if="loading" class="load-state">加载中...</view>
      <view v-else-if="list.length && !hasMore" class="load-state">没有更多了</view>
    </view>

    <AppBottomSheet v-model="detailVisible" max-height="92vh">
      <view class="detail-sheet">
        <view class="sheet-head">
          <view>
            <text class="sheet-title">{{ detail.employeeName || '员工档案' }}</text>
            <text class="sheet-subtitle">{{ detail.employeeNo || '-' }} · {{ detail.deptName || '-' }}</text>
          </view>
          <view class="sheet-actions">
            <view v-if="canEdit" class="icon-btn" @click="openProfileForm">
              <uni-icons type="compose" size="18" color="#2563eb"></uni-icons>
            </view>
            <view class="icon-btn" @click="detailVisible = false">
              <uni-icons type="closeempty" size="20" color="#64748b"></uni-icons>
            </view>
          </view>
        </view>

        <view class="detail-tabs">
          <view class="detail-tab" :class="{ active: detailTab === 'basic' }" @click="detailTab = 'basic'">基本信息</view>
          <view class="detail-tab" :class="{ active: detailTab === 'contract' }" @click="detailTab = 'contract'">劳动合同</view>
        </view>

        <scroll-view scroll-y class="detail-body">
          <view v-if="detailLoading" class="load-state">加载档案中...</view>

          <view v-else-if="detailTab === 'basic'" class="info-section">
            <view class="profile-hero">
              <view class="avatar large">{{ shortName(detail.employeeName) }}</view>
              <view class="profile-main">
                <text class="profile-name">{{ detail.employeeName || '-' }}</text>
                <text class="profile-line">{{ detail.postName || '暂无岗位' }}</text>
              </view>
              <text class="status-tag" :class="contractStatusClass(detail.contractStatus)">
                {{ contractStatusText(detail.contractStatus) }}
              </text>
            </view>
            <view class="field-grid">
              <view v-for="field in basicFields" :key="field.key" class="field-item">
                <text class="field-label">{{ field.label }}</text>
                <text class="field-value">{{ field.value || '-' }}</text>
              </view>
            </view>
            <view v-if="detail.remark" class="remark-card">
              <text class="field-label">备注</text>
              <text class="remark-text">{{ detail.remark }}</text>
            </view>
          </view>

          <view v-else class="contract-section">
            <view class="contract-toolbar">
              <button v-if="canAdd" class="mini-btn primary" @click="openContractForm()">新增合同</button>
              <button v-if="canAdd" class="mini-btn" :loading="uploading" @click="chooseContractFile">上传识别</button>
            </view>

            <view v-if="contractList.length === 0" class="empty-contract">
              <text>暂无劳动合同记录</text>
            </view>

            <view v-for="item in contractList" :key="item.id" class="contract-card">
              <view class="contract-card-head">
                <view>
                  <text class="contract-title">{{ item.contractNo || '未填写合同编号' }}</text>
                  <text class="contract-subtitle">{{ item.contractType || '劳动合同' }}</text>
                </view>
                <text v-if="item.currentFlag === 1" class="current-flag">当前</text>
              </view>
              <view class="contract-fields">
                <view class="contract-field">
                  <text>签约</text>
                  <text>{{ item.signDate || '-' }}</text>
                </view>
                <view class="contract-field">
                  <text>开始</text>
                  <text>{{ item.startDate || '-' }}</text>
                </view>
                <view class="contract-field">
                  <text>到期</text>
                  <text>{{ item.endDate || '-' }}</text>
                </view>
                <view class="contract-field">
                  <text>剩余</text>
                  <text :class="{ danger: Number(item.daysLeft) <= 30 }">{{ item.daysLeft ?? '-' }} 天</text>
                </view>
              </view>
              <view class="contract-actions">
                <text v-if="canEdit" @click="openContractForm(item)">编辑</text>
                <text v-if="canEdit" @click="extractContract(item)">提取</text>
                <text v-if="canEdit" @click="confirmContract(item)">确认</text>
                <text v-if="item.fileUrl" @click="openContractFile(item)">文件</text>
                <text v-if="canRemove" class="danger" @click="removeContract(item)">删除</text>
              </view>
            </view>
          </view>
        </scroll-view>
      </view>
    </AppBottomSheet>

    <AppBottomSheet v-model="profileFormVisible" max-height="88vh">
      <view class="form-sheet">
        <view class="sheet-head">
          <text class="sheet-title">维护员工档案</text>
          <text class="sheet-cancel" @click="profileFormVisible = false">取消</text>
        </view>
        <scroll-view scroll-y class="form-body">
          <view class="readonly-grid">
            <view class="readonly-item">
              <text>姓名</text>
              <text>{{ profileForm.employeeName || '-' }}</text>
            </view>
            <view class="readonly-item">
              <text>工号</text>
              <text>{{ profileForm.employeeNo || '-' }}</text>
            </view>
            <view class="readonly-item">
              <text>部门</text>
              <text>{{ profileForm.deptName || '-' }}</text>
            </view>
            <view class="readonly-item">
              <text>岗位</text>
              <text>{{ profileForm.postName || '-' }}</text>
            </view>
          </view>
          <AppPickerField v-model="profileForm.hireDate" type="date" title="入职时间">
            <view class="form-field">
              <text class="form-label">入职时间</text>
              <text class="form-value" :class="{ placeholder: !profileForm.hireDate }">{{ profileForm.hireDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="profileForm.employmentStatus" :options="employmentOptions" title="在职状态">
            <view class="form-field">
              <text class="form-label">在职状态</text>
              <text class="form-value">{{ employmentStatusText(profileForm.employmentStatus) }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="profileForm.probationEndDate" type="date" title="转正时间">
            <view class="form-field">
              <text class="form-label">转正时间</text>
              <text class="form-value" :class="{ placeholder: !profileForm.probationEndDate }">{{ profileForm.probationEndDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="profileForm.leaveDate" type="date" title="离职时间">
            <view class="form-field">
              <text class="form-label">离职时间</text>
              <text class="form-value" :class="{ placeholder: !profileForm.leaveDate }">{{ profileForm.leaveDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <view class="textarea-field">
            <text class="form-label">备注</text>
            <textarea v-model="profileForm.remark" placeholder="请输入备注" />
          </view>
        </scroll-view>
        <view class="form-footer">
          <button class="save-btn" :loading="saving" @click="submitProfile">保存档案</button>
        </view>
      </view>
    </AppBottomSheet>

    <AppBottomSheet v-model="contractFormVisible" max-height="90vh">
      <view class="form-sheet">
        <view class="sheet-head">
          <text class="sheet-title">{{ contractForm.id ? '编辑劳动合同' : '新增劳动合同' }}</text>
          <text class="sheet-cancel" @click="contractFormVisible = false">取消</text>
        </view>
        <scroll-view scroll-y class="form-body">
          <input class="plain-input" v-model="contractForm.contractNo" placeholder="合同编号" />
          <input class="plain-input" v-model="contractForm.contractType" placeholder="合同类型" />
          <input class="plain-input" v-model="contractForm.partyA" placeholder="甲方" />
          <input class="plain-input" v-model="contractForm.partyB" placeholder="乙方" />
          <AppPickerField v-model="contractForm.signDate" type="date" title="签约时间">
            <view class="form-field">
              <text class="form-label">签约时间</text>
              <text class="form-value" :class="{ placeholder: !contractForm.signDate }">{{ contractForm.signDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="contractForm.startDate" type="date" title="合同开始">
            <view class="form-field">
              <text class="form-label">合同开始</text>
              <text class="form-value" :class="{ placeholder: !contractForm.startDate }">{{ contractForm.startDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="contractForm.endDate" type="date" title="合同到期">
            <view class="form-field">
              <text class="form-label">合同到期</text>
              <text class="form-value" :class="{ placeholder: !contractForm.endDate }">{{ contractForm.endDate || '请选择' }}</text>
            </view>
          </AppPickerField>
          <AppPickerField v-model="contractForm.currentFlag" :options="currentFlagOptions" title="当前合同">
            <view class="form-field">
              <text class="form-label">当前合同</text>
              <text class="form-value">{{ contractForm.currentFlag === 1 ? '是' : '否' }}</text>
            </view>
          </AppPickerField>
          <input class="plain-input" v-model="contractForm.jobPosition" placeholder="岗位" />
          <input class="plain-input" v-model="contractForm.workLocation" placeholder="工作地点" />
          <input class="plain-input" v-model="contractForm.salaryText" placeholder="薪资约定" />
          <input class="plain-input" v-model="contractForm.probationText" placeholder="试用期" />
          <view class="textarea-field">
            <text class="form-label">合同期限</text>
            <textarea v-model="contractForm.termText" placeholder="请输入合同期限说明" />
          </view>
          <view class="textarea-field">
            <text class="form-label">备注</text>
            <textarea v-model="contractForm.remark" placeholder="请输入备注" />
          </view>
        </scroll-view>
        <view class="form-footer">
          <button class="save-btn" :loading="savingContract" @click="submitContract">保存合同</button>
        </view>
      </view>
    </AppBottomSheet>

    <AppOverlayHost />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import config from '@/config'
import {
  addEmployeeContract,
  confirmEmployeeContract,
  delEmployeeContract,
  extractEmployeeContract,
  getEmployee,
  listEmployee,
  remindEmployeeContracts,
  updateEmployee,
  updateEmployeeContract,
  uploadEmployeeContract
} from '@/api/employee'
import { canViewEmployeeArchive } from '@/utils/permission'
import { useThemeStore } from '@/store/modules/theme'
import AppBottomSheet from '@/components/AppBottomSheet.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import AppPickerField from '@/components/AppPickerField.vue'

const themeStore = useThemeStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)

const canList = canViewEmployeeArchive()
const canQuery = canViewEmployeeArchive()
const canAdd = canViewEmployeeArchive()
const canEdit = canViewEmployeeArchive()
const canRemove = canViewEmployeeArchive()

const loading = ref(false)
const detailLoading = ref(false)
const uploading = ref(false)
const saving = ref(false)
const savingContract = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 20
const hasMore = ref(true)
const keyword = ref('')
const activeTab = ref('')
const detailVisible = ref(false)
const profileFormVisible = ref(false)
const contractFormVisible = ref(false)
const detailTab = ref('basic')
const detail = ref({})
const contractList = ref([])
const profileForm = ref(defaultProfileForm())
const contractForm = ref(defaultContractForm())

const tabs = [
  { label: '全部', value: '' },
  { label: '试用', value: 'probation' },
  { label: '在职', value: 'current' },
  { label: '即将到期', value: 'expiring' },
  { label: '已到期', value: 'expired' },
  { label: '未上传合同', value: 'no_contract' }
]

const employmentOptions = [
  { label: '试用', value: 0 },
  { label: '在职', value: 1 },
  { label: '离职', value: 2 }
]

const currentFlagOptions = [
  { label: '是', value: 1 },
  { label: '否', value: 0 }
]

const activeTabLabel = computed(() => tabs.find(item => item.value === activeTab.value)?.label || '全部')

const basicFields = computed(() => [
  { key: 'employeeNo', label: '工号', value: detail.value.employeeNo },
  { key: 'gender', label: '性别', value: detail.value.gender },
  { key: 'phone', label: '手机号', value: detail.value.phone },
  { key: 'idCardNo', label: '身份证号', value: detail.value.idCardNo },
  { key: 'deptName', label: '部门', value: detail.value.deptName },
  { key: 'postName', label: '岗位', value: detail.value.postName },
  { key: 'hireDate', label: '入职时间', value: detail.value.hireDate },
  { key: 'probationEndDate', label: '转正时间', value: detail.value.probationEndDate },
  { key: 'leaveDate', label: '离职时间', value: detail.value.leaveDate },
  { key: 'employmentStatus', label: '在职状态', value: employmentStatusText(detail.value.employmentStatus) },
  { key: 'latestContractSignDate', label: '最近签约', value: detail.value.latestContractSignDate },
  { key: 'latestContractEndDate', label: '合同到期', value: detail.value.latestContractEndDate }
])

onLoad(() => {
  if (canList) loadList(true)
})

onShow(() => {
  uni.hideTabBar({ animation: false })
})

onPullDownRefresh(async () => {
  try {
    if (canList) await loadList(true)
  } finally {
    uni.stopPullDownRefresh()
  }
})

onReachBottom(() => {
  if (canList && hasMore.value && !loading.value) {
    pageNum.value += 1
    loadList(false)
  }
})

function defaultProfileForm() {
  return {
    id: undefined,
    userId: undefined,
    employeeNo: '',
    employeeName: '',
    gender: '',
    phone: '',
    idCardNo: '',
    deptId: undefined,
    deptName: '',
    postId: undefined,
    postName: '',
    hireDate: '',
    probationEndDate: '',
    employmentStatus: 1,
    leaveDate: '',
    remark: ''
  }
}

function defaultContractForm() {
  return {
    id: undefined,
    employeeId: detail.value.id,
    contractNo: '',
    contractType: '固定期限',
    partyA: '',
    partyB: detail.value.employeeName || '',
    signDate: '',
    startDate: '',
    endDate: '',
    termText: '',
    jobPosition: detail.value.postName || '',
    workLocation: '',
    salaryText: '',
    probationText: '',
    currentFlag: 1,
    contractStatus: 0,
    reminderDays: 30,
    remark: ''
  }
}

function buildQuery() {
  const query = {
    pageNum: pageNum.value,
    pageSize,
    employeeName: keyword.value.trim() || undefined
  }
  if (activeTab.value === 'probation') query.employmentStatus = 0
  if (activeTab.value === 'current') query.employmentStatus = 1
  if (['expiring', 'expired', 'no_contract'].includes(activeTab.value)) {
    query.contractStatus = activeTab.value
  }
  return query
}

async function loadList(reset = false) {
  if (loading.value) return
  if (reset) {
    pageNum.value = 1
    hasMore.value = true
  }
  loading.value = true
  try {
    const res = await listEmployee(buildQuery())
    const rows = res.rows || []
    total.value = res.total || rows.length
    list.value = reset ? rows : [...list.value, ...rows]
    hasMore.value = list.value.length < total.value && rows.length > 0
  } finally {
    loading.value = false
  }
}

function refreshList() {
  loadList(true)
}

function clearSearch() {
  keyword.value = ''
  loadList(true)
}

function switchTab(value) {
  activeTab.value = value
  loadList(true)
}

async function openDetail(row) {
  if (!canQuery) {
    uni.showToast({ title: '暂无查看详情权限', icon: 'none' })
    return
  }
  detailVisible.value = true
  detailTab.value = 'basic'
  await loadDetail(row.id)
}

async function loadDetail(id) {
  detailLoading.value = true
  try {
    const res = await getEmployee(id)
    detail.value = res.data || {}
    contractList.value = res.contracts || []
  } finally {
    detailLoading.value = false
  }
}

function openProfileForm() {
  profileForm.value = { ...defaultProfileForm(), ...detail.value }
  profileFormVisible.value = true
}

async function submitProfile() {
  if (!profileForm.value.hireDate) {
    uni.showToast({ title: '请选择入职时间', icon: 'none' })
    return
  }
  saving.value = true
  try {
    await updateEmployee(profileForm.value)
    uni.showToast({ title: '保存成功', icon: 'success' })
    profileFormVisible.value = false
    await loadDetail(profileForm.value.id)
    await loadList(true)
  } finally {
    saving.value = false
  }
}

function openContractForm(row) {
  contractForm.value = row ? { ...defaultContractForm(), ...row } : defaultContractForm()
  contractFormVisible.value = true
}

async function submitContract() {
  if (!contractForm.value.employeeId) {
    uni.showToast({ title: '缺少员工信息', icon: 'none' })
    return
  }
  if (!contractForm.value.endDate) {
    uni.showToast({ title: '请选择合同到期日', icon: 'none' })
    return
  }
  savingContract.value = true
  try {
    const action = contractForm.value.id ? updateEmployeeContract : addEmployeeContract
    await action(contractForm.value)
    uni.showToast({ title: '合同已保存', icon: 'success' })
    contractFormVisible.value = false
    await loadDetail(detail.value.id)
    await loadList(true)
  } finally {
    savingContract.value = false
  }
}

function chooseContractFile() {
  if (!detail.value.id || uploading.value) return
  const chooser = typeof uni.chooseFile === 'function'
    ? uni.chooseFile
    : (typeof uni.chooseMessageFile === 'function' ? uni.chooseMessageFile : null)
  if (!chooser) {
    uni.showToast({ title: '当前环境不支持选择文件', icon: 'none' })
    return
  }
  chooser({
    count: 1,
    type: 'all',
    extension: ['.pdf', '.doc', '.docx', '.txt'],
    success: async (res) => {
      const file = (res.tempFiles || [])[0] || {}
      const filePath = file.path || file.tempFilePath
      if (!filePath) {
        uni.showToast({ title: '文件路径读取失败', icon: 'none' })
        return
      }
      uploading.value = true
      try {
        const uploadRes = await uploadEmployeeContract(detail.value.id, filePath)
        const contract = uploadRes.data || {}
        uni.showToast({
          title: contract.extractStatus === 3 ? '已上传，提取失败' : '已上传并提取',
          icon: 'none'
        })
        await loadDetail(detail.value.id)
        await loadList(true)
      } finally {
        uploading.value = false
      }
    }
  })
}

async function extractContract(row) {
  await extractEmployeeContract(row.id)
  uni.showToast({ title: '提取完成', icon: 'success' })
  await loadDetail(detail.value.id)
}

async function confirmContract(row) {
  await confirmEmployeeContract(row)
  uni.showToast({ title: '已确认', icon: 'success' })
  await loadDetail(detail.value.id)
  await loadList(true)
}

function removeContract(row) {
  uni.showModal({
    title: '删除合同',
    content: '确认删除这条劳动合同记录？',
    success: async (res) => {
      if (!res.confirm) return
      await delEmployeeContract(row.id)
      uni.showToast({ title: '已删除', icon: 'success' })
      await loadDetail(detail.value.id)
      await loadList(true)
    }
  })
}

async function handleReminder() {
  if (!canList) return
  const res = await remindEmployeeContracts()
  uni.showToast({ title: `已更新 ${res.data || 0} 条提醒`, icon: 'none' })
}

function openContractFile(row) {
  const url = resolveFileUrl(row.fileUrl)
  if (!url) return
  // #ifdef H5
  window.open(url, '_blank')
  return
  // #endif
  uni.downloadFile({
    url,
    success: (res) => {
      if (res.statusCode === 200) {
        uni.openDocument({ filePath: res.tempFilePath, showMenu: true })
      }
    }
  })
}

function resolveFileUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  const baseUrl = config.baseUrl || ''
  return baseUrl.replace(/\/$/, '') + '/' + String(url).replace(/^\//, '')
}

function countByContract(status) {
  return list.value.filter(item => item.contractStatus === status).length
}

function shortName(name) {
  return name ? String(name).slice(-2) : '员工'
}

function employmentStatusText(status) {
  return ({ 0: '试用', 1: '在职', 2: '离职' })[Number(status)] || '-'
}

function employmentStatusClass(status) {
  return ({ 0: 'warning', 1: 'success', 2: 'muted' })[Number(status)] || 'muted'
}

function contractStatusText(status) {
  return ({
    no_contract: '未上传',
    valid: '有效',
    expiring: '30天内到期',
    expired: '已到期'
  })[status] || '未维护'
}

function contractStatusClass(status) {
  return ({
    no_contract: 'muted',
    valid: 'success',
    expiring: 'warning',
    expired: 'danger'
  })[status] || 'muted'
}

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.switchTab({ url: '/pages/work/index' })
  }
}
</script>

<style lang="scss" scoped>
.employee-page {
  min-height: 100vh;
  background: #f5f7fb;
  color: #0f172a;
}

.page-header-wrap {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(20px);
  border-bottom: 1rpx solid rgba(226, 232, 240, 0.9);
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 30rpx 22rpx;
}

.header-left {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 18rpx;
}

.back-btn,
.header-action,
.icon-btn,
.refresh-btn,
.clear-btn {
  display: flex;
  align-items: center;
  justify-content: center;
}

.back-btn,
.header-action {
  width: 72rpx;
  height: 72rpx;
  border-radius: 24rpx;
  background: #fff;
  box-shadow: 0 8rpx 22rpx rgba(15, 23, 42, 0.06);
}

.page-title {
  display: block;
  font-size: 38rpx;
  line-height: 1.2;
  font-weight: 900;
}

.page-subtitle {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: #64748b;
  font-weight: 600;
}

.search-area {
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 24rpx 28rpx 10rpx;
}

.search-box {
  flex: 1;
  min-width: 0;
  height: 82rpx;
  padding: 0 24rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  gap: 14rpx;
  background: #fff;
  box-shadow: 0 10rpx 28rpx rgba(15, 23, 42, 0.05);
}

.search-input {
  flex: 1;
  min-width: 0;
  font-size: 27rpx;
}

.refresh-btn {
  width: 82rpx;
  height: 82rpx;
  border-radius: 24rpx;
  background: rgba(37, 99, 235, 0.1);
}

.tab-wrap {
  padding: 12rpx 0 8rpx;
}

.tab-scroll {
  white-space: nowrap;
}

.tab-chip {
  display: inline-flex;
  margin-left: 24rpx;
  padding: 16rpx 24rpx;
  border-radius: 999rpx;
  background: #fff;
  color: #64748b;
  font-size: 25rpx;
  font-weight: 800;
}

.tab-chip:last-child {
  margin-right: 24rpx;
}

.tab-chip.active {
  color: #fff;
  background: #0f766e;
}

.content {
  padding: 18rpx 28rpx 46rpx;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14rpx;
  margin-bottom: 24rpx;
}

.summary-card {
  min-width: 0;
  padding: 22rpx 14rpx;
  border-radius: 20rpx;
  background: #fff;
  box-shadow: 0 8rpx 24rpx rgba(15, 23, 42, 0.05);
}

.summary-value {
  display: block;
  font-size: 32rpx;
  line-height: 1.2;
  font-weight: 900;
  color: #0f172a;
  text-align: center;
}

.summary-value.success { color: #0f766e; }
.summary-value.warning { color: #d97706; }
.summary-value.danger { color: #dc2626; }

.summary-label {
  display: block;
  margin-top: 8rpx;
  font-size: 21rpx;
  color: #64748b;
  text-align: center;
  white-space: nowrap;
}

.employee-card {
  padding: 26rpx;
  margin-bottom: 18rpx;
  border-radius: 26rpx;
  background: #fff;
  box-shadow: 0 12rpx 30rpx rgba(15, 23, 42, 0.06);
}

.card-main {
  display: flex;
  align-items: center;
}

.avatar {
  width: 82rpx;
  height: 82rpx;
  border-radius: 24rpx;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e0f2fe;
  color: #0369a1;
  font-size: 25rpx;
  font-weight: 900;
}

.avatar.large {
  width: 104rpx;
  height: 104rpx;
  border-radius: 30rpx;
  font-size: 30rpx;
}

.employee-info {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
}

.name-row,
.contract-row,
.contract-card-head,
.contract-actions,
.sheet-head,
.detail-tabs,
.profile-hero,
.form-field {
  display: flex;
  align-items: center;
}

.name-row {
  justify-content: space-between;
  gap: 14rpx;
}

.employee-name {
  min-width: 0;
  font-size: 31rpx;
  font-weight: 900;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.employee-meta {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: #64748b;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-tag,
.contract-tag,
.current-flag {
  flex-shrink: 0;
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  font-size: 21rpx;
  font-weight: 900;
}

.status-tag.success,
.contract-tag.success {
  color: #047857;
  background: rgba(16, 185, 129, 0.12);
}

.status-tag.warning,
.contract-tag.warning {
  color: #b45309;
  background: rgba(245, 158, 11, 0.15);
}

.status-tag.danger,
.contract-tag.danger {
  color: #b91c1c;
  background: rgba(239, 68, 68, 0.12);
}

.status-tag.muted,
.contract-tag.muted {
  color: #64748b;
  background: rgba(148, 163, 184, 0.16);
}

.contract-row {
  justify-content: space-between;
  gap: 12rpx;
  margin-top: 22rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #eef2f7;
}

.contract-date {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  color: #64748b;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.permission-card,
.empty-card {
  margin: 80rpx 28rpx 0;
  padding: 70rpx 30rpx;
  border-radius: 28rpx;
  background: #fff;
  display: flex;
  align-items: center;
  flex-direction: column;
  box-shadow: 0 10rpx 30rpx rgba(15, 23, 42, 0.05);
}

.permission-title,
.empty-title {
  margin-top: 20rpx;
  font-size: 30rpx;
  font-weight: 900;
}

.permission-desc,
.empty-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #64748b;
}

.load-state {
  padding: 28rpx 0;
  text-align: center;
  color: #94a3b8;
  font-size: 24rpx;
}

.detail-sheet,
.form-sheet {
  height: 100%;
}

.sheet-head {
  justify-content: space-between;
  gap: 18rpx;
  padding: 8rpx 30rpx 22rpx;
}

.sheet-title {
  display: block;
  font-size: 32rpx;
  font-weight: 900;
}

.sheet-subtitle {
  display: block;
  margin-top: 8rpx;
  font-size: 23rpx;
  color: #64748b;
}

.sheet-actions {
  display: flex;
  gap: 12rpx;
}

.icon-btn {
  width: 64rpx;
  height: 64rpx;
  border-radius: 20rpx;
  background: #fff;
}

.detail-tabs {
  margin: 0 30rpx 18rpx;
  padding: 8rpx;
  border-radius: 20rpx;
  background: #e2e8f0;
}

.detail-tab {
  flex: 1;
  padding: 16rpx 0;
  border-radius: 16rpx;
  text-align: center;
  font-size: 25rpx;
  color: #64748b;
  font-weight: 900;
}

.detail-tab.active {
  color: #0f172a;
  background: #fff;
}

.detail-body,
.form-body {
  height: 68vh;
  padding: 0 30rpx 30rpx;
  box-sizing: border-box;
}

.profile-hero,
.remark-card,
.contract-card,
.readonly-grid,
.textarea-field {
  border-radius: 24rpx;
  background: #fff;
  box-shadow: 0 8rpx 24rpx rgba(15, 23, 42, 0.04);
}

.profile-hero {
  padding: 24rpx;
  gap: 18rpx;
}

.profile-main {
  flex: 1;
  min-width: 0;
}

.profile-name {
  display: block;
  font-size: 32rpx;
  font-weight: 900;
}

.profile-line {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #64748b;
}

.field-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16rpx;
  margin-top: 18rpx;
}

.field-item {
  min-width: 0;
  padding: 22rpx;
  border-radius: 20rpx;
  background: #fff;
}

.field-label {
  display: block;
  font-size: 22rpx;
  color: #64748b;
  font-weight: 700;
}

.field-value,
.remark-text {
  display: block;
  margin-top: 10rpx;
  font-size: 26rpx;
  color: #0f172a;
  font-weight: 800;
  word-break: break-all;
}

.remark-card {
  margin-top: 18rpx;
  padding: 24rpx;
}

.contract-toolbar {
  display: flex;
  gap: 16rpx;
  margin-bottom: 18rpx;
}

.mini-btn {
  flex: 1;
  height: 72rpx;
  line-height: 72rpx;
  border-radius: 18rpx;
  background: #fff;
  color: #0f766e;
  font-size: 25rpx;
  font-weight: 900;
}

.mini-btn.primary,
.save-btn {
  color: #fff;
  background: #0f766e;
}

.empty-contract {
  padding: 60rpx 0;
  text-align: center;
  color: #94a3b8;
}

.contract-card {
  padding: 24rpx;
  margin-bottom: 18rpx;
}

.contract-card-head {
  justify-content: space-between;
  gap: 14rpx;
}

.contract-title {
  display: block;
  font-size: 29rpx;
  font-weight: 900;
}

.contract-subtitle {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: #64748b;
}

.current-flag {
  color: #047857;
  background: rgba(16, 185, 129, 0.12);
}

.contract-fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12rpx;
  margin-top: 20rpx;
}

.contract-field {
  padding: 16rpx;
  border-radius: 16rpx;
  background: #f8fafc;
}

.contract-field text {
  display: block;
  font-size: 22rpx;
  color: #64748b;
}

.contract-field text:last-child {
  margin-top: 8rpx;
  font-size: 25rpx;
  color: #0f172a;
  font-weight: 900;
}

.contract-field .danger,
.contract-actions .danger {
  color: #dc2626 !important;
}

.contract-actions {
  flex-wrap: wrap;
  gap: 24rpx;
  margin-top: 20rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #eef2f7;
}

.contract-actions text {
  font-size: 25rpx;
  color: #2563eb;
  font-weight: 900;
}

.readonly-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1rpx;
  overflow: hidden;
  margin-bottom: 18rpx;
}

.readonly-item {
  min-width: 0;
  padding: 22rpx;
  background: #fff;
}

.readonly-item text:first-child {
  display: block;
  font-size: 22rpx;
  color: #64748b;
}

.readonly-item text:last-child {
  display: block;
  margin-top: 8rpx;
  font-size: 25rpx;
  color: #0f172a;
  font-weight: 900;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.form-field {
  justify-content: space-between;
  gap: 18rpx;
  min-height: 86rpx;
  padding: 0 24rpx;
  margin-bottom: 16rpx;
  border-radius: 20rpx;
  background: #fff;
}

.form-label {
  flex-shrink: 0;
  font-size: 25rpx;
  color: #64748b;
  font-weight: 800;
}

.form-value {
  min-width: 0;
  font-size: 26rpx;
  color: #0f172a;
  font-weight: 900;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.form-value.placeholder {
  color: #94a3b8;
}

.plain-input,
.textarea-field {
  box-sizing: border-box;
  width: 100%;
  margin-bottom: 16rpx;
  background: #fff;
}

.plain-input {
  height: 86rpx;
  padding: 0 24rpx;
  border-radius: 20rpx;
  font-size: 26rpx;
}

.textarea-field {
  padding: 22rpx 24rpx;
}

.textarea-field textarea {
  width: 100%;
  min-height: 130rpx;
  margin-top: 14rpx;
  font-size: 26rpx;
}

.form-footer {
  padding: 18rpx 30rpx 0;
}

.save-btn {
  height: 86rpx;
  line-height: 86rpx;
  border-radius: 22rpx;
  font-size: 28rpx;
  font-weight: 900;
}

.sheet-cancel {
  flex-shrink: 0;
  font-size: 26rpx;
  color: #64748b;
  font-weight: 800;
}
</style>
