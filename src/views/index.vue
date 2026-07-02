<template>
  <div v-loading="loading" class="dashboard-container">
    <header class="dashboard-hero">
      <div>
        <p class="hero-kicker">{{ greeting }}，{{ userName }}</p>
        <h1>今天，从这 {{ focusItemCount }} 件事开始</h1>
        <p class="hero-date">{{ dateText }} · 先处理重要的，再从容完成其他</p>
      </div>
      <div class="hero-actions">
        <div class="today-progress" aria-label="今日计划进度">
          <div class="progress-copy">
            <span>今日进度</span>
            <strong>{{ completedPlanCount }} / {{ Math.max(dailyPlans.length, 1) }}</strong>
          </div>
          <div class="progress-track"><span :style="{ width: todayProgress + '%' }"></span></div>
        </div>
        <button type="button" class="calm-button" :title="mealActivity.text" @click="handleMuyuClick">
          <el-icon><Coffee /></el-icon>
          <span>{{ muyuCount }}</span>
        </button>
      </div>
      <transition-group name="merit">
        <div v-for="merit in meritTexts" :key="merit.id" class="merit-text">{{ merit.text }}</div>
      </transition-group>
    </header>

    <section class="stats-grid" aria-label="关键数据概览">
      <article v-for="stat in displayStatsCards" :key="stat.key" class="stats-card" :class="stat.cardClass">
        <div class="stats-icon-wrap"><el-icon><component :is="stat.icon" /></el-icon></div>
        <div class="stats-info">
          <span class="stats-label">{{ stat.label }}</span>
          <strong class="stats-value">{{ stat.value }}</strong>
        </div>
        <span v-if="stat.trend" class="stats-trend" :class="stat.trend > 0 ? 'trend-up' : 'trend-down'">
          {{ stat.trend > 0 ? '+' : '' }}{{ stat.trend }}%
        </span>
      </article>
    </section>

    <div class="workspace-grid">
      <main class="workflow-column">
        <section class="surface-card workflow-card">
          <div class="section-heading workflow-heading">
            <div>
              <span class="section-eyebrow">TODAY</span>
              <h2>今日工作流</h2>
            </div>
            <span class="workflow-count">{{ filteredWorkflowItems.length }} 项</span>
          </div>

          <div class="workflow-tabs" role="tablist" aria-label="工作流筛选">
            <button
              v-for="tab in workTabs"
              :key="tab.key"
              type="button"
              :class="{ active: activeWorkFilter === tab.key }"
              @click="activeWorkFilter = tab.key"
            >
              {{ tab.label }} <span>{{ tab.count }}</span>
            </button>
          </div>

          <div v-if="filteredWorkflowItems.length" class="workflow-list">
            <article v-for="item in filteredWorkflowItems" :key="item.key" class="workflow-item">
              <div class="workflow-time">{{ item.time }}</div>
              <div class="workflow-marker" :class="'marker-' + item.kind">
                <el-icon><component :is="item.icon" /></el-icon>
              </div>
              <div class="workflow-main">
                <div class="workflow-meta">
                  <span class="workflow-type" :class="'type-' + item.kind">{{ item.typeLabel }}</span>
                  <span v-if="item.badge" class="workflow-badge">{{ item.badge }}</span>
                </div>
                <h3>{{ item.title }}</h3>
                <p>{{ item.detail }}</p>
              </div>
              <div class="workflow-owner" v-if="item.owner">
                <span class="owner-avatar"><el-icon><User /></el-icon></span>
                <span>{{ item.owner }}</span>
              </div>
              <button type="button" class="workflow-action" :class="{ primary: item.kind === 'ai' }" @click="handleWorkflowAction(item)">
                {{ item.actionLabel }}
                <el-icon><ArrowRight /></el-icon>
              </button>
            </article>
          </div>
          <div v-else class="empty-state">
            <el-icon><CircleCheckFilled /></el-icon>
            <strong>这里暂时没有待处理事项</strong>
            <span>可以切换其他分类，或稍后刷新数据。</span>
          </div>
        </section>

        <section class="surface-card risk-card" v-loading="silentLoading">
          <div class="section-heading risk-heading">
            <div>
              <span class="section-eyebrow">CUSTOMER RISK</span>
              <h2>沉默客户风险</h2>
              <p>超过 {{ silentDays }} 天未跟进的客户及复联建议</p>
            </div>
            <div class="risk-actions">
              <button
                v-for="days in silentDayOptions"
                :key="days"
                type="button"
                :class="{ active: silentDays === days }"
                @click="changeSilentDays(days)"
              >{{ days }}天</button>
              <button type="button" class="icon-button" title="刷新风险榜" @click="refreshSilentCustomers">
                <el-icon><RefreshRight /></el-icon>
              </button>
            </div>
          </div>
          <div v-if="!silentEnabled" class="empty-inline">{{ silentMessage || '销售跟进 Agent 暂未开放' }}</div>
          <div v-else-if="silentTopRows.length" class="risk-list">
            <button v-for="item in silentTopRows" :key="item.customerId" type="button" class="risk-item" @click="openCustomerAi(item)">
              <span class="risk-days"><strong>{{ item.silentDays ?? '—' }}</strong>天</span>
              <span class="risk-copy">
                <strong>{{ item.customerName || '未命名客户' }}</strong>
                <small>{{ item.silentReason || firstText(item.reasons, '暂无沉默原因') }}</small>
              </span>
              <span class="risk-score">{{ item.valueScore || 0 }}<small>{{ formatSilentSource(item.recommendationSource) }}</small></span>
            </button>
          </div>
          <div v-else class="empty-inline">暂无沉默客户风险，稍后可刷新重试</div>
        </section>
      </main>

      <aside class="dashboard-rail">
        <section class="surface-card ai-card" v-loading="priorityLoading">
          <div class="section-heading compact-heading">
            <div>
              <span class="section-eyebrow">AI COPILOT</span>
              <h2>AI 小云建议</h2>
            </div>
            <button type="button" class="icon-button" title="刷新建议" @click="refreshTodayPriority">
              <el-icon><RefreshRight /></el-icon>
            </button>
          </div>
          <div v-if="!priorityEnabled" class="empty-inline">{{ priorityMessage || '销售跟进 Agent 暂未开放' }}</div>
          <div v-else-if="priorityTopRows.length" class="ai-suggestion-list">
            <button v-for="item in priorityTopRows" :key="item.customerId" type="button" class="ai-suggestion" @click="openCustomerAi(item)">
              <span class="suggestion-icon"><el-icon><MagicStick /></el-icon></span>
              <span class="suggestion-copy">
                <strong>{{ item.customerName || '未命名客户' }}</strong>
                <small>{{ firstText(item.reasons, item.llmReason || '暂无推荐原因') }}</small>
                <em>查看详情 <el-icon><ArrowRight /></el-icon></em>
              </span>
              <span class="suggestion-score">{{ item.priorityScore || 0 }}</span>
            </button>
          </div>
          <div v-else class="empty-inline">暂无今日优先客户，稍后可刷新重试</div>
        </section>

        <section class="surface-card plan-card">
          <div class="section-heading compact-heading">
            <div>
              <span class="section-eyebrow">MY PLAN</span>
              <h2>今日计划</h2>
            </div>
            <span v-if="dailyPlans.length" class="plan-total">{{ completedPlanCount }}/{{ dailyPlans.length }}</span>
          </div>
          <div class="plan-input">
            <input v-model="newPlanContent" class="plan-input-field" placeholder="输入计划，按回车添加" @keyup.enter="addPlan" />
            <button type="button" title="添加计划" @click="addPlan"><el-icon><Plus /></el-icon></button>
          </div>
          <transition-group v-if="dailyPlans.length" name="plan-list" tag="div" class="plan-list">
            <label v-for="plan in dailyPlans" :key="plan.id" class="plan-item">
              <input type="checkbox" :checked="plan.completed === 1" @change="togglePlan(plan.id)" />
              <span :class="{ completed: plan.completed }">{{ plan.content }}</span>
              <button type="button" title="删除计划" @click.prevent="deletePlan(plan.id)"><el-icon><Delete /></el-icon></button>
            </label>
          </transition-group>
          <div v-else class="empty-state compact-empty">
            <el-icon><CircleCheckFilled /></el-icon>
            <span>今天还没有计划</span>
          </div>
        </section>

        <section class="surface-card quick-card">
          <div class="section-heading compact-heading">
            <div>
              <span class="section-eyebrow">SHORTCUTS</span>
              <h2>快捷入口</h2>
            </div>
          </div>
          <div class="quick-actions">
            <button v-for="action in quickActions" :key="action.key" type="button" class="action-item" @click="navigateTo(action.path)">
              <span class="action-icon" :class="action.colorClass"><el-icon><component :is="action.icon" /></el-icon></span>
              <span>{{ action.label }}</span>
            </button>
          </div>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup name="Index">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'
import {
  ArrowRight,
  Calendar,
  Check,
  CircleCheckFilled,
  Clock,
  Coffee,
  Delete,
  MagicStick,
  Plus,
  RefreshRight,
  Tickets,
  User,
  Warning
} from '@element-plus/icons-vue'
import { getDashboardData, markMessageRead } from '@/api/system/dashboard'
import { getDayOffQuota } from '@/api/system/dayoff'
import { listDailyPlan, addDailyPlan, updateDailyPlan, delDailyPlan } from '@/api/system/dailyPlan'
import { getSilentCustomers, getTodayPriority } from '@/api/system/salesAgent'
import { normalizeRecommendationRows, formatPriorityLevel, formatRecommendationSource, firstText } from '@/utils/salesAgentRecommendation'

const router = useRouter()
const userStore = useUserStore()
const userName = computed(() => userStore.realName || userStore.nickName || '用户')
const isGeneralManager = computed(() => Array.isArray(userStore.roles) && userStore.roles.includes('general_manager'))
const loading = ref(false)
const roleLevel = ref('personal')

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const dateText = computed(() => {
  const now = new Date()
  const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  return `${now.getMonth() + 1}月${now.getDate()}日 ${weekDays[now.getDay()]}`
})

const mealActivity = computed(() => {
  const hour = new Date().getHours()
  if (hour >= 6 && hour < 11) return { text: '早餐', icon: 'breakfast' }
  if (hour >= 11 && hour < 14) return { text: '午餐', icon: 'breakfast' }
  if (hour >= 14 && hour < 18) return { text: '下午茶', icon: 'coffee' }
  if (hour >= 18 && hour < 24) return { text: '晚餐', icon: 'breakfast' }
  return { text: '夜宵', icon: 'coffee' }
})

const muyuCount = ref(parseInt(localStorage.getItem('muyuCount') || '0'))
const meritTexts = ref([])
let meritId = 0
const meritMessages = ['功德+1', '福报+1', '好运+1', '平安+1', '健康+1', '顺利+1']

function playSound() {
  const audioContext = new (window.AudioContext || window.webkitAudioContext)()
  const oscillator = audioContext.createOscillator()
  const gainNode = audioContext.createGain()
  oscillator.connect(gainNode)
  gainNode.connect(audioContext.destination)
  oscillator.frequency.value = 800
  oscillator.type = 'sine'
  gainNode.gain.setValueAtTime(0.3, audioContext.currentTime)
  gainNode.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.1)
  oscillator.start(audioContext.currentTime)
  oscillator.stop(audioContext.currentTime + 0.1)
}

function handleMuyuClick() {
  muyuCount.value++
  localStorage.setItem('muyuCount', muyuCount.value.toString())
  const message = meritMessages[Math.floor(Math.random() * meritMessages.length)]
  const id = meritId++
  meritTexts.value.push({ id, text: message })
  playSound()
  setTimeout(() => { meritTexts.value = meritTexts.value.filter(m => m.id !== id) }, 1500)
}

const statsCards = ref([
  { key: 'attendance', label: '本月出勤', value: '--', icon: Clock, cardClass: 'stat-primary', trend: null },
  { key: 'customers', label: '客户总数', value: '--', icon: User, cardClass: 'stat-success', trend: null },
  { key: 'approvals', label: '待审批', value: '--', icon: Warning, cardClass: 'stat-warning', trend: null },
  { key: 'salary', label: '本月应发', value: '--', icon: Tickets, cardClass: 'stat-danger', trend: null },
  { key: 'dayoffQuota', label: '本月调休可用', value: '--', icon: Calendar, cardClass: 'stat-success', trend: null }
])
const displayStatsCards = computed(() => {
  if (isGeneralManager.value) {
    return statsCards.value.filter(card => card.key !== 'dayoffQuota')
  }
  return statsCards.value
})

const quickActions = computed(() => {
  const actions = [
    { key: 'clock', label: '立即打卡', colorClass: 'action-blue', icon: Clock, path: '/attendance/clock' },
    { key: 'leave', label: '请假申请', colorClass: 'action-green', icon: Calendar, path: '/attendance/leave' }
  ]
  if (roleLevel.value === 'global' || roleLevel.value === 'dept') {
    actions.push({ key: 'approve', label: '审批处理', colorClass: 'action-red', icon: Check, path: '/attendance/dayoff' })
  }
  actions.push(
    { key: 'customer', label: '客户管理', colorClass: 'action-amber', icon: User, path: '/customer/list' },
    { key: 'salary', label: '查看工资', colorClass: 'action-purple', icon: Tickets, path: '/salary/report' }
  )
  return actions
})

const todoList = ref([])
const dailyPlans = ref([])
const newPlanContent = ref('')
const todoTitle = computed(() => roleLevel.value === 'personal' ? '我的申请' : '待办事项')
const todoUnreadCount = computed(() => todoList.value.reduce((total, item) => total + (Number(item.unreadCount) || 0), 0))
const priorityLoading = ref(false)
const priorityEnabled = ref(true)
const priorityMessage = ref('')
const priorityRows = ref([])
const priorityTopRows = computed(() => priorityRows.value.slice(0, 3))
const silentLoading = ref(false)
const silentEnabled = ref(true)
const silentMessage = ref('')
const silentRows = ref([])
const silentDays = ref(14)
const silentDayOptions = [7, 14, 30]
const silentTopRows = computed(() => silentRows.value.slice(0, 5))
const activeWorkFilter = ref('all')

const completedPlanCount = computed(() => dailyPlans.value.filter(plan => Number(plan.completed) === 1).length)
const todayProgress = computed(() => {
  if (!dailyPlans.value.length) return 0
  return Math.round((completedPlanCount.value / dailyPlans.value.length) * 100)
})

const workflowItems = computed(() => {
  const aiItems = priorityTopRows.value.map((item, index) => ({
    key: `ai-${item.customerId || index}`,
    kind: 'ai',
    source: 'ai',
    raw: item,
    time: item.nextFollowTime || ['09:00', '11:00', '14:00'][index] || '今日',
    icon: MagicStick,
    typeLabel: 'AI 跟进建议',
    title: item.customerName || '未命名客户',
    detail: firstText(item.reasons, item.llmReason || '暂无推荐原因'),
    badge: `${item.priorityScore || 0} 分`,
    owner: '',
    actionLabel: '开始跟进'
  }))

  const todoItems = todoList.value.map((todo, index) => ({
    key: `todo-${todo.type || 'item'}-${todo.id || index}`,
    kind: 'todo',
    source: 'todo',
    raw: todo,
    time: todo.time || `${String(Math.min(18, 9 + index)).padStart(2, '0')}:00`,
    icon: Tickets,
    typeLabel: todoTitle.value,
    title: todo.title || '待处理事项',
    detail: todo.detail || '点击查看事项详情',
    badge: todo.unreadCount > 0 ? `${todo.unreadCount} 条未读` : '',
    owner: todo.employeeName || '',
    actionLabel: '立即处理'
  }))

  const riskItems = silentTopRows.value.map((item, index) => ({
    key: `risk-${item.customerId || index}`,
    kind: 'risk',
    source: 'risk',
    raw: item,
    time: '提醒',
    icon: Warning,
    typeLabel: '客户风险',
    title: item.customerName || '未命名客户',
    detail: item.silentReason || firstText(item.reasons, `已沉默 ${item.silentDays || 0} 天`),
    badge: item.silentDays != null ? `${item.silentDays} 天` : '',
    owner: '',
    actionLabel: '查看建议'
  }))

  return [...aiItems, ...todoItems, ...riskItems]
})

const filteredWorkflowItems = computed(() => {
  const rows = activeWorkFilter.value === 'all'
    ? workflowItems.value
    : workflowItems.value.filter(item => item.kind === activeWorkFilter.value)
  return rows.slice(0, 5)
})

const workTabs = computed(() => [
  { key: 'all', label: '全部', count: workflowItems.value.length },
  { key: 'todo', label: '需我处理', count: workflowItems.value.filter(item => item.kind === 'todo').length },
  { key: 'ai', label: 'AI 跟进', count: workflowItems.value.filter(item => item.kind === 'ai').length },
  { key: 'risk', label: '风险提醒', count: workflowItems.value.filter(item => item.kind === 'risk').length }
])

const focusItemCount = computed(() => Math.max(quickActions.value.length, Math.min(5, workflowItems.value.length)))

function loadTodayPriority(refresh = false) {
  priorityLoading.value = true
  getTodayPriority({ limit: 5, refresh }).then(res => {
    const data = res.data || {}
    priorityEnabled.value = data.enabled !== false
    priorityMessage.value = data.message || ''
    priorityRows.value = normalizeRecommendationRows(res)
  }).catch(() => {
    priorityRows.value = []
  }).finally(() => { priorityLoading.value = false })
}

function refreshTodayPriority() {
  loadTodayPriority(true)
}

function openCustomerAi(item) {
  if (!item?.customerId) return
  router.push({ path: '/customer/ai', query: { customerId: String(item.customerId) } })
}

function handleWorkflowAction(item) {
  if (item?.source === 'todo') {
    handleTodoClick(item.raw)
    return
  }
  openCustomerAi(item?.raw)
}

function normalizeSilentRows(res) {
  const data = res?.data || {}
  const rows = Array.isArray(data.rows) ? data.rows : Array.isArray(res?.rows) ? res.rows : []
  return rows.map(item => ({ ...item, valueScore: Number(item.valueScore || 0), silentDays: item.silentDays == null ? null : Number(item.silentDays) }))
}

function loadSilentCustomers(refresh = false) {
  silentLoading.value = true
  getSilentCustomers({ days: silentDays.value, limit: 5, refresh }).then(res => {
    const data = res.data || {}
    silentEnabled.value = data.enabled !== false
    silentMessage.value = data.message || ''
    silentRows.value = normalizeSilentRows(res)
  }).catch(() => {
    silentRows.value = []
  }).finally(() => { silentLoading.value = false })
}

function refreshSilentCustomers() {
  loadSilentCustomers(true)
}

function changeSilentDays(days) {
  if (silentDays.value === days) return
  silentDays.value = days
  loadSilentCustomers(true)
}

function formatSilentSource(source) {
  if (source === 'llm_enriched') return 'AI增强'
  if (source === 'rule_fallback') return '规则兜底'
  if (source === 'fallback_rule') return '候补规则'
  return '规则识别'
}

function loadDailyPlans() {
  listDailyPlan().then(res => { dailyPlans.value = res.data || [] })
}

function addPlan() {
  if (!newPlanContent.value.trim()) return
  addDailyPlan({ content: newPlanContent.value.trim(), completed: 0 }).then(() => {
    newPlanContent.value = ''
    loadDailyPlans()
  })
}

function togglePlan(id) {
  const plan = dailyPlans.value.find(p => p.id === id)
  if (!plan) return
  updateDailyPlan({ id: plan.id, completed: plan.completed ? 0 : 1 }).then(() => { loadDailyPlans() })
}

function deletePlan(id) {
  delDailyPlan(id).then(() => { loadDailyPlans() })
}

function formatMoney(value) {
  if (!value || value === 0) return '暂无'
  return '¥' + Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 0 })
}

function loadDashboard() {
  loading.value = true
  getDashboardData().then(res => {
    const data = res.data
    roleLevel.value = data.roleLevel || 'personal'
    const stats = data.stats || {}
    statsCards.value[0].value = stats.attendanceDays != null ? stats.attendanceDays + '天' : '0天'
    statsCards.value[1].value = stats.customerCount != null ? String(stats.customerCount) : '0'
    statsCards.value[2].value = stats.pendingCount != null ? String(stats.pendingCount) : '0'
    statsCards.value[2].label = roleLevel.value === 'personal' ? '待处理' : '待审批'
    statsCards.value[3].value = formatMoney(stats.salary)
    todoList.value = (data.todoList || []).map((item, index) => ({
      id: item.id || index, type: item.type, title: item.title, detail: item.detail,
      time: item.time || '', unreadCount: item.unreadCount || 0,
      employeeName: item.employee_name, deptName: item.dept_name,
      businessId: item.businessId,
      customerId: item.customerId,
      todoId: item.todoId,
      content: item.content
    }))
    loadDayOffQuota()
  }).catch(() => {}).finally(() => { loading.value = false })
}

function loadDayOffQuota() {
  if (isGeneralManager.value) return
  getDayOffQuota().then(res => {
    const data = res.data || {}
    const card = statsCards.value.find(item => item.key === 'dayoffQuota')
    if (card) {
      const remaining = data.remainingDays != null ? data.remainingDays : 0
      card.value = `${remaining}天`
    }
  }).catch(() => {})
}

function navigateTo(path) { router.push(path) }

function handleTodoClick(todo) {
  const route = resolveTodoRoute(todo)
  const readTask = todo.id && todo.type ? markMessageRead(todo.type, todo.id).catch(() => {}) : Promise.resolve()
  readTask.finally(() => {
    loadDashboard()
    if (route) router.push(route)
  })
}

function resolveTodoRoute(todo) {
  if (todo?.type === 'agent_follow_todo') {
    return {
      path: '/customer/follow',
      query: buildAgentTodoQuery(todo)
    }
  }
  const pathMap = {
    leave: '/attendance/leave',
    makeup: '/attendance/makeup',
    dayoff: '/attendance/dayoff',
    customer_next_follow: '/customer/list',
    customer_overdue_follow: '/customer/list',
    customer_pool_warning: '/customer/list',
    customer_pool_entered: '/customer/list',
    customer_assigned: '/customer/list',
    agent_follow_todo: '/sales-agent/workbench'
  }
  return pathMap[todo?.type]
}

function buildAgentTodoQuery(todo) {
  const customerId = todo.customerId || todo.businessId || todo.id
  return {
    openAgentTodo: '1',
    customerId,
    todoId: todo.todoId || '',
    customerName: extractAgentTodoCustomerName(todo.title || todo.detail || '')
  }
}

function extractAgentTodoCustomerName(value) {
  const text = String(value || '')
  const matched = text.match(/(?:跟进客户|客户)[：:]\s*([^\n]+)/)
  return matched ? matched[1].trim() : ''
}

onMounted(() => {
  loadDashboard()
  loadDailyPlans()
  loadTodayPriority()
  loadSilentCustomers()
})
</script>

<style scoped>
.dashboard-container{padding:24px;min-height:100%}.welcome-banner{background:linear-gradient(135deg,#8b5cf6,#a78bfa,#c4b5fd);border-radius:24px;padding:32px 24px;margin-bottom:24px;position:relative;overflow:hidden;display:flex;align-items:center;justify-content:space-between;box-shadow:0 8px 24px #8b5cf640}html.dark .welcome-banner{background:linear-gradient(135deg,#7c3aed,#8b5cf6,#a78bfa);box-shadow:0 8px 24px #8b5cf666}.welcome-text{position:relative;z-index:1}.welcome-title{font-family:Poppins,PingFang SC,sans-serif;font-size:24px;font-weight:700;color:#fff;margin:0 0 8px;letter-spacing:-.02em}.welcome-desc{font-size:14px;color:#ffffffbf;margin:0}.time-activity-btn{width:88px;height:88px;border-radius:50%;border:3px solid rgba(255,255,255,.4);background:#ffffff26;-webkit-backdrop-filter:blur(12px);backdrop-filter:blur(12px);display:flex;align-items:center;justify-content:center;flex-shrink:0;transition:all .3s cubic-bezier(.4,0,.2,1);cursor:pointer;box-shadow:0 4px 12px #0000001a}.time-activity-btn:hover{background:#ffffff40;border-color:#fff9;transform:scale(1.08);box-shadow:0 6px 20px #00000026}.time-activity-btn:active{transform:scale(1.02)}.time-activity-btn .activity-icon{width:36px;height:36px;color:#fff}.time-activity-btn .muyu-count{position:absolute;bottom:-8px;right:-8px;background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff;font-size:11px;font-weight:600;padding:4px 8px;border-radius:12px;box-shadow:0 2px 8px #8b5cf680;min-width:24px;text-align:center}.welcome-banner .merit-text{position:fixed;right:68px;top:80px;color:#c4b5fd;font-size:24px;font-weight:700;text-shadow:0 2px 8px rgba(139,92,246,.8);pointer-events:none;white-space:nowrap;z-index:9999}.merit-enter-active{animation:merit-float-78e523a6 1.5s ease-out}@keyframes merit-float-78e523a6{0%{opacity:0;transform:translateY(0)}10%{opacity:1}70%{opacity:1}to{opacity:0;transform:translateY(-60px)}}.stats-row{margin-bottom:24px}@media(min-width:1200px){.stats-row-5 :deep(.el-col){flex:0 0 20%;max-width:20%}}.stats-card{background:#fffffff2;border-radius:20px;padding:20px 18px;display:flex;align-items:center;gap:14px;border:1px solid rgba(139,92,246,.08);box-shadow:0 4px 16px #8b5cf614;cursor:pointer;transition:all .3s cubic-bezier(.4,0,.2,1);margin-bottom:12px;-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px)}.stats-card:hover{transform:translateY(-4px);box-shadow:0 12px 32px #8b5cf629;border-color:#8b5cf633}.stats-card:active{transform:translateY(-2px)}html.dark .stats-card{background:#1e293bcc;border-color:#8b5cf626}.stats-icon-wrap{width:48px;height:48px;border-radius:14px;display:flex;align-items:center;justify-content:center;flex-shrink:0;box-shadow:0 2px 8px #0000000f}.stat-primary .stats-icon-wrap{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff}.stat-success .stats-icon-wrap{background:linear-gradient(135deg,#10b981,#34d399);color:#fff}.stat-warning .stats-icon-wrap{background:linear-gradient(135deg,#f59e0b,#fbbf24);color:#fff}.stat-danger .stats-icon-wrap{background:linear-gradient(135deg,#ef4444,#f87171);color:#fff}.stats-info{flex:1;min-width:0}.stats-value{font-family:Poppins,sans-serif;font-size:26px;font-weight:700;color:#1e293b;line-height:1.2;letter-spacing:-.02em}html.dark .stats-value{color:#f1f5f9}.stats-label{font-size:13px;font-weight:500;color:#64748b;margin-top:4px}html.dark .stats-label{color:#94a3b8}.stats-trend{font-size:12px;font-weight:600}.stats-trend .trend-up{color:#10b981}.stats-trend .trend-down{color:#ef4444}.content-row{margin-top:4px}.section-card{background:#fffffff2;border-radius:20px;padding:24px;border:1px solid rgba(139,92,246,.08);box-shadow:0 4px 16px #8b5cf614;height:100%;-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);transition:all .3s ease}.section-card:hover{box-shadow:0 8px 24px #8b5cf61f}html.dark .section-card{background:#1e293bcc;border-color:#8b5cf626}.section-header{display:flex;align-items:center;gap:10px;margin-bottom:20px}.section-title{font-family:Poppins,PingFang SC,sans-serif;font-size:17px;font-weight:700;color:#1e293b;margin:0;letter-spacing:-.01em}html.dark .section-title{color:#f1f5f9}.section-badge{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff;font-size:11px;font-weight:700;padding:3px 10px;border-radius:12px;line-height:1.4;box-shadow:0 2px 8px #8b5cf64d}.quick-actions{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}.action-item{display:flex;align-items:center;gap:12px;padding:16px 14px;border-radius:16px;cursor:pointer;transition:all .3s cubic-bezier(.4,0,.2,1);background:#8b5cf60a;border:1px solid rgba(139,92,246,.08)}.action-item:hover{transform:translateY(-2px);box-shadow:0 8px 20px #8b5cf626;background:#8b5cf614}.action-item:active{transform:translateY(0)}html.dark .action-item{background:#8b5cf614;border-color:#8b5cf626}.action-icon{width:44px;height:44px;border-radius:12px;display:flex;align-items:center;justify-content:center;flex-shrink:0;box-shadow:0 2px 8px #0000001a}.action-icon.action-blue{background:linear-gradient(135deg,#2563eb,#3b82f6);color:#fff}.action-icon.action-green{background:linear-gradient(135deg,#10b981,#34d399);color:#fff}.action-icon.action-amber{background:linear-gradient(135deg,#f59e0b,#fbbf24);color:#fff}.action-icon.action-purple{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff}.action-icon.action-red{background:linear-gradient(135deg,#ef4444,#f87171);color:#fff}.action-label{font-size:14px;font-weight:600;color:#1e293b}html.dark .action-label{color:#f1f5f9}.todo-list{display:flex;flex-direction:column;gap:8px}.todo-item{display:flex;align-items:flex-start;gap:12px;padding:14px 16px;border-radius:14px;transition:all .3s ease;cursor:pointer;border:1px solid transparent}.todo-item:hover{background:#8b5cf60d;border-color:#8b5cf61a;transform:translate(4px)}html.dark .todo-item:hover{background:#8b5cf61a}.todo-dot{width:10px;height:10px;border-radius:50%;background:#8b5cf6;flex-shrink:0;margin-top:6px;box-shadow:0 2px 6px #8b5cf666}.todo-dot.dot-leave{background:#10b981;box-shadow:0 2px 6px #10b98166}.todo-dot.dot-makeup{background:#f59e0b;box-shadow:0 2px 6px #f59e0b66}.todo-dot.dot-dayoff{background:#8b5cf6;box-shadow:0 2px 6px #8b5cf666}.todo-content{flex:1;min-width:0}.todo-title{font-size:14px;font-weight:600;color:#1e293b;margin-bottom:4px}html.dark .todo-title{color:#f1f5f9}.todo-detail{font-size:12px;color:#64748b}html.dark .todo-detail{color:#94a3b8}.todo-count{font-family:Poppins,monospace;font-size:12px;font-weight:600;color:#8b5cf6;background:#8b5cf61a;padding:4px 10px;border-radius:8px;flex-shrink:0;margin-top:2px}.todo-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;padding:32px 0;color:#94a3b8}.todo-empty p{margin:10px 0 0;font-size:13px}.plan-input{margin-bottom:16px}.plan-input-field{width:100%;padding:12px 16px;border:2px solid rgba(139,92,246,.15);border-radius:12px;font-size:14px;color:#1e293b;background:#8b5cf608;transition:all .3s ease}.plan-input-field:focus{outline:none;border-color:#8b5cf6;background:#fff;box-shadow:0 0 0 4px #8b5cf61a}.plan-input-field::placeholder{color:#94a3b8}html.dark .plan-input-field{background:#8b5cf614;color:#f1f5f9;border-color:#8b5cf633}html.dark .plan-input-field:focus{background:#1e293bcc}.plan-progress{margin-left:auto;padding:5px 12px;background:linear-gradient(135deg,#8b5cf626,#a78bfa26);border-radius:14px;border:1px solid rgba(139,92,246,.2)}.plan-progress .progress-text{font-size:12px;font-weight:700;color:#8b5cf6}.plan-list{display:flex;flex-direction:column;gap:8px}.plan-item{display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:12px;transition:all .3s ease;position:relative;border:1px solid transparent}.plan-item:hover{background:#8b5cf60d;border-color:#8b5cf61a;transform:translate(4px)}.plan-item:hover .plan-delete{opacity:1;transform:scale(1)}html.dark .plan-item:hover{background:#8b5cf61a}.plan-checkbox{width:20px;height:20px;border-radius:6px;cursor:pointer;flex-shrink:0;accent-color:#8B5CF6;transition:transform .2s ease}.plan-checkbox:checked{animation:checkBounce-78e523a6 .3s ease}@keyframes checkBounce-78e523a6{0%,to{transform:scale(1)}50%{transform:scale(1.2)}}.plan-text{flex:1;font-size:14px;font-weight:500;color:#1e293b;line-height:1.5;word-break:break-word;transition:all .3s ease}html.dark .plan-text{color:#f1f5f9}.plan-completed{text-decoration:line-through;color:#94a3b8;opacity:.6}.plan-delete{opacity:0;transform:scale(.8);background:#ef44441a;border:none;color:#ef4444;cursor:pointer;padding:6px;border-radius:8px;transition:all .2s ease;display:flex;align-items:center;justify-content:center}.plan-delete:hover{background:#ef444433;transform:scale(1.05)}.plan-delete:active{transform:scale(.95)}.plan-list-enter-active{animation:planSlideIn-78e523a6 .3s ease}.plan-list-leave-active{animation:planSlideOut-78e523a6 .3s ease}@keyframes planSlideIn-78e523a6{0%{opacity:0;transform:translateY(-10px)}to{opacity:1;transform:translateY(0)}}@keyframes planSlideOut-78e523a6{0%{opacity:1;transform:translate(0)}to{opacity:0;transform:translate(20px)}}@media(max-width:768px){.dashboard-container{padding:12px}.welcome-banner{padding:20px 18px;border-radius:12px;margin-bottom:14px}.welcome-title{font-size:17px}.welcome-desc{font-size:12px}.welcome-decoration{width:100px;height:60px}.stats-card{padding:14px;border-radius:10px;gap:10px}.stats-icon-wrap{width:36px;height:36px;border-radius:10px}.stats-value{font-size:18px}.stats-label{font-size:12px}.stats-trend{font-size:11px}.section-card{padding:16px;border-radius:10px;margin-bottom:12px}.section-header{margin-bottom:14px}.section-title{font-size:15px}.quick-actions{gap:10px}.action-item{padding:12px;border-radius:10px;gap:10px}.action-icon{width:34px;height:34px;border-radius:8px}.action-label{font-size:13px}.todo-item{padding:10px 12px;gap:10px}.todo-title{font-size:13px}.todo-detail,.todo-time{font-size:11px}}@media(min-width:769px)and (max-width:1024px){.dashboard-container{padding:16px}.welcome-banner{padding:24px 28px;margin-bottom:16px}.welcome-title{font-size:20px}.welcome-decoration{width:150px;height:90px}.stats-card{padding:16px}.stats-value{font-size:20px}.section-card{padding:20px}}

</style>

<style scoped>
.dashboard-container {
  --workflow-violet: #7146f5;
  --workflow-violet-soft: #f2edff;
  --workflow-text: #172033;
  --workflow-muted: #718096;
  --workflow-line: #e9edf5;
  min-height: 100%;
  padding: 28px 30px 40px;
  color: var(--workflow-text);
}

.dashboard-hero {
  position: relative;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  margin-bottom: 24px;
}

.hero-kicker,
.hero-date,
.dashboard-hero h1 {
  margin: 0;
}

.hero-kicker {
  margin-bottom: 8px;
  color: var(--workflow-violet);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.dashboard-hero h1 {
  font-size: clamp(28px, 2.2vw, 38px);
  line-height: 1.2;
  letter-spacing: -0.04em;
  font-weight: 750;
}

.hero-date {
  margin-top: 10px;
  color: var(--workflow-muted);
  font-size: 14px;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 290px;
}

.today-progress {
  flex: 1;
  min-width: 210px;
}

.progress-copy {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 9px;
  color: var(--workflow-muted);
  font-size: 13px;
}

.progress-copy strong {
  color: var(--workflow-text);
  font-size: 14px;
}

.progress-track {
  height: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #ebe7f8;
}

.progress-track span {
  display: block;
  height: 100%;
  min-width: 8px;
  border-radius: inherit;
  background: var(--workflow-violet);
  transition: width 0.2s ease;
}

.calm-button {
  position: relative;
  width: 46px;
  height: 46px;
  padding: 0;
  border: 1px solid #e5defe;
  border-radius: 14px;
  color: var(--workflow-violet);
  background: #fff;
  cursor: pointer;
  transition: border-color 0.16s ease, box-shadow 0.16s ease, transform 0.16s ease;
}

.calm-button:hover {
  border-color: #cfc0ff;
  box-shadow: 0 8px 22px rgba(113, 70, 245, 0.12);
  transform: translateY(-1px);
}

.calm-button > span {
  position: absolute;
  right: -7px;
  top: -7px;
  min-width: 20px;
  height: 20px;
  padding: 0 5px;
  border-radius: 999px;
  color: #fff;
  background: var(--workflow-violet);
  font-size: 10px;
  line-height: 20px;
  text-align: center;
}

.merit-text {
  position: fixed;
  right: 60px;
  top: 82px;
  z-index: 30;
  color: var(--workflow-violet);
  font-weight: 700;
  pointer-events: none;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stats-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 13px;
  min-width: 0;
  margin: 0;
  padding: 18px;
  border: 1px solid var(--workflow-line);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 5px 18px rgba(33, 38, 56, 0.035);
  cursor: default;
}

.stats-card:hover {
  border-color: #ded7f8;
  box-shadow: 0 9px 26px rgba(33, 38, 56, 0.07);
  transform: translateY(-2px);
}

.stats-icon-wrap {
  display: grid;
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  place-items: center;
  border-radius: 14px;
  box-shadow: none;
  font-size: 22px;
}

.stat-primary .stats-icon-wrap { color: #7047eb; background: #eee8ff; }
.stat-success .stats-icon-wrap { color: #009d70; background: #e6f8f2; }
.stat-warning .stats-icon-wrap { color: #de8700; background: #fff3dc; }
.stat-danger .stats-icon-wrap { color: #e44b55; background: #ffebed; }

.stats-info {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}

.stats-label {
  order: 0;
  margin: 0;
  overflow: hidden;
  color: var(--workflow-muted);
  font-size: 12px;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats-value {
  order: 1;
  overflow: hidden;
  color: var(--workflow-text);
  font-size: 24px;
  font-weight: 750;
  line-height: 1.1;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats-trend {
  align-self: flex-start;
  font-size: 11px;
  font-weight: 700;
}

.trend-up { color: #009d70; }
.trend-down { color: #e44b55; }

.workspace-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 18px;
  align-items: start;
}

.workflow-column,
.dashboard-rail {
  display: grid;
  gap: 18px;
}

.surface-card {
  min-width: 0;
  padding: 22px;
  border: 1px solid var(--workflow-line);
  border-radius: 17px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 5px 20px rgba(33, 38, 56, 0.035);
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.section-heading h2,
.section-heading p,
.section-eyebrow {
  margin: 0;
}

.section-eyebrow {
  display: block;
  margin-bottom: 5px;
  color: #9b87dd;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.section-heading h2 {
  color: var(--workflow-text);
  font-size: 18px;
  line-height: 1.3;
}

.section-heading p {
  margin-top: 6px;
  color: var(--workflow-muted);
  font-size: 12px;
}

.workflow-count,
.plan-total {
  padding: 5px 10px;
  border-radius: 999px;
  color: var(--workflow-violet);
  background: var(--workflow-violet-soft);
  font-size: 12px;
  font-weight: 700;
}

.workflow-tabs {
  display: flex;
  align-items: center;
  gap: 26px;
  overflow-x: auto;
  border-bottom: 1px solid var(--workflow-line);
}

.workflow-tabs button {
  position: relative;
  flex: none;
  padding: 0 0 13px;
  border: 0;
  color: var(--workflow-muted);
  background: transparent;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.workflow-tabs button span {
  margin-left: 3px;
  color: #a1a9b8;
  font-size: 11px;
}

.workflow-tabs button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--workflow-violet);
  content: '';
  opacity: 0;
  transform: scaleX(0.5);
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.workflow-tabs button.active { color: var(--workflow-violet); }
.workflow-tabs button.active::after { opacity: 1; transform: scaleX(1); }

.workflow-list {
  position: relative;
}

.workflow-list::before {
  position: absolute;
  top: 35px;
  bottom: 35px;
  left: 82px;
  width: 1px;
  background: #ece8f8;
  content: '';
}

.workflow-item {
  position: relative;
  display: grid;
  grid-template-columns: 56px 34px minmax(0, 1fr) 112px 116px;
  gap: 14px;
  align-items: center;
  min-height: 88px;
  border-bottom: 1px solid #eff1f6;
}

.workflow-item:last-child { border-bottom: 0; }

.workflow-time {
  color: #58647a;
  font-size: 12px;
  font-weight: 650;
}

.workflow-marker {
  position: relative;
  z-index: 1;
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border: 4px solid #fff;
  border-radius: 50%;
  font-size: 13px;
}

.marker-ai { color: #7047eb; background: #e9e1ff; }
.marker-todo { color: #2f7be5; background: #e8f1ff; }
.marker-risk { color: #e65a62; background: #ffe9eb; }

.workflow-main { min-width: 0; }

.workflow-meta {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 6px;
}

.workflow-type,
.workflow-badge {
  display: inline-flex;
  align-items: center;
  min-height: 22px;
  padding: 0 8px;
  border-radius: 7px;
  font-size: 10px;
  font-weight: 700;
}

.type-ai { color: #7047eb; background: #f1ecff; }
.type-todo { color: #2f7be5; background: #eaf2ff; }
.type-risk { color: #db4a54; background: #ffebed; }
.workflow-badge { color: #7862c6; background: #f7f4ff; }

.workflow-main h3 {
  margin: 0 0 4px;
  overflow: hidden;
  color: var(--workflow-text);
  font-size: 14px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-main p {
  margin: 0;
  overflow: hidden;
  color: var(--workflow-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-owner {
  display: flex;
  align-items: center;
  gap: 7px;
  overflow: hidden;
  color: #526078;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.owner-avatar {
  display: grid;
  flex: 0 0 auto;
  width: 27px;
  height: 27px;
  place-items: center;
  border-radius: 50%;
  color: #7a6ba8;
  background: #f0edf8;
}

.workflow-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-height: 34px;
  padding: 0 11px;
  border: 1px solid #cabaff;
  border-radius: 9px;
  color: var(--workflow-violet);
  background: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: background 0.16s ease, color 0.16s ease, transform 0.16s ease;
}

.workflow-action.primary,
.workflow-action:hover {
  color: #fff;
  background: var(--workflow-violet);
}

.workflow-action:hover { transform: translateY(-1px); }

.empty-state {
  display: flex;
  min-height: 210px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  color: #99a4b5;
  text-align: center;
}

.empty-state .el-icon { color: #b7a7ee; font-size: 30px; }
.empty-state strong { color: #59667a; font-size: 14px; }
.empty-state span { font-size: 12px; }

.risk-heading { align-items: center; }

.risk-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.risk-actions > button:not(.icon-button) {
  min-height: 30px;
  padding: 0 9px;
  border: 1px solid #e3def3;
  border-radius: 8px;
  color: #817a94;
  background: #fff;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}

.risk-actions > button.active {
  border-color: var(--workflow-violet);
  color: #fff;
  background: var(--workflow-violet);
}

.icon-button {
  display: grid;
  width: 32px;
  height: 32px;
  padding: 0;
  place-items: center;
  border: 1px solid #e5e0f3;
  border-radius: 9px;
  color: var(--workflow-violet);
  background: #fff;
  cursor: pointer;
}

.risk-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.risk-item {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) 40px;
  gap: 10px;
  align-items: center;
  min-width: 0;
  padding: 12px;
  border: 1px solid #f2e5dd;
  border-radius: 13px;
  color: inherit;
  background: #fffaf7;
  text-align: left;
  cursor: pointer;
}

.risk-item:hover { border-color: #efcbb9; }

.risk-days {
  display: flex;
  align-items: baseline;
  gap: 2px;
  color: #d86b31;
  font-size: 10px;
}

.risk-days strong { font-size: 20px; }

.risk-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}

.risk-copy strong,
.risk-copy small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.risk-copy strong { color: var(--workflow-text); font-size: 12px; }
.risk-copy small { color: var(--workflow-muted); font-size: 10px; }

.risk-score {
  color: #d86b31;
  font-size: 17px;
  font-weight: 750;
  text-align: right;
}

.risk-score small {
  display: block;
  margin-top: 2px;
  color: #aa8d7f;
  font-size: 9px;
  font-weight: 500;
  white-space: nowrap;
}

.compact-heading { align-items: center; margin-bottom: 14px; }

.ai-suggestion-list {
  display: grid;
  gap: 2px;
}

.ai-suggestion {
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr) 30px;
  gap: 9px;
  align-items: start;
  padding: 13px 0;
  border: 0;
  border-bottom: 1px solid #f0f1f5;
  color: inherit;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.ai-suggestion:last-child { border-bottom: 0; }

.suggestion-icon {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 9px;
  color: var(--workflow-violet);
  background: var(--workflow-violet-soft);
}

.suggestion-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 5px;
}

.suggestion-copy strong,
.suggestion-copy small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.suggestion-copy strong { color: var(--workflow-text); font-size: 12px; }
.suggestion-copy small { color: var(--workflow-muted); font-size: 10px; }
.suggestion-copy em {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: var(--workflow-violet);
  font-size: 10px;
  font-style: normal;
  font-weight: 700;
}

.suggestion-score {
  color: var(--workflow-violet);
  font-size: 16px;
  font-weight: 750;
  text-align: right;
}

.plan-input {
  display: flex;
  gap: 7px;
  margin-bottom: 12px;
}

.plan-input-field {
  min-width: 0;
  height: 38px;
  padding: 0 12px;
  border: 1px solid #ddd6f5;
  border-radius: 10px;
  color: var(--workflow-text);
  background: #fff;
  font-size: 12px;
}

.plan-input-field:focus {
  border-color: var(--workflow-violet);
  box-shadow: 0 0 0 3px rgba(113, 70, 245, 0.09);
}

.plan-input > button {
  display: grid;
  flex: 0 0 38px;
  height: 38px;
  padding: 0;
  place-items: center;
  border: 0;
  border-radius: 10px;
  color: #fff;
  background: var(--workflow-violet);
  cursor: pointer;
}

.plan-list {
  display: grid;
  gap: 2px;
}

.plan-item {
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr) 28px;
  gap: 9px;
  align-items: center;
  min-height: 42px;
  padding: 4px 0;
  border-radius: 8px;
  cursor: pointer;
}

.plan-item:hover { background: #faf8ff; }
.plan-item input { width: 16px; height: 16px; accent-color: var(--workflow-violet); }
.plan-item > span { color: #4c576b; font-size: 12px; line-height: 1.45; }
.plan-item > span.completed { color: #9aa3b0; text-decoration: line-through; }
.plan-item button {
  display: grid;
  width: 28px;
  height: 28px;
  padding: 0;
  place-items: center;
  border: 0;
  border-radius: 8px;
  color: #a2a9b6;
  background: transparent;
  cursor: pointer;
  opacity: 0;
}
.plan-item:hover button { opacity: 1; }
.plan-item button:hover { color: #df4e58; background: #ffedef; }

.compact-empty { min-height: 92px; }
.compact-empty .el-icon { font-size: 23px; }

.quick-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.action-item {
  display: flex;
  min-width: 0;
  min-height: 52px;
  align-items: center;
  gap: 9px;
  padding: 8px 9px;
  border: 1px solid #eceaf3;
  border-radius: 11px;
  color: #465166;
  background: #fff;
  font-size: 11px;
  font-weight: 650;
  text-align: left;
  cursor: pointer;
}

.action-item:hover { border-color: #d3c8f7; background: #fcfbff; transform: none; }

.action-icon {
  display: grid;
  flex: 0 0 auto;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 9px;
  box-shadow: none;
}

.action-blue { color: #2f7be5; background: #e9f1ff; }
.action-green { color: #009d70; background: #e6f8f2; }
.action-amber { color: #de8700; background: #fff3dc; }
.action-purple { color: #7047eb; background: #eee8ff; }
.action-red { color: #e44b55; background: #ffebed; }

.empty-inline {
  padding: 20px 12px;
  border-radius: 12px;
  color: var(--workflow-muted);
  background: #f8f9fc;
  font-size: 12px;
  text-align: center;
}

html.dark .dashboard-container {
  --workflow-text: #eef2ff;
  --workflow-muted: #9aa7bb;
  --workflow-line: #2c3548;
}

html.dark .stats-card,
html.dark .surface-card,
html.dark .calm-button,
html.dark .workflow-action,
html.dark .risk-actions > button:not(.icon-button),
html.dark .icon-button,
html.dark .plan-input-field,
html.dark .action-item {
  background: rgba(24, 32, 48, 0.94);
}

html.dark .workflow-marker { border-color: #182030; }
html.dark .workflow-item,
html.dark .ai-suggestion { border-color: #2b3447; }
html.dark .risk-item { border-color: #503d34; background: #2b241f; }
html.dark .plan-item:hover,
html.dark .action-item:hover { background: #212a3d; }

@media (max-width: 1280px) {
  .stats-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .workflow-item { grid-template-columns: 50px 32px minmax(0, 1fr) 102px; }
  .workflow-owner { display: none; }
  .risk-list { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 1080px) {
  .workspace-grid { grid-template-columns: 1fr; }
  .dashboard-rail { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .quick-card { grid-column: 1 / -1; }
  .quick-actions { grid-template-columns: repeat(4, minmax(0, 1fr)); }
}

@media (max-width: 768px) {
  .dashboard-container { padding: 18px 14px 30px; }
  .dashboard-hero { align-items: flex-start; flex-direction: column; gap: 18px; }
  .dashboard-hero h1 { font-size: 27px; }
  .hero-actions { width: 100%; min-width: 0; }
  .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .stats-card { padding: 14px; }
  .stats-icon-wrap { width: 38px; height: 38px; border-radius: 11px; font-size: 18px; }
  .stats-value { font-size: 20px; }
  .surface-card { padding: 17px 15px; border-radius: 14px; }
  .workflow-tabs { gap: 18px; }
  .workflow-item { grid-template-columns: 42px 26px minmax(0, 1fr); gap: 10px; padding: 12px 0; }
  .workflow-list::before { left: 56px; }
  .workflow-action { grid-column: 3; justify-self: start; min-height: 31px; }
  .risk-list { grid-template-columns: 1fr; }
  .dashboard-rail { grid-template-columns: 1fr; }
  .quick-card { grid-column: auto; }
  .quick-actions { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .risk-heading { align-items: flex-start; flex-direction: column; }
  .risk-actions { width: 100%; }
  .risk-actions > button:not(.icon-button) { flex: 1; }
}

@media (max-width: 430px) {
  .stats-grid { grid-template-columns: 1fr 1fr; gap: 9px; }
  .stats-card { align-items: flex-start; gap: 9px; }
  .stats-label { white-space: normal; }
  .workflow-main p { white-space: normal; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
}
</style>

<style scoped>
.agent-priority-row{margin-bottom:24px}.agent-priority-card{height:auto}.agent-priority-header{justify-content:space-between;align-items:flex-start}.agent-priority-subtitle{margin:6px 0 0;font-size:13px;color:#64748b}.agent-refresh-btn{border:none;background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff;border-radius:12px;padding:8px 14px;font-size:13px;font-weight:600;cursor:pointer;box-shadow:0 4px 12px #8b5cf633}.agent-refresh-btn:hover{transform:translateY(-1px);box-shadow:0 8px 18px #8b5cf640}.agent-priority-list{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px}.agent-priority-item{display:flex;align-items:center;gap:14px;padding:14px;border:1px solid rgba(139,92,246,.12);border-radius:16px;background:linear-gradient(135deg,#8b5cf60f,#ffffff);cursor:pointer;transition:all .25s ease}.agent-priority-item:hover{transform:translateY(-2px);border-color:#8b5cf640;box-shadow:0 10px 24px #8b5cf61f}.agent-priority-rank{flex-shrink:0;padding:6px 10px;border-radius:999px;background:#8b5cf61a;color:#7c3aed;font-size:12px;font-weight:700}.agent-priority-main{flex:1;min-width:0}.agent-priority-name{font-size:15px;font-weight:700;color:#1e293b;margin-bottom:6px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.agent-priority-reason{font-size:12px;color:#64748b;line-height:1.5;overflow:hidden;text-overflow:ellipsis;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical}.agent-priority-score{display:flex;flex-direction:column;align-items:flex-end;gap:2px}.agent-priority-score span{font-family:Poppins,sans-serif;font-size:22px;font-weight:800;color:#8b5cf6}.agent-priority-score small{font-size:11px;color:#94a3b8;white-space:nowrap}.agent-empty{padding:18px;border-radius:14px;background:#f8fafc;color:#64748b;text-align:center;font-size:13px}.silent-actions{display:flex;align-items:center;gap:8px;flex-wrap:wrap}.silent-day-btn{border:1px solid rgba(139,92,246,.18);background:#fff;color:#7c3aed;border-radius:999px;padding:7px 12px;font-size:12px;font-weight:700;cursor:pointer}.silent-day-btn.active{background:#8b5cf6;color:#fff;border-color:#8b5cf6}.silent-risk-list{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px}.silent-risk-item{display:flex;flex-direction:column;gap:12px;padding:14px;border-radius:16px;border:1px solid rgba(245,158,11,.16);background:linear-gradient(135deg,#f59e0b14,#ffffff);cursor:pointer;transition:all .25s ease}.silent-risk-item:hover{transform:translateY(-2px);border-color:#f59e0b66;box-shadow:0 10px 24px #f59e0b24}.silent-risk-days{display:flex;align-items:flex-end;gap:6px;color:#d97706}.silent-risk-days span{font-family:Poppins,sans-serif;font-size:28px;font-weight:800;line-height:1}.silent-risk-days small{font-size:11px;color:#92400e}.silent-risk-main{min-width:0;flex:1}.silent-risk-script{margin-top:8px;font-size:12px;color:#92400e;line-height:1.5;overflow:hidden;text-overflow:ellipsis;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical}html.dark .agent-priority-subtitle,html.dark .agent-priority-reason{color:#94a3b8}html.dark .agent-priority-name{color:#f1f5f9}html.dark .agent-priority-item{background:linear-gradient(135deg,#8b5cf61a,#1e293b66)}html.dark .agent-empty{background:#0f172a;color:#94a3b8}html.dark .silent-day-btn{background:#1e293b;color:#c4b5fd}html.dark .silent-risk-item{background:linear-gradient(135deg,#f59e0b1f,#1e293b66)}@media(max-width:768px){.agent-priority-list,.silent-risk-list{grid-template-columns:1fr}.agent-priority-header{flex-direction:column;gap:10px}.agent-refresh-btn{width:100%}.silent-actions{width:100%}.silent-day-btn{flex:1}}
</style>
