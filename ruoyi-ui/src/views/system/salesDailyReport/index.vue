<template>
  <div class="app-container sales-daily-page">
    <section class="toolbar-panel">
      <div class="toolbar-copy">
        <h2>招商日报</h2>
        <p>按员工卡片展示当天数据、提交状态和客情段落</p>
      </div>
      <div class="toolbar-actions">
        <el-button v-if="canFillDaily" type="primary" icon="EditPen" @click="openMineEditor">填写我的日报</el-button>
        <el-date-picker
          v-model="selectedDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
          :clearable="false"
          @change="handleDateChange"
        />
        <el-button icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </section>

    <el-row :gutter="16" class="summary-row">
      <el-col v-for="item in summaryCards" :key="item.key" :xs="12" :sm="12" :md="6">
        <div class="summary-card" :class="'summary-' + item.tone">
          <div class="summary-label">{{ item.label }}</div>
          <div class="summary-value">{{ item.value }}</div>
          <div class="summary-sub">{{ item.sub }}</div>
        </div>
      </el-col>
    </el-row>

    <section v-if="false" class="daily-focus-strip">
      <div>
        <span>日报日期</span>
        <strong>{{ selectedDate }}</strong>
      </div>
      <div>
        <span>员工卡片</span>
        <strong>{{ cards.length }}</strong>
      </div>
      <div>
        <span>提交进度</span>
        <strong>{{ cards.filter(item => item.status === 'submitted').length }}/{{ cards.length }}</strong>
      </div>
      <div>
        <span>待补日报</span>
        <strong>{{ cards.filter(item => item.status === 'not_submitted').length }}</strong>
      </div>
    </section>

    <div v-loading="loading" class="report-grid">
      <article
        v-for="card in cards"
        :key="card.userId"
        class="report-card"
        :class="{ 'is-muted': !card.needSubmit, 'is-missing': card.status === 'not_submitted', 'is-own': isOwnCard(card) }"
        @click="openDetail(card)"
      >
        <header class="card-head">
          <div class="person-block">
            <div class="avatar">{{ avatarText(card.userName) }}</div>
            <div class="person-main">
              <div class="person-name">{{ card.userName }}</div>
              <div class="person-meta">{{ card.deptName || '招商部' }} · {{ card.date }}</div>
            </div>
          </div>
          <div class="card-status">
            <el-tag v-if="isOwnCard(card)" type="primary" effect="plain">我的</el-tag>
            <el-tag :type="statusTagType(card)" effect="light">{{ card.statusLabel }}</el-tag>
          </div>
        </header>

        <section class="card-body">
          <div class="rate-panel">
            <el-progress
              type="dashboard"
              :percentage="toPercent(card.completionRate)"
              :width="92"
              :stroke-width="8"
              :color="progressColor(card.completionRate)"
            />
            <div class="rate-copy">
              <span>今日完成率</span>
              <strong>{{ formatRate(card.completionRate) }}</strong>
              <small>{{ card.needSubmit ? '员工目标口径' : '无需参与排名' }}</small>
            </div>
          </div>

          <div class="metric-grid">
            <div v-for="metric in card.metrics" :key="metric.metricCode" class="metric-item">
              <span>{{ metric.metricName }}</span>
              <strong>{{ metric.actualValue || 0 }}/{{ metric.targetValue || 0 }}</strong>
              <div class="metric-track">
                <i :style="{ width: metricRate(metric) + '%' }"></i>
              </div>
            </div>
          </div>

          <div class="situation-block">
            <div class="situation-title">客情</div>
            <p v-if="card.customerSituation" class="situation-text">{{ card.customerSituation }}</p>
            <p v-else class="situation-empty">{{ card.needSubmit ? '暂无客情内容' : card.statusLabel }}</p>
          </div>

          <div v-if="isOwnCard(card)" class="card-actions">
            <el-button
              v-if="canEditCard(card)"
              type="primary"
              plain
              icon="EditPen"
              @click.stop="openMineEditor"
            >
              编辑日报
            </el-button>
            <el-button v-else-if="card.status === 'submitted'" type="primary" plain icon="EditPen" @click.stop="openMineEditor">修改日报</el-button>
            <el-button v-else type="info" plain disabled>{{ card.statusLabel }}</el-button>
          </div>
        </section>
      </article>

      <el-empty v-if="!loading && cards.length === 0" description="暂无招商日报数据" />
    </div>

    <el-dialog v-model="detailVisible" title="招商日报详情" width="760px">
      <template v-if="activeCard">
        <div class="detail-head">
          <div>
            <h3>{{ activeCard.userName }}</h3>
            <p>{{ activeCard.deptName }} · {{ activeCard.date }}</p>
          </div>
          <el-tag :type="statusTagType(activeCard)" effect="light">{{ activeCard.statusLabel }}</el-tag>
        </div>
        <div class="detail-metrics">
          <div v-for="metric in activeCard.metrics" :key="metric.metricCode" class="detail-metric-item">
            <span>{{ metric.metricName }}</span>
            <strong>{{ metric.actualValue || 0 }}/{{ metric.targetValue || 0 }}</strong>
          </div>
        </div>
        <div class="detail-section">
          <h4>客情</h4>
          <p class="detail-situation">{{ activeCard.customerSituation || '暂无客情内容' }}</p>
        </div>
        <div class="detail-actions" v-if="activeCard.reportId">
          <el-button type="primary" plain @click="copyWechatText(activeCard)">复制微信群格式</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog
      v-model="editVisible"
      title="填写我的招商日报"
      width="860px"
      :close-on-click-modal="false"
      class="sales-daily-edit-dialog"
    >
      <div v-loading="editLoading">
        <template v-if="editForm">
          <div class="edit-head">
            <div>
              <h3>{{ editForm.userName || userDisplayName }}</h3>
              <p>{{ editForm.deptName || '招商部' }} · {{ selectedDate }}</p>
            </div>
            <el-tag :type="editForm.needSubmit === false ? 'info' : statusTagType(editForm)" effect="light">
              {{ editForm.needSubmit === false ? (editForm.attendanceLabel || '无需提交') : statusLabel(editForm.status) }}
            </el-tag>
          </div>

          <el-alert
            v-if="editForm.needSubmit === false"
            :title="`${editForm.attendanceLabel || '今日'}状态下无需提交招商日报`"
            type="info"
            show-icon
            :closable="false"
            class="edit-alert"
          />
          <el-alert
            v-else-if="isEditSubmitted"
            title="该日报已提交，招商部本人仍可继续修改并保存"
            type="success"
            show-icon
            :closable="false"
            class="edit-alert"
          />

          <div v-if="canImportText" class="paste-panel">
            <div class="paste-head">
              <div>
                <strong>粘贴日报识别</strong>
                <span>即使当前日期已提交，也可以粘贴其他日期的日报并自动切换填充</span>
              </div>
              <el-button type="primary" plain icon="MagicStick" @click="handleParseText">识别填充</el-button>
            </div>
            <el-input
              v-model="importText"
              type="textarea"
              :rows="5"
              resize="vertical"
              placeholder="粘贴：2026年5月10日&#10;一、数据：&#10;1、首访：0/3组..."
            />
          </div>

          <div class="edit-metric-grid">
            <div v-for="metric in editForm.metrics" :key="metric.metricCode" class="edit-metric-item">
              <label>{{ metric.metricName }}</label>
              <div class="edit-input-row">
                <el-input-number
                  v-model="metric.actualValue"
                  :min="0"
                  :step="1"
                  :precision="0"
                  controls-position="right"
                  :disabled="!canEditForm"
                />
                <span>/</span>
                <el-input-number
                  v-model="metric.targetValue"
                  :min="0"
                  :step="1"
                  :precision="0"
                  controls-position="right"
                  :disabled="!canEditForm"
                />
              </div>
              <small>完成 / 目标</small>
            </div>
          </div>

          <div class="edit-section">
            <label>客情</label>
            <el-input
              v-model="editForm.customerSituation"
              type="textarea"
              :rows="8"
              maxlength="3000"
              show-word-limit
              resize="vertical"
              placeholder="填写今天的客情段落，可自由书写格式"
              :disabled="!canEditForm"
            />
          </div>

          <div class="edit-actions">
            <el-button @click="editVisible = false">关闭</el-button>
            <el-button type="primary" plain :loading="saving" :disabled="!canEditForm" @click="handleSave">{{ isEditSubmitted ? '保存修改' : '保存草稿' }}</el-button>
            <el-button type="primary" :loading="submitting" :disabled="!canEditForm" @click="handleSubmit">{{ isEditSubmitted ? '更新提交' : '提交日报' }}</el-button>
          </div>
        </template>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { ElMessage } from 'element-plus'
import useUserStore from '@/store/modules/user'
import {
  getSalesDailyToday,
  saveSalesDailyReport,
  submitSalesDailyReport,
  getSalesDailyDashboard,
  getSalesDailyWechatText
} from '@/api/system/salesDailyReport'

export default {
  name: 'SalesDailyReport',
  data() {
    return {
      loading: false,
      selectedDate: this.formatDate(new Date()),
      dashboard: {
        summary: {},
        cards: []
      },
      detailVisible: false,
      activeCard: null,
      editVisible: false,
      editLoading: false,
      saving: false,
      submitting: false,
      importText: '',
      editForm: null
    }
  },
  computed: {
    userStore() {
      return useUserStore()
    },
    currentUserId() {
      return Number(this.userStore.id || 0)
    },
    canFillDaily() {
      return Number(this.userStore.deptId || 0) === 102
    },
    userDisplayName() {
      return this.userStore.realName || this.userStore.nickName || this.userStore.name || ''
    },
    summary() {
      return this.dashboard.summary || {}
    },
    cards() {
      return this.dashboard.cards || []
    },
    summaryCards() {
      return [
        { key: 'employee', label: '招商人员', value: this.summary.employeeCount || 0, sub: '今日卡片总数', tone: 'blue' },
        { key: 'submit', label: '已提交', value: this.summary.submittedCount || 0, sub: `应提交 ${this.summary.shouldSubmitCount || 0} 人`, tone: 'green' },
        { key: 'missing', label: '未提交', value: this.summary.notSubmittedCount || 0, sub: `无需提交 ${this.summary.exemptCount || 0} 人`, tone: 'amber' },
        { key: 'rate', label: '平均完成率', value: this.formatRate(this.summary.avgCompletionRate), sub: `提交率 ${this.formatRate(this.summary.submitRate)}`, tone: 'red' }
      ]
    },
    isEditSubmitted() {
      return this.editForm && this.editForm.status === 'submitted'
    },
    canEditForm() {
      return this.editForm && this.editForm.needSubmit !== false
    },
    canImportText() {
      return !!this.editForm
    }
  },
  created() {
    this.loadData()
  },
  methods: {
    async loadData() {
      this.loading = true
      try {
        const res = await getSalesDailyDashboard(this.selectedDate)
        this.dashboard = res.data || { summary: {}, cards: [] }
      } finally {
        this.loading = false
      }
    },
    async handleDateChange() {
      await this.loadData()
      if (this.editVisible) {
        await this.loadMineEditor()
      }
    },
    openDetail(card) {
      if (this.canEditCard(card)) {
        this.openMineEditor()
        return
      }
      this.activeCard = card
      this.detailVisible = true
    },
    isOwnCard(card) {
      return Number(card && card.userId) === this.currentUserId
    },
    canEditCard(card) {
      return this.isOwnCard(card) && card.needSubmit !== false
    },
    async openMineEditor() {
      if (!this.canFillDaily) {
        ElMessage.warning('当前账号无需填报招商日报')
        return
      }
      this.editVisible = true
      await this.loadMineEditor()
    },
    async loadMineEditor(clearImportText = true) {
      this.editLoading = true
      try {
        const res = await getSalesDailyToday(this.selectedDate)
        this.editForm = this.normalizeEditForm(res.data)
        if (clearImportText) {
          this.importText = ''
        }
      } finally {
        this.editLoading = false
      }
    },
    normalizeEditForm(report) {
      const form = report || {}
      return {
        ...form,
        reportDate: this.selectedDate,
        customerSituation: form.customerSituation || '',
        metrics: (form.metrics || []).map(metric => ({
          ...metric,
          actualValue: Number(metric.actualValue || 0),
          targetValue: Number(metric.targetValue || 0)
        }))
      }
    },
    buildSubmitPayload() {
      return {
        ...this.editForm,
        reportDate: this.selectedDate,
        metrics: (this.editForm.metrics || []).map(metric => ({
          ...metric,
          actualValue: Math.max(0, Number(metric.actualValue || 0)),
          targetValue: Math.max(0, Number(metric.targetValue || 0))
        }))
      }
    },
    async handleParseText() {
      const parsed = this.parseDailyText(this.importText)
      if (!parsed.hasAny) {
        ElMessage.warning('没有识别到有效的日报数据')
        return
      }
      const shouldSwitchByTextDate = parsed.date && parsed.date !== this.selectedDate && !this.canEditForm
      if (shouldSwitchByTextDate) {
        this.selectedDate = parsed.date
        await this.loadMineEditor(false)
        await this.loadData()
      } else if (parsed.date && parsed.date !== this.selectedDate) {
        ElMessage.info(`已识别文本日期 ${parsed.date}，本次按当前选择的 ${this.selectedDate} 填充`)
      }
      if (!this.canEditForm) {
        ElMessage.warning('该日期无需提交招商日报')
        return
      }
      this.editForm.reportDate = this.selectedDate
      const metricMap = parsed.metrics
      this.editForm.metrics = (this.editForm.metrics || []).map(metric => {
        const value = metricMap[metric.metricCode]
        if (!value) return metric
        return {
          ...metric,
          actualValue: value.actualValue,
          targetValue: value.targetValue
        }
      })
      if (parsed.customerSituation) {
        this.editForm.customerSituation = parsed.customerSituation
      }
      ElMessage.success(`已识别 ${Object.keys(metricMap).length} 项数据${parsed.customerSituation ? '和客情' : ''}`)
    },
    parseDailyText(text) {
      const source = String(text || '').replace(/\r\n/g, '\n').trim()
      const result = {
        date: '',
        metrics: {},
        customerSituation: '',
        hasAny: false
      }
      if (!source) return result

      const dateMatch = source.match(/(\d{4})\s*年\s*(\d{1,2})\s*月\s*(\d{1,2})\s*日/)
      if (dateMatch) {
        result.date = `${dateMatch[1]}-${String(dateMatch[2]).padStart(2, '0')}-${String(dateMatch[3]).padStart(2, '0')}`
      }

      const customerSplit = source.split(/二\s*[、.．]\s*客情\s*[:：]?/)
      if (customerSplit.length > 1) {
        result.customerSituation = customerSplit.slice(1).join('二、客情：').trim()
        result.hasAny = result.hasAny || !!result.customerSituation
      }

      const metricSource = customerSplit[0] || source
      const lines = metricSource.split('\n')
      const metricAliases = {
        '首访': 'first_visit',
        '二访': 'second_visit',
        '拜访': 'visit',
        '回访': 'revisit',
        '陌拜': 'cold_visit',
        '电call': 'outbound_call',
        '电CALL': 'outbound_call',
        '来电': 'inbound_call',
        '贴广告': 'poster',
        '线上推广': 'online_promotion'
      }
      const pairReg = /([^，,、\n:：]+?)\s*[:：]?\s*(\d+)\s*\/\s*(\d+)\s*组?/g
      lines.forEach(line => {
        let match
        while ((match = pairReg.exec(line)) !== null) {
          const rawLabel = match[1].replace(/^\s*\d+\s*[、.．)]\s*/, '').trim()
          let code = metricAliases[rawLabel]
          if (!code && rawLabel === '意向') {
            code = line.includes('来电') ? 'inbound_intention' : 'outbound_intention'
          }
          if (!code) continue
          result.metrics[code] = {
            actualValue: Number(match[2] || 0),
            targetValue: Number(match[3] || 0)
          }
          result.hasAny = true
        }
      })
      return result
    },
    async handleSave() {
      if (!this.canEditForm) return
      const wasSubmitted = this.isEditSubmitted
      this.saving = true
      try {
        const res = await saveSalesDailyReport(this.buildSubmitPayload())
        this.editForm = this.normalizeEditForm(res.data)
        ElMessage.success(wasSubmitted ? '修改已保存' : '已保存草稿')
        await this.loadData()
      } finally {
        this.saving = false
      }
    },
    async handleSubmit() {
      if (!this.canEditForm) return
      const wasSubmitted = this.isEditSubmitted
      this.submitting = true
      try {
        const res = await submitSalesDailyReport(this.buildSubmitPayload())
        this.editForm = this.normalizeEditForm(res.data)
        ElMessage.success(wasSubmitted ? '已更新提交' : '已提交日报')
        await this.loadData()
      } finally {
        this.submitting = false
      }
    },
    avatarText(name) {
      return String(name || '?').slice(0, 1)
    },
    statusTagType(card) {
      if (!card.needSubmit) return 'info'
      if (card.status === 'submitted') return 'success'
      if (card.status === 'not_submitted') return 'danger'
      if (card.status === 'returned') return 'warning'
      return 'primary'
    },
    statusLabel(status) {
      if (status === 'submitted') return '已提交'
      if (status === 'returned') return '已退回'
      if (status === 'draft') return '草稿'
      if (status === 'not_submitted') return '未提交'
      return '草稿'
    },
    toPercent(value) {
      const num = Number(value || 0)
      return Math.max(0, Math.min(100, Math.round(num)))
    },
    formatRate(value) {
      const num = Number(value || 0)
      return `${num.toFixed(2)}%`
    },
    metricRate(metric) {
      const target = Number(metric.targetValue || 0)
      if (!target) return 0
      return Math.max(0, Math.min(100, Math.round(Number(metric.actualValue || 0) * 100 / target)))
    },
    progressColor(value) {
      const num = Number(value || 0)
      if (num >= 80) return '#10B981'
      if (num >= 50) return '#2563EB'
      if (num > 0) return '#F59E0B'
      return '#CBD5E1'
    },
    formatDate(date) {
      const d = new Date(date)
      const y = d.getFullYear()
      const m = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${y}-${m}-${day}`
    },
    async copyWechatText(card) {
      const res = await getSalesDailyWechatText({ reportId: card.reportId })
      const text = res.data || ''
      try {
        await navigator.clipboard.writeText(text)
        ElMessage.success('已复制微信群格式')
      } catch (e) {
        ElMessage.warning('复制失败，请在详情中手动复制')
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.sales-daily-page {
  background: #F6F8FB;
  min-height: calc(100vh - 84px);
}

.toolbar-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  margin-bottom: 16px;
  background: #fff;
  border: 1px solid #E5E7EB;
  border-radius: 8px;
}

.toolbar-copy h2 {
  margin: 0;
  font-size: 22px;
  color: #0F172A;
}

.toolbar-copy p {
  margin: 6px 0 0;
  color: #64748B;
  font-size: 13px;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.summary-row {
  margin-bottom: 8px;
}

.summary-card {
  min-height: 104px;
  padding: 16px;
  margin-bottom: 12px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #E5E7EB;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.04);
}

.summary-label {
  font-size: 13px;
  color: #64748B;
}

.summary-value {
  margin-top: 8px;
  font-size: 28px;
  line-height: 1.1;
  font-weight: 800;
  color: #0F172A;
}

.summary-sub {
  margin-top: 8px;
  color: #94A3B8;
  font-size: 12px;
}

.summary-blue { border-top: 3px solid #2563EB; }
.summary-green { border-top: 3px solid #10B981; }
.summary-amber { border-top: 3px solid #F59E0B; }
.summary-red { border-top: 3px solid #EF4444; }

.report-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 16px;
  min-height: 260px;
}

.report-card {
  min-height: 520px;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #E5E7EB;
  border-radius: 8px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.06);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.report-card:hover {
  transform: translateY(-2px);
  border-color: #BFDBFE;
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.1);
}

.report-card.is-muted {
  background: #F8FAFC;
}

.report-card.is-missing {
  border-color: #FECACA;
}

.report-card.is-own {
  border-color: #93C5FD;
  box-shadow: 0 12px 30px rgba(37, 99, 235, 0.1);
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 18px;
  border-bottom: 1px solid #EEF2F7;
}

.card-status {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}

.person-block {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 44px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #E0F2FE;
  color: #0369A1;
  font-size: 18px;
  font-weight: 800;
}

.person-main {
  min-width: 0;
}

.person-name {
  font-size: 17px;
  font-weight: 800;
  color: #0F172A;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.person-meta {
  margin-top: 5px;
  color: #64748B;
  font-size: 12px;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 18px;
  flex: 1;
}

.rate-panel {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background: #F8FAFC;
  border-radius: 8px;
  border: 1px solid #EEF2F7;
}

.rate-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rate-copy span,
.rate-copy small {
  color: #64748B;
  font-size: 12px;
}

.rate-copy strong {
  color: #0F172A;
  font-size: 22px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.metric-item {
  min-height: 74px;
  padding: 10px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #E5E7EB;
}

.metric-item span {
  display: block;
  font-size: 12px;
  color: #64748B;
}

.metric-item strong {
  display: block;
  margin: 6px 0 8px;
  color: #0F172A;
  font-size: 18px;
}

.metric-track {
  height: 5px;
  overflow: hidden;
  border-radius: 999px;
  background: #E5E7EB;
}

.metric-track i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: #2563EB;
}

.situation-block {
  flex: 1;
  min-height: 118px;
  padding: 12px;
  border-radius: 8px;
  background: #FCFCFD;
  border: 1px solid #E5E7EB;
}

.situation-title {
  font-size: 13px;
  font-weight: 800;
  color: #0F172A;
  margin-bottom: 8px;
}

.situation-text,
.situation-empty {
  margin: 0;
  color: #334155;
  line-height: 1.7;
  white-space: pre-wrap;
  display: -webkit-box;
  -webkit-line-clamp: 6;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.situation-empty {
  color: #94A3B8;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  padding-top: 2px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.detail-head h3 {
  margin: 0;
  color: #0F172A;
}

.detail-head p {
  margin: 6px 0 0;
  color: #64748B;
}

.detail-metrics {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 18px;
}

.detail-metric-item {
  padding: 12px;
  border-radius: 8px;
  background: #F8FAFC;
  border: 1px solid #E5E7EB;
}

.detail-metric-item span {
  display: block;
  color: #64748B;
  font-size: 12px;
}

.detail-metric-item strong {
  display: block;
  margin-top: 6px;
  color: #0F172A;
  font-size: 18px;
}

.detail-section h4 {
  margin: 0 0 10px;
  color: #0F172A;
}

.detail-situation {
  min-height: 120px;
  margin: 0;
  padding: 14px;
  white-space: pre-wrap;
  line-height: 1.8;
  color: #334155;
  background: #F8FAFC;
  border-radius: 8px;
  border: 1px solid #E5E7EB;
}

.detail-actions {
  margin-top: 16px;
  text-align: right;
}

.edit-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.edit-head h3 {
  margin: 0;
  color: #0F172A;
}

.edit-head p {
  margin: 6px 0 0;
  color: #64748B;
}

.edit-alert {
  margin-bottom: 16px;
}

.paste-panel {
  margin-bottom: 16px;
  padding: 14px;
  border-radius: 8px;
  border: 1px solid #BFDBFE;
  background: #EFF6FF;
}

.paste-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.paste-head strong {
  display: block;
  color: #0F172A;
  font-size: 14px;
}

.paste-head span {
  display: block;
  margin-top: 4px;
  color: #64748B;
  font-size: 12px;
}

.edit-metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.edit-metric-item {
  min-width: 0;
  padding: 12px;
  border-radius: 8px;
  border: 1px solid #E5E7EB;
  background: #F8FAFC;
}

.edit-metric-item label,
.edit-section label {
  display: block;
  margin-bottom: 8px;
  color: #0F172A;
  font-weight: 800;
  font-size: 13px;
}

.edit-input-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 16px minmax(0, 1fr);
  align-items: center;
  gap: 8px;
}

.edit-input-row span {
  color: #94A3B8;
  text-align: center;
}

.edit-input-row :deep(.el-input-number) {
  width: 100%;
}

.edit-metric-item small {
  display: block;
  margin-top: 8px;
  color: #94A3B8;
  font-size: 12px;
}

.edit-section {
  margin-top: 16px;
}

.edit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 768px) {
  .toolbar-panel {
    align-items: stretch;
    flex-direction: column;
  }

  .toolbar-actions,
  .toolbar-actions .el-button,
  .toolbar-actions .el-date-editor {
    width: 100%;
  }

  .report-grid {
    grid-template-columns: 1fr;
  }

  .detail-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .edit-metric-grid {
    grid-template-columns: 1fr;
  }

  .edit-actions {
    flex-direction: column;
  }

  .paste-head {
    flex-direction: column;
  }

  .paste-head .el-button {
    width: 100%;
  }

  .edit-actions .el-button {
    width: 100%;
    margin-left: 0;
  }
}
.daily-focus-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 0 0 16px;
}

.daily-focus-strip div {
  min-height: 78px;
  padding: 14px 16px;
  border: 1px solid rgba(118, 86, 232, 0.13);
  border-radius: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #faf9ff 100%);
  box-shadow: 0 8px 20px rgba(49, 39, 83, 0.045);
}

.daily-focus-strip span {
  display: block;
  color: #81788d;
  font-size: 12px;
}

.daily-focus-strip strong {
  display: block;
  margin-top: 10px;
  color: #2f2451;
  font-size: 21px;
  line-height: 1.25;
}

.sales-daily-page {
  background:
    radial-gradient(circle at 8% 0%, rgba(118, 86, 232, 0.08), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f5f5f8 100%);
}

.toolbar-panel,
.summary-card,
.report-card {
  border-color: #e8e5f1;
  border-radius: 18px;
  box-shadow: 0 10px 26px rgba(49, 39, 83, 0.05);
}

.toolbar-panel {
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 58%, #f3efff 100%);
}

.toolbar-copy h2,
.summary-value,
.person-name,
.rate-copy strong {
  color: #262033;
}

.toolbar-copy p,
.summary-label,
.summary-sub,
.person-meta,
.rate-copy span,
.rate-copy small,
.situation-title {
  color: #746d80;
}

.summary-card,
.report-card {
  background: #fff;
}

.metric-item {
  border-radius: 12px;
  background: #fbfaff;
}

.metric-track {
  background: #ece8f5;
}

.metric-track i {
  background: linear-gradient(90deg, #7656e8 0%, #33c7a1 100%);
}

.avatar {
  border-radius: 12px;
  background: linear-gradient(135deg, #7656e8 0%, #33c7a1 100%);
}

@media (max-width: 960px) {
  .daily-focus-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .daily-focus-strip {
    grid-template-columns: 1fr;
  }
}
</style>
