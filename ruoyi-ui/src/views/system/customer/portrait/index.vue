<template>
  <div class="app-container customer-portrait-dashboard">
    <div class="portrait-header">
      <div>
        <div class="portrait-header__eyebrow">客户管理</div>
        <h2 class="portrait-header__title">客户画像</h2>
      </div>
      <div class="portrait-header__actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>

    <section v-if="false" class="portrait-decision-strip">
      <div>
        <span>客户池规模</span>
        <strong>{{ formatNumber(totalCount) }}</strong>
      </div>
      <div>
        <span>A/B 类占比</span>
        <strong>{{ importantRate }}</strong>
      </div>
      <div>
        <span>签约转化</span>
        <strong>{{ signedRate }}</strong>
      </div>
      <div>
        <span>经营贡献</span>
        <strong>{{ formatNumber(summary.outputValueTotal) }} 万</strong>
      </div>
    </section>

    <el-form ref="queryRef" :model="queryParams" :inline="true" class="portrait-filter">
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="招商主管" prop="createBy">
        <el-input v-model="queryParams.createBy" placeholder="请输入姓名或账号" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="归属部门" prop="deptName">
        <el-input v-model="queryParams.deptName" placeholder="请输入部门" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="台账状态" prop="visitStatus">
        <el-select v-model="queryParams.visitStatus" placeholder="请选择状态" clearable style="width: 150px">
          <el-option label="到访" value="到访" />
          <el-option label="非到访" value="非到访" />
          <el-option label="交付" value="交付" />
          <el-option label="签约" value="签约" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向" prop="intention">
        <el-select v-model="queryParams.intention" placeholder="请选择意向" clearable style="width: 150px">
          <el-option label="高" value="高" />
          <el-option label="一般" value="一般" />
          <el-option label="无" value="无" />
          <el-option label="非本案客户" value="非本案客户" />
        </el-select>
      </el-form-item>
      <el-form-item label="客户分类" prop="customerCategory">
        <el-select v-model="queryParams.customerCategory" placeholder="请选择分类" clearable style="width: 150px">
          <el-option label="A类客户" value="A" />
          <el-option label="B类客户" value="B" />
          <el-option label="C类客户" value="C" />
          <el-option label="D类客户" value="D" />
        </el-select>
      </el-form-item>
      <el-form-item label="来源渠道" prop="visitChannel">
        <el-input v-model="queryParams.visitChannel" placeholder="请输入渠道" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="行业" prop="industryType">
        <el-input v-model="queryParams.industryType" placeholder="请输入行业" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="区域" prop="region">
        <el-input v-model="queryParams.region" placeholder="请输入区域" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
        <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-tabs v-model="activeTab" class="portrait-tabs">
      <el-tab-pane label="客户画像分析" name="portrait">
        <el-row :gutter="14" class="kpi-row">
          <el-col v-for="item in kpiCards" :key="item.key" :xs="12" :sm="8" :md="6" :lg="4">
            <div class="kpi-card">
              <div class="kpi-card__label">{{ item.label }}</div>
              <div class="kpi-card__value">{{ formatNumber(item.value) }}</div>
              <div class="kpi-card__sub">{{ item.sub }}</div>
            </div>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :lg="15">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">客户增长趋势</div>
              </template>
              <div ref="monthlyTrendRef" class="chart-box"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="9">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">台账状态分布</div>
              </template>
              <div ref="statusChartRef" class="chart-box"></div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">来源渠道分析</div>
              </template>
              <div ref="channelChartRef" class="chart-box"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">渠道月度增长</div>
              </template>
              <div ref="channelTrendRef" class="chart-box"></div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :lg="6">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">客户分类分布</div>
              </template>
              <div ref="categoryChartRef" class="chart-box chart-box--compact"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="6">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">意向分布</div>
              </template>
              <div ref="intentionChartRef" class="chart-box chart-box--compact"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="6">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">行业分布</div>
              </template>
              <div ref="industryChartRef" class="chart-box chart-box--compact"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="6">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">需求面积分布</div>
              </template>
              <div ref="areaChartRef" class="chart-box chart-box--compact"></div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="14" class="chart-row">
          <el-col :xs="24" :lg="14">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">区域分布</div>
              </template>
              <div ref="regionChartRef" class="chart-box"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="10">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">经营贡献概览</div>
              </template>
              <div class="contribution-grid">
                <div v-for="item in contributionItems" :key="item.label" class="contribution-item">
                  <span>{{ item.label }}</span>
                  <strong>{{ item.value }}</strong>
                </div>
              </div>
              <el-table :data="regionRankRows" height="226" size="small" class="rank-table">
                <el-table-column label="区域" prop="name" min-width="120" show-overflow-tooltip />
                <el-table-column label="客户数" prop="value" width="90" align="right" />
                <el-table-column label="占比" prop="rate" width="90" align="right" />
              </el-table>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
      <el-tab-pane label="台账状态明细" name="funnel">
        <el-row :gutter="14">
          <el-col :xs="24" :lg="14">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">台账状态分布</div>
              </template>
              <div ref="funnelChartRef" class="chart-box"></div>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="10">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">状态占比</div>
              </template>
              <div class="stage-list">
                <div v-for="item in statusStageRows" :key="item.name" class="stage-item">
                  <div class="stage-item__head">
                    <span>{{ item.name }}</span>
                    <strong>{{ item.value }}</strong>
                  </div>
                  <el-progress :percentage="item.rateValue" :show-text="false" />
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
      <el-tab-pane label="客户排行" name="rank">
        <el-row :gutter="14">
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">行业排行</div>
              </template>
              <el-table :data="industryRankRows" height="360" size="small">
                <el-table-column label="行业" prop="name" min-width="160" show-overflow-tooltip />
                <el-table-column label="客户数" prop="value" width="90" align="right" />
                <el-table-column label="占比" prop="rate" width="90" align="right" />
              </el-table>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="panel-card">
              <template #header>
                <div class="panel-title">渠道排行</div>
              </template>
              <el-table :data="channelRankRows" height="360" size="small">
                <el-table-column label="渠道" prop="name" min-width="160" show-overflow-tooltip />
                <el-table-column label="客户数" prop="value" width="90" align="right" />
                <el-table-column label="占比" prop="rate" width="90" align="right" />
              </el-table>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup name="CustomerPortrait">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { Refresh, RefreshLeft, Search } from '@element-plus/icons-vue'
import { getCustomerPortraitStatistics } from '@/api/system/customer'
import { getEcharts } from '@/utils/lazy-loaders'

const queryRef = ref(null)
const loading = ref(false)
const activeTab = ref('portrait')
const queryParams = reactive({
  customerName: undefined,
  createBy: undefined,
  deptName: undefined,
  visitStatus: undefined,
  intention: undefined,
  customerCategory: undefined,
  visitChannel: undefined,
  industryType: undefined,
  region: undefined
})

const portraitData = ref({
  summary: {},
  statusDistribution: [],
  categoryDistribution: [],
  intentionDistribution: [],
  channelDistribution: [],
  industryDistribution: [],
  regionDistribution: [],
  areaDistribution: [],
  monthlyTrend: [],
  channelTrend: []
})

const monthlyTrendRef = ref(null)
const statusChartRef = ref(null)
const channelChartRef = ref(null)
const channelTrendRef = ref(null)
const categoryChartRef = ref(null)
const intentionChartRef = ref(null)
const industryChartRef = ref(null)
const areaChartRef = ref(null)
const regionChartRef = ref(null)
const funnelChartRef = ref(null)
let echarts = null
const chartInstances = new Map()

const palette = ['#2563eb', '#16a34a', '#f59e0b', '#dc2626', '#7c3aed', '#0891b2', '#64748b', '#db2777']

const summary = computed(() => portraitData.value.summary || {})
const totalCount = computed(() => Number(summary.value.totalCount || 0))
const signedRate = computed(() => totalCount.value ? `${Math.round(Number(summary.value.signedCount || 0) * 1000 / totalCount.value) / 10}%` : '0%')
const importantRate = computed(() => totalCount.value ? `${Math.round(Number(summary.value.importantCount || 0) * 1000 / totalCount.value) / 10}%` : '0%')

const kpiCards = computed(() => [
  { key: 'total', label: '客户总数', value: summary.value.totalCount, sub: '当前筛选范围' },
  { key: 'important', label: 'A/B类客户', value: summary.value.importantCount, sub: `分类占比 ${importantRate.value}` },
  { key: 'highIntention', label: '高意向客户', value: summary.value.highIntentionCount, sub: '意向=高' },
  { key: 'visited', label: '已到访', value: summary.value.visitedCount, sub: '台账状态=到访' },
  { key: 'signed', label: '已签约', value: summary.value.signedCount, sub: `签约占比 ${signedRate.value}` },
  { key: 'pool', label: '公海客户', value: summary.value.poolCount, sub: '待认领客户' }
])

const contributionItems = computed(() => [
  { label: '需求面积合计', value: `${formatNumber(summary.value.requiredAreaTotal)} ㎡` },
  { label: '平均需求面积', value: `${formatNumber(Math.round(Number(summary.value.requiredAreaAvg || 0)))} ㎡` },
  { label: '产值合计', value: `${formatNumber(summary.value.outputValueTotal)} 万` },
  { label: '税收合计', value: `${formatNumber(summary.value.taxRevenueTotal)} 万` },
  { label: '累计到访', value: `${formatNumber(summary.value.visitCountTotal)} 次` }
])

const statusStageRows = computed(() => withRate(portraitData.value.statusDistribution))
const regionRankRows = computed(() => withRate(portraitData.value.regionDistribution).slice(0, 8))
const industryRankRows = computed(() => withRate(portraitData.value.industryDistribution).slice(0, 12))
const channelRankRows = computed(() => withRate(portraitData.value.channelDistribution).slice(0, 12))

watch(activeTab, () => nextTick(renderCharts))

onMounted(() => {
  loadData()
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  chartInstances.forEach(chart => chart.dispose())
  chartInstances.clear()
})

function handleQuery() {
  loadData()
}

function resetQuery() {
  queryRef.value?.resetFields()
  loadData()
}

async function loadData() {
  loading.value = true
  try {
    const response = await getCustomerPortraitStatistics(cleanQueryParams())
    portraitData.value = normalizePortraitData(response?.data || {})
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function cleanQueryParams() {
  return Object.fromEntries(Object.entries(queryParams).filter(([, value]) => value !== undefined && value !== null && value !== ''))
}

function normalizePortraitData(data) {
  return {
    summary: data.summary || {},
    statusDistribution: normalizeList(data.statusDistribution),
    categoryDistribution: normalizeList(data.categoryDistribution),
    intentionDistribution: normalizeList(data.intentionDistribution),
    channelDistribution: normalizeList(data.channelDistribution),
    industryDistribution: normalizeList(data.industryDistribution),
    regionDistribution: normalizeList(data.regionDistribution),
    areaDistribution: normalizeList(data.areaDistribution),
    monthlyTrend: Array.isArray(data.monthlyTrend) ? data.monthlyTrend : [],
    channelTrend: Array.isArray(data.channelTrend) ? data.channelTrend : []
  }
}

function normalizeList(list) {
  return Array.isArray(list)
    ? list.map(item => ({ name: item.name || item.channel || item.month || '未填写', value: Number(item.value || 0) }))
    : []
}

async function ensureEcharts() {
  if (!echarts) echarts = await getEcharts()
}

async function renderCharts() {
  await ensureEcharts()
  renderMonthlyTrend()
  renderStatusChart()
  renderChannelChart()
  renderChannelTrend()
  renderCategoryChart()
  renderIntentionChart()
  renderIndustryChart()
  renderAreaChart()
  renderRegionChart()
  renderFunnelChart()
}

function getChart(key, el) {
  if (!el) return null
  if (!chartInstances.has(key)) {
    chartInstances.set(key, echarts.init(el))
  }
  return chartInstances.get(key)
}

function renderMonthlyTrend() {
  const rows = portraitData.value.monthlyTrend || []
  setOption('monthly', monthlyTrendRef.value, {
    color: [palette[0], palette[1], palette[2]],
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { left: 36, right: 18, top: 44, bottom: 28 },
    xAxis: { type: 'category', data: rows.map(item => item.month), axisTick: { show: false } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    series: [
      { name: '新增客户', type: 'bar', barMaxWidth: 28, data: rows.map(item => Number(item.totalCount || 0)) },
      { name: 'A/B类客户', type: 'line', smooth: true, data: rows.map(item => Number(item.importantCount || 0)) },
      { name: '签约客户', type: 'line', smooth: true, data: rows.map(item => Number(item.dealCount || 0)) }
    ]
  })
}

function renderStatusChart() {
  const rows = portraitData.value.statusDistribution
  setOption('status', statusChartRef.value, pieOption(rows, '台账状态'))
}

function renderChannelChart() {
  const rows = portraitData.value.channelDistribution.slice(0, 10).reverse()
  setOption('channel', channelChartRef.value, {
    color: [palette[5]],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 90, right: 20, top: 12, bottom: 24 },
    xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    yAxis: { type: 'category', data: rows.map(item => item.name), axisTick: { show: false } },
    series: [{ type: 'bar', barMaxWidth: 18, data: rows.map(item => item.value) }]
  })
}

function renderChannelTrend() {
  const rows = portraitData.value.channelTrend || []
  const months = [...new Set(rows.map(item => item.month))].sort()
  const channels = [...new Set(rows.map(item => item.channel || '未填写'))].slice(0, 6)
  const series = channels.map((channel, index) => ({
    name: channel,
    type: 'line',
    smooth: true,
    data: months.map(month => Number(rows.find(item => item.month === month && (item.channel || '未填写') === channel)?.value || 0)),
    color: palette[index % palette.length]
  }))
  setOption('channelTrend', channelTrendRef.value, {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, type: 'scroll' },
    grid: { left: 36, right: 18, top: 44, bottom: 28 },
    xAxis: { type: 'category', data: months, axisTick: { show: false } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    series
  })
}

function renderCategoryChart() {
  const rows = portraitData.value.categoryDistribution
  setOption('category', categoryChartRef.value, pieOption(rows, '客户分类', ['45%', '68%']))
}

function renderIntentionChart() {
  const rows = portraitData.value.intentionDistribution
  setOption('intention', intentionChartRef.value, pieOption(rows, '意向', ['45%', '68%']))
}

function renderIndustryChart() {
  const rows = portraitData.value.industryDistribution
  setOption('industry', industryChartRef.value, pieOption(rows, '行业', ['42%', '66%']))
}

function renderAreaChart() {
  const rows = portraitData.value.areaDistribution
  setOption('area', areaChartRef.value, {
    color: [palette[2]],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 34, right: 12, top: 10, bottom: 58 },
    xAxis: { type: 'category', data: rows.map(item => item.name), axisLabel: { rotate: 35 }, axisTick: { show: false } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    series: [{ type: 'bar', barMaxWidth: 22, data: rows.map(item => item.value) }]
  })
}

function renderRegionChart() {
  const rows = portraitData.value.regionDistribution.slice(0, 12)
  setOption('region', regionChartRef.value, {
    color: [palette[0]],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 40, right: 16, top: 12, bottom: 46 },
    xAxis: { type: 'category', data: rows.map(item => item.name), axisLabel: { interval: 0, rotate: 25 }, axisTick: { show: false } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    series: [{ type: 'bar', barMaxWidth: 24, data: rows.map(item => item.value) }]
  })
}

function renderFunnelChart() {
  const rows = statusStageRows.value
  setOption('funnel', funnelChartRef.value, {
    color: [palette[0]],
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 82, right: 24, top: 18, bottom: 28 },
    xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#eef2f7' } } },
    yAxis: { type: 'category', data: rows.map(item => item.name), axisTick: { show: false } },
    series: [{ type: 'bar', barMaxWidth: 24, data: rows.map(item => item.value) }]
  })
}

function setOption(key, el, option) {
  const chart = getChart(key, el)
  if (!chart) return
  chart.setOption(option, true)
  chart.resize()
}

function pieOption(rows, name, radius = ['48%', '72%']) {
  return {
    color: palette,
    tooltip: { trigger: 'item' },
    legend: { type: 'scroll', bottom: 0 },
    series: [{
      name,
      type: 'pie',
      radius,
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: { formatter: '{b}\\n{d}%' },
      data: rows
    }]
  }
}

function resizeCharts() {
  chartInstances.forEach(chart => chart.resize())
}

function withRate(list) {
  const total = list.reduce((sum, item) => sum + Number(item.value || 0), 0)
  return list.map(item => {
    const value = Number(item.value || 0)
    const rateValue = total ? Math.round(value * 1000 / total) / 10 : 0
    return { ...item, value, rate: `${rateValue}%`, rateValue }
  })
}

function formatNumber(value) {
  const number = Number(value || 0)
  return number.toLocaleString('zh-CN', { maximumFractionDigits: 1 })
}
</script>

<style scoped>
.customer-portrait-dashboard {
  background: #f6f8fb;
  min-height: calc(100vh - 84px);
}

.portrait-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.portrait-header__eyebrow {
  color: #64748b;
  font-size: 13px;
  line-height: 20px;
}

.portrait-header__title {
  margin: 0;
  color: #111827;
  font-size: 24px;
  font-weight: 700;
  line-height: 34px;
}

.portrait-header__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.portrait-filter {
  padding: 14px 14px 0;
  margin-bottom: 12px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.portrait-filter :deep(.el-form-item) {
  margin-right: 14px;
  margin-bottom: 14px;
}

.portrait-filter :deep(.el-input) {
  width: 178px;
}

.portrait-tabs :deep(.el-tabs__header) {
  margin-bottom: 12px;
}

.kpi-row {
  margin-bottom: 14px;
}

.kpi-row .el-col {
  margin-bottom: 14px;
}

.kpi-card {
  min-height: 116px;
  padding: 16px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.kpi-card__label {
  color: #64748b;
  font-size: 13px;
  line-height: 20px;
}

.kpi-card__value {
  margin-top: 8px;
  color: #0f172a;
  font-size: 28px;
  font-weight: 700;
  line-height: 34px;
}

.kpi-card__sub {
  margin-top: 8px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 18px;
}

.chart-row {
  margin-bottom: 14px;
}

.chart-row .el-col {
  margin-bottom: 14px;
}

.panel-card {
  height: 100%;
  border-radius: 8px;
  border-color: #e5e7eb;
}

.panel-card :deep(.el-card__header) {
  padding: 12px 14px;
  border-bottom-color: #edf0f5;
}

.panel-card :deep(.el-card__body) {
  padding: 12px 14px 14px;
}

.panel-title {
  color: #111827;
  font-size: 15px;
  font-weight: 700;
  line-height: 22px;
}

.chart-box {
  width: 100%;
  height: 320px;
}

.chart-box--compact {
  height: 286px;
}

.contribution-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.contribution-item {
  min-height: 64px;
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
  border-radius: 8px;
}

.contribution-item span,
.stage-item__head span {
  color: #64748b;
  font-size: 12px;
}

.contribution-item strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
  font-size: 18px;
  line-height: 24px;
  word-break: break-all;
}

.rank-table {
  width: 100%;
}

.stage-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-height: 320px;
  padding: 18px 4px;
}

.stage-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.stage-item__head strong {
  color: #0f172a;
  font-size: 16px;
}

@media (max-width: 768px) {
  .portrait-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .portrait-filter :deep(.el-input),
  .portrait-filter :deep(.el-select) {
    width: 100%;
  }

  .portrait-filter :deep(.el-form-item) {
    display: flex;
    margin-right: 0;
  }

  .chart-box,
  .chart-box--compact {
    height: 280px;
  }

  .contribution-grid {
    grid-template-columns: 1fr;
  }
}
.portrait-decision-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.portrait-decision-strip div {
  min-height: 82px;
  padding: 15px 16px;
  border: 1px solid rgba(118, 86, 232, 0.13);
  border-radius: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #faf9ff 100%);
  box-shadow: 0 8px 20px rgba(49, 39, 83, 0.045);
}

.portrait-decision-strip span {
  display: block;
  color: #81788d;
  font-size: 12px;
}

.portrait-decision-strip strong {
  display: block;
  margin-top: 10px;
  overflow: hidden;
  color: #2f2451;
  font-size: 22px;
  line-height: 1.25;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.customer-portrait-dashboard {
  background:
    radial-gradient(circle at 8% 0%, rgba(118, 86, 232, 0.08), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f5f5f8 100%);
}

.portrait-header {
  padding: 22px 24px;
  border: 1px solid #e8e5f1;
  border-radius: 18px;
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 58%, #f3efff 100%);
  box-shadow: 0 12px 32px rgba(49, 39, 83, 0.055);
}

.portrait-header__eyebrow {
  color: #7656e8;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.portrait-header__title,
.panel-title,
.kpi-card__value {
  color: #262033;
}

.portrait-filter,
.kpi-card,
.panel-card {
  border-color: #e8e5f1;
  border-radius: 16px;
  box-shadow: 0 8px 22px rgba(49, 39, 83, 0.04);
}

.kpi-card {
  background: linear-gradient(180deg, #fff 0%, #fbfaff 100%);
}

.kpi-card__label,
.kpi-card__sub,
.contribution-item span,
.stage-item__head span {
  color: #746d80;
}

.panel-card :deep(.el-card__header) {
  border-bottom-color: #efedf4;
}

.portrait-tabs :deep(.el-tabs__item.is-active),
.portrait-tabs :deep(.el-tabs__item:hover) {
  color: #7656e8;
}

.portrait-tabs :deep(.el-tabs__active-bar) {
  background-color: #7656e8;
}

.contribution-item {
  border-color: #ece8f5;
  border-radius: 14px;
  background: #fbfaff;
}

@media (max-width: 960px) {
  .portrait-decision-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .portrait-decision-strip {
    grid-template-columns: 1fr;
  }
}
</style>
