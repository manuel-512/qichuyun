<template>
  <view class="container" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 沉浸式标题头 -->
    <view class="page-header-wrap">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="page-header">
        <view class="header-left">
          <view class="back-btn" @click="goBack">
            <image :src="themeStore.isDark ? '/static/icons/back-light.svg' : '/static/icons/back.svg'" class="back-icon-img" mode="aspectFit" />
          </view>
          <text class="page-title">{{ pageTitle }}</text>
        </view>
        <view class="header-right">
          <view class="mark-all-btn" v-if="unreadCount > 0" @click="handleMarkAllRead">
            <text class="mark-all-text">全部已读</text>
          </view>
        </view>
      </view>
    </view>

    <view class="list-container">
      <scroll-view scroll-y class="list-scroll">
        <view v-if="list.length === 0" class="empty-state">
          <text class="empty-emoji">📭</text>
          <text class="empty-text">暂无消息</text>
        </view>

        <view v-for="(item, index) in list" :key="index" class="msg-card" :class="{ 'unread': !item.isRead }" @click="handleRead(item)" :style="{ animationDelay: index * 0.05 + 's' }">
          <view class="icon-squircle" :class="getTypeClass(messageType)">
            <uni-icons :type="getTypeIcon(messageType)" size="24" :color="getTypeIconColor(messageType)"></uni-icons>
            <!-- 未读标记 -->
            <view class="unread-dot" v-if="!item.isRead"></view>
          </view>

          <view class="content-box">
            <view class="row-top">
              <text class="title">{{ item.title }}</text>
              <text class="time">{{ formatTime(item.time) }}</text>
            </view>
            <view class="row-bottom">
              <text class="desc">{{ item.detail || item.content || '' }}</text>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useThemeStore } from '@/store/modules/theme'
import { useNotificationStore } from '@/store/modules/notification'
import { markMessageRead, markTypeAllRead } from '@/api/dashboard'

const themeStore = useThemeStore()
const notificationStore = useNotificationStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)

const messageType = ref('')
const list = ref([])
const CUSTOMER_MESSAGE_TYPES = ['customer_next_follow', 'customer_overdue_follow', 'customer_pool_warning', 'customer_pool_entered', 'customer_assigned', 'agent_follow_todo']

// 当前列表中的未读数量
const unreadCount = computed(() => {
  return list.value.filter(item => !item.isRead || item.isRead === 0 || item.isRead === false).length
})

const pageTitle = computed(() => {
  const map = {
    'leave': '请假申请审批通知',
    'makeup': '补卡申请审批通知',
    'dayoff': '调休申请审批通知',
    'customer_next_follow': '客户下次跟进提醒',
    'customer_overdue_follow': '客户超期未跟进提醒',
    'customer_pool_warning': '客户即将进入公海池',
    'customer_pool_entered': '客户已进入公海池',
    'customer_assigned': '客户分配提醒',
    'agent_follow_todo': 'Agent跟进待办'
  }
  return map[messageType.value] || '消息详情'
})

function goBack() {
  uni.navigateBack()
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
    let dateStr = String(t)
    if (/^\d+$/.test(dateStr)) {
      const d = new Date(Number.parseInt(dateStr))
      if (Number.isNaN(d.getTime())) return ''
      return formatDate(d)
    }
    const d = new Date(dateStr.replace(/-/g, '/'))
    if (Number.isNaN(d.getTime())) return ''
    return formatDate(d)
  } catch (e) {
    return ''
  }
}

function formatDate(d) {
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

// 全部已读（按当前消息类型）
async function handleMarkAllRead() {
  if (!messageType.value || unreadCount.value === 0) return

  uni.showModal({
    title: '提示',
    content: `确定将"${pageTitle.value}"的全部消息标记为已读？`,
    success: async (res) => {
      if (res.confirm) {
        uni.showLoading({ title: '处理中...' })
        try {
          await markTypeAllRead(messageType.value)
          // 刷新全局未读数
          await notificationStore.fetchUnreadCount()
          // 更新本地列表的已读状态
          list.value.forEach(item => {
            item.isRead = 1
          })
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

function handleRead(item) {
  console.log('handleRead called, item:', JSON.stringify(item))
  console.log('item.id:', item.id, 'item.type:', item.type)

  if (item.id && item.type) {
    // 如果该条消息未读，先标记为已读
    const isUnread = !item.isRead || item.isRead === 0 || item.isRead === false
    if (isUnread) {
      markMessageRead(item.type, item.id).then(() => {
        console.log('标记已读成功')
        // 更新本地列表中的已读状态
        const idx = list.value.findIndex(i => i.id === item.id)
        if (idx !== -1) {
          list.value[idx].isRead = 1
        }
        // 刷新全局未读数
        notificationStore.fetchUnreadCount()
      }).catch(err => {
        console.error('标记已读失败:', err)
      })
    }

    if (CUSTOMER_MESSAGE_TYPES.includes(item.type)) {
      const customerId = item.customerId || item.businessId || item.id
      if (customerId) {
        uni.navigateTo({ url: '/pages/customer/detail?id=' + customerId })
      }
      return
    }

    const source = item.source || 'notification'
    const url = `/pages/approval/detail?id=${item.id}&type=${item.type}&source=${source}`
    console.log('Navigating to:', url)
    uni.navigateTo({ url })
  } else {
    console.log('item.id or item.type is empty, cannot navigate')
  }
}

onMounted(() => {
  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  const options = currentPage.options || {}
  messageType.value = options.type || ''

  console.log('messageType:', messageType.value, 'length:', messageType.value.length)

  // 从storage读取数据
  const data = uni.getStorageSync('messageDetailData')

  if (data) {
    console.log('data.type:', data.type, 'length:', data.type ? data.type.length : 0)
    console.log('typeof data.type:', typeof data.type)
    console.log('typeof messageType:', typeof messageType.value)
    console.log('Strict equal:', data.type === messageType.value)
    console.log('Items count:', data.items ? data.items.length : 0)

    // 直接赋值，不做类型比较
    list.value = data.items || []
    console.log('List assigned:', list.value.length, 'items')
    uni.removeStorageSync('messageDetailData')
  } else {
    console.log('No data in storage')
  }
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  display: flex;
  flex-direction: column;
  position: relative; overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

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

.list-container {
  flex: 1;
  position: relative; z-index: 1;
  padding: 0 32rpx;
}

.list-scroll {
  height: calc(100vh - 120px);
  padding: 32rpx 0;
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

  &.unread {
    background: rgba(255,255,255,0.9);
    border-left: 6rpx solid var(--brand);
    box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.15);
  }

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

    .unread-dot {
      position: absolute; top: -4rpx; right: -4rpx;
      width: 24rpx; height: 24rpx;
      background: var(--error);
      border-radius: 50%;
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

@keyframes slideInUp {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.dark-mode {
  .page-header-wrap { background: rgba(11,15,26,0.8); border-bottom-color: rgba(30,41,59,0.5); }
  .back-btn { border-color: var(--border, #1E293B); }

  .msg-card {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);

    &.unread {
      background: rgba(30,41,59,0.8);
      box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.2);
    }

    &:active {
      background: rgba(30,41,59,0.7);
    }
  }
}
</style>
