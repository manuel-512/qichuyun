<template>
  <div class="app-container sales-performance-page">
    <el-card class="toolbar-card" shadow="never">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-select v-model="selectedYear" class="year-select" placeholder="选择年份" @change="loadData">
            <el-option v-for="y in years" :key="y" :label="y + '年'" :value="y" />
          </el-select>
          <el-radio-group v-model="activeTab" @change="loadData">
            <el-radio-button label="area">成交面积</el-radio-button>
            <el-radio-button label="amount">成交金额</el-radio-button>
          </el-radio-group>
          <el-radio-group v-model="viewMode">
            <el-radio-button label="visual">可视化</el-radio-button>
            <el-radio-button label="table">明细表</el-radio-button>
          </el-radio-group>
        </div>
        <div class="toolbar-actions">
          <el-button icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
          <el-button type="primary" icon="Plus" @click="handleEdit">设置目标</el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16" class="summary-row">
      <el-col v-for="item in summaryCards" :key="item.key" :xs="12" :sm="12" :md="6">
        <div class="summary-card" :class="'summary-' + item.tone">
          <div class="summary-label">{{ item.label }}</div>
          <div class="summary-value">{{ item.value }}</div>
          <div class="summary-sub">{{ item.sub }}</div>
        </div>
      </el-col>
    </el-row>

    <div v-show="viewMode === 'visual'" v-loading="loading" class="visual-workbench">
      <el-row :gutter="16" class="chart-row">
        <el-col :xs="24" :lg="14">
          <el-card class="panel-card" shadow="never">
            <template #header>
              <div class="panel-header">
                <span>年度完成率排行</span>
                <small>点击柱形可编辑该员工目标</small>
              </div>
            </template>
            <div ref="annualChartRef" class="chart-box"></div>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="10">
          <el-card class="panel-card" shadow="never">
            <template #header>
              <div class="panel-header">
                <span>季度目标与完成</span>
                <small>{{ metricName }} / {{ metricUnit }}</small>
              </div>
            </template>
            <div ref="quarterChartRef" class="chart-box"></div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="16" class="chart-row">
        <el-col :xs="24" :lg="14">
          <el-card class="panel-card" shadow="never">
            <template #header>
              <div class="panel-header">
                <span>季度完成率热力图</span>
                <small>颜色越深，达成度越高</small>
              </div>
            </template>
            <div ref="heatmapChartRef" class="chart-box heatmap-box"></div>
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="10">
          <el-card class="panel-card ranking-card" shadow="never">
            <template #header>
              <div class="panel-header">
                <span>人员业绩卡</span>
                <small>保留编辑、删除操作</small>
              </div>
            </template>
            <div v-if="sortedRows.length" class="ranking-list">
              <div v-for="(row, index) in sortedRows" :key="row.targetId || row.userId" class="ranking-item">
                <div class="rank-number">{{ index + 1 }}</div>
                <div class="rank-main">
                  <div class="rank-name">{{ row.userName }}</div>
                  <el-progress
                    :percentage="toPercent(row.annualRate)"
                    :stroke-width="8"
                    :color="progressColor(row.annualRate)"
                  />
                </div>
                <div class="rank-actions">
                  <div class="rank-value">{{ formatRate(row.annualRate) }}</div>
                  <el-button type="primary" link @click="handleEditRow(row)">编辑</el-button>
                  <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无销售业绩数据" />
          </el-card>
        </el-col>
      </el-row>
    </div>

    <el-card v-show="viewMode === 'table'" class="table-card" shadow="never">
      <template #header>
        <div class="panel-header">
          <span>销售业绩明细</span>
          <small>{{ selectedYear }}年 · {{ metricName }}</small>
        </div>
      </template>
      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column prop="userName" label="员工姓名" width="120" fixed />
        <el-table-column label="一季度" align="center">
          <el-table-column label="目标" width="110">
            <template #default="{ row }">{{ formatNumber(row.q1Target) }}</template>
          </el-table-column>
          <el-table-column label="完成" width="110">
            <template #default="{ row }">{{ formatNumber(row.q1Actual) }}</template>
          </el-table-column>
          <el-table-column label="完成率" width="110">
            <template #default="{ row }">
              <el-tag :type="rateTagType(row.q1Rate)" effect="light">{{ formatRate(row.q1Rate) }}</el-tag>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column label="二季度" align="center">
          <el-table-column label="目标" width="110">
            <template #default="{ row }">{{ formatNumber(row.q2Target) }}</template>
          </el-table-column>
          <el-table-column label="完成" width="110">
            <template #default="{ row }">{{ formatNumber(row.q2Actual) }}</template>
          </el-table-column>
          <el-table-column label="完成率" width="110">
            <template #default="{ row }">
              <el-tag :type="rateTagType(row.q2Rate)" effect="light">{{ formatRate(row.q2Rate) }}</el-tag>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column label="三季度" align="center">
          <el-table-column label="目标" width="110">
            <template #default="{ row }">{{ formatNumber(row.q3Target) }}</template>
          </el-table-column>
          <el-table-column label="完成" width="110">
            <template #default="{ row }">{{ formatNumber(row.q3Actual) }}</template>
          </el-table-column>
          <el-table-column label="完成率" width="110">
            <template #default="{ row }">
              <el-tag :type="rateTagType(row.q3Rate)" effect="light">{{ formatRate(row.q3Rate) }}</el-tag>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column label="四季度" align="center">
          <el-table-column label="目标" width="110">
            <template #default="{ row }">{{ formatNumber(row.q4Target) }}</template>
          </el-table-column>
          <el-table-column label="完成" width="110">
            <template #default="{ row }">{{ formatNumber(row.q4Actual) }}</template>
          </el-table-column>
          <el-table-column label="完成率" width="110">
            <template #default="{ row }">
              <el-tag :type="rateTagType(row.q4Rate)" effect="light">{{ formatRate(row.q4Rate) }}</el-tag>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column label="年度总计" align="center">
          <el-table-column label="目标" width="120">
            <template #default="{ row }">{{ formatNumber(row.annualTarget) }}</template>
          </el-table-column>
          <el-table-column label="完成" width="120">
            <template #default="{ row }">{{ formatNumber(row.annualActual) }}</template>
          </el-table-column>
          <el-table-column label="完成率" width="110">
            <template #default="{ row }">
              <el-tag :type="rateTagType(row.annualRate)" effect="light">{{ formatRate(row.annualRate) }}</el-tag>
            </template>
          </el-table-column>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEditRow(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="700px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="员工" required>
          <el-select v-model="form.userId" placeholder="选择员工" :disabled="lockEmployeeSelect" @change="handleUserChange" style="width:100%">
            <el-option v-for="u in userList" :key="u.userId" :label="u.userName" :value="u.userId" />
          </el-select>
        </el-form-item>

        <el-divider content-position="left">一季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q1AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q1AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">二季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q2AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q2AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">三季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q3AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q3AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">四季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q4AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q4AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">年度总目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.annualAreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.annualAmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { getSalesPerformanceData, getMarketingUsers, saveSalesTarget, deleteSalesTarget } from '@/api/system/salesPerformance'
import { getEcharts } from '@/utils/lazy-loaders'

const quarterLabels = ['一季度', '二季度', '三季度', '四季度']
const quarterKeys = ['q1', 'q2', 'q3', 'q4']

export default {
  name: 'SalesPerformance',
  data() {
    return {
      loading: false,
      saving: false,
      selectedYear: new Date().getFullYear(),
      years: [2024, 2025, 2026, 2027],
      activeTab: 'area',
      viewMode: 'visual',
      tableData: [],
      userList: [],
      targetFormCache: {},
      dialogVisible: false,
      lockEmployeeSelect: false,
      form: {},
      echarts: null,
      annualChart: null,
      quarterChart: null,
      heatmapChart: null,
      resizeRafId: 0
    }
  },

  computed: {
    metricName() {
      return this.activeTab === 'area' ? '成交面积' : '成交金额'
    },
    metricUnit() {
      return this.activeTab === 'area' ? '㎡' : '万元'
    },
    sortedRows() {
      return this.tableData
        .slice()
        .sort((left, right) => this.toNumber(right.annualRate) - this.toNumber(left.annualRate))
    },
    quarterTotals() {
      return quarterKeys.map((key, index) => ({
        label: quarterLabels[index],
        target: this.sumBy(`${key}Target`),
        actual: this.sumBy(`${key}Actual`),
        rate: this.calcRate(this.sumBy(`${key}Actual`), this.sumBy(`${key}Target`))
      }))
    },
    summaryCards() {
      const annualTarget = this.sumBy('annualTarget')
      const annualActual = this.sumBy('annualActual')
      const annualRate = this.calcRate(annualActual, annualTarget)
      const reachedCount = this.tableData.filter(row => this.toNumber(row.annualRate) >= 100).length
      const topRow = this.sortedRows[0]
      return [
        {
          key: 'target',
          label: `年度目标（${this.metricUnit}）`,
          value: this.formatNumber(annualTarget),
          sub: `${this.tableData.length} 名招商人员`,
          tone: 'blue'
        },
        {
          key: 'actual',
          label: `年度完成（${this.metricUnit}）`,
          value: this.formatNumber(annualActual),
          sub: `${this.metricName}累计完成`,
          tone: 'green'
        },
        {
          key: 'rate',
          label: '年度完成率',
          value: this.formatRate(annualRate),
          sub: `${reachedCount} 人已达标`,
          tone: annualRate >= 100 ? 'green' : 'amber'
        },
        {
          key: 'top',
          label: '当前领先',
          value: topRow ? topRow.userName : '-',
          sub: topRow ? `完成率 ${this.formatRate(topRow.annualRate)}` : '暂无数据',
          tone: 'red'
        }
      ]
    },
    dialogTitle() {
      if (this.lockEmployeeSelect || this.form.targetId) {
        return '编辑目标'
      }
      return '设置员工目标'
    }
  },

  watch: {
    viewMode(value) {
      if (value === 'visual') {
        this.renderCharts()
      }
    }
  },

  mounted() {
    this.loadUsers()
    this.loadData()
    window.addEventListener('resize', this.handleResize)
  },

  beforeUnmount() {
    if (this.resizeRafId) {
      cancelAnimationFrame(this.resizeRafId)
    }
    this.disposeCharts()
    window.removeEventListener('resize', this.handleResize)
  },

  methods: {
    async loadUsers() {
      try {
        const res = await getMarketingUsers()
        this.userList = res.data || []
      } catch (error) {
        this.$modal.msgError('加载员工列表失败')
      }
    },

    async loadData() {
      this.loading = true
      try {
        const activeType = this.activeTab
        const otherType = activeType === 'area' ? 'amount' : 'area'
        const [activeRes, otherRes] = await Promise.all([
          getSalesPerformanceData(this.selectedYear, activeType),
          getSalesPerformanceData(this.selectedYear, otherType).catch(() => ({ data: [] }))
        ])
        const activeRows = activeRes.data || []
        const otherRows = otherRes.data || []
        this.tableData = activeRows
        this.targetFormCache = this.buildTargetFormCache(activeRows, activeType, otherRows, otherType)
        this.renderCharts()
      } catch (error) {
        this.tableData = []
        this.targetFormCache = {}
        this.$modal.msgError('加载数据失败')
        this.renderCharts()
      } finally {
        this.loading = false
      }
    },

    buildTargetFormCache(activeRows, activeType, otherRows, otherType) {
      const cache = {}
      const fill = (rows, type) => {
        rows.forEach(row => {
          const key = row.targetId || row.userId
          if (!key) return
          const current = cache[key] || {
            targetId: row.targetId,
            userId: row.userId,
            userName: row.userName,
            year: this.selectedYear
          }
          const prefix = type === 'area' ? 'Area' : 'Amount'
          current[`q1${prefix}Target`] = this.toNumber(row.q1Target)
          current[`q2${prefix}Target`] = this.toNumber(row.q2Target)
          current[`q3${prefix}Target`] = this.toNumber(row.q3Target)
          current[`q4${prefix}Target`] = this.toNumber(row.q4Target)
          current[`annual${prefix}Target`] = this.toNumber(row.annualTarget)
          cache[key] = current
        })
      }
      fill(activeRows, activeType)
      fill(otherRows, otherType)
      return cache
    },

    createEmptyForm() {
      return {
        year: this.selectedYear,
        q1AreaTarget: 0,
        q2AreaTarget: 0,
        q3AreaTarget: 0,
        q4AreaTarget: 0,
        annualAreaTarget: 0,
        q1AmountTarget: 0,
        q2AmountTarget: 0,
        q3AmountTarget: 0,
        q4AmountTarget: 0,
        annualAmountTarget: 0
      }
    },

    handleEdit() {
      this.form = this.createEmptyForm()
      this.lockEmployeeSelect = false
      this.dialogVisible = true
    },

    handleEditRow(row) {
      const key = row.targetId || row.userId
      this.form = {
        ...this.createEmptyForm(),
        ...(this.targetFormCache[key] || {}),
        targetId: row.targetId,
        userId: row.userId,
        userName: row.userName,
        year: this.selectedYear
      }
      this.lockEmployeeSelect = true
      this.dialogVisible = true
    },

    handleUserChange(userId) {
      const user = this.userList.find(u => u.userId === userId)
      const existing = Object.values(this.targetFormCache).find(item => String(item.userId) === String(userId))
      if (existing) {
        this.form = {
          ...this.createEmptyForm(),
          ...existing,
          userId,
          userName: user ? user.userName : existing.userName,
          year: this.selectedYear
        }
        return
      }
      this.form = {
        ...this.createEmptyForm(),
        userId,
        userName: user ? user.userName : '',
        year: this.selectedYear
      }
    },

    async handleSave() {
      if (!this.form.userId) {
        this.$modal.msgWarning('请选择员工')
        return
      }
      this.saving = true
      try {
        const isUpdate = !!this.form.targetId
        await saveSalesTarget(this.form)
        this.$modal.msgSuccess(isUpdate ? '目标已更新' : '目标已保存')
        this.dialogVisible = false
        await this.loadData()
      } catch (error) {
        console.error('保存失败:', error)
        this.$modal.msgError(error.msg || error.message || '保存失败')
      } finally {
        this.saving = false
      }
    },

    handleDelete(row) {
      this.$modal.confirm('确定删除该员工的销售目标吗?').then(async () => {
        try {
          await deleteSalesTarget(row.targetId)
          this.$modal.msgSuccess('删除成功')
          await this.loadData()
        } catch (error) {
          this.$modal.msgError('删除失败')
        }
      })
    },

    async ensureEcharts() {
      if (!this.echarts) {
        this.echarts = await getEcharts()
      }
    },

    renderCharts() {
      if (this.viewMode !== 'visual') return
      this.$nextTick(async () => {
        await this.ensureEcharts()
        this.renderAnnualChart()
        this.renderQuarterChart()
        this.renderHeatmapChart()
      })
    },

    renderAnnualChart() {
      const el = this.$refs.annualChartRef
      if (!el || !this.echarts) return
      if (!this.annualChart) {
        this.annualChart = this.echarts.init(el)
      }
      const rows = this.sortedRows.slice(0, 12).reverse()
      const option = rows.length ? {
        tooltip: {
          trigger: 'axis',
          axisPointer: { type: 'shadow' },
          formatter: params => {
            const item = params[0]
            const row = rows[item.dataIndex]
            return `${row.userName}<br/>完成率：${this.formatRate(row.annualRate)}<br/>完成：${this.formatNumber(row.annualActual)} ${this.metricUnit}<br/>目标：${this.formatNumber(row.annualTarget)} ${this.metricUnit}`
          }
        },
        grid: { left: 72, right: 28, top: 24, bottom: 24 },
        xAxis: {
          type: 'value',
          max: value => Math.max(100, Math.ceil(value.max / 20) * 20),
          axisLabel: { formatter: '{value}%' },
          splitLine: { lineStyle: { color: '#E5E7EB' } }
        },
        yAxis: {
          type: 'category',
          data: rows.map(row => row.userName),
          axisTick: { show: false },
          axisLabel: { color: '#475569' }
        },
        series: [{
          name: '完成率',
          type: 'bar',
          barWidth: 16,
          data: rows.map(row => this.toNumber(row.annualRate)),
          label: {
            show: true,
            position: 'right',
            formatter: ({ value }) => `${this.formatNumber(value)}%`,
            color: '#475569'
          },
          itemStyle: {
            borderRadius: [0, 8, 8, 0],
            color: params => this.progressColor(params.value)
          }
        }]
      } : this.emptyChartOption('暂无年度完成率数据')
      this.annualChart.setOption(option, true)
      this.annualChart.off('click')
      this.annualChart.on('click', params => {
        const row = rows[params.dataIndex]
        if (row) this.handleEditRow(row)
      })
    },

    renderQuarterChart() {
      const el = this.$refs.quarterChartRef
      if (!el || !this.echarts) return
      if (!this.quarterChart) {
        this.quarterChart = this.echarts.init(el)
      }
      const hasData = this.quarterTotals.some(item => item.target > 0 || item.actual > 0)
      const option = hasData ? {
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        legend: { top: 0, data: ['目标', '完成'] },
        grid: { left: 46, right: 18, top: 48, bottom: 30 },
        xAxis: {
          type: 'category',
          data: this.quarterTotals.map(item => item.label),
          axisTick: { show: false },
          axisLabel: { color: '#475569' }
        },
        yAxis: {
          type: 'value',
          axisLabel: { color: '#64748B' },
          splitLine: { lineStyle: { color: '#E5E7EB' } }
        },
        series: [
          {
            name: '目标',
            type: 'bar',
            barWidth: 18,
            data: this.quarterTotals.map(item => item.target),
            itemStyle: { color: '#2563EB', borderRadius: [6, 6, 0, 0] }
          },
          {
            name: '完成',
            type: 'bar',
            barWidth: 18,
            data: this.quarterTotals.map(item => item.actual),
            itemStyle: { color: '#10B981', borderRadius: [6, 6, 0, 0] }
          }
        ]
      } : this.emptyChartOption('暂无季度目标与完成数据')
      this.quarterChart.setOption(option, true)
    },

    renderHeatmapChart() {
      const el = this.$refs.heatmapChartRef
      if (!el || !this.echarts) return
      if (!this.heatmapChart) {
        this.heatmapChart = this.echarts.init(el)
      }
      const rows = this.sortedRows.slice(0, 12)
      const data = []
      rows.forEach((row, yIndex) => {
        quarterKeys.forEach((key, xIndex) => {
          data.push([xIndex, yIndex, this.toNumber(row[`${key}Rate`])])
        })
      })
      const option = rows.length ? {
        tooltip: {
          position: 'top',
          formatter: params => {
            const row = rows[params.value[1]]
            return `${row.userName} · ${quarterLabels[params.value[0]]}<br/>完成率：${this.formatRate(params.value[2])}`
          }
        },
        grid: { left: 72, right: 24, top: 28, bottom: 44 },
        xAxis: {
          type: 'category',
          data: quarterLabels,
          splitArea: { show: true },
          axisLabel: { color: '#475569' }
        },
        yAxis: {
          type: 'category',
          data: rows.map(row => row.userName),
          splitArea: { show: true },
          axisLabel: { color: '#475569' }
        },
        visualMap: {
          min: 0,
          max: 120,
          calculable: false,
          orient: 'horizontal',
          left: 'center',
          bottom: 0,
          inRange: { color: ['#FEE2E2', '#FEF3C7', '#BBF7D0', '#0EA5E9'] }
        },
        series: [{
          name: '完成率',
          type: 'heatmap',
          data,
          label: {
            show: true,
            formatter: params => `${Math.round(params.value[2])}%`,
            color: '#0F172A'
          },
          emphasis: {
            itemStyle: { shadowBlur: 8, shadowColor: 'rgba(15,23,42,0.18)' }
          }
        }]
      } : this.emptyChartOption('暂无季度完成率数据')
      this.heatmapChart.setOption(option, true)
      this.heatmapChart.off('click')
      this.heatmapChart.on('click', params => {
        const row = rows[params.value?.[1]]
        if (row) this.handleEditRow(row)
      })
    },

    emptyChartOption(text) {
      return {
        title: {
          text,
          left: 'center',
          top: 'middle',
          textStyle: { color: '#94A3B8', fontSize: 14, fontWeight: 500 }
        },
        xAxis: { show: false },
        yAxis: { show: false },
        series: []
      }
    },

    disposeCharts() {
      this.annualChart?.dispose()
      this.quarterChart?.dispose()
      this.heatmapChart?.dispose()
      this.annualChart = null
      this.quarterChart = null
      this.heatmapChart = null
    },

    handleResize() {
      if (this.resizeRafId) {
        cancelAnimationFrame(this.resizeRafId)
      }
      this.resizeRafId = requestAnimationFrame(() => {
        this.annualChart?.resize()
        this.quarterChart?.resize()
        this.heatmapChart?.resize()
        this.resizeRafId = 0
      })
    },

    sumBy(key) {
      return this.tableData.reduce((sum, row) => sum + this.toNumber(row[key]), 0)
    },

    calcRate(actual, target) {
      return target > 0 ? actual / target * 100 : 0
    },

    toNumber(value) {
      const number = Number(value)
      return Number.isFinite(number) ? number : 0
    },

    toPercent(value) {
      return Math.max(0, Math.min(100, Math.round(this.toNumber(value))))
    },

    formatNumber(value) {
      return this.toNumber(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 0,
        maximumFractionDigits: 2
      })
    },

    formatRate(value) {
      return `${this.formatNumber(value)}%`
    },

    progressColor(value) {
      const rate = this.toNumber(value)
      if (rate >= 100) return '#10B981'
      if (rate >= 80) return '#F59E0B'
      return '#EF4444'
    },

    rateTagType(value) {
      const rate = this.toNumber(value)
      if (rate >= 100) return 'success'
      if (rate >= 80) return 'warning'
      if (rate > 0) return 'danger'
      return 'info'
    }
  }
}
</script>

<style scoped lang="scss">
.sales-performance-page {
  padding: 20px 24px 28px;
  background: var(--page-bg, #F5F5F8);
}

.toolbar-card,
.panel-card,
.table-card {
  border: 1px solid var(--card-border, #E8E6EF);
  border-radius: var(--card-radius, 14px);
}

.toolbar-card {
  margin-bottom: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.toolbar-left,
.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.year-select {
  width: 140px;
}

.summary-row {
  margin-bottom: 16px;
}

.summary-card {
  min-height: 118px;
  padding: 18px;
  margin-bottom: 12px;
  border-radius: var(--card-radius, 14px);
  background: #fff;
  border: 1px solid var(--card-border, #E8E6EF);
  box-shadow: var(--card-shadow);
}

.summary-label {
  font-size: 13px;
  color: var(--text-secondary, #746D80);
  margin-bottom: 10px;
}

.summary-value {
  font-family: Poppins, PingFang SC, sans-serif;
  font-size: 26px;
  line-height: 1.2;
  font-weight: 700;
  color: var(--text-primary, #24202D);
  word-break: break-all;
}

.summary-sub {
  margin-top: 8px;
  font-size: 12px;
  color: #94A3B8;
}

.summary-blue {
  border-top: 3px solid var(--brand-primary, #7656E8);
}

.summary-green {
  border-top: 3px solid #10B981;
}

.summary-amber {
  border-top: 3px solid #F59E0B;
}

.summary-red {
  border-top: 3px solid #EF4444;
}

.chart-row {
  margin-bottom: 16px;
}

.panel-card {
  margin-bottom: 16px;

  :deep(.el-card__header) {
    padding: 14px 18px;
  }
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary, #24202D);
}

.panel-header small {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary, #746D80);
}

.chart-box {
  width: 100%;
  height: 360px;
}

.heatmap-box {
  height: 380px;
}

.ranking-card {
  min-height: 466px;
}

.ranking-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.ranking-item {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr) 88px;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--card-border, #E8E6EF);
  border-radius: 10px;
  background: #FAF9FC;
}

.rank-number {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #F0ECFD;
  color: #6242D2;
  font-weight: 700;
  font-size: 13px;
}

.rank-main {
  min-width: 0;
}

.rank-name {
  margin-bottom: 8px;
  color: var(--text-primary, #24202D);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rank-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}

.rank-value {
  font-family: Poppins, sans-serif;
  font-weight: 700;
  color: var(--text-primary, #24202D);
}

.table-card {
  margin-bottom: 16px;
}

@media (max-width: 768px) {
  .sales-performance-page {
    padding: 12px;
  }

  .toolbar,
  .toolbar-left,
  .toolbar-actions {
    align-items: stretch;
    width: 100%;
  }

  .year-select,
  .toolbar-actions .el-button {
    width: 100%;
  }

  .chart-box,
  .heatmap-box {
    height: 300px;
  }

  .panel-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .ranking-item {
    grid-template-columns: 30px minmax(0, 1fr);
  }

  .rank-actions {
    grid-column: 2;
    flex-direction: row;
    justify-content: flex-end;
  }
}
</style>
