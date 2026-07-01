<template>
  <view class="screen index-screen" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <!-- 背景光斑 (Ambient Blob) -->
    <view class="bg-blob blob-1"></view>
    <view class="bg-blob blob-2"></view>
    <!-- 毛玻璃吸顶头 -->
    <view class="home-header">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="home-top">
        <view class="home-user">
          <view class="home-avatar" @click="navigateTo('/pages/mine/index')">
            <image v-if="userStore.avatar" :src="userStore.avatar" mode="aspectFill" class="avatar-img" />
            <text v-else class="avatar-text">{{ userName.substring(0, 1) }}</text>
          </view>
          <view>
            <view class="home-name">{{ userName }}</view>
            <view class="home-greeting">{{ greeting }}</view>
          </view>
        </view>
        <view class="home-btns">
          <view class="theme-toggle" :class="{ 'is-dark': themeStore.isDark }" @click="handleToggleTheme">
            <view class="icon-anim" v-if="!themeStore.isDark" key="sun">
              <image src="/static/icons/sun.svg" class="toggle-icon" mode="aspectFit" />
            </view>
            <view class="icon-anim" v-else key="moon">
              <image src="/static/icons/moon.svg" class="toggle-icon" mode="aspectFit" />
            </view>
          </view>
          <view class="top-icon-btn" @click="navigateTo('/pages/messages/index')">
            <image :src="themeStore.isDark ? '/static/icons/bell-light.svg' : '/static/icons/bell.svg'" class="btn-icon" mode="aspectFit" />
            <view class="unread-badge" v-if="unreadCount > 0"></view>
          </view>
        </view>
      </view>
    </view>

    <!-- Bento 数据概览 - 紧凑布局 -->
    <view class="stats-overview">
      <!-- 左侧：本月新增客户卡片 -->
      <view class="stat-card-main">
        <view class="stat-glow"></view>
        <view class="stat-content">
          <text class="stat-label">本月新增客户</text>
          <text class="stat-value">{{ overviewData.monthCustomers || 0 }}</text>
        </view>
      </view>

      <!-- 右侧：待处理卡片 -->
      <view class="stat-card-side">
        <text class="stat-label-small">待处理</text>
        <text class="stat-value-large">{{ overviewData.pendingFollowUp || 0 }}</text>
        <text class="stat-hint">需尽快处理</text>
      </view>
    </view>

    <!-- 调休额度提示 -->
    <view v-if="showDayoffQuota" class="quota-banner">
      <text class="quota-label">本月调休可用</text>
      <text class="quota-value">{{ formatQuota(dayoffQuota.remainingDays) }}天</text>
      <text class="quota-sub">额度 {{ formatQuota(dayoffQuota.quotaDays) }}天 · 已用 {{ formatQuota(dayoffQuota.usedDays) }}天</text>
    </view>

    <!-- 4个模块 - 横向紧凑布局 -->
    <view class="modules-compact">
      <view class="module-item" @click="navigateTo('/pages/sales/index')">
        <view class="module-icon module-icon-sales">
          <image src="/static/icons/dept-sales.svg" class="module-icon-img" mode="aspectFit" />
        </view>
        <text class="module-label">招商板块</text>
      </view>

      <view class="module-item" @click="showComingSoon">
        <view class="module-icon module-icon-media">
          <image src="/static/icons/dept-media.svg" class="module-icon-img" mode="aspectFit" />
        </view>
        <text class="module-label">企宣板块</text>
      </view>

      <view class="module-item" @click="navigateTo('/pages/admin/index')">
        <view class="module-icon module-icon-admin">
          <image src="/static/icons/dept-admin.svg" class="module-icon-img" mode="aspectFit" />
        </view>
        <text class="module-label">考勤板块</text>
      </view>

      <view class="module-item" @click="navigateTo('/pages/finance/index')">
        <view class="module-icon module-icon-finance">
          <image src="/static/icons/dept-finance.svg" class="module-icon-img" mode="aspectFit" />
        </view>
        <text class="module-label">财务板块</text>
      </view>
    </view>

    <!-- 待办事项与今日计划 - 双栏布局 -->
    <view class="bottom-section">
      <!-- 左侧：待办事项 -->
      <view class="todo-section-left">
        <view class="section-header">
          <text class="section-title-text">待办事项</text>
        </view>
        <view class="todo-content" v-if="todos.length > 0">
          <view class="todo-item-simple" v-for="(todo, idx) in todos" :key="idx" @click="openTodo(todo)">
            <view class="todo-checkbox"></view>
            <text class="todo-text">{{ todo.title }}</text>
          </view>
        </view>
        <view class="empty-state" v-else>
          <view class="empty-icon">✓</view>
          <text class="empty-text">暂无待办事项</text>
        </view>
      </view>

      <!-- 右侧：今日计划 -->
      <view class="plan-section-right">
        <view class="section-header">
          <view class="header-left">
            <text class="section-title-text">今日计划</text>
            <view class="plan-badge" v-if="plans.length > 0">{{ plans.filter(p => !p.completed).length }}</view>
          </view>
          <text class="plan-progress">{{ completedPlans }}/{{ plans.length }}</text>
        </view>
        <view class="plan-input-wrap">
          <input
            class="plan-input"
            placeholder="输入计划内容，按回车添加"
            v-model="newPlan"
            @confirm="addPlan"
          />
        </view>
        <view class="plan-list">
          <view class="plan-item" v-for="(plan, idx) in plans" :key="idx">
            <view class="plan-checkbox" :class="{ checked: plan.completed }" @click="togglePlan(idx)">
              <text v-if="plan.completed" class="check-icon">✓</text>
            </view>
            <text class="plan-text" :class="{ completed: plan.completed }" @click="togglePlan(idx)">{{ plan.content }}</text>
            <view class="plan-delete" @click="deletePlan(plan.id)">
              <text class="delete-icon">×</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <CustomTabBar :current="0" />

    <!-- 权限引导弹窗 -->
    <view class="perm-overlay" v-if="showPermGuide" @click.stop>
      <view class="perm-modal">
        <view class="perm-header">
          <text class="perm-title">开启必要权限</text>
          <text class="perm-subtitle">为确保考勤GPS定位正常运行，请完成以下设置</text>
        </view>

        <!-- 步骤列表 -->
        <view class="perm-steps">
          <!-- 步骤1: 定位权限 -->
          <view class="perm-step" :class="{ done: permSteps.location }">
            <view class="step-num" :class="{ active: permStep === 0 }">
              <text v-if="permSteps.location" class="step-check">✓</text>
              <text v-else>1</text>
            </view>
            <view class="step-body">
              <text class="step-title">允许定位权限</text>
              <text class="step-desc">需要"始终允许"才能后台定位</text>
            </view>
            <view class="step-btn" v-if="!permSteps.location" @click="handlePermStep('location')">
              <text class="step-btn-text">去开启</text>
            </view>
            <text class="step-done-text" v-else>已开启</text>
          </view>

          <!-- 步骤2: 通知权限 -->
          <view class="perm-step" :class="{ done: permSteps.notification }">
            <view class="step-num" :class="{ active: permStep === 1 }">
              <text v-if="permSteps.notification" class="step-check">✓</text>
              <text v-else>2</text>
            </view>
            <view class="step-body">
              <text class="step-title">允许通知权限</text>
              <text class="step-desc">用于前台定位通知常驻显示</text>
            </view>
            <view class="step-btn" v-if="!permSteps.notification" @click="handlePermStep('notification')">
              <text class="step-btn-text">去设置</text>
            </view>
            <text class="step-done-text" v-else>已设置</text>
          </view>

          <!-- 步骤3: 电池优化白名单 -->
          <view class="perm-step" :class="{ done: permSteps.battery }">
            <view class="step-num" :class="{ active: permStep === 2 }">
              <text v-if="permSteps.battery" class="step-check">✓</text>
              <text v-else>3</text>
            </view>
            <view class="step-body">
              <text class="step-title">电池不限制</text>
              <text class="step-desc">防止系统杀掉后台定位进程</text>
            </view>
            <view class="step-btn" v-if="!permSteps.battery" @click="handlePermStep('battery')">
              <text class="step-btn-text">去设置</text>
            </view>
            <text class="step-done-text" v-else>已设置</text>
          </view>

          <!-- 步骤4: 自启动 -->
          <view class="perm-step" :class="{ done: permSteps.autostart }">
            <view class="step-num" :class="{ active: permStep === 3 }">
              <text v-if="permSteps.autostart" class="step-check">✓</text>
              <text v-else>4</text>
            </view>
            <view class="step-body">
              <text class="step-title">开启自启动</text>
              <text class="step-desc">确保应用重启后能恢复定位</text>
            </view>
            <view class="step-btn" v-if="!permSteps.autostart" @click="handlePermStep('autostart')">
              <text class="step-btn-text">去开启</text>
            </view>
            <text class="step-done-text" v-else>已开启</text>
          </view>
        </view>

        <!-- 品牌提示 -->
        <view class="perm-brand-tip" v-if="brandGuideText">
          <text class="brand-tip-label">{{ brandName }}手动设置路径：</text>
          <text class="brand-tip-text">{{ brandGuideText }}</text>
        </view>

        <!-- 底部按钮 -->
        <view class="perm-footer">
          <view class="perm-skip" @click="skipPermGuide">
            <text class="perm-skip-text">稍后设置</text>
          </view>
          <view class="perm-confirm" @click="finishPermGuide">
            <text class="perm-confirm-text">重新校验并完成</text>
          </view>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { ref, computed, onMounted, getCurrentInstance } from 'vue'
import { useUserStore } from '@/store/modules/user'
import { useThemeStore } from '@/store/modules/theme'
import { getDashboardData } from '@/api/dashboard'
import { getDayoffQuota } from '@/api/dayoff'
import { getDailyPlanList, addDailyPlan, updateDailyPlan, deleteDailyPlan } from '@/api/dailyPlan'
import { getSalesDailyToday, getSalesDailyDashboard } from '@/api/salesDailyReport'
import { hasApproveRole, hasGMRole } from '@/constants/roles'
import { useNotificationStore } from '@/store/modules/notification'
import CustomTabBar from '@/components/CustomTabBar.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import PermissionGuide from '@/utils/PermissionGuide.js'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const themeStore = useThemeStore()
const notificationStore = useNotificationStore()
const statusBarHeight = ref(20)
const MARKETING_DEPT_ID = 102

onShow(() => {
  uni.hideTabBar({ animation: false })
  notificationStore.fetchUnreadCount()
  // #ifdef APP-PLUS
  const status = syncPermGuideState()
  if (showPermGuide.value) {
    showPermGuide.value = !status.completed
  } else if (PermissionGuide.shouldShow(status.health) && !status.completed) {
    showPermGuide.value = true
  }
  // #endif
})

// 获取状态栏高度以适配发水海海刘海屏
try {
  const sysInfo = uni.getSystemInfoSync()
  statusBarHeight.value = sysInfo.statusBarHeight || 20
} catch (e) {}

// 用户信息
const userName = computed(() => userStore.name || '用户')
const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了，注意休息'
  if (hour < 9) return '今天又是值得期待的一天，开启愉快的早晨吧'
  if (hour < 12) return '保持热爱，奔赴山海'
  if (hour < 14) return '午间微风正好，记得小憩片刻'
  if (hour < 18) return '下午的时光，也要优雅从容地度过哦'
  return '夜幕降临，辛苦了一天，好好放松一下吧'
})

// 数据概览
const overviewData = ref({
  monthCustomers: 0,
  pendingFollowUp: 0,
  dealRate: 0,
  attendanceDays: 0
})
const dayoffQuota = ref({})
const showDayoffQuota = computed(() => !hasGMRole(userStore.roles))

const unreadCount = computed(() => notificationStore.unreadCount)
const todos = ref([])

// 今日计划
const plans = ref([])
const newPlan = ref('')
const completedPlans = computed(() => plans.value.filter(p => p.completed).length)

function formatQuota(value) {
  if (value === null || value === undefined || value === '') return 0
  return value
}

async function addPlan() {
  if (!newPlan.value.trim()) return
  try {
    await addDailyPlan({ content: newPlan.value })
    newPlan.value = ''
    await loadPlans()
  } catch (e) {
    console.error('添加计划失败', e)
  }
}

async function togglePlan(idx) {
  const plan = plans.value[idx]
  try {
    await updateDailyPlan({
      id: plan.id,
      completed: plan.completed ? 0 : 1
    })
    await loadPlans()
  } catch (e) {
    console.error('更新计划失败', e)
  }
}

async function deletePlan(id) {
  try {
    await deleteDailyPlan(id)
    await loadPlans()
  } catch (e) {
    console.error('删除计划失败', e)
  }
}

// 加载今日计划
async function loadPlans() {
  try {
    const res = await getDailyPlanList()
    if (res.code === 200 && res.data) {
      plans.value = res.data.map(p => ({
        id: p.id,
        content: p.content,
        completed: p.completed === 1
      }))
    }
  } catch (e) {
    console.error('加载今日计划失败', e)
  }
}

function formatDate(date) {
  const d = new Date(date)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function buildSalesDailyTodo(data) {
  if (hasGMRole(userStore.roles)) {
    const summary = data && data.summary ? data.summary : {}
    const submitted = Number(summary.submittedCount || 0)
    const shouldSubmit = Number(summary.shouldSubmitCount || summary.employeeCount || 0)
    const missing = Number(summary.notSubmittedCount || Math.max(shouldSubmit - submitted, 0))
    return {
      id: 'sales-daily-dashboard',
      type: 'sales_daily_dashboard',
      title: `今日日报 ${submitted}/${shouldSubmit} 已提交，${missing} 人未提交`,
      desc: '招商日报看板',
      time: ''
    }
  }

  if (Number(userStore.deptId) !== MARKETING_DEPT_ID) {
    return null
  }

  const report = data || {}
  if (report.needSubmit === false || report.status === 'submitted') {
    return null
  }

  return {
    id: 'sales-daily-mine',
    type: 'sales_daily_mine',
    title: '今日招商日报待提交',
    desc: '我的招商日报',
    time: ''
  }
}

async function loadSalesDailyTodo() {
  try {
    const today = formatDate(new Date())
    if (hasGMRole(userStore.roles)) {
      const res = await getSalesDailyDashboard(today)
      return buildSalesDailyTodo(res.data)
    }
    if (Number(userStore.deptId) === MARKETING_DEPT_ID) {
      const res = await getSalesDailyToday(today)
      return buildSalesDailyTodo(res.data)
    }
  } catch (e) {
    console.warn('加载招商日报待办失败', e)
  }
  return null
}

function mergeHomeTodos(salesDailyTodo, baseTodos) {
  const list = Array.isArray(baseTodos) ? baseTodos : []
  return salesDailyTodo ? [salesDailyTodo, ...list].slice(0, 3) : list.slice(0, 3)
}

// 加载仪表盘数据
async function loadDashboard() {
  try {
    const [dashboardRes, quotaRes, salesDailyTodo] = await Promise.all([
      getDashboardData(),
      showDayoffQuota.value ? getDayoffQuota() : Promise.resolve(null),
      loadSalesDailyTodo()
    ])
    if (dashboardRes && dashboardRes.code === 200 && dashboardRes.data) {
      const d = dashboardRes.data
      const stats = d.stats || {}
      
      overviewData.value = {
        monthCustomers: stats.monthlyCustomerCount || 0,
        pendingFollowUp: stats.pendingCount || 0,
        dealRate: stats.salary || 0,
        attendanceDays: stats.attendanceDays || 0
      }

      // 处理待办数据 - 展开分组后的items
      const todoList = d.todoList || d.todos || []
      if (Array.isArray(todoList) && todoList.length > 0) {
        const colors = ['#DC2626', '#D97706', '#141414']
        const allItems = []

        // 展开所有分组的items
        todoList.forEach(group => {
          if (group.items && Array.isArray(group.items)) {
            allItems.push(...group.items)
          }
        })

        // 按时间排序，取前3条
        allItems.sort((a, b) => {
          const ta = a.time || '', tb = b.time || ''
          return tb.localeCompare(ta)
        })

        const baseTodos = allItems.map((t, i) => ({
          id: t.id || '',
          customerId: t.customerId || t.businessId || t.id || '',
          type: t.type || 'todo',
          title: t.title || '',
          desc: t.detail || t.content || '',
          time: t.time ? (t.time.substring ? t.time.substring(5, 10) : '') : '',
          color: colors[i % colors.length]
        }))
        todos.value = mergeHomeTodos(salesDailyTodo, baseTodos)
      } else {
        todos.value = mergeHomeTodos(salesDailyTodo, [])
      }
    } else {
      todos.value = mergeHomeTodos(salesDailyTodo, [])
    }

    // 加载今日计划
    if (quotaRes && quotaRes.code === 200) {
      dayoffQuota.value = quotaRes.data || {}
    } else if (quotaRes === null) {
      dayoffQuota.value = {}
    }

    await loadPlans()
  } catch (e) {
    console.error('加载仪表盘失败', e)
  }
}

// 是否审批角色（控制首页badge显示）
const showApprovalBadge = computed(() => hasApproveRole(userStore.roles))

function navigateTo(path) {
  if (!path) return
  // 提取不含query参数的基础路径用于tabBar匹配
  const basePath = path.split('?')[0]
  if (['/pages/work/index', '/pages/messages/index', '/pages/mine/index'].includes(basePath)) {
    uni.switchTab({ url: basePath })
  } else {
    uni.navigateTo({ url: path })
  }
}

function showComingSoon() {
  proxy.$modal.msg('企宣板块即将上线，敬请期待')
}

const CUSTOMER_TODO_TYPES = ['customer_next_follow', 'customer_overdue_follow', 'customer_pool_warning', 'customer_pool_entered', 'customer_assigned', 'agent_follow_todo']

function openTodo(todo) {
  if (!todo) return
  if (todo.type === 'sales_daily_mine') {
    navigateTo('/pages/salesDaily/index?tab=mine')
    return
  }
  if (todo.type === 'sales_daily_dashboard') {
    navigateTo('/pages/salesDaily/index?tab=dashboard')
    return
  }
  if (CUSTOMER_TODO_TYPES.includes(todo.type)) {
    const customerId = todo.customerId || todo.id
    if (customerId) navigateTo('/pages/customer/detail?id=' + customerId)
    return
  }
  navigateTo('/pages/approval/detail?id=' + (todo.id || '') + '&type=' + (todo.type || 'todo') + '&source=approval')
}

function handleToggleTheme() {
  themeStore.toggleTheme()
}

// ========== 权限引导 ==========
const showPermGuide = ref(false)
const permStep = ref(0)
const permSteps = ref({ location: false, notification: false, battery: false, autostart: false })
const brand = PermissionGuide.detectBrand()
const brandName = PermissionGuide.getBrandName(brand)
const brandGuideText = PermissionGuide.getManualGuideText(brand)

function calcNextPermStep(steps) {
  if (!steps.location) return 0
  if (!steps.notification) return 1
  if (!steps.battery) return 2
  if (!steps.autostart) return 3
  return 3
}

function syncPermGuideState(extraPatch = {}) {
  const status = PermissionGuide.refreshGuideStatus(extraPatch)
  permSteps.value = { ...permSteps.value, ...status.steps }
  permStep.value = calcNextPermStep(permSteps.value)
  return status
}

function checkAndShowPermGuide() {
  // #ifdef APP-PLUS
  setTimeout(() => {
    const status = syncPermGuideState()
    showPermGuide.value = PermissionGuide.shouldShow(status.health) && !status.completed
  }, 1500)
  // #endif
}

async function handlePermStep(step) {
  if (step === 'location') {
    const ok = await PermissionGuide.requestLocationPermission()
    syncPermGuideState()
    if (!ok) {
      proxy.$modal.msg('定位权限未完成，请在系统设置中将位置改为“始终允许”')
    }
  } else if (step === 'notification') {
    const ok = await PermissionGuide.requestNotificationPermission()
    syncPermGuideState()
    if (!ok) {
      proxy.$modal.msg('通知权限未完成，请在系统通知设置中允许通知')
    }
  } else if (step === 'battery') {
    const ok = await PermissionGuide.requestIgnoreBatteryOptimization()
    syncPermGuideState()
    if (!ok) {
      proxy.$modal.msg('电池不限制未完成，请在系统设置中将电池策略改为“不限制”')
    }
  } else if (step === 'autostart') {
    PermissionGuide.openAutoStartSettings()
    PermissionGuide.markAutoStartConfigured()
    setTimeout(() => {
      syncPermGuideState()
    }, 1000)
  }
}

function skipPermGuide() {
  PermissionGuide.markSkipped()
  showPermGuide.value = false
}

function finishPermGuide() {
  const status = syncPermGuideState()
  if (status.completed) {
    PermissionGuide.markCompleted()
    showPermGuide.value = false
    proxy.$modal.msg('权限设置校验通过，后台定位链路已就绪')
    return
  }
  proxy.$modal.msg('仍有未完成项，请按步骤完成后再确认')
}

onMounted(() => {
  loadDashboard()
  checkAndShowPermGuide()
})

onPullDownRefresh(async () => { await loadDashboard(); uni.stopPullDownRefresh() })
</script>

<style lang="scss" scoped>
/* 全局变量和字体已经在 App.vue 中统一定义 */
.index-screen {
  background: var(--bg-base);
  min-height: 100vh;
  box-sizing: border-box;
  position: relative;
  overflow: hidden; /* 防止光晕溢出 */
  --home-glass-bg: rgba(255, 255, 255, 0.5);
  --home-glass-bg-strong: rgba(255, 255, 255, 0.6);
  --home-glass-bg-soft: rgba(255, 255, 255, 0.4);
  --home-glass-border: rgba(255, 255, 255, 0.6);
  --home-glass-border-strong: rgba(255, 255, 255, 0.8);
  --home-stat-border: rgba(255, 255, 255, 0.3);
  --home-stat-glow: rgba(255, 255, 255, 0.1);
  --home-stat-label: rgba(255, 255, 255, 0.9);
}

/* 弥散光晕 (Ambient Blobs) */
.bg-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  z-index: 1;
  opacity: 0.6;
  pointer-events: none;
}
.blob-1 {
  width: 300px; height: 300px;
  background: rgba(224, 203, 235, 0.4);
  top: -50px; left: -50px;
}
.blob-2 {
  width: 350px; height: 350px;
  background: rgba(191, 162, 219, 0.25);
  top: 200px; right: -100px;
}

/* 顶部与问候 */
.home-header {
  position: sticky; top: 0; z-index: 20;
  background: transparent;
}
.home-top {
  display: flex; justify-content: space-between; align-items: center;
  padding: 10px 24px 16px;
}
.home-user { display: flex; align-items: center; gap: 12px; }
.home-avatar {
  width: 48px; height: 48px; border-radius: 50%;
  background: linear-gradient(135deg, #8B5CF6, #A78BFA);
  display: flex; justify-content: center; align-items: center;
  box-shadow: 0 4px 12px rgba(139,92,246,0.25);
  flex-shrink: 0; overflow: hidden;
  .avatar-img { width: 100%; height: 100%; border-radius: 50%; }
  .avatar-text { font-size: 18px; font-weight: 700; color: #fff; }
}
.home-name { font-size: 15px; font-weight: 700; color: var(--text-title); margin-bottom: 2px; }
.home-greeting { font-size: 12px; color: var(--text-secondary); font-weight: 500; }
.home-btns { display: flex; align-items: center; gap: 10px; }

.theme-toggle {
  width: 44px; height: 44px; border-radius: 50%;
  background: rgba(139,92,246,0.08); border: 1px solid rgba(139,92,246,0.15);
  display: flex; justify-content: center; align-items: center;
  cursor: pointer; position: relative; overflow: hidden;
  box-shadow: 0 2px 8px rgba(139,92,246,0.1);
  transition: all 0.3s ease;
  &:active { transform: scale(0.9); }
  &.is-dark {
    background: rgba(167,139,250,0.12);
    border-color: rgba(167,139,250,0.2);
    box-shadow: 0 2px 12px rgba(167,139,250,0.15);
  }
  .icon-anim {
    display: flex; align-items: center; justify-content: center;
    animation: iconSpin 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  }
  .toggle-icon {
    width: 20px; height: 20px;
  }
}
@keyframes iconSpin {
  0%   { opacity: 0; transform: scale(0.3) rotate(-90deg); }
  60%  { opacity: 1; transform: scale(1.05) rotate(5deg); }
  100% { opacity: 1; transform: scale(1) rotate(0deg); }
}

.top-icon-btn {
  position: relative;
  width: 44px; height: 44px; border-radius: 50%;
  background: rgba(139,92,246,0.08); border: 1px solid rgba(139,92,246,0.15);
  display: flex; justify-content: center; align-items: center;
  box-shadow: 0 2px 8px rgba(139,92,246,0.1);
  cursor: pointer; transition: all 0.3s ease;
}
.top-icon-btn .btn-icon { width: 20px; height: 20px; }
.top-icon-btn:active { transform: scale(0.9); }

.unread-badge {
  position: absolute; top: 10px; right: 10px;
  width: 8px; height: 8px; background: #EF4444;
  border-radius: 50%; border: 2px solid rgba(248,245,255,0.9);
  box-shadow: 0 2px 6px rgba(239,68,68,0.4);
}

/* ========== 紧凑布局样式 ========== */

/* 顶部统计卡片 */
.stats-overview {
  display: flex;
  gap: 16px;
  padding: 0 24px;
  margin-top: 12px;
  height: 110px;
}

.stat-card-main {
  flex: 1;
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  border-radius: 24px;
  padding: 16px;
  position: relative;
  overflow: hidden;
  box-shadow: 0 8px 20px rgba(176, 136, 201, 0.2);
  border: 0.5px solid var(--home-stat-border);
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.stat-glow {
  position: absolute;
  top: 0;
  right: 0;
  width: 96px;
  height: 96px;
  background: var(--home-stat-glow);
  border-radius: 50%;
  filter: blur(40px);
  margin-right: -32px;
  margin-top: -32px;
}

.stat-content {
  position: relative;
  z-index: 1;
}

.stat-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--home-stat-label);
  margin-bottom: 4px;
}

.stat-value {
  font-size: 32px;
  font-weight: 800;
  color: #fff;
  font-family: var(--font-mono);
  letter-spacing: -1px;
}

.stat-card-side {
  width: 110px;
  background: var(--home-glass-bg);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 16px;
  border: 0.5px solid var(--home-glass-border);
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.quota-banner {
  margin: 12px 24px 0;
  padding: 14px 16px;
  border-radius: 20px;
  background: var(--home-glass-bg-strong);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 0.5px solid var(--home-glass-border);
  box-shadow: var(--shadow-sm);
}

.quota-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-muted);
}

.quota-value {
  font-size: 28px;
  font-weight: 800;
  color: var(--text-title);
  font-family: var(--font-mono);
  margin-top: 6px;
}

.quota-sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-muted);
}

.stat-label-small {
  font-size: 12px;
  font-weight: 500;
  color: var(--brand);
}

.stat-value-large {
  font-size: 40px;
  font-weight: 800;
  color: var(--text-title);
  font-family: var(--font-mono);
  letter-spacing: -1px;
}

.stat-hint {
  font-size: 10px;
  font-weight: 500;
  color: var(--text-muted);
}

/* 4个模块 - 横向紧凑布局 */
.modules-compact {
  background: var(--home-glass-bg);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 16px;
  border: 0.5px solid var(--home-glass-border);
  box-shadow: var(--shadow-sm);
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 16px 24px 0;
}

.module-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  width: 56px;
}

.module-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: transform 0.3s ease;
}

.module-item:active .module-icon {
  transform: translateY(-2px);
}

.module-icon-sales {
  background: var(--emerald-bg);
}

.module-icon-media {
  background: var(--purple-bg);
}

.module-icon-admin {
  background: var(--indigo-bg);
}

.module-icon-finance {
  background: var(--amber-bg);
}

.module-icon-img {
  width: 20px;
  height: 20px;
}

.module-label {
  font-size: 10px;
  font-weight: 700;
  color: var(--text-secondary);
  white-space: nowrap;
}

/* 待办与今日计划 - 上下布局 */
.bottom-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 0 24px 24px;
  margin-top: 16px;
}

.todo-section-left {
  background: var(--home-glass-bg);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 20px;
  border: 0.5px solid var(--home-glass-border);
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  max-height: 200px;
}

.plan-section-right {
  background: var(--home-glass-bg);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 24px;
  padding: 20px;
  border: 0.5px solid var(--home-glass-border);
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  max-height: 280px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-title-text {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-title);
}

.plan-badge {
  background: var(--brand);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 12px;
}

.plan-progress {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
}

.todo-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.todo-item-simple {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: var(--home-glass-bg-soft);
  border-radius: 12px;
  transition: all 0.2s;
}

.todo-item-simple:active {
  background: var(--home-glass-bg-strong);
}

.todo-checkbox {
  width: 18px;
  height: 18px;
  border: 2px solid var(--brand);
  border-radius: 4px;
  flex-shrink: 0;
}

.todo-text {
  font-size: 13px;
  color: var(--text-title);
  font-weight: 500;
  flex: 1;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px 0;
}

.empty-icon {
  font-size: 32px;
  color: var(--brand);
  margin-bottom: 8px;
}

.empty-text {
  font-size: 13px;
  color: var(--text-muted);
  font-weight: 500;
}

.plan-input-wrap {
  margin-bottom: 16px;
}

.plan-input {
  width: 100%;
  height: 44px;
  background: var(--home-glass-bg-strong);
  border: 1px solid var(--home-glass-border-strong);
  border-radius: 12px;
  padding: 0 16px;
  font-size: 13px;
  color: var(--text-title);
  box-sizing: border-box;
}

.plan-input::placeholder {
  color: var(--text-muted);
}

.plan-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow-y: auto;
  flex: 1;
  max-height: calc(280px - 140px);
}

.plan-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: var(--home-glass-bg-soft);
  border-radius: 12px;
  transition: all 0.2s;
}

.plan-item:active {
  background: var(--home-glass-bg-strong);
}

.plan-checkbox {
  width: 18px;
  height: 18px;
  border: 2px solid var(--brand);
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.plan-checkbox.checked {
  background: var(--brand);
  border-color: var(--brand);
}

.check-icon {
  font-size: 12px;
  color: #fff;
  font-weight: 700;
}

.plan-text {
  font-size: 13px;
  color: var(--text-title);
  font-weight: 500;
  flex: 1;
  transition: all 0.2s;
}

.plan-text.completed {
  color: var(--text-muted);
  text-decoration: line-through;
}

.plan-delete {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  opacity: 0.5;
  transition: all 0.2s;
}

.plan-delete:active {
  opacity: 1;
  transform: scale(1.2);
}

.delete-icon {
  font-size: 20px;
  color: var(--text-muted);
  font-weight: 300;
}

@keyframes slideUp {
  0% { opacity: 0; transform: translateY(20px); }
  100% { opacity: 1; transform: translateY(0); }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  --home-glass-bg: rgba(26, 22, 32, 0.82);
  --home-glass-bg-strong: rgba(34, 28, 41, 0.9);
  --home-glass-bg-soft: rgba(34, 28, 41, 0.72);
  --home-glass-border: rgba(201, 178, 230, 0.12);
  --home-glass-border-strong: rgba(201, 178, 230, 0.18);
  --home-stat-border: rgba(255, 255, 255, 0.08);
  --home-stat-glow: rgba(255, 255, 255, 0.06);
  --home-stat-label: rgba(255, 255, 255, 0.88);

  .home-header {
    background: transparent;
    border-bottom-color: rgba(201,178,230,0.15);
  }
  .home-avatar {
    background: linear-gradient(135deg, #BFA2DB, #E0CBEB);
    box-shadow: 0 4px 12px rgba(201,178,230,0.3);
  }
  .theme-toggle {
    background: rgba(255,255,255,0.05);
    border-color: rgba(201,178,230,0.25);
  }
  .top-icon-btn {
    background: rgba(255,255,255,0.05);
    border-color: rgba(201,178,230,0.25);
  }
  .unread-badge {
    border-color: rgba(20,17,24,0.9);
  }
  .bg-blob {
    opacity: 0.15;
  }

  .stat-card-side,
  .quota-banner,
  .modules-compact,
  .todo-section-left,
  .plan-section-right {
    box-shadow: 0 10px 30px rgba(0, 0, 0, 0.28);
  }

  .todo-item-simple,
  .plan-item,
  .plan-input {
    box-shadow: inset 0 0 0 1px rgba(201, 178, 230, 0.04);
  }

  .bento-card {
    background: rgba(30, 25, 40, 0.6);
    border: 1px solid rgba(255,255,255,0.05);
  }
  .dept-block {
    background: rgba(30, 25, 40, 0.6);
    border: 1px solid rgba(255,255,255,0.05);
  }
  .todo-card {
    background: rgba(30, 25, 40, 0.6);
    backdrop-filter: blur(24px);
    border: 1px solid rgba(255,255,255,0.05);
  }
  .perm-modal {
    background: var(--bg-card) !important;
    border: 1px solid rgba(255,255,255,0.08);
  }
  .perm-brand-tip {
    background: rgba(30, 25, 40, 0.6) !important;
    border-color: rgba(255,255,255,0.08) !important;
  }
}

/* ====== 权限引导弹窗 ====== */
.perm-overlay {
  position: fixed;
  inset: 0;
  z-index: 9999;
  background: rgba(15, 12, 20, 0.65);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40rpx;
}

.perm-modal {
  width: 100%;
  max-width: 640rpx;
  background: var(--bg-card);
  border-radius: 32rpx;
  padding: 48rpx 40rpx 36rpx;
  box-shadow: 0 20rpx 60rpx rgba(0, 0, 0, 0.2);
  animation: permPop 0.35s cubic-bezier(0.34, 1.56, 0.64, 1);
}

@keyframes permPop {
  0% { transform: scale(0.88); opacity: 0; }
  100% { transform: scale(1); opacity: 1; }
}

.perm-header {
  text-align: center;
  margin-bottom: 36rpx;
}

.perm-title {
  display: block;
  font-size: 36rpx;
  font-weight: 800;
  color: var(--text-title);
  letter-spacing: -0.02em;
}

.perm-subtitle {
  display: block;
  font-size: 24rpx;
  color: var(--text-muted);
  margin-top: 12rpx;
  line-height: 1.5;
}

.perm-steps {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  margin-bottom: 32rpx;
}

.perm-step {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 28rpx 24rpx;
  background: var(--bg-inset);
  border-radius: 20rpx;
  border: 2rpx solid transparent;
  transition: all 0.3s;
}

.perm-step.done {
  background: rgba(16, 185, 129, 0.06);
  border-color: rgba(16, 185, 129, 0.15);
}

.step-num {
  width: 52rpx;
  height: 52rpx;
  border-radius: 50%;
  background: var(--bg-card);
  border: 2rpx solid var(--border);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  font-weight: 700;
  color: var(--text-muted);
  flex-shrink: 0;
  transition: all 0.3s;
}

.step-num.active {
  background: var(--brand);
  border-color: var(--brand);
  color: #fff;
}

.perm-step.done .step-num {
  background: #10B981;
  border-color: #10B981;
  color: #fff;
}

.step-check {
  font-size: 26rpx;
}

.step-body {
  flex: 1;
  min-width: 0;
}

.step-title {
  display: block;
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-title);
}

.step-desc {
  display: block;
  font-size: 22rpx;
  color: var(--text-muted);
  margin-top: 4rpx;
}

.step-btn {
  padding: 12rpx 28rpx;
  background: var(--brand);
  border-radius: 24rpx;
  flex-shrink: 0;
}

.step-btn:active {
  opacity: 0.8;
  transform: scale(0.96);
}

.step-btn-text {
  font-size: 24rpx;
  font-weight: 700;
  color: #fff;
}

.step-done-text {
  font-size: 24rpx;
  font-weight: 600;
  color: #10B981;
  flex-shrink: 0;
}

.perm-brand-tip {
  padding: 24rpx;
  background: var(--bg-inset);
  border-radius: 16rpx;
  border: 1rpx dashed var(--border);
  margin-bottom: 32rpx;
}

.brand-tip-label {
  display: block;
  font-size: 22rpx;
  font-weight: 700;
  color: var(--text-label);
  margin-bottom: 8rpx;
}

.brand-tip-text {
  font-size: 22rpx;
  color: var(--text-muted);
  line-height: 1.6;
}

.perm-footer {
  display: flex;
  gap: 20rpx;
}

.perm-skip {
  flex: 1;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20rpx;
  border: 2rpx solid var(--border);
  background: var(--bg-card);
}

.perm-skip:active { background: var(--bg-inset); }

.perm-skip-text {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-secondary);
}

.perm-confirm {
  flex: 1.5;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20rpx;
  background: var(--brand);
  box-shadow: 0 8rpx 24rpx rgba(191, 162, 219, 0.3);
}

.perm-confirm:active { opacity: 0.85; transform: scale(0.98); }

.perm-confirm-text {
  font-size: 28rpx;
  font-weight: 700;
  color: #fff;
}
</style>
