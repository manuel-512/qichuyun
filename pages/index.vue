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

    <!-- Bento 数据概览 -->
    <view class="bento-overview animate-children" style="--delay-base: 0.1s">
      <view class="bento-main">
        <view class="lbl">本月薪资</view>
        <view class="val">{{ overviewData.dealRate || 0 }}</view>
        <view class="sub-lbl">本月已出勤 {{ overviewData.attendanceDays || 0 }} 天</view>
        <view class="bento-main-bg"></view>
      </view>
      <view class="bento-side">
        <view class="bento-card">
          <view class="lbl">本月新增客户</view>
          <view class="val">{{ overviewData.monthCustomers || 0 }}</view>
        </view>
        <view class="bento-card" :class="{'is-urgent': overviewData.pendingFollowUp > 0}">
          <view class="lbl">待处理</view>
          <view class="val">{{ overviewData.pendingFollowUp || 0 }}</view>
        </view>
      </view>
    </view>

    <!-- 部门板块 Bento瀑布流 -->
    <view class="dept-bento animate-children" style="--delay-base: 0.2s">
      <view class="dept-col">
        <view class="dept-block block-sales" @click="navigateTo('/pages/customer/list')">
          <view class="dept-icon"><image src="/static/icons/dept-sales.svg" class="dept-icon-img" mode="aspectFit" /></view>
          <view class="dept-text-wrap">
            <view class="dept-name">招商板块</view>
            <view class="dept-desc">客户/跟进</view>
          </view>
        </view>
        <view class="dept-block block-media" @click="showComingSoon">
          <view class="dept-icon"><image src="/static/icons/dept-media.svg" class="dept-icon-img" mode="aspectFit" /></view>
          <view class="dept-text-wrap">
            <view class="dept-name">企宣板块</view>
            <view class="dept-desc">新媒体运营</view>
          </view>
        </view>
      </view>
      
      <view class="dept-col">
        <view class="dept-block block-admin" @click="navigateTo('/pages/admin/index')">
          <view class="dept-header-row">
            <view class="dept-icon"><image src="/static/icons/dept-admin.svg" class="dept-icon-img" mode="aspectFit" /></view>
            <text v-if="showApprovalBadge && overviewData.pendingFollowUp > 0" class="dept-badge">{{ overviewData.pendingFollowUp }}</text>
          </view>
          <view class="dept-text-wrap">
            <view class="dept-name">行政板块</view>
            <view class="dept-desc">考勤与审批管理</view>
          </view>
        </view>
        <view class="dept-block block-finance" @click="navigateTo('/pages/finance/index')">
          <view class="dept-icon"><image src="/static/icons/dept-finance.svg" class="dept-icon-img" mode="aspectFit" /></view>
          <view class="dept-text-wrap">
            <view class="dept-name">财务板块</view>
            <view class="dept-desc">薪资与报销查验</view>
          </view>
        </view>
      </view>
    </view>

    <!-- 今日待办 -->
    <view class="todo-section animate-children" style="margin:40px 24px 0; --delay-base: 0.3s" v-if="todos.length > 0">
      <view class="section-title">
        今日待办 <text class="more" @click="navigateTo('/pages/messages/index')">查看全部</text>
      </view>
      <view class="todo-card" v-for="(todo, idx) in todos" :key="idx" @click="navigateTo('/pages/approval/detail?id=' + (todo.id || '') + '&type=' + (todo.type || 'todo') + '&source=approval')">
        <view class="todo-bar" :style="{ background: todo.color }"></view>
        <view class="todo-body">
          <view class="t">{{ todo.title }}</view>
          <view class="d">{{ todo.desc }}</view>
        </view>
        <view class="todo-time">{{ todo.time || '今日' }}</view>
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
  </view>
</template>

<script setup>
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { ref, computed, onMounted, getCurrentInstance } from 'vue'
import { useUserStore } from '@/store/modules/user'
import { useThemeStore } from '@/store/modules/theme'
import { getDashboardData } from '@/api/dashboard'
import { hasApproveRole } from '@/constants/roles'
import { useNotificationStore } from '@/store/modules/notification'
import CustomTabBar from '@/components/CustomTabBar.vue'
import PermissionGuide from '@/utils/PermissionGuide.js'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const themeStore = useThemeStore()
const notificationStore = useNotificationStore()
const statusBarHeight = ref(20)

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

const unreadCount = computed(() => notificationStore.unreadCount)
const todos = ref([])

// 加载仪表盘数据
async function loadDashboard() {
  try {
    const res = await getDashboardData()
    if (res.code === 200 && res.data) {
      const d = res.data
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

        todos.value = allItems.slice(0, 3).map((t, i) => ({
          id: t.id || '',
          type: t.type || 'todo',
          title: t.title || '',
          desc: t.detail || t.content || '',
          time: t.time ? (t.time.substring ? t.time.substring(5, 10) : '') : '',
          color: colors[i % colors.length]
        }))
      } else {
        todos.value = []
      }
    }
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
  if (['/pages/customer/list', '/pages/messages/index', '/pages/mine/index'].includes(basePath)) {
    uni.switchTab({ url: basePath })
  } else {
    uni.navigateTo({ url: path })
  }
}

function showComingSoon() {
  proxy.$modal.msg('企宣板块即将上线，敬请期待')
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

/* Bento 概览数据区域 */
.bento-overview {
  display: flex; gap: 16px; padding: 0 24px; margin-top: 12px;
  position: relative; z-index: 2;
}
.bento-main {
  flex: 1.3; background: linear-gradient(135deg, var(--brand), var(--brand-light));
  border-radius: 28px; padding: 24px; color: #FFF; position: relative; overflow: hidden;
  box-shadow: 0 12px 32px rgba(191, 162, 219, 0.35);
  display: flex; flex-direction: column; justify-content: center;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.bento-main:active { transform: scale(0.96); box-shadow: 0 8px 24px rgba(191, 162, 219, 0.25); }
.bento-main .lbl { font-size: 14px; opacity: 0.9; margin-bottom: 6px; font-weight: 500; }
.bento-main .val { font-size: 34px; font-weight: 800; font-family: var(--font-mono); letter-spacing: -1px; margin-bottom: 12px; }
.bento-main .sub-lbl { font-size: 12px; color: var(--brand); font-weight: 600; background: rgba(255,255,255,0.9); align-self: flex-start; padding: 6px 14px; border-radius: 20px;}
.bento-main-bg {
  position: absolute; right: -30px; bottom: -30px; width: 140px; height: 140px;
  background: radial-gradient(circle, rgba(255,255,255,0.25) 0%, transparent 60%);
  border-radius: 50%; pointer-events: none;
}

.bento-side {
  flex: 1; display: flex; flex-direction: column; gap: 16px;
}
.bento-card {
  flex: 1; background: rgba(255,255,255,0.6); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 24px; padding: 20px 16px; border: 1px solid rgba(255,255,255,0.8);
  box-shadow: var(--shadow-sm); display: flex; flex-direction: column; justify-content: center;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.bento-card:active { transform: scale(0.94); box-shadow: var(--shadow-md); }
.bento-card .lbl { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; font-weight: 500; }
.bento-card .val { font-size: 26px; font-weight: 800; color: var(--text-title); font-family: var(--font-mono); }
.bento-card.is-urgent {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.8), rgba(250, 235, 237, 0.9));
  border-color: rgba(239, 166, 173, 0.4);
}
.bento-card.is-urgent .val { color: var(--rose); }

/* Bento 部门板块瀑布流 */
.dept-bento {
  display: flex; gap: 16px; padding: 0 24px; margin-top: 24px;
  position: relative; z-index: 2;
}
.dept-col {
  flex: 1; display: flex; flex-direction: column; gap: 16px;
}
.dept-block {
  background: rgba(255,255,255,0.6); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 28px; padding: 20px; box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
  cursor: pointer; transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  display: flex; flex-direction: column; justify-content: space-between;
}
.dept-block:active { transform: scale(0.94); box-shadow: var(--shadow-md); }
.dept-header-row { display: flex; justify-content: space-between; align-items: flex-start; width: 100%; }
.dept-icon {
  width: 52px; height: 52px; border-radius: 18px;
  display: flex; justify-content: center; align-items: center;
  margin-bottom: 16px; box-shadow: 0 8px 16px rgba(0,0,0,0.04);
}
.block-sales .dept-icon { background: var(--emerald-bg); }
.block-media .dept-icon { background: var(--purple-bg); }
.block-admin .dept-icon { background: var(--indigo-bg); }
.block-finance .dept-icon { background: var(--amber-bg); }
.dept-icon-img { width: 26px; height: 26px; }
.dept-text-wrap { margin-top: auto; }
.dept-name { font-size: 16px; font-weight: 800; color: var(--text-title); margin-bottom: 4px; }
.dept-badge {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 22px; height: 22px; padding: 0 6px;
  background: var(--rose); color: #FFF; font-size: 12px; font-weight: 800;
  border-radius: 11px; line-height: 1; box-shadow: 0 4px 12px rgba(239, 166, 173, 0.4);
}
.dept-desc { font-size: 12px; color: var(--text-secondary); opacity: 0.85; font-weight: 500; }

.block-sales { min-height: 170px; }
.block-media { min-height: 140px; }
.block-admin { min-height: 140px; }
.block-finance { min-height: 170px; }

/* 待办列表 */
.section-title {
  font-size: 15px; font-weight: 700; color: var(--text-title);
  margin-bottom: 16px; display: flex; justify-content: space-between; align-items: center;
}
.section-title .more {
  font-size: 12px; font-weight: 600; color: var(--brand);
  background: var(--brand-bg); padding: 6px 12px; border-radius: 12px;
  cursor: pointer; transition: all 0.3s ease;
}
.section-title .more:active { opacity: 0.7; transform: scale(0.95); }

.todo-card {
  background: var(--bg-card); border-radius: 20px;
  padding: 18px; border: 1px solid var(--border);
  box-shadow: var(--shadow-sm);
  display: flex; align-items: center; gap: 16px;
  cursor: pointer; margin-bottom: 12px;
  transition: all 0.3s ease;
}
.todo-card:active { transform: scale(0.98); box-shadow: var(--shadow-md); }
.todo-bar { width: 4px; height: 44px; border-radius: 999px; flex-shrink: 0; }
.todo-body { flex: 1; min-width: 0; }
.todo-body .t { font-size: 14px; font-weight: 700; color: var(--text-title); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-bottom: 6px; }
.todo-body .d { font-size: 12px; color: var(--text-secondary); font-weight: 500; }
.todo-time {
  font-size: 11px; color: var(--brand); flex-shrink: 0;
  font-family: var(--font-mono); font-weight: 700;
  background: var(--brand-bg); padding: 6px 10px; border-radius: 10px;
}

/* 简单的入场动画效果仿真 */
.animate-children > view {
  animation: slideUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
}
.animate-children > view:nth-child(1) { animation-delay: calc(var(--delay-base) + 0.05s); }
.animate-children > view:nth-child(2) { animation-delay: calc(var(--delay-base) + 0.10s); }
.animate-children > view:nth-child(3) { animation-delay: calc(var(--delay-base) + 0.15s); }
.animate-children > view:nth-child(4) { animation-delay: calc(var(--delay-base) + 0.20s); }

@keyframes slideUp {
  0% { opacity: 0; transform: translateY(20px); }
  100% { opacity: 1; transform: translateY(0); }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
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
