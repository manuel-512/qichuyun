<template>
  <div class="app-container">
    <!-- 顶部筛选栏 -->
    <div class="filter-bar">
      <el-date-picker
        v-model="queryMonth"
        type="month"
        placeholder="选择月份"
        format="YYYY-MM"
        value-format="YYYY-MM"
        @change="handleMonthChange"
        style="width: 160px;"
      />
      <el-button type="primary" @click="handleQuery">查询</el-button>
      <el-button type="warning" plain @click="handleExport">导出</el-button>
    </div>

    <!-- 统计卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-value">{{ stats.headCount }}</div>
        <div class="stat-label">发薪人数</div>
      </div>
      <div class="stat-card">
        <div class="stat-value total">{{ formatMoney(stats.totalSalary) }}</div>
        <div class="stat-label">工资总额</div>
      </div>
      <div class="stat-card">
        <div class="stat-value avg">{{ formatMoney(stats.avgSalary) }}</div>
        <div class="stat-label">平均工资</div>
      </div>
      <div class="stat-card">
        <div class="stat-value max">{{ formatMoney(stats.maxSalary) }}</div>
        <div class="stat-label">最高工资</div>
      </div>
      <div class="stat-card">
        <div class="stat-value min">{{ formatMoney(stats.minSalary) }}</div>
        <div class="stat-label">最低工资</div>
      </div>
    </div>

    <!-- 部门对比图表 -->
    <div class="chart-card">
      <div class="card-header">部门工资对比</div>
      <div ref="chartRef" class="chart-container"></div>
    </div>

    <!-- 工资明细列表 -->
    <div class="table-card">
      <div class="card-header">工资明细</div>
      <el-table v-loading="loading" :data="salaryList" size="small" stripe>
        <el-table-column label="员工姓名" prop="employeeName" min-width="100" />
        <el-table-column label="部门" prop="deptName" min-width="120" show-overflow-tooltip />
        <el-table-column label="底薪" prop="baseSalary" min-width="90" align="right">
          <template #default="{ row }">{{ formatMoney(row.baseSalary) }}</template>
        </el-table-column>
        <el-table-column label="出勤" min-width="70" align="center">
          <template #default="{ row }">{{ row.actualDays }}/{{ row.requiredDays }}</template>
        </el-table-column>
        <el-table-column label="考勤扣款" prop="attendanceDeduction" min-width="90" align="right">
          <template #default="{ row }">
            <span :style="{ color: row.attendanceDeduction > 0 ? '#EF4444' : '' }">
              {{ row.attendanceDeduction > 0 ? '-' : '' }}{{ formatMoney(row.attendanceDeduction) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="加班费" prop="overtimePay" min-width="90" align="right">
          <template #default="{ row }">{{ formatMoney(row.overtimePay) }}</template>
        </el-table-column>
        <el-table-column label="个税" prop="tax" min-width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.tax) }}</template>
        </el-table-column>
        <el-table-column label="实发工资" prop="netSalary" min-width="100" align="right">
          <template #default="{ row }">
            <span style="font-weight: 600; color: #2563EB;">{{ formatMoney(row.netSalary) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleDetail(row)">详情</el-button>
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
    </div>

    <!-- 工资详情对话框 -->
    <el-dialog v-model="detailVisible" title="工资详情" width="600px">
      <el-descriptions :column="2" border size="small" v-if="detailData">
        <el-descriptions-item label="员工姓名">{{ detailData.employeeName }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ detailData.deptName }}</el-descriptions-item>
        <el-descriptions-item label="月份">{{ detailData.month }}</el-descriptions-item>
        <el-descriptions-item label="底薪">{{ formatMoney(detailData.baseSalary) }}</el-descriptions-item>
        <el-descriptions-item label="应出勤天数">{{ detailData.requiredDays }}天</el-descriptions-item>
        <el-descriptions-item label="实际出勤天数">{{ detailData.actualDays }}天</el-descriptions-item>
        <el-descriptions-item label="日薪">{{ formatMoney(detailData.dailySalary) }}</el-descriptions-item>
        <el-descriptions-item label="考勤工资">{{ formatMoney(detailData.attendanceSalary) }}</el-descriptions-item>
        <el-descriptions-item label="迟到次数">{{ detailData.lateCount }}次</el-descriptions-item>
        <el-descriptions-item label="早退次数">{{ detailData.earlyLeaveCount }}次</el-descriptions-item>
        <el-descriptions-item label="缺卡次数">{{ detailData.missedPunchCount }}次</el-descriptions-item>
        <el-descriptions-item label="考勤扣款">
          <span style="color: #EF4444;">-{{ formatMoney(detailData.attendanceDeduction) }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="工作日加班">{{ detailData.workdayOvertimeHours }}h</el-descriptions-item>
        <el-descriptions-item label="周末加班">{{ detailData.weekendOvertimeHours }}h</el-descriptions-item>
        <el-descriptions-item label="节假日加班">{{ detailData.holidayOvertimeHours }}h</el-descriptions-item>
        <el-descriptions-item label="加班费">{{ formatMoney(detailData.overtimePay) }}</el-descriptions-item>
        <el-descriptions-item label="社保">{{ formatMoney(detailData.socialInsurance) }}</el-descriptions-item>
        <el-descriptions-item label="公积金">{{ formatMoney(detailData.housingFund) }}</el-descriptions-item>
        <el-descriptions-item label="应税收入">{{ formatMoney(detailData.taxableIncome) }}</el-descriptions-item>
        <el-descriptions-item label="个税">{{ formatMoney(detailData.tax) }}</el-descriptions-item>
        <el-descriptions-item label="实发工资" :span="2">
          <span style="font-size: 18px; font-weight: 700; color: #2563EB;">{{ formatMoney(detailData.netSalary) }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="SalaryReport">
import { companyReport, companyStatistics, deptStatistics } from '@/api/salary/report'
import { getEcharts } from '@/utils/lazy-loaders'

const { proxy } = getCurrentInstance()

const queryMonth = ref('')
const loading = ref(false)
const salaryList = ref([])
const total = ref(0)
const queryParams = reactive({ pageNum: 1, pageSize: 20 })

const stats = reactive({
  headCount: 0,
  totalSalary: 0,
  avgSalary: 0,
  maxSalary: 0,
  minSalary: 0
})

const detailVisible = ref(false)
const detailData = ref(null)
const chartRef = ref(null)
let chartInstance = null
let echarts = null

async function ensureEcharts() {
  if (!echarts) {
    echarts = await getEcharts()
  }
}

/** 初始化默认月份为上月 */
function initMonth() {
  const now = new Date()
  now.setMonth(now.getMonth() - 1)
  const y = now.getFullYear()
  const m = String(now.getMonth() + 1).padStart(2, '0')
  queryMonth.value = `${y}-${m}`
}

/** 格式化金额 */
function formatMoney(val) {
  if (val == null || val === '') return '0.00'
  return Number(val).toFixed(2).replaceAll(/\B(?=(\d{3})+(?!\d))/g, ',')
}

/** 月份切换 */
function handleMonthChange() {
  handleQuery()
}

/** 查询 */
function handleQuery() {
  getList()
  getStatistics()
  getDeptChart()
}

/** 获取工资列表 */
function getList() {
  loading.value = true
  companyReport({ month: queryMonth.value, ...queryParams }).then(res => {
    salaryList.value = res.rows
    total.value = res.total
  }).finally(() => {
    loading.value = false
  })
}

/** 获取统计数据 */
function getStatistics() {
  companyStatistics(queryMonth.value).then(res => {
    const d = res.data || {}
    stats.headCount = d.headCount || 0
    stats.totalSalary = d.totalSalary || 0
    stats.avgSalary = d.avgSalary || 0
    stats.maxSalary = d.maxSalary || 0
    stats.minSalary = d.minSalary || 0
  })
}

/** 获取部门对比图表 */
function getDeptChart() {
  deptStatistics(queryMonth.value).then(res => {
    const list = res.data || []
    renderChart(list)
  })
}

/** 渲染ECharts图表 */
async function renderChart(list) {
  await ensureEcharts()
  if (!chartRef.value) return
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }
  const names = list.map(i => i.dimension)
  const totals = list.map(i => Number(i.totalSalary))
  const avgs = list.map(i => Number(i.avgSalary))

  chartInstance.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { data: ['工资总额', '平均工资'] },
    grid: { left: 60, right: 30, bottom: 40, top: 40 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: names.length > 5 ? 30 : 0 } },
    yAxis: { type: 'value', name: '元' },
    series: [
      { name: '工资总额', type: 'bar', data: totals, itemStyle: { color: '#3B82F6' }, barMaxWidth: 40 },
      { name: '平均工资', type: 'bar', data: avgs, itemStyle: { color: '#10B981' }, barMaxWidth: 40 }
    ]
  })
}

/** 导出 */
function handleExport() {
  proxy.download('salary/report/company/export', { month: queryMonth.value }, `工资报表_${queryMonth.value}.xlsx`)
}

/** 查看详情 */
function handleDetail(row) {
  detailData.value = row
  detailVisible.value = true
}

/** 窗口resize时重绘图表 */
function handleResize() {
  chartInstance && chartInstance.resize()
}

onMounted(() => {
  initMonth()
  handleQuery()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance && chartInstance.dispose()
})
</script>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.stat-cards {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}
.stat-card {
  flex: 1;
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: #334155;
}
.stat-value.total { color: #2563EB; }
.stat-value.avg { color: #8B5CF6; }
.stat-value.max { color: #10B981; }
.stat-value.min { color: #F59E0B; }
.stat-label {
  font-size: 13px;
  color: #94A3B8;
  margin-top: 6px;
}
.chart-card, .table-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.card-header {
  font-size: 16px;
  font-weight: 600;
  color: #1E293B;
  margin-bottom: 16px;
}
.chart-container {
  height: 320px;
}

@media (max-width: 768px) {
  .stat-cards { flex-direction: column; gap: 10px; }
  .stat-card { padding: 14px; }
  .stat-value { font-size: 20px; }
  .stat-label { font-size: 12px; }
  .chart-container { height: 240px; }
  .card-header { font-size: 14px; }
  .filter-bar { flex-wrap: wrap; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .stat-value { font-size: 22px; }
  .chart-container { height: 280px; }
}
</style>
