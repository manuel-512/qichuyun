<template>
  <div class="dashboard-container">
    <div class="welcome-banner">
      <div class="welcome-text">
        <h2 class="welcome-title">{{ greeting }}，{{ userName }}</h2>
        <p class="welcome-desc">{{ dateText }} · 祝你工作顺利</p>
      </div>
      <div class="time-activity-btn" @click="handleMuyuClick">
        <svg class="activity-icon" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
          <path v-if="mealActivity.icon === 'coffee'" d="M6 8h12M6 8V7a1 1 0 011-1h10a1 1 0 011 1v1M6 8v9a2 2 0 002 2h8a2 2 0 002-2V8m-4 4h.01M10 12h.01M14 15h.01M10 15h.01" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          <path v-else-if="mealActivity.icon === 'breakfast'" d="M3 11h18M3 11V9a2 2 0 012-2h14a2 2 0 012 2v2M3 11v6a2 2 0 002 2h14a2 2 0 002-2v-6M8 6V4m8 2V4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          <path v-else d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
        <div class="muyu-count">{{ muyuCount }}</div>
      </div>
      <transition-group name="merit">
        <div v-for="merit in meritTexts" :key="merit.id" class="merit-text">{{ merit.text }}</div>
      </transition-group>
    </div>
    <el-row :gutter="16" :class="['stats-row', { 'stats-row-5': displayStatsCards.length === 5 }]">
      <el-col v-for="stat in displayStatsCards" :key="stat.key" :xs="12" :sm="6">
        <div class="stats-card" :class="stat.cardClass">
          <div class="stats-icon-wrap">
            <el-icon :size="24"><component :is="stat.icon" /></el-icon>
          </div>
          <div class="stats-info">
            <div class="stats-value">{{ stat.value }}</div>
            <div class="stats-label">{{ stat.label }}</div>
          </div>
          <div v-if="stat.trend" class="stats-trend">
            <span :class="stat.trend > 0 ? 'trend-up' : 'trend-down'">{{ stat.trend > 0 ? '+' : '' }}{{ stat.trend }}% </span>
          </div>
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16" class="content-row">
      <el-col :xs="24" :sm="12" :md="8">
        <div class="section-card">
          <div class="section-header"><h3 class="section-title">快捷功能</h3></div>
          <div class="quick-actions">
            <div v-for="action in quickActions" :key="action.key" class="action-item" @click="navigateTo(action.path)">
              <div class="action-icon" :class="action.colorClass">
                <el-icon :size="22"><component :is="action.icon" /></el-icon>
              </div>
              <span class="action-label">{{ action.label }}</span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="section-card">
          <div class="section-header">
            <h3 class="section-title">{{ todoTitle }}</h3>
            <span v-if="todoUnreadCount > 0" class="section-badge">{{ todoUnreadCount }}</span>
          </div>
          <div v-if="todoList.length > 0" class="todo-list">
            <div v-for="todo in todoList" :key="todo.id" class="todo-item" @click="handleTodoClick(todo)">
              <div class="todo-dot" :class="'dot-' + todo.type"></div>
              <div class="todo-content">
                <div class="todo-title">{{ todo.title }}</div>
                <div class="todo-detail">{{ todo.detail }}</div>
              </div>
              <div v-if="todo.unreadCount > 0" class="todo-count">{{ todo.unreadCount }}条未读</div>
            </div>
          </div>
          <div v-else class="todo-empty">
            <svg viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="#cbd5e1" stroke-width="1.5">
              <path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/>
            </svg>
            <p>暂无待办事项</p>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <div class="section-card">
          <div class="section-header">
            <h3 class="section-title">今日计划</h3>
            <span v-if="dailyPlans.length > 0" class="section-badge">{{ dailyPlans.filter(p => !p.completed).length }}</span>
            <div v-if="dailyPlans.length > 0" class="plan-progress">
              <span class="progress-text">{{ dailyPlans.filter(p => p.completed).length }}/{{ dailyPlans.length }}</span>
            </div>
          </div>
          <div class="plan-input">
            <input v-model="newPlanContent" @keyup.enter="addPlan" placeholder="输入计划内容，按回车添加" class="plan-input-field" />
          </div>
          <transition-group v-if="dailyPlans.length > 0" name="plan-list" tag="div" class="plan-list">
            <div v-for="plan in dailyPlans" :key="plan.id" class="plan-item">
              <input type="checkbox" :checked="plan.completed === 1" @change="togglePlan(plan.id)" class="plan-checkbox" />
              <span class="plan-text" :class="{ 'plan-completed': plan.completed }">{{ plan.content }}</span>
              <button @click="deletePlan(plan.id)" class="plan-delete">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M6 18L18 6M6 6l12 12"/>
                </svg>
              </button>
            </div>
          </transition-group>
          <div v-else class="todo-empty">
            <svg viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="#cbd5e1" stroke-width="1.5">
              <path d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"/>
            </svg>
            <p>暂无计划</p>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="Index">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'
import { Clock, User, Warning, Tickets, Calendar, Check } from '@element-plus/icons-vue'
import { getDashboardData, markMessageRead } from '@/api/system/dashboard'
import { getDayOffQuota } from '@/api/system/dayoff'
import { listDailyPlan, addDailyPlan, updateDailyPlan, delDailyPlan } from '@/api/system/dailyPlan'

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
      employeeName: item.employee_name, deptName: item.dept_name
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
  if (todo.id && todo.type) {
    markMessageRead(todo.type, todo.id).then(() => { loadDashboard() })
  }
  const pathMap = { leave: '/attendance/leave', makeup: '/attendance/makeup', dayoff: '/attendance/dayoff' }
  const path = pathMap[todo.type]
  if (path) router.push(path)
}

onMounted(() => {
  loadDashboard()
  loadDailyPlans()
})
</script>

<style scoped>
.dashboard-container{padding:24px;min-height:100%}.welcome-banner{background:linear-gradient(135deg,#8b5cf6,#a78bfa,#c4b5fd);border-radius:24px;padding:32px 24px;margin-bottom:24px;position:relative;overflow:hidden;display:flex;align-items:center;justify-content:space-between;box-shadow:0 8px 24px #8b5cf640}html.dark .welcome-banner{background:linear-gradient(135deg,#7c3aed,#8b5cf6,#a78bfa);box-shadow:0 8px 24px #8b5cf666}.welcome-text{position:relative;z-index:1}.welcome-title{font-family:Poppins,PingFang SC,sans-serif;font-size:24px;font-weight:700;color:#fff;margin:0 0 8px;letter-spacing:-.02em}.welcome-desc{font-size:14px;color:#ffffffbf;margin:0}.time-activity-btn{width:88px;height:88px;border-radius:50%;border:3px solid rgba(255,255,255,.4);background:#ffffff26;-webkit-backdrop-filter:blur(12px);backdrop-filter:blur(12px);display:flex;align-items:center;justify-content:center;flex-shrink:0;transition:all .3s cubic-bezier(.4,0,.2,1);cursor:pointer;box-shadow:0 4px 12px #0000001a}.time-activity-btn:hover{background:#ffffff40;border-color:#fff9;transform:scale(1.08);box-shadow:0 6px 20px #00000026}.time-activity-btn:active{transform:scale(1.02)}.time-activity-btn .activity-icon{width:36px;height:36px;color:#fff}.time-activity-btn .muyu-count{position:absolute;bottom:-8px;right:-8px;background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff;font-size:11px;font-weight:600;padding:4px 8px;border-radius:12px;box-shadow:0 2px 8px #8b5cf680;min-width:24px;text-align:center}.welcome-banner .merit-text{position:fixed;right:68px;top:80px;color:#c4b5fd;font-size:24px;font-weight:700;text-shadow:0 2px 8px rgba(139,92,246,.8);pointer-events:none;white-space:nowrap;z-index:9999}.merit-enter-active{animation:merit-float-78e523a6 1.5s ease-out}@keyframes merit-float-78e523a6{0%{opacity:0;transform:translateY(0)}10%{opacity:1}70%{opacity:1}to{opacity:0;transform:translateY(-60px)}}.stats-row{margin-bottom:24px}@media(min-width:1200px){.stats-row-5 :deep(.el-col){flex:0 0 20%;max-width:20%}}.stats-card{background:#fffffff2;border-radius:20px;padding:20px 18px;display:flex;align-items:center;gap:14px;border:1px solid rgba(139,92,246,.08);box-shadow:0 4px 16px #8b5cf614;cursor:pointer;transition:all .3s cubic-bezier(.4,0,.2,1);margin-bottom:12px;-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px)}.stats-card:hover{transform:translateY(-4px);box-shadow:0 12px 32px #8b5cf629;border-color:#8b5cf633}.stats-card:active{transform:translateY(-2px)}html.dark .stats-card{background:#1e293bcc;border-color:#8b5cf626}.stats-icon-wrap{width:48px;height:48px;border-radius:14px;display:flex;align-items:center;justify-content:center;flex-shrink:0;box-shadow:0 2px 8px #0000000f}.stat-primary .stats-icon-wrap{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff}.stat-success .stats-icon-wrap{background:linear-gradient(135deg,#10b981,#34d399);color:#fff}.stat-warning .stats-icon-wrap{background:linear-gradient(135deg,#f59e0b,#fbbf24);color:#fff}.stat-danger .stats-icon-wrap{background:linear-gradient(135deg,#ef4444,#f87171);color:#fff}.stats-info{flex:1;min-width:0}.stats-value{font-family:Poppins,sans-serif;font-size:26px;font-weight:700;color:#1e293b;line-height:1.2;letter-spacing:-.02em}html.dark .stats-value{color:#f1f5f9}.stats-label{font-size:13px;font-weight:500;color:#64748b;margin-top:4px}html.dark .stats-label{color:#94a3b8}.stats-trend{font-size:12px;font-weight:600}.stats-trend .trend-up{color:#10b981}.stats-trend .trend-down{color:#ef4444}.content-row{margin-top:4px}.section-card{background:#fffffff2;border-radius:20px;padding:24px;border:1px solid rgba(139,92,246,.08);box-shadow:0 4px 16px #8b5cf614;height:100%;-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);transition:all .3s ease}.section-card:hover{box-shadow:0 8px 24px #8b5cf61f}html.dark .section-card{background:#1e293bcc;border-color:#8b5cf626}.section-header{display:flex;align-items:center;gap:10px;margin-bottom:20px}.section-title{font-family:Poppins,PingFang SC,sans-serif;font-size:17px;font-weight:700;color:#1e293b;margin:0;letter-spacing:-.01em}html.dark .section-title{color:#f1f5f9}.section-badge{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff;font-size:11px;font-weight:700;padding:3px 10px;border-radius:12px;line-height:1.4;box-shadow:0 2px 8px #8b5cf64d}.quick-actions{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}.action-item{display:flex;align-items:center;gap:12px;padding:16px 14px;border-radius:16px;cursor:pointer;transition:all .3s cubic-bezier(.4,0,.2,1);background:#8b5cf60a;border:1px solid rgba(139,92,246,.08)}.action-item:hover{transform:translateY(-2px);box-shadow:0 8px 20px #8b5cf626;background:#8b5cf614}.action-item:active{transform:translateY(0)}html.dark .action-item{background:#8b5cf614;border-color:#8b5cf626}.action-icon{width:44px;height:44px;border-radius:12px;display:flex;align-items:center;justify-content:center;flex-shrink:0;box-shadow:0 2px 8px #0000001a}.action-icon.action-blue{background:linear-gradient(135deg,#2563eb,#3b82f6);color:#fff}.action-icon.action-green{background:linear-gradient(135deg,#10b981,#34d399);color:#fff}.action-icon.action-amber{background:linear-gradient(135deg,#f59e0b,#fbbf24);color:#fff}.action-icon.action-purple{background:linear-gradient(135deg,#8b5cf6,#a78bfa);color:#fff}.action-icon.action-red{background:linear-gradient(135deg,#ef4444,#f87171);color:#fff}.action-label{font-size:14px;font-weight:600;color:#1e293b}html.dark .action-label{color:#f1f5f9}.todo-list{display:flex;flex-direction:column;gap:8px}.todo-item{display:flex;align-items:flex-start;gap:12px;padding:14px 16px;border-radius:14px;transition:all .3s ease;cursor:pointer;border:1px solid transparent}.todo-item:hover{background:#8b5cf60d;border-color:#8b5cf61a;transform:translate(4px)}html.dark .todo-item:hover{background:#8b5cf61a}.todo-dot{width:10px;height:10px;border-radius:50%;background:#8b5cf6;flex-shrink:0;margin-top:6px;box-shadow:0 2px 6px #8b5cf666}.todo-dot.dot-leave{background:#10b981;box-shadow:0 2px 6px #10b98166}.todo-dot.dot-makeup{background:#f59e0b;box-shadow:0 2px 6px #f59e0b66}.todo-dot.dot-dayoff{background:#8b5cf6;box-shadow:0 2px 6px #8b5cf666}.todo-content{flex:1;min-width:0}.todo-title{font-size:14px;font-weight:600;color:#1e293b;margin-bottom:4px}html.dark .todo-title{color:#f1f5f9}.todo-detail{font-size:12px;color:#64748b}html.dark .todo-detail{color:#94a3b8}.todo-count{font-family:Poppins,monospace;font-size:12px;font-weight:600;color:#8b5cf6;background:#8b5cf61a;padding:4px 10px;border-radius:8px;flex-shrink:0;margin-top:2px}.todo-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;padding:32px 0;color:#94a3b8}.todo-empty p{margin:10px 0 0;font-size:13px}.plan-input{margin-bottom:16px}.plan-input-field{width:100%;padding:12px 16px;border:2px solid rgba(139,92,246,.15);border-radius:12px;font-size:14px;color:#1e293b;background:#8b5cf608;transition:all .3s ease}.plan-input-field:focus{outline:none;border-color:#8b5cf6;background:#fff;box-shadow:0 0 0 4px #8b5cf61a}.plan-input-field::placeholder{color:#94a3b8}html.dark .plan-input-field{background:#8b5cf614;color:#f1f5f9;border-color:#8b5cf633}html.dark .plan-input-field:focus{background:#1e293bcc}.plan-progress{margin-left:auto;padding:5px 12px;background:linear-gradient(135deg,#8b5cf626,#a78bfa26);border-radius:14px;border:1px solid rgba(139,92,246,.2)}.plan-progress .progress-text{font-size:12px;font-weight:700;color:#8b5cf6}.plan-list{display:flex;flex-direction:column;gap:8px}.plan-item{display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:12px;transition:all .3s ease;position:relative;border:1px solid transparent}.plan-item:hover{background:#8b5cf60d;border-color:#8b5cf61a;transform:translate(4px)}.plan-item:hover .plan-delete{opacity:1;transform:scale(1)}html.dark .plan-item:hover{background:#8b5cf61a}.plan-checkbox{width:20px;height:20px;border-radius:6px;cursor:pointer;flex-shrink:0;accent-color:#8B5CF6;transition:transform .2s ease}.plan-checkbox:checked{animation:checkBounce-78e523a6 .3s ease}@keyframes checkBounce-78e523a6{0%,to{transform:scale(1)}50%{transform:scale(1.2)}}.plan-text{flex:1;font-size:14px;font-weight:500;color:#1e293b;line-height:1.5;word-break:break-word;transition:all .3s ease}html.dark .plan-text{color:#f1f5f9}.plan-completed{text-decoration:line-through;color:#94a3b8;opacity:.6}.plan-delete{opacity:0;transform:scale(.8);background:#ef44441a;border:none;color:#ef4444;cursor:pointer;padding:6px;border-radius:8px;transition:all .2s ease;display:flex;align-items:center;justify-content:center}.plan-delete:hover{background:#ef444433;transform:scale(1.05)}.plan-delete:active{transform:scale(.95)}.plan-list-enter-active{animation:planSlideIn-78e523a6 .3s ease}.plan-list-leave-active{animation:planSlideOut-78e523a6 .3s ease}@keyframes planSlideIn-78e523a6{0%{opacity:0;transform:translateY(-10px)}to{opacity:1;transform:translateY(0)}}@keyframes planSlideOut-78e523a6{0%{opacity:1;transform:translate(0)}to{opacity:0;transform:translate(20px)}}@media(max-width:768px){.dashboard-container{padding:12px}.welcome-banner{padding:20px 18px;border-radius:12px;margin-bottom:14px}.welcome-title{font-size:17px}.welcome-desc{font-size:12px}.welcome-decoration{width:100px;height:60px}.stats-card{padding:14px;border-radius:10px;gap:10px}.stats-icon-wrap{width:36px;height:36px;border-radius:10px}.stats-value{font-size:18px}.stats-label{font-size:12px}.stats-trend{font-size:11px}.section-card{padding:16px;border-radius:10px;margin-bottom:12px}.section-header{margin-bottom:14px}.section-title{font-size:15px}.quick-actions{gap:10px}.action-item{padding:12px;border-radius:10px;gap:10px}.action-icon{width:34px;height:34px;border-radius:8px}.action-label{font-size:13px}.todo-item{padding:10px 12px;gap:10px}.todo-title{font-size:13px}.todo-detail,.todo-time{font-size:11px}}@media(min-width:769px)and (max-width:1024px){.dashboard-container{padding:16px}.welcome-banner{padding:24px 28px;margin-bottom:16px}.welcome-title{font-size:20px}.welcome-decoration{width:150px;height:90px}.stats-card{padding:16px}.stats-value{font-size:20px}.section-card{padding:20px}}

</style>
