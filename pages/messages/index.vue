<template>
  <view class="container" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 沉浸式毛玻璃吸顶头 -->
    <view class="page-header-wrap">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="page-header">
        <view class="header-left">
          <view class="back-btn" @click="goBack">
            <image :src="themeStore.isDark ? '/static/icons/back-light.svg' : '/static/icons/back.svg'" class="back-icon-img" mode="aspectFit" />
          </view>
          <text class="page-title">消息中心</text>
        </view>
        <view class="header-right">
          <text class="page-count" v-if="unreadCount > 0">{{ unreadCount }}条未读</text>
          <view class="mark-all-btn" v-if="unreadCount > 0" @click="handleMarkAllRead">
            <text class="mark-all-text">全部已读</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 分段控制器 -->
    <view class="segment-section">
      <view class="segment-control">
        <view class="segment-item" :class="{ active: currentTab === 'all' }" @click="switchTab('all')">全部</view>
        <view class="segment-item" :class="{ active: currentTab === 'system' }" @click="switchTab('system')">系统</view>
        <view class="segment-item" :class="{ active: currentTab === 'business' }" @click="switchTab('business')">业务</view>
      </view>
    </view>

    <!-- 消息列表 -->
    <view class="list-container">
      <view v-if="filteredList.length === 0 && !loading" class="empty-state">
        <text class="empty-emoji">📭</text>
        <text class="empty-text">消息空空如也</text>
      </view>

      <!-- 分组消息列表 -->
      <view v-for="(item, index) in filteredList" :key="index" class="msg-card" @click="handleRead(item)" :style="{ animationDelay: index * 0.05 + 's' }">

        <!-- Icon -->
        <view class="icon-squircle" :class="getTypeClass(item.type)">
          <uni-icons :type="getTypeIcon(item.type)" size="24" :color="getTypeIconColor(item.type)"></uni-icons>
          <!-- 数字徽章 - 只显示未读数 -->
          <view class="count-badge" v-if="item.unreadCount > 0">{{ item.unreadCount > 99 ? '99+' : item.unreadCount }}</view>
        </view>

        <!-- 内容区 -->
        <view class="content-box">
          <view class="row-top">
            <text class="title">{{ item.title || '系统通知' }}</text>
            <text class="time">{{ formatTime(item.time) }}</text>
          </view>
          <view class="row-bottom">
            <text class="desc">{{ item.detail || '您有一条新消息' }}</text>
          </view>
        </view>

      </view>

      <view v-if="loading" class="loading-bar"><text>加载中...</text></view>
    </view>

    <CustomTabBar :current="3" />
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { getDashboardData, markTypeAllRead } from '@/api/dashboard'
import { useThemeStore } from '@/store/modules/theme'
import { useNotificationStore } from '@/store/modules/notification'
import CustomTabBar from '@/components/CustomTabBar.vue'

const themeStore = useThemeStore()
const notificationStore = useNotificationStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)

onShow(() => { uni.hideTabBar({ animation: false }) })

function goBack() {
  uni.switchTab({ url: '/pages/index' })
}

// 全部已读
async function handleMarkAllRead() {
  uni.showModal({
    title: '提示',
    content: '确定将所有消息标记为已读？',
    success: async (res) => {
      if (res.confirm) {
        uni.showLoading({ title: '处理中...' })
        try {
          // 遍历所有分组，按类型标记全部已读
          const types = [...new Set(filteredList.value.map(item => item.type).filter(Boolean))]
          await Promise.all(types.map(type => markTypeAllRead(type)))
          // 刷新未读数
          await notificationStore.fetchUnreadCount()
          // 重新加载列表
          await loadList()
          uni.showToast({ title: '已全部已读', icon: 'success' })
        } catch (e) {
          console.error('标记全部已读失败:', e)
          uni.showToast({ title: '操作失败', icon: 'none' })
        } finally {
          uni.hideLoading()
        }
      }
    }
  })
}

const list = ref([])
const loading = ref(false)

const currentTab = ref('all')

const unreadCount = ref(0)
const ATTENDANCE_MESSAGE_TYPES = ['leave', 'makeup', 'dayoff', 'leave_application', 'makeup_clock_application', 'day_off_request']
const SYSTEM_MESSAGE_TYPES = ['system', ...ATTENDANCE_MESSAGE_TYPES]
const CUSTOMER_MESSAGE_TYPES = ['customer_next_follow', 'customer_overdue_follow', 'customer_pool_warning', 'customer_pool_entered', 'customer_assigned', 'agent_follow_todo']
const BUSINESS_MESSAGE_TYPES = [...CUSTOMER_MESSAGE_TYPES]

const filteredList = computed(() => {
  if (currentTab.value === 'all') return list.value
  if (currentTab.value === 'system') {
    return list.value.filter(item => SYSTEM_MESSAGE_TYPES.includes(item.type))
  }
  if (currentTab.value === 'business') {
    return list.value.filter(item => BUSINESS_MESSAGE_TYPES.includes(item.type))
  }
  return list.value
})

function switchTab(tab) {
  currentTab.value = tab
}

function getTypeIcon(type) {
  const map = { 'leave': 'calendar-filled', 'makeup': 'wallet-filled', 'dayoff': 'shop-filled', 'system': 'notification-filled',
    'customer_next_follow': 'phone-filled', 'customer_overdue_follow': 'flag-filled', 'customer_pool_warning': 'info-filled',
    'customer_pool_entered': 'person-filled', 'customer_assigned': 'personadd-filled', 'agent_follow_todo': 'chat-filled' }
  return map[type] || 'mail-open-filled'
}

function getTypeIconColor(type) {
  const map = { 'leave': '#3B82F6', 'makeup': '#F59E0B', 'dayoff': '#10B981', 'system': '#F59E0B',
    'customer_next_follow': '#3B82F6', 'customer_overdue_follow': '#EF4444', 'customer_pool_warning': '#F59E0B',
    'customer_pool_entered': '#64748B', 'customer_assigned': '#10B981', 'agent_follow_todo': '#8B5CF6' }
  return map[type] || '#8B5CF6'
}

function getTypeClass(type) {
  const map = { 'leave': 'blue', 'makeup': 'yellow', 'dayoff': 'green', 'system': 'yellow',
    'customer_next_follow': 'blue', 'customer_overdue_follow': 'orange', 'customer_pool_warning': 'yellow',
    'customer_pool_entered': 'default', 'customer_assigned': 'green', 'agent_follow_todo': 'purple' }
  return map[type] || 'purple'
}

function formatTime(t) {
  if (!t) return ''
  try {
    // 处理不同的时间格式
    let dateStr = String(t)
    // 如果是时间戳
    if (/^\d+$/.test(dateStr)) {
      const d = new Date(parseInt(dateStr))
      if (isNaN(d.getTime())) return ''
      return formatDate(d)
    }
    // 如果是日期字符串
    const d = new Date(dateStr.replace(/-/g, '/'))
    if (isNaN(d.getTime())) return ''
    return formatDate(d)
  } catch (e) {
    return ''
  }
}

function formatDate(d) {
  // 再次检查日期有效性
  if (!d || Number.isNaN(d.getTime())) return ''

  const now = new Date()
  const diff = now - d
  const isToday = now.toDateString() === d.toDateString()
  if (isToday) {
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
    return String(d.getHours()).padStart(2,'0') + ':' + String(d.getMinutes()).padStart(2,'0')
  }
  const yesterday = new Date(now)
  yesterday.setDate(yesterday.getDate() - 1)
  if (yesterday.toDateString() === d.toDateString()) return '昨天'

  const month = d.getMonth() + 1
  const date = d.getDate()
  if (Number.isNaN(month) || Number.isNaN(date)) return ''

  return String(month).padStart(2,'0') + '/' + String(date).padStart(2,'0')
}

function syncUnreadFromList() {
  let total = 0
  list.value.forEach(group => {
    total += group.unreadCount || 0
  })
  unreadCount.value = total
  notificationStore.setUnreadCount(total)
}

async function loadList(reset = true) {
  loading.value = true
  try {
    const res = await getDashboardData()
    console.log('Dashboard data:', JSON.stringify(res.data))
    if (res.code === 200 && res.data) {
      const todoList = res.data.todoList || []
      console.log('TodoList:', JSON.stringify(todoList))
      list.value = todoList.map(item => ({
        type: item.type,
        title: item.title,
        detail: item.detail,
        time: item.time,
        count: item.count || 0,
        unreadCount: item.unreadCount || 0,
        items: item.items || []
      }))
      syncUnreadFromList()
    }
  } catch (e) { console.error(e) }
  finally { loading.value = false }
}

onShow(() => {
  loadList()
})

onPullDownRefresh(async () => {
  await loadList()
  uni.stopPullDownRefresh()
})

function handleRead(item) {
  console.log('Clicked item:', JSON.stringify(item))
  console.log('Items array length:', item.items ? item.items.length : 0)

  // 使用storage传递数据，避免事件时序问题
  uni.setStorageSync('messageDetailData', {
    type: item.type,
    items: item.items || []
  })

  console.log('Storage set successfully')

  uni.navigateTo({
    url: '/pages/messages/detail?type=' + item.type
  })
}

onShow(() => {
  loadList()
  // 刷新未读数
  notificationStore.fetchUnreadCount()
})
</script>

<style lang="scss" scoped>
.container { 
  min-height: 100vh; 
  background: var(--bg-base, #F5F5F7); 
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

/* 毛玻璃吸顶头 */
.page-header-wrap {
  position: sticky; top: 0; z-index: 100;
  background: rgba(245,245,247,0.8);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(226,232,240,0.5);
}
.page-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 24px 14px;
}
.header-left {
  display: flex; align-items: center; gap: 12px;
}
.back-btn {
  width: 32px; height: 32px; border-radius: 50%;
  background: var(--bg-card, #FFF);
  border: 1px solid rgba(226,232,240,0.6);
  display: flex; justify-content: center; align-items: center;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  transition: transform 0.15s;
  &:active { transform: scale(0.9); }
  .back-icon-img { width: 20px; height: 20px; }
}
.page-title { font-size: 18px; font-weight: 700; color: var(--text-title, #0F172A); letter-spacing: -0.02em; }
.page-count { font-size: 11px; font-weight: 700; color: var(--text-muted, #94A3B8); }
.header-right {
  display: flex; align-items: center; gap: 10px;
}
.mark-all-btn {
  padding: 4px 10px;
  background: var(--brand);
  border-radius: 12px;
  &:active { opacity: 0.8; transform: scale(0.96); }
  .mark-all-text {
    font-size: 11px; font-weight: 700; color: #FFFFFF;
  }
}

/* 分段控制器 */
.segment-section {
  padding: 16px 24px 12px;
  display: flex; justify-content: center;
}
.segment-control { 
  display: flex; width: 60%;
  background: rgba(226, 232, 240, 0.5); 
  border-radius: 12px; 
  padding: 4px; 
}
.segment-item { 
  flex: 1; 
  text-align: center; 
  padding: 6px 0; 
  font-size: 12px; 
  font-weight: 700; 
  color: var(--text-muted, #94A3B8); 
  border-radius: 8px; 
  transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
  
  &.active { 
    background: var(--bg-card, #FFFFFF); 
    color: var(--text-title, #0F172A); 
    box-shadow: 0 1px 3px rgba(0,0,0,0.06); 
  }
}

.list-container {
  flex: 1;
  position: relative; z-index: 1;
  padding: 0 32rpx 24rpx;
}

.empty-state {
  display: flex; flex-direction: column; align-items: center; padding: 100px 0;
  .empty-emoji { font-size: 48px; margin-bottom: 12px; opacity: 0.8; }
  .empty-text { font-size: 14px; color: var(--text-muted, #94A3B8); font-weight: 500; }
}

.msg-card {
  display: flex; 
  align-items: center;
  padding: 32rpx;
  background: rgba(255,255,255,0.7);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  margin-bottom: 24rpx;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  &:active {
    background: rgba(255,255,255,0.9);
    transform: scale(0.96); box-shadow: 0 4px 12rpx rgba(191,162,219,0.05);
  }

  .icon-squircle { 
    width: 96rpx; height: 96rpx; 
    border-radius: 32rpx; 
    display: flex; align-items: center; justify-content: center; 
    flex-shrink: 0;
    position: relative;
    box-shadow: inset 0 2rpx 8rpx rgba(255,255,255,0.8);
    
    &.blue { background: rgba(59, 130, 246, 0.15); border: 1px solid rgba(59, 130, 246, 0.2); }
    &.yellow { background: rgba(245, 158, 11, 0.15); border: 1px solid rgba(245, 158, 11, 0.2); }
    &.green { background: rgba(16, 185, 129, 0.15); border: 1px solid rgba(16, 185, 129, 0.2); }
    &.orange { background: rgba(249, 115, 22, 0.15); border: 1px solid rgba(249, 115, 22, 0.2); }
    &.purple { background: rgba(139, 92, 246, 0.15); border: 1px solid rgba(139, 92, 246, 0.2); }
    &.default { background: rgba(148, 163, 184, 0.15); border: 1px solid rgba(148, 163, 184, 0.2); }
    
    .count-badge {
      position: absolute; top: -6rpx; right: -6rpx;
      min-width: 36rpx; height: 36rpx; padding: 0 8rpx;
      background: var(--error);
      color: #FFFFFF;
      font-size: 20rpx; font-weight: 800;
      border-radius: 18rpx;
      display: flex; align-items: center; justify-content: center;
      line-height: 1;
      border: 4rpx solid #FFFFFF;
      box-shadow: 0 4rpx 8rpx rgba(239, 68, 68, 0.3);
    }
  }

  .content-box { 
    flex: 1; margin-left: 24rpx; overflow: hidden;
    display: flex; flex-direction: column; justify-content: center; gap: 8rpx;
    
    .row-top { 
      display: flex; justify-content: space-between; align-items: center;
      .title { font-size: 30rpx; color: var(--text-title); font-weight: 800; }
      .time { font-size: 22rpx; color: var(--text-muted); font-weight: 600; }
    }
    .row-bottom { 
      .desc {
        font-size: 26rpx; color: var(--text-secondary); line-height: 1.5; font-weight: 500;
        display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
      }
    }
  }
}

.loading-bar { text-align: center; padding: 20px 0; color: var(--text-muted, #94A3B8); font-size: 12px; }

@keyframes slideInUp { 
  from { opacity: 0; transform: translateY(10px); } 
  to { opacity: 1; transform: translateY(0); } 
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .page-header-wrap {
    background: rgba(11,15,26,0.8);
    border-bottom-color: rgba(30,41,59,0.5);
  }

  .back-btn {
    border-color: rgba(255,255,255,0.1);
    background: rgba(30,41,59,0.8);
  }

  .segment-control {
    background: rgba(30,41,59,0.5);

    .segment-item {
      color: var(--text-secondary);

      &.active {
        background: rgba(30,41,59,0.9);
        color: var(--text-title);
      }
    }
  }

  .msg-card {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);

    &:active {
      background: rgba(30,41,59,0.8);
    }
  }
}
</style>
