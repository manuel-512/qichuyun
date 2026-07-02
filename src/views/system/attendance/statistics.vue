<template>
  <div class="app-container statistics-container">
    <!-- 顶部查询区域 -->
    <el-card class="search-card" shadow="never">
      <el-row :gutter="20" align="middle" class="search-bar-row">
        <el-col :span="6">
          <el-date-picker
            v-if="isMonthMode"
            v-model="selectedMonth"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            style="width: 100%"
          />
          <el-date-picker
            v-else
            v-model="selectedDate"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-col>
        <el-col :span="18">
          <div class="search-actions">
            <el-radio-group v-if="canViewDailyMode" v-model="mode" class="mode-switch" @change="handleModeChange">
              <el-radio-button label="month">月统计</el-radio-button>
              <el-radio-button label="day">日统计</el-radio-button>
            </el-radio-group>
            <div class="action-buttons">
              <el-button type="primary" icon="Search" @click="handleQuery">查询</el-button>
              <el-button v-if="isMonthMode" type="success" icon="Download" @click="handleExportMonthly" v-hasPermi="['system:attendance:export']">导出报表</el-button>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 统计卡片区域 -->
    <el-row v-show="isMonthMode" :gutter="20" class="stats-cards">
      <el-col :span="4" v-for="item in statsCards" :key="item.key">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" :style="{ background: item.color }">
            <el-icon :size="28"><component :is="item.icon" /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-label">{{ item.label }}</div>
            <div class="stat-number">{{ item.value }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 第一行 -->
    <el-row v-show="isMonthMode" :gutter="20" class="charts-row">
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>考勤状态分布</span>
            </div>
          </template>
          <div ref="pieChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>部门出勤对比</span>
            </div>
          </template>
          <div ref="deptChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 第二行 -->
    <el-row v-show="isMonthMode" :gutter="20" class="charts-row">
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>考勤异常排行</span>
            </div>
          </template>
          <div ref="abnormalChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>全员出勤率</span>
            </div>
          </template>
          <div ref="gaugeChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 月度考勤表 -->
    <el-card v-if="isMonthMode && showMonthlyTable" class="table-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span>月度考勤表</span>
        </div>
      </template>
      <el-table
        class="monthly-table"
        :data="monthlyReportRows"
        border
        :max-height="520"
        v-loading="monthlyLoading"
      >
        <el-table-column label="姓名" prop="employeeName" fixed="left" min-width="120" />
        <el-table-column
          v-for="day in reportDays"
          :key="day"
          :min-width="56"
        >
          <template #header>
            <div class="day-header">
              <div class="day-number">{{ day }}</div>
              <div class="day-week">{{ getWeekdayLabel(day) }}</div>
            </div>
          </template>
          <template #default="{ row }">
            <span
              class="day-cell"
              :class="[
                (row.days && row.days[day - 1] && row.days[day - 1].status) || 'rest',
                { 'has-location-risk': hasLocationRisk(row, day) }
              ]"
              :title="row.days && row.days[day - 1] ? row.days[day - 1].statusText : ''"
              @click="openEditDialog(row, day)"
            >
              {{ row.days && row.days[day - 1] ? row.days[day - 1].value : '/' }}
              <em v-if="hasLocationRisk(row, day)" class="location-risk-badge">
                {{ getLocationRiskCount(row, day) }}
              </em>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="补卡次数" prop="makeupCount" fixed="right" min-width="100" />
        <el-table-column label="实际出勤（天）" prop="actualDays" fixed="right" min-width="130" />
        <el-table-column label="视为出勤（天）" prop="deemedDays" fixed="right" min-width="130" />
      </el-table>
      <div class="legend">
        <span class="legend-item"><i class="legend-dot normal"></i>正常</span>
        <span class="legend-item"><i class="legend-dot makeup"></i>补卡</span>
        <span class="legend-item"><i class="legend-dot paidLeave"></i>带薪年假</span>
        <span class="legend-item"><i class="legend-dot late"></i>迟到</span>
        <span class="legend-item"><i class="legend-dot early"></i>早退</span>
        <span class="legend-item"><i class="legend-dot missing"></i>缺卡</span>
        <span class="legend-item"><i class="legend-dot absent"></i>缺勤</span>
        <span class="legend-item"><i class="legend-dot unpaidLeave"></i>普通请假</span>
        <span class="legend-item"><i class="legend-dot legalPaidHoliday"></i>法定带薪假期</span>
        <span class="legend-item"><i class="legend-dot dayoffHalf"></i>调休半天</span>
        <span class="legend-item"><i class="legend-dot dayoff"></i>调休全天</span>
        <span class="legend-item"><i class="legend-dot rest"></i>休息/无记录</span>
      </div>
    </el-card>

    <el-row v-show="!isMonthMode" :gutter="20" class="stats-cards">
      <el-col :span="4" v-for="item in dailyStatsCards" :key="item.key">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-icon" :style="{ background: item.color }">
            <el-icon :size="28"><component :is="item.icon" /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-label">{{ item.label }}</div>
            <div class="stat-number">{{ item.value }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-show="!isMonthMode" class="table-card daily-section-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span>部门日统计</span>
          <span class="daily-section-subtitle">{{ selectedDate }} 各部门出勤分布</span>
        </div>
      </template>
      <el-table :data="dailyDepartmentRows" border empty-text="暂无部门统计数据">
        <el-table-column label="部门" prop="deptName" min-width="180" show-overflow-tooltip />
        <el-table-column label="人数" prop="totalEmployees" width="90" align="center" />
        <el-table-column label="正常到岗" prop="normalCount" width="110" align="center" />
        <el-table-column label="补卡人数" prop="makeupCount" width="110" align="center" />
        <el-table-column label="异常人数" prop="abnormalCount" width="110" align="center" />
        <el-table-column label="请假/调休" prop="leaveOrDayoffCount" width="120" align="center" />
        <el-table-column label="无记录" prop="noRecordCount" width="100" align="center" />
        <el-table-column label="休息" prop="restCount" width="90" align="center" />
      </el-table>
    </el-card>

    <el-card v-show="!isMonthMode" class="table-card daily-section-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span>员工日明细</span>
          <span class="daily-section-subtitle">保留单日状态、上下班时间与记录数</span>
        </div>
      </template>
      <el-table :data="dailyEmployeeRows" border empty-text="暂无员工日明细数据">
        <el-table-column label="姓名" prop="employeeName" min-width="120" />
        <el-table-column label="部门" prop="deptName" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" min-width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getDailyStatusTagType(row.status)" effect="light">{{ row.statusText || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="上班时间" min-width="110" align="center">
          <template #default="{ row }">
            <span>{{ row.clockInTime || '--' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="下班时间" min-width="110" align="center">
          <template #default="{ row }">
            <span>{{ row.clockOutTime || '--' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="记录数" prop="totalRecords" width="90" align="center" />
      </el-table>
    </el-card>

    <el-dialog v-model="editVisible" title="编辑考勤" width="720px">
      <div class="edit-meta">
        <span>姓名：{{ editForm.employeeName }}</span>
        <span>日期：{{ editForm.date }}</span>
      </div>
      <el-form label-width="90px">
        <div class="segment-card">
          <div class="segment-header">
            <span>上班</span>
            <el-switch v-model="editForm.segments[0].enabled" active-text="启用" />
            <span class="segment-time" v-if="editForm.segments[0].clockTime">打卡时间：{{ editForm.segments[0].clockTime }}</span>
          </div>
          <el-form-item label="状态">
            <el-select v-model="editForm.segments[0].status" :disabled="!editForm.segments[0].enabled" style="width: 220px">
              <el-option v-for="item in getStatusOptions(1)" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="考勤类型">
            <el-select v-model="editForm.segments[0].attendanceType" :disabled="!editForm.segments[0].enabled" style="width: 220px">
              <el-option v-for="item in attendanceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="editForm.segments[0].remark" :disabled="!editForm.segments[0].enabled" maxlength="200" />
          </el-form-item>
        </div>

        <div class="segment-card">
          <div class="segment-header">
            <span>下班</span>
            <el-switch v-model="editForm.segments[1].enabled" active-text="启用" />
            <span class="segment-time" v-if="editForm.segments[1].clockTime">打卡时间：{{ editForm.segments[1].clockTime }}</span>
          </div>
          <el-form-item label="状态">
            <el-select v-model="editForm.segments[1].status" :disabled="!editForm.segments[1].enabled" style="width: 220px">
              <el-option v-for="item in getStatusOptions(2)" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="考勤类型">
            <el-select v-model="editForm.segments[1].attendanceType" :disabled="!editForm.segments[1].enabled" style="width: 220px">
              <el-option v-for="item in attendanceTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="editForm.segments[1].remark" :disabled="!editForm.segments[1].enabled" maxlength="200" />
          </el-form-item>
        </div>
      </el-form>

      <div v-if="editHistory.length" class="audit-list">
        <div class="audit-item" v-for="(item, index) in editHistory" :key="index">
          <span class="audit-time">{{ item.operateTime }}</span>
          <span class="audit-operator">{{ item.operatorName }}</span>
          <span class="audit-summary">{{ item.summary }}</span>
        </div>
      </div>

      <div v-if="editLocationRisks.length" class="location-risk-list">
        <div class="risk-list-title">定位异常记录</div>
        <div class="risk-item" v-for="item in editLocationRisks" :key="item.id">
          <div class="risk-main">
            <el-tag size="small" type="danger" effect="dark">{{ locationRiskDecisionText(item.decision) }}</el-tag>
            <span class="risk-time">{{ item.clockTime }}</span>
            <span class="risk-reason">{{ formatLocationRiskFlags(item) }}</span>
          </div>
          <div class="risk-sub">
            <span>处理状态：{{ locationRiskProcessText(item.processStatus) }}</span>
            <span>平台：{{ item.appPlatform || '-' }}</span>
            <span>IP：{{ item.clientIp || '-' }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSubmitting" @click="handleSaveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="AttendanceStatistics">
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getCompanyStatistics, getCompanyDailyStatistics, getAbnormalStatistics, exportMonthlyReport, getMonthlyReport, getMonthlyReportDay, editMonthlyReport } from '@/api/system/attendance-statistics'
import useUserStore from '@/store/modules/user'
import { getEcharts } from '@/utils/lazy-loaders'
import { checkPermi } from '@/utils/permission'
import { Calendar, Clock, DocumentRemove, Umbrella, Sunny, Warning } from '@element-plus/icons-vue'

const userStore = useUserStore()
const mode = ref('month')
const selectedMonth = ref('')
const selectedDate = ref('')
const companyStats = ref({})
const abnormalStats = ref({})
const dailyStats = ref({})
const monthlyReport = ref({ rows: [], daysInMonth: 0 })
const monthlyLoading = ref(false)
const editVisible = ref(false)
const editSubmitting = ref(false)
const editHistory = ref([])
const editLocationRisks = ref([])
const editForm = ref({
  employeeId: null,
  employeeName: '',
  date: '',
  segments: [
    { clockType: 1, enabled: false, exists: false, status: 0, attendanceType: 1, remark: '', clockTime: '' },
    { clockType: 2, enabled: false, exists: false, status: 0, attendanceType: 1, remark: '', clockTime: '' }
  ]
})
const pieChartRef = ref(null)
const deptChartRef = ref(null)
const abnormalChartRef = ref(null)
const gaugeChartRef = ref(null)
let pieChart = null
let deptChart = null
let abnormalChart = null
let gaugeChart = null
let echarts = null

const attendanceTypeOptions = [
  { label: '普通打卡', value: 1 },
  { label: '外勤打卡', value: 2 },
  { label: '系统标记', value: 3 }
]
const statusOptions = [
  { label: '正常', value: 0 },
  { label: '迟到', value: 1 },
  { label: '早退', value: 2 },
  { label: '缺卡', value: 3 },
  { label: '缺勤', value: 4 },
  { label: '请假', value: 5 },
  { label: '调休', value: 6 }
]

const canViewDailyMode = computed(() => {
  const roles = userStore.roles || []
  return Array.isArray(roles) && roles.some(role => ['admin', 'general_manager'].includes(role))
})

const isMonthMode = computed(() => !canViewDailyMode.value || mode.value === 'month')

async function ensureEcharts() {
  if (!echarts) {
    echarts = await getEcharts()
  }
}

const statsCards = computed(() => {
  const empList = companyStats.value.employeeStatistics || []
  const locationRiskList = abnormalStats.value.abnormalStatistics || []
  const totalAttendance = empList.reduce((sum, e) => sum + (e.attendanceDays || 0), 0)
  const totalLate = empList.reduce((sum, e) => sum + (e.lateCount || 0), 0)
  const totalAbsent = empList.reduce((sum, e) => sum + (e.absentCount || 0), 0)
  const totalMakeup = empList.reduce((sum, e) => sum + (e.makeupCount || 0), 0)
  const totalLeave = empList.reduce((sum, e) => sum + (e.leaveDays || 0), 0)
  const totalLocationRisk = locationRiskList.reduce((sum, e) => sum + (e.locationRiskCount || 0), 0)
  const totalEmployees = empList.length
  return [
    { key: 'employees', label: '打卡人数', value: totalEmployees, icon: Calendar, color: 'linear-gradient(135deg, #2563EB, #3B82F6)' },
    { key: 'attendance', label: '总出勤天数', value: totalAttendance, icon: Sunny, color: 'linear-gradient(135deg, #10B981, #34D399)' },
    { key: 'makeup', label: '补卡次数', value: totalMakeup, icon: Clock, color: 'linear-gradient(135deg, #7C3AED, #A78BFA)' },
    { key: 'late', label: '迟到总次数', value: totalLate, icon: Clock, color: 'linear-gradient(135deg, #F59E0B, #FBBF24)' },
    { key: 'absent', label: '缺卡总次数', value: totalAbsent, icon: DocumentRemove, color: 'linear-gradient(135deg, #EF4444, #F87171)' },
    { key: 'leave', label: '请假总天数', value: totalLeave, icon: Umbrella, color: 'linear-gradient(135deg, #8B5CF6, #A78BFA)' },
    { key: 'locationRisk', label: '定位异常', value: totalLocationRisk, icon: Warning, color: 'linear-gradient(135deg, #DC2626, #F43F5E)' }
  ]
})

const dailyStatsCards = computed(() => {
  const leaveOrDayoff = Number(dailyStats.value.leaveCount || 0) + Number(dailyStats.value.dayoffCount || 0)
  return [
    { key: 'employees', label: '在线人数', value: Number(dailyStats.value.totalEmployees || 0), icon: Calendar, color: 'linear-gradient(135deg, #2563EB, #3B82F6)' },
    { key: 'normal', label: '正常到岗', value: Number(dailyStats.value.normalCount || 0), icon: Sunny, color: 'linear-gradient(135deg, #10B981, #34D399)' },
    { key: 'makeup', label: '补卡人数', value: Number(dailyStats.value.makeupCount || 0), icon: Clock, color: 'linear-gradient(135deg, #7C3AED, #A78BFA)' },
    { key: 'abnormal', label: '异常人数', value: Number(dailyStats.value.abnormalCount || 0), icon: DocumentRemove, color: 'linear-gradient(135deg, #EF4444, #F87171)' },
    { key: 'leave', label: '请假/调休', value: leaveOrDayoff, icon: Umbrella, color: 'linear-gradient(135deg, #8B5CF6, #A78BFA)' },
    { key: 'noRecord', label: '无记录', value: Number(dailyStats.value.noRecordCount || 0), icon: Clock, color: 'linear-gradient(135deg, #F59E0B, #FBBF24)' },
    { key: 'rest', label: '休息人数', value: Number(dailyStats.value.restCount || 0), icon: Calendar, color: 'linear-gradient(135deg, #64748B, #94A3B8)' }
  ]
})

const dailyEmployeeRows = computed(() => dailyStats.value.employeeStatistics || [])

const dailyDepartmentRows = computed(() => {
  const departmentMap = new Map()
  dailyEmployeeRows.value.forEach((employee) => {
    const deptName = employee?.deptName || '未分配部门'
    if (!departmentMap.has(deptName)) {
      departmentMap.set(deptName, {
        deptName,
        totalEmployees: 0,
        normalCount: 0,
        makeupCount: 0,
        abnormalCount: 0,
        leaveOrDayoffCount: 0,
        noRecordCount: 0,
        restCount: 0
      })
    }
    const row = departmentMap.get(deptName)
    row.totalEmployees += 1
    switch (employee?.status) {
      case 'normal':
        row.normalCount += 1
        break
      case 'makeup':
        row.makeupCount += 1
        break
      case 'paidLeave':
      case 'unpaidLeave':
      case 'dayoff':
      case 'dayoffHalf':
      case 'legalPaidHoliday':
        row.leaveOrDayoffCount += 1
        break
      case 'noRecord':
        row.noRecordCount += 1
        break
      case 'rest':
        row.restCount += 1
        break
      default:
        row.abnormalCount += 1
        break
    }
  })
  return Array.from(departmentMap.values()).sort((left, right) => {
    if (right.abnormalCount !== left.abnormalCount) return right.abnormalCount - left.abnormalCount
    if (right.noRecordCount !== left.noRecordCount) return right.noRecordCount - left.noRecordCount
    return String(left.deptName).localeCompare(String(right.deptName))
  })
})

const getCurrentMonth = () => {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
}

const getCurrentDate = () => {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

function getDaysInMonth(month) {
  if (!month) return 31
  const parts = month.split('-').map(Number)
  if (parts.length !== 2 || !parts[0] || !parts[1]) return 31
  return new Date(parts[0], parts[1], 0).getDate()
}

function getWeekdayLabel(day) {
  if (!selectedMonth.value) return ''
  const parts = selectedMonth.value.split('-').map(Number)
  if (parts.length !== 2 || !parts[0] || !parts[1]) return ''
  const date = new Date(parts[0], parts[1] - 1, day)
  const labels = ['日', '一', '二', '三', '四', '五', '六']
  return `周${labels[date.getDay()]}`
}

const getStatusOptions = (clockType) => {
  if (clockType === 1) {
    return statusOptions.filter(item => item.value !== 2)
  }
  if (clockType === 2) {
    return statusOptions.filter(item => item.value !== 1)
  }
  return statusOptions
}

const buildDate = (day) => {
  if (!selectedMonth.value) return ''
  const dayStr = String(day).padStart(2, '0')
  return `${selectedMonth.value}-${dayStr}`
}

const buildSegmentDefaults = (clockType) => ({
  clockType,
  enabled: false,
  exists: false,
  status: 0,
  attendanceType: 1,
  remark: '',
  clockTime: ''
})

const resetEditForm = () => {
  editForm.value = {
    employeeId: null,
    employeeName: '',
    date: '',
    segments: [buildSegmentDefaults(1), buildSegmentDefaults(2)]
  }
  editHistory.value = []
  editLocationRisks.value = []
}

const getDayCell = (row, day) => row?.days?.[day - 1] || {}

const getLocationRiskCount = (row, day) => Number(getDayCell(row, day).locationRiskCount || 0)

const hasLocationRisk = (row, day) => getLocationRiskCount(row, day) > 0

const openEditDialog = async (row, day) => {
  if (!showMonthlyTable.value) return
  resetEditForm()
  editSubmitting.value = false
  editForm.value.employeeId = row.employeeId
  editForm.value.employeeName = row.employeeName
  editForm.value.date = buildDate(day)
  editVisible.value = true
  await loadDayDetail()
}

const loadDayDetail = async () => {
  const { employeeId, date } = editForm.value
  if (!employeeId || !date) return
  try {
    const response = await getMonthlyReportDay({ employeeId, date })
    const data = response?.data || {}
    editForm.value.employeeName = data.employeeName || editForm.value.employeeName
    editForm.value.date = data.date || editForm.value.date
    const segments = data.segments || []
    const filled = [buildSegmentDefaults(1), buildSegmentDefaults(2)]
    segments.forEach((segment) => {
      const idx = segment.clockType === 2 ? 1 : 0
      filled[idx] = {
        clockType: segment.clockType,
        enabled: Boolean(segment.exists),
        exists: Boolean(segment.exists),
        status: segment.status ?? 0,
        attendanceType: segment.attendanceType ?? 1,
        remark: segment.remark || '',
        clockTime: segment.clockTime || ''
      }
    })
    editForm.value.segments = filled
    editHistory.value = data.audits || []
    editLocationRisks.value = data.locationRisks || []
  } catch (error) {
    ElMessage.error('获取单日详情失败')
  }
}

const locationRiskDecisionText = (decision) => {
  const map = {
    block: '已拦截',
    review: '复核',
    observe: '观察',
    pass: '通过'
  }
  return map[decision] || decision || '异常'
}

const locationRiskProcessText = (status) => {
  const map = {
    pending: '待处理',
    ignored: '已忽略',
    confirmed: '已确认'
  }
  return map[status] || status || '待处理'
}

const formatLocationRiskFlags = (risk = {}) => {
  const flags = String(risk.riskFlags || '')
    .split(',')
    .map(item => item.trim())
    .filter(Boolean)
  if (flags.some(flag => ['CLIENT_MOCKED', 'MOCK_PROVIDER', 'MOCK_LOCATION_ENABLED', 'MOCK_LOCATION_APP_SELECTED', 'ANDROID_NATIVE_MOCK_LOCATION', 'IOS_SOFTWARE_SIMULATED_LOCATION', 'IOS_IMPOSSIBLE_LOCATION_JUMP', 'IOS_LOCATION_ATTRIBUTE_ANOMALY', 'SERVER_IMPOSSIBLE_LOCATION_JUMP'].includes(flag))) {
    return '检测到模拟定位或开发者模拟定位环境'
  }
  return risk.riskReason || flags.join('、') || '定位环境异常'
}

const updateMonthlyReportRow = (row) => {
  const rows = (monthlyReport.value.rows || []).slice()
  const index = rows.findIndex(item => String(item.employeeId) === String(row.employeeId))
  if (index >= 0) {
    rows.splice(index, 1, row)
  } else {
    rows.push(row)
  }
  monthlyReport.value = { ...monthlyReport.value, rows }
}

const handleSaveEdit = async () => {
  const enabledSegments = editForm.value.segments.filter(segment => segment.enabled)
  if (!enabledSegments.length) {
    ElMessage.warning('请至少启用一个打卡段')
    return
  }
  for (const segment of enabledSegments) {
    if (segment.status === null || segment.status === undefined) {
      ElMessage.warning('请选择考勤状态')
      return
    }
    if (segment.attendanceType === null || segment.attendanceType === undefined) {
      ElMessage.warning('请选择考勤类型')
      return
    }
  }
  editSubmitting.value = true
  try {
    const payload = {
      employeeId: editForm.value.employeeId,
      date: editForm.value.date,
      segments: enabledSegments.map(segment => ({
        clockType: segment.clockType,
        status: segment.status,
        attendanceType: segment.attendanceType,
        remark: segment.remark,
        enabled: true
      }))
    }
    const response = await editMonthlyReport(payload)
    const data = response?.data || {}
    if (data.daysInMonth) {
      monthlyReport.value = { ...monthlyReport.value, daysInMonth: data.daysInMonth }
    }
    if (data.row) {
      updateMonthlyReportRow(data.row)
    }
    if (data.companyStats) {
      companyStats.value = data.companyStats
    }
    if (data.abnormalStats) {
      abnormalStats.value = data.abnormalStats
    }
    await renderAllCharts()
    editVisible.value = false
    ElMessage.success('已保存')
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    editSubmitting.value = false
  }
}

const showMonthlyTable = computed(() => checkPermi(['system:attendance:export']))
const monthlyReportRows = computed(() => monthlyReport.value.rows || [])
const reportDays = computed(() => {
  const days = monthlyReport.value.daysInMonth || getDaysInMonth(selectedMonth.value)
  return Array.from({ length: days }, (_, index) => index + 1)
})

const getDailyStatusTagType = (status) => {
  switch (status) {
    case 'normal':
      return 'success'
    case 'makeup':
      return 'primary'
    case 'late':
    case 'early':
      return 'warning'
    case 'paidLeave':
    case 'unpaidLeave':
    case 'dayoff':
    case 'dayoffHalf':
    case 'legalPaidHoliday':
      return 'info'
    case 'rest':
      return ''
    case 'noRecord':
    case 'missing':
    case 'absent':
    default:
      return 'danger'
  }
}

const renderAllCharts = async () => {
  await nextTick()
  await Promise.all([
    initPieChart(),
    initDeptChart(),
    initAbnormalChart(),
    initGaugeChart()
  ])
}

const loadStatistics = async () => {
  const [companyRes, abnormalRes] = await Promise.allSettled([
    getCompanyStatistics(selectedMonth.value),
    getAbnormalStatistics(selectedMonth.value)
  ])
  companyStats.value = companyRes.status === 'fulfilled' ? (companyRes.value.data || {}) : {}
  abnormalStats.value = abnormalRes.status === 'fulfilled' ? (abnormalRes.value.data || {}) : {}
  await renderAllCharts()
}

const loadDailyStatistics = async () => {
  try {
    const response = await getCompanyDailyStatistics(selectedDate.value)
    dailyStats.value = response?.data || {}
  } catch (error) {
    dailyStats.value = {}
    ElMessage.error('获取单日考勤统计失败')
  }
}

const loadMonthlyReport = async () => {
  if (!showMonthlyTable.value) {
    monthlyReport.value = { rows: [], daysInMonth: getDaysInMonth(selectedMonth.value) }
    return
  }
  monthlyLoading.value = true
  try {
    const response = await getMonthlyReport({ month: selectedMonth.value })
    monthlyReport.value = response?.data || { rows: [], daysInMonth: getDaysInMonth(selectedMonth.value) }
  } catch (error) {
    monthlyReport.value = { rows: [], daysInMonth: getDaysInMonth(selectedMonth.value) }
  } finally {
    monthlyLoading.value = false
  }
}

const handleQuery = async () => {
  if (isMonthMode.value) {
    await loadStatistics()
    await loadMonthlyReport()
    return
  }
  await loadDailyStatistics()
}

watch(showMonthlyTable, (value) => {
  if (!isMonthMode.value) {
    return
  }
  if (value) {
    loadMonthlyReport()
  } else {
    monthlyReport.value = { rows: [], daysInMonth: getDaysInMonth(selectedMonth.value) }
  }
})

const handleModeChange = async (value) => {
  if (value === 'day' && !canViewDailyMode.value) {
    mode.value = 'month'
    return
  }
  mode.value = value
  await handleQuery()
}

const initPieChart = async () => {
  await ensureEcharts()
  if (!pieChartRef.value) return
  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  const empList = companyStats.value.employeeStatistics || []
  const late = empList.reduce((sum, e) => sum + (e.lateCount || 0), 0)
  const absent = empList.reduce((sum, e) => sum + (e.absentCount || 0), 0)
  const makeup = empList.reduce((sum, e) => sum + (e.makeupCount || 0), 0)
  const total = empList.reduce((sum, e) => sum + (e.totalRecords || 0), 0)
  const normal = Math.max(total - late - absent - makeup, 0)

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c}次 ({d}%)'
    },
    legend: {
      orient: 'vertical',
      right: '5%',
      top: 'center',
      itemWidth: 12,
      itemHeight: 12,
      itemGap: 16,
      textStyle: { fontSize: 13, color: '#64748B' }
    },
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      center: ['35%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 3 },
      label: {
        show: true,
        formatter: '{b}\n{d}%',
        fontSize: 12,
        lineHeight: 18
      },
      emphasis: {
        label: { show: true, fontSize: 15, fontWeight: 'bold' },
        itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.2)' }
      },
      data: [
        { value: normal, name: '正常', itemStyle: { color: '#10B981' } },
        { value: makeup, name: '补卡', itemStyle: { color: '#7C3AED' } },
        { value: late, name: '迟到', itemStyle: { color: '#F59E0B' } },
        { value: absent, name: '缺卡', itemStyle: { color: '#EF4444' } }
      ]
    }]
  }
  pieChart.setOption(option)
}

const initDeptChart = async () => {
  await ensureEcharts()
  if (!deptChartRef.value) return
  if (deptChart) deptChart.dispose()
  deptChart = echarts.init(deptChartRef.value)

  // 从公司统计数据按部门聚合
  const empList = companyStats.value.employeeStatistics || []
  const deptMap = {}
  empList.forEach(emp => {
    const dept = emp.deptName || '未知部门'
    if (!deptMap[dept]) deptMap[dept] = { total: 0, attendance: 0 }
    deptMap[dept].total += (emp.totalRecords || 0)
    deptMap[dept].attendance += ((emp.totalRecords || 0) - (emp.absentCount || 0))
  })

  const deptNames = Object.keys(deptMap)
  const rates = deptNames.map(d => {
    const info = deptMap[d]
    return info.total > 0 ? Math.round(info.attendance / info.total * 100) : 0
  })

  const option = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: '{b}: {c}%' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      data: deptNames.length ? deptNames : ['暂无数据'],
      axisLabel: { fontSize: 12, color: '#64748B' }
    },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
    series: [{
      name: '出勤率',
      type: 'bar',
      data: rates.length ? rates : [0],
      barWidth: 32,
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#3B82F6' },
          { offset: 1, color: '#2563EB' }
        ])
      }
    }]
  }
  deptChart.setOption(option)
}

const initAbnormalChart = async () => {
  await ensureEcharts()
  if (!abnormalChartRef.value) return
  if (abnormalChart) abnormalChart.dispose()
  abnormalChart = echarts.init(abnormalChartRef.value)

  const list = (abnormalStats.value.abnormalStatistics || []).slice(0, 8)
  const names = list.map(e => e.employeeName).reverse()
  const lateCounts = list.map(e => e.lateCount || 0).reverse()
  const absentCounts = list.map(e => e.absentCount || 0).reverse()
  const locationRiskCounts = list.map(e => e.locationRiskCount || 0).reverse()

  const option = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { data: ['迟到', '缺卡', '定位异常'], top: 0 },
    grid: { left: '3%', right: '6%', bottom: '3%', top: '12%', containLabel: true },
    xAxis: { type: 'value' },
    yAxis: {
      type: 'category',
      data: names.length ? names : ['暂无数据'],
      axisLabel: { fontSize: 12, color: '#64748B' }
    },
    series: [
      {
        name: '迟到', type: 'bar', stack: 'total',
        data: lateCounts.length ? lateCounts : [0],
        itemStyle: { color: '#F59E0B', borderRadius: [0, 0, 0, 0] }
      },
      {
        name: '缺卡', type: 'bar', stack: 'total',
        data: absentCounts.length ? absentCounts : [0],
        itemStyle: { color: '#EF4444', borderRadius: [0, 0, 0, 0] }
      },
      {
        name: '定位异常', type: 'bar', stack: 'total',
        data: locationRiskCounts.length ? locationRiskCounts : [0],
        itemStyle: { color: '#B91C1C', borderRadius: [0, 4, 4, 0] }
      }
    ]
  }
  abnormalChart.setOption(option)
}

const initGaugeChart = async () => {
  await ensureEcharts()
  if (!gaugeChartRef.value) return
  if (gaugeChart) gaugeChart.dispose()
  gaugeChart = echarts.init(gaugeChartRef.value)

  const empList = companyStats.value.employeeStatistics || []
  const total = empList.reduce((sum, e) => sum + (e.totalRecords || 0), 0)
  const absent = empList.reduce((sum, e) => sum + (e.absentCount || 0), 0)
  const rate = total > 0 ? Math.round((total - absent) / total * 100) : 0

  const option = {
    series: [{
      type: 'gauge',
      startAngle: 220,
      endAngle: -40,
      min: 0,
      max: 100,
      pointer: { show: false },
      progress: {
        show: true,
        overlap: false,
        roundCap: true,
        clip: false,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#2563EB' },
            { offset: 1, color: '#10B981' }
          ])
        }
      },
      axisLine: { lineStyle: { width: 18, color: [[1, '#E2E8F0']] } },
      axisTick: { show: false },
      splitLine: { show: false },
      axisLabel: { show: false },
      title: {
        fontSize: 14,
        color: '#64748B',
        offsetCenter: [0, '70%']
      },
      detail: {
        fontSize: 36,
        fontWeight: 700,
        fontFamily: 'Poppins',
        color: '#0F172A',
        offsetCenter: [0, '10%'],
        formatter: '{value}%'
      },
      data: [{ value: rate, name: '全员出勤率' }]
    }]
  }
  gaugeChart.setOption(option)
}

const handleExportMonthly = () => {
  exportMonthlyReport({ month: selectedMonth.value }).then(response => {
    const url = globalThis.URL.createObjectURL(response)
    const link = document.createElement('a')
    link.href = url
    link.download = `考勤_${selectedMonth.value}.xlsx`
    link.click()
    globalThis.URL.revokeObjectURL(url)
  })
}

let resizeRafId = 0
const handleResize = () => {
  if (resizeRafId) {
    cancelAnimationFrame(resizeRafId)
  }
  resizeRafId = requestAnimationFrame(() => {
    pieChart?.resize()
    deptChart?.resize()
    abnormalChart?.resize()
    gaugeChart?.resize()
    resizeRafId = 0
  })
}

onMounted(() => {
  selectedMonth.value = getCurrentMonth()
  selectedDate.value = getCurrentDate()
  mode.value = 'month'
  handleQuery()
  globalThis.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (resizeRafId) {
    cancelAnimationFrame(resizeRafId)
  }
  pieChart?.dispose()
  deptChart?.dispose()
  abnormalChart?.dispose()
  gaugeChart?.dispose()
  globalThis.removeEventListener('resize', handleResize)
})
</script>

<style scoped lang="scss">
.statistics-container {
  padding: 24px;
  background: var(--page-bg, #F1F5F9);
}

.search-card {
  margin-bottom: 16px;
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));
}

.search-bar-row {
  min-height: 40px;
}

.search-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mode-switch {
  :deep(.el-radio-button__inner) {
    min-width: 88px;
  }
}

.stats-cards {
  margin-bottom: 16px;
}

.stat-card {
  border-radius: 14px;
  transition: all 0.25s ease;
  cursor: pointer;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));

  &:hover {
    transform: translateY(-2px);
    box-shadow: var(--card-shadow-hover, 0 10px 25px rgba(0,0,0,0.08));
  }

  :deep(.el-card__body) {
    padding: 20px;
    display: flex;
    align-items: center;
  }
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  margin-right: 14px;
  flex-shrink: 0;
}

.stat-content {
  flex: 1;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #64748B);
  margin-bottom: 6px;
}

.stat-number {
  font-family: 'Poppins', sans-serif;
  font-size: 26px;
  font-weight: 700;
  color: var(--text-primary, #0F172A);
}

.charts-row {
  margin-bottom: 16px;
}

.chart-card {
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-family: 'Poppins', 'PingFang SC', sans-serif;
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary, #0F172A);
  }
}

.chart-container {
  width: 100%;
  height: 350px;
}

.table-card {
  margin-bottom: 16px;
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: var(--card-shadow, 0 1px 3px rgba(0,0,0,0.04));

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    font-family: 'Poppins', 'PingFang SC', sans-serif;
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary, #0F172A);
  }
}

.daily-section-card {
  :deep(.el-table__header th) {
    background: #F8FAFC;
  }
}

.daily-section-subtitle {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary, #64748B);
}

.monthly-table {
  :deep(.el-table__header th) {
    background: #F8FAFC;
  }

  :deep(.el-table__cell) {
    padding: 6px 4px;
  }
}

.day-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  line-height: 1.1;
}

.day-number {
  font-size: 12px;
  font-weight: 600;
  color: #0F172A;
}

.day-week {
  font-size: 11px;
  color: #94A3B8;
}

.day-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  min-height: 22px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #0F172A;
  cursor: pointer;
  position: relative;
}

.day-cell.has-location-risk {
  box-shadow: inset 0 0 0 1px #DC2626;
}

.location-risk-badge {
  position: absolute;
  bottom: -7px;
  right: -7px;
  min-width: 14px;
  height: 14px;
  padding: 0 4px;
  border-radius: 999px;
  background: #DC2626;
  color: #fff;
  border: 1px solid #fff;
  font-size: 10px;
  font-style: normal;
  line-height: 13px;
  text-align: center;
  box-sizing: border-box;
}

.day-cell.rest {
  background: #DCFCE7;
  color: #EF4444;
}

.day-cell.normal {
  background: #DCFCE7;
}

.day-cell.makeup {
  background: #EDE9FE;
  color: #5B21B6;
}

.day-cell.paidLeave {
  background: #FBCFE8;
}

.day-cell.late {
  background: #FDBA74;
}

.day-cell.early {
  background: #FDBA74;
}

.day-cell.missing {
  background: #BFDBFE;
  color: #1E3A8A;
}

.day-cell.absent {
  background: #DCFCE7;
}

.day-cell.unpaidLeave {
  background: #FEF08A;
}

.day-cell.legalPaidHoliday {
  background: #FED7AA;
}

.day-cell.dayoff {
  color: #EF4444;
}

.day-cell.dayoffHalf {
  background: transparent;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  padding-top: 12px;
  font-size: 12px;
  color: #64748B;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 4px;
  display: inline-block;
}

.legend-dot.rest {
  background: #DCFCE7;
  border: 1px dashed #EF4444;
}

.legend-dot.normal {
  background: #DCFCE7;
}

.legend-dot.makeup {
  background: #EDE9FE;
}

.legend-dot.paidLeave {
  background: #FBCFE8;
}

.legend-dot.late {
  background: #FDBA74;
}

.legend-dot.early {
  background: #FDBA74;
}

.legend-dot.missing {
  background: #BFDBFE;
}

.legend-dot.absent {
  background: #DCFCE7;
}

.legend-dot.unpaidLeave {
  background: #FEF08A;
}

.legend-dot.legalPaidHoliday {
  background: #FED7AA;
}

.legend-dot.dayoff {
  background: transparent;
  border: 1px solid #EF4444;
}

.legend-dot.dayoffHalf {
  background: transparent;
  border: 1px solid #CBD5F5;
}

.edit-meta {
  display: flex;
  gap: 20px;
  font-size: 13px;
  color: #475569;
  margin-bottom: 12px;
}

.segment-card {
  padding: 12px;
  border: 1px solid #E2E8F0;
  border-radius: 10px;
  margin-bottom: 12px;
  background: #F8FAFC;
}

.location-risk-list {
  margin-top: 12px;
  padding: 12px;
  border: 1px solid #FCA5A5;
  border-radius: 10px;
  background: #FEF2F2;
}

.risk-list-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 700;
  color: #991B1B;
}

.risk-item {
  padding: 10px 0;
  border-top: 1px solid #FECACA;
}

.risk-item:first-of-type {
  border-top: 0;
  padding-top: 0;
}

.risk-main,
.risk-sub {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.risk-main {
  font-size: 13px;
  color: #7F1D1D;
}

.risk-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #64748B;
}

.risk-time {
  color: #475569;
}

.risk-reason {
  font-weight: 600;
}

.segment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #0F172A;
  margin-bottom: 8px;
}

.segment-time {
  font-size: 12px;
  font-weight: 400;
  color: #64748B;
}

.audit-list {
  margin-top: 12px;
  max-height: 180px;
  overflow-y: auto;
  padding: 8px 12px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 10px;
}

.audit-item {
  display: flex;
  gap: 10px;
  font-size: 12px;
  color: #475569;
  padding: 6px 0;
  border-bottom: 1px dashed #E2E8F0;
}

.audit-item:last-child {
  border-bottom: none;
}

.audit-time {
  white-space: nowrap;
  color: #94A3B8;
}

.audit-operator {
  white-space: nowrap;
  color: #0F172A;
}

.audit-summary {
  color: #475569;
}

// ========== 响应式适配 ==========
@media (max-width: 768px) {
  .statistics-container { padding: 12px; }

  .search-card { border-radius: 10px; margin-bottom: 12px; }

  .stats-cards { margin-bottom: 12px; }

  .stat-card {
    border-radius: 10px;
    margin-bottom: 8px;

    :deep(.el-card__body) { padding: 14px; }
  }

  .stat-icon { width: 40px; height: 40px; border-radius: 10px; margin-right: 10px; }
  .stat-number { font-size: 20px; }
  .stat-label { font-size: 12px; }

  .chart-card { border-radius: 10px; margin-bottom: 12px; }
  .chart-container { height: 260px; }

  .table-card { border-radius: 10px; margin-bottom: 12px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .statistics-container { padding: 16px; }

  .stat-icon { width: 46px; height: 46px; }
  .stat-number { font-size: 22px; }

  .chart-container { height: 300px; }
}
</style>
