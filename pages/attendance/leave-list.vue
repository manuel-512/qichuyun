<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 -->
    <view class="top-deco">
      <view class="deco-blob deco-blob-1"></view>
      <view class="deco-blob deco-blob-2"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-icon">
        <text>📋</text>
      </view>
      <view class="header-text">
        <text class="header-title">请假记录</text>
        <text class="header-sub">每一次休息，都是为了更好地出发</text>
      </view>
    </view>

    <!-- 柔和筛选栏 -->
    <view class="filter-bar">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="filter-tab"
        :class="{ active: currentTab === tab.value }"
        @click="currentTab = tab.value; loadList()"
      >
        <view v-if="currentTab === tab.value" class="tab-indicator"></view>
        <text>{{ tab.label }}</text>
        <text v-if="tab.count !== undefined" class="tab-count">{{ tab.count }}</text>
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <!-- 加载中骨架屏 -->
      <view v-if="loading && list.length === 0" class="skeleton-wrap">
        <view v-for="i in 3" :key="i" class="skeleton-card">
          <view class="skeleton-line short"></view>
          <view class="skeleton-line"></view>
          <view class="skeleton-line medium"></view>
        </view>
      </view>

      <!-- 空状态 -->
      <view v-else-if="list.length === 0 && !loading" class="empty-state">
        <view class="empty-illustration">
          <view class="empty-circle outer"></view>
          <view class="empty-circle inner"></view>
          <view class="empty-moon"></view>
        </view>
        <text class="empty-title">{{ getEmptyTitle() }}</text>
        <text class="empty-desc">{{ getEmptyDesc() }}</text>
      </view>

      <!-- 列表项 -->
      <view
        v-for="(item, index) in list"
        :key="item.id"
        class="list-item"
        :class="'type-' + item.leaveType"
        :style="{ animationDelay: index * 0.05 + 's' }"
        @click="navToDetail(item)"
      >
        <!-- 左侧色带 + 类型图标 -->
        <view class="item-left">
          <view class="type-dot" :class="'dot-' + item.leaveType">
            <text class="dot-check" v-if="item.status === 1">✓</text>
            <text class="dot-icon" v-else>{{ getTypeIcon(item.leaveType) }}</text>
          </view>
        </view>

        <!-- 卡片主体 -->
        <view class="item-body">
          <view class="item-top">
            <view class="type-info">
              <text class="type-name">{{ getLeaveTypeName(item.leaveType) }}</text>
              <text v-if="item.leaveType === 3" class="paid-flag">薪</text>
            </view>
            <!-- 半圆状态指示器 -->
            <view class="status-arc" :class="'arc-' + getStatusKey(item.status)">
              <text class="arc-text">{{ getStatusText(item.status) }}</text>
            </view>
          </view>

          <!-- 天数大数字 -->
          <view class="days-display">
            <text class="days-num">{{ item.leaveDays || '-' }}</text>
            <text class="days-unit">天</text>
          </view>

          <view class="item-meta">
            <text class="meta-date">{{ formatDate(item.startTime) }} ~ {{ formatDate(item.endTime) }}</text>
            <text class="meta-time">{{ getRelativeTime(item.createTime) }}</text>
          </view>

          <view class="item-reason" v-if="item.reason">
            <text class="reason-text">{{ item.reason }}</text>
          </view>
        </view>

        <!-- 撤销按钮 -->
        <view class="item-action" v-if="item.status === 0 || item.status === '待审批'" @click.stop="handleCancel(item)">
          <view class="cancel-circle">
            <text>✕</text>
          </view>
        </view>
      </view>

      <!-- 到底了 -->
      <view v-if="list.length > 0 && !hasMore" class="list-end">
        <text>— 已展示全部记录 —</text>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listLeave, cancelLeave } from '@/api/leave'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const list = ref([])
const loading = ref(false)
const refreshing = ref(false)
const currentTab = ref('')
const pageNum = ref(1)
const hasMore = ref(true)

const tabs = [
  { label: '全部', value: '', count: undefined },
  { label: '待审批', value: '0', count: 0 },
  { label: '已通过', value: '1', count: 0 },
  { label: '已拒绝', value: '2', count: 0 }
]

// 请假类型颜色
const typeColorMap = {
  1: { color: '#26C6DA', light: '#E0F7FA', name: '病假' },
  2: { color: '#FF8A65', light: '#FFF0EC', name: '事假' },
  3: { color: '#66BB6A', light: '#F1F8F0', name: '年假' },
  4: { color: '#FF7043', light: '#FBE9E7', name: '婚假' },
  5: { color: '#FFB74D', light: '#FFF8E1', name: '产假' }
}

const typeIconMap = { 1: '💧', 2: '🏠', 3: '🌿', 4: '💐', 5: '🍼' }

function getLeaveTypeName(type) {
  return typeColorMap[type]?.name || '其他'
}

function getTypeIcon(type) {
  return typeIconMap[type] || '📄'
}

function getStatusKey(status) {
  const map = { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }
  return map[status] || 'pending'
}

function getStatusText(status) {
  const map = { 0: '待审批', 1: '已通过', 2: '已拒绝', 3: '已撤销' }
  return map[status] || status || '未知'
}

function getEmptyTitle() {
  const map = { '': '暂无请假记录', '0': '没有待审批的申请', '1': '还没有通过的假期', '2': '没有被拒绝的申请' }
  return map[currentTab.value] || '暂无记录'
}

function getEmptyDesc() {
  const map = {
    '': '今天格子是空的，给自己放个假吧~',
    '0': '提交请假申请，给自己放个假吧',
    '1': '好好休息，假期会有的',
    '2': '没有被拒绝过，很棒！'
  }
  return map[currentTab.value] || '休息是为了走更远的路'
}

// 相对时间
function getRelativeTime(dateStr) {
  if (!dateStr) return ''
  const now = new Date()
  const date = new Date(dateStr)
  const diff = now - date
  const seconds = Math.floor(diff / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (seconds < 60) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  return formatDate(dateStr)
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return dateStr.substring(0, 10)
}

function navToDetail(item) {
  uni.navigateTo({
    url: `/pages/approval/detail?id=${item.id}&type=leave`
  })
}

async function loadList(reset = true) {
  if (reset) {
    pageNum.value = 1
    hasMore.value = true
  }
  loading.value = true
  try {
    const query = { pageNum: pageNum.value, pageSize: 10 }
    if (currentTab.value !== '') query.status = currentTab.value
    const res = await listLeave(query)
    if (res.code === 200 || res.code === 0) {
      const rows = res.rows || res.data || []
      if (reset) {
        list.value = rows
      } else {
        list.value = [...list.value, ...rows]
      }
      hasMore.value = rows.length >= 10
      // 更新各tab数量
      updateTabCounts(res.total || rows.length)
    }
  } catch (e) {
    console.error('加载请假列表失败', e)
  } finally {
    loading.value = false
    setTimeout(() => { refreshing.value = false }, 500)
  }
}

function updateTabCounts(total) {
  // 实际项目中可以从接口一次性获取各状态数量
  // 这里简化处理，保持原逻辑
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  pageNum.value++
  loadList(false)
}

async function onRefresh() {
  refreshing.value = true
  await loadList(true)
}

async function handleCancel(item) {
  try {
    await proxy.$modal.confirm('确认撤销该请假申请？')
    const res = await cancelLeave(item.id)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('撤销成功')
      loadList()
    } else {
      proxy.$modal.msgError(res.msg || '撤销失败')
    }
  } catch (e) {
    // 用户取消
  }
}

onMounted(() => {
  loadList()
})

</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  position: relative;
  overflow: hidden;
}

/* 顶部装饰 blobs */
.top-deco {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}
.deco-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(80rpx);
  opacity: 0.15;
}
.deco-blob-1 {
  width: 400rpx;
  height: 400rpx;
  background: #FF8A65;
  top: -100rpx;
  right: -100rpx;
}
.deco-blob-2 {
  width: 300rpx;
  height: 300rpx;
  background: #26C6DA;
  top: -50rpx;
  left: -150rpx;
  opacity: 0.1;
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 20rpx) 40rpx 20rpx;
  position: relative;

  .header-icon {
    width: 88rpx;
    height: 88rpx;
    background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
    border-radius: 24rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: var(--shadow-warm-btn);

    text { font-size: 40rpx; }
  }

  .header-text {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  .header-title {
    font-size: 36rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .header-sub {
    font-size: 22rpx;
    color: var(--text-muted);
  }
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  background: var(--bg-card);
  margin: 0 30rpx;
  border-radius: var(--r-warm-lg);
  padding: 10rpx 8rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  position: relative;

  .filter-tab {
    flex: 1;
    text-align: center;
    padding: 16rpx 0;
    font-size: 26rpx;
    color: var(--text-muted);
    border-radius: 20rpx;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8rpx;
    position: relative;

    &.active {
      color: var(--coral);
      font-weight: 600;
      background: var(--coral-bg);
    }

    .tab-indicator {
      position: absolute;
      bottom: 4rpx;
      left: 50%;
      transform: translateX(-50%);
      width: 32rpx;
      height: 6rpx;
      background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
      border-radius: 3rpx;
    }

    .tab-count {
      font-size: 20rpx;
      background: var(--coral-bg);
      color: var(--coral);
      padding: 2rpx 10rpx;
      border-radius: 20rpx;
      font-weight: 600;
    }
  }
}

/* 列表区域 */
.list-scroll {
  height: calc(100vh - 340rpx);
  padding: 20rpx 30rpx;
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 80rpx 40rpx;
  animation: fadeIn 0.5s ease-out;

  .empty-illustration {
    position: relative;
    width: 200rpx;
    height: 200rpx;
    margin-bottom: 40rpx;

    .empty-circle {
      position: absolute;
      border-radius: 50%;

      &.outer {
        width: 200rpx;
        height: 200rpx;
        background: linear-gradient(135deg, #FFF0EC 0%, #FFF8E1 100%);
        top: 0;
        left: 0;
        animation: breathe 3s ease-in-out infinite;
      }

      &.inner {
        width: 140rpx;
        height: 140rpx;
        background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
        top: 30rpx;
        left: 30rpx;
        opacity: 0.2;
        animation: breathe 3s ease-in-out infinite 0.5s;
      }
    }

    .empty-moon {
      position: absolute;
      width: 100rpx;
      height: 100rpx;
      background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
      border-radius: 50%;
      top: 50rpx;
      left: 50rpx;
      box-shadow: 0 8rpx 32rpx rgba(255, 138, 101, 0.3);

      &::before {
        content: '';
        position: absolute;
        width: 80rpx;
        height: 80rpx;
        background: var(--bg-base);
        border-radius: 50%;
        top: -20rpx;
        left: -30rpx;
      }
    }
  }

  .empty-title {
    font-size: 32rpx;
    font-weight: 600;
    color: var(--text-title);
    margin-bottom: 12rpx;
  }

  .empty-desc {
    font-size: 26rpx;
    color: var(--text-muted);
    text-align: center;
    line-height: 1.6;
  }
}

/* 骨架屏 */
.skeleton-wrap {
  padding-top: 20rpx;
}
.skeleton-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  padding: 32rpx;
  margin-bottom: 20rpx;
  border: 1rpx solid var(--border);

  .skeleton-line {
    height: 24rpx;
    background: linear-gradient(90deg, var(--bg-inset) 25%, var(--border) 50%, var(--bg-inset) 75%);
    background-size: 200% 100%;
    border-radius: 12rpx;
    margin-bottom: 16rpx;
    animation: shimmer 1.5s infinite;

    &.short { width: 40%; }
    &.medium { width: 65%; }
  }
}

/* 列表项卡片 */
.list-item {
  display: flex;
  align-items: stretch;
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  margin-bottom: 20rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  overflow: hidden;
  animation: slideInUp 0.35s cubic-bezier(0.4, 0, 0.2, 1) both;
  transition: transform 0.2s, box-shadow 0.2s;

  &:active {
    transform: scale(0.98);
    box-shadow: var(--shadow-warm-sm);
  }

  /* 左侧色带 */
  &::before {
    content: '';
    width: 8rpx;
    flex-shrink: 0;
    background: var(--item-accent, #FF8A65);
  }

  &.type-1 { --item-accent: #26C6DA; }
  &.type-2 { --item-accent: #FF8A65; }
  &.type-3 { --item-accent: #66BB6A; }
  &.type-4 { --item-accent: #FF7043; }
  &.type-5 { --item-accent: #FFB74D; }
}

/* 左侧图标区 */
.item-left {
  display: flex;
  align-items: center;
  padding: 0 24rpx;

  .type-dot {
    width: 72rpx;
    height: 72rpx;
    border-radius: 20rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    font-size: 28rpx;
    position: relative;

    &.dot-1 { background: #E0F7FA; }
    &.dot-2 { background: #FFF0EC; }
    &.dot-3 { background: #F1F8F0; }
    &.dot-4 { background: #FBE9E7; }
    &.dot-5 { background: #FFF8E1; }

    .dot-icon { font-size: 32rpx; }

    .dot-check {
      color: #66BB6A;
      font-size: 28rpx;
      font-weight: 700;
    }
  }
}

/* 卡片主体 */
.item-body {
  flex: 1;
  padding: 24rpx 16rpx 24rpx 0;

  .item-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12rpx;
  }

  .type-info {
    display: flex;
    align-items: center;
    gap: 10rpx;
  }

  .type-name {
    font-size: 30rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .paid-flag {
    font-size: 18rpx;
    padding: 2rpx 10rpx;
    background: #FFF7E6;
    color: #FFB74D;
    border-radius: 8rpx;
    font-weight: 600;
    border: 1rpx solid #FFE0B2;
  }
}

/* 半圆状态 */
.status-arc {
  height: 48rpx;
  padding: 0 20rpx;
  border-radius: 24rpx 0 0 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 100rpx;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    right: -20rpx;
    top: 0;
    bottom: 0;
    width: 20rpx;
    border-radius: 50% 0 0 50%;
  }

  .arc-text {
    font-size: 22rpx;
    font-weight: 600;
    position: relative;
    z-index: 1;
  }

  &.arc-pending {
    background: var(--status-pending-bg);
    color: var(--coral);
    &::before { background: var(--coral-bg); box-shadow: 0 0 12rpx var(--coral-glow); }
  }

  &.arc-approved {
    background: var(--status-approved-bg);
    color: var(--success-warm);
    &::before { background: rgba(102, 187, 106, 0.1); }
  }

  &.arc-rejected {
    background: var(--status-rejected-bg);
    color: var(--error);
    &::before { background: rgba(239, 68, 68, 0.08); }
  }

  &.arc-cancelled {
    background: var(--bg-inset);
    color: var(--text-muted);
    &::before { background: var(--border); }
  }
}

/* 天数大数字 */
.days-display {
  display: flex;
  align-items: baseline;
  gap: 6rpx;
  margin-bottom: 12rpx;

  .days-num {
    font-size: 56rpx;
    font-weight: 800;
    color: var(--item-accent, var(--coral));
    line-height: 1;
    font-variant-numeric: tabular-nums;
  }

  .days-unit {
    font-size: 26rpx;
    color: var(--text-muted);
    font-weight: 500;
  }
}

/* 元信息 */
.item-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;

  .meta-date {
    font-size: 22rpx;
    color: var(--text-muted);
  }

  .meta-time {
    font-size: 20rpx;
    color: var(--text-disabled);
  }
}

/* 理由 */
.item-reason {
  .reason-text {
    font-size: 22rpx;
    color: var(--text-secondary);
    line-height: 1.5;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }
}

/* 撤销按钮 */
.item-action {
  display: flex;
  align-items: center;
  padding: 0 20rpx;
  border-left: 1rpx solid var(--border);

  .cancel-circle {
    width: 56rpx;
    height: 56rpx;
    border-radius: 50%;
    background: var(--status-rejected-bg);
    display: flex;
    justify-content: center;
    align-items: center;
    transition: all 0.2s;

    text {
      font-size: 22rpx;
      color: var(--error);
      font-weight: 300;
    }

    &:active {
      transform: scale(0.9);
      background: var(--error);
      text { color: white; }
    }
  }
}

/* 列表到底 */
.list-end {
  text-align: center;
  padding: 30rpx 0;
  color: var(--text-disabled);
  font-size: 22rpx;
}

/* 动画 */
@keyframes slideInUp {
  from { opacity: 0; transform: translateY(24rpx); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes breathe {
  0%, 100% { transform: scale(1); opacity: 0.15; }
  50% { transform: scale(1.05); opacity: 0.2; }
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .deco-blob-1 { opacity: 0.08; }
  .deco-blob-2 { opacity: 0.05; }

  .filter-bar {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
  }

  .filter-tab.active {
    background: rgba(255, 138, 101, 0.15);
  }

  .list-item {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .item-reason .reason-text {
    color: var(--text-secondary);
  }

  .empty-illustration .empty-circle.outer {
    background: linear-gradient(135deg, rgba(255, 138, 101, 0.1) 0%, rgba(255, 183, 77, 0.08) 100%);
  }

  .empty-moon {
    box-shadow: 0 8rpx 32rpx rgba(255, 138, 101, 0.15);
  }

  .skeleton-card {
    background: rgba(30, 41, 59, 0.4);
    border-color: rgba(255, 255, 255, 0.06);
  }
}
</style>
