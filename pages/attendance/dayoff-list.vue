<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 blobs -->
    <view class="top-deco">
      <view class="glow-orb orb-1"></view>
      <view class="glow-orb orb-2"></view>
      <view class="glow-orb orb-3"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-glow"></view>
      <view class="header-icon">
        <uni-icons type="refresh" :size="24" color="#ffffff"></uni-icons>
      </view>
      <view class="header-text">
        <text class="header-title">调休记录</text>
        <text class="header-sub">休息好，才能工作更好</text>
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
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <!-- 骨架屏 -->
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
          <view class="icon-moon-empty"></view>
        </view>
        <text class="empty-title">{{ getEmptyTitle() }}</text>
        <text class="empty-desc">{{ getEmptyDesc() }}</text>
      </view>

      <!-- 列表项 -->
      <view
        v-for="(item, index) in list"
        :key="item.id"
        class="art-card"
        :class="getDayoffTypeClass(item.dayOffType)"
        :style="{ animationDelay: index * 0.05 + 's' }"
        @click="navToDetail(item)"
      >
        <!-- 顶部彩色渐变条 -->
        <view class="card-top-bar" :class="getDayoffTypeClass(item.dayOffType)"></view>

        <!-- 主体 -->
        <view class="card-body">
          <!-- 左侧艺术图标区 -->
          <view class="card-art">
            <view class="art-circle" :class="getDayoffTypeClass(item.dayOffType)">
              <!-- 全天：月亮 CSS -->
              <view v-if="item.dayOffType == 1 || item.dayOffType == '1'" class="icon-moon-card"></view>
              <!-- 半天：太阳 CSS -->
              <view v-else class="icon-sun-card"></view>
            </view>
            <!-- 环形脉冲 -->
            <view class="art-ring" :class="getDayoffTypeClass(item.dayOffType)"></view>
          </view>

          <!-- 中间内容区 -->
          <view class="card-content">
            <!-- 日期艺术展示 -->
            <view class="date-art">
              <text class="date-num">{{ item.dayOffDate }}</text>
              <text class="date-range-sep" v-if="item.dayOffEndDate && item.dayOffEndDate !== item.dayOffDate"> ~ </text>
              <text class="date-num" v-if="item.dayOffEndDate && item.dayOffEndDate !== item.dayOffDate">{{ item.dayOffEndDate }}</text>
              <view class="date-glow" :class="getDayoffTypeClass(item.dayOffType)"></view>
            </view>

            <!-- 天数大数字 -->
            <view class="days-display" v-if="item.dayOffDays">
              <text class="days-num">{{ item.dayOffDays }}</text>
              <text class="days-unit">天</text>
              <view class="dayoff-type-badge" :class="item.dayOffType == 2 || item.dayOffType == '2' ? 'half' : 'full'">
                <text>{{ item.dayOffType == 2 || item.dayOffType == '2' ? '半天' : '全天' }}</text>
              </view>
              <view class="quota-type-badge" :class="getQuotaTypeClass(item.quotaType)">
                <text>{{ getQuotaTypeText(item.quotaType) }}</text>
              </view>
            </view>

            <!-- 理由 -->
            <view class="item-reason" v-if="item.reason">
              <text class="reason-text">{{ item.reason }}</text>
            </view>

            <!-- 时间戳 -->
            <view class="item-meta" v-if="item.createTime">
              <text class="meta-time">{{ formatDate(item.createTime) }}</text>
            </view>
          </view>

          <!-- 右侧状态环 -->
          <view class="card-status">
            <view class="status-ring" :class="'ring-' + getStatusKey(item.status)">
              <text class="ring-text">{{ getStatusText(item.status) }}</text>
            </view>
          </view>
        </view>

        <!-- 撤销按钮 -->
        <view class="card-action" v-if="item.status === 0 || item.status === '0'" @click.stop="handleCancel(item)">
          <view class="cancel-circle">
            <uni-icons type="close" :size="14" color="#A197A8"></uni-icons>
          </view>
        </view>
      </view>

      <view v-if="list.length > 0 && !hasMore" class="list-end">
        <text>— 已展示全部记录 —</text>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listDayoff, cancelDayoff } from '@/api/dayoff'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const list = ref([])
const loading = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const hasMore = ref(true)
const currentTab = ref('')

const tabs = [
  { label: '全部', value: '' },
  { label: '待审批', value: '0' },
  { label: '已通过', value: '1' },
  { label: '已拒绝', value: '2' }
]

function getStatusKey(status) {
  const map = { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }
  return map[status] || 'pending'
}

function getStatusText(s) {
  const map = { 0: '待审批', 1: '已通过', 2: '已拒绝', 3: '已撤销' }
  return map[s] || s || '未知'
}

function getDayoffTypeClass(type) {
  return type == 2 || type == '2' ? 'half-day' : 'full-day'
}

function getQuotaTypeText(type) {
  return Number(type || 1) === 2 ? '法定带薪假期' : '普通调休'
}

function getQuotaTypeClass(type) {
  return Number(type || 1) === 2 ? 'legal' : 'normal'
}

function getEmptyTitle() {
  const map = { '': '暂无调休记录', '0': '没有待审批的申请', '1': '还没有通过的调休', '2': '没有被拒绝的申请' }
  return map[currentTab.value] || '暂无记录'
}

function getEmptyDesc() {
  const map = {
    '': '给自己安排一段休息时光吧',
    '0': '有需要调休的情况吗？',
    '1': '调休通过后这里会显示',
    '2': '没有被拒绝过，很棒！'
  }
  return map[currentTab.value] || ''
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return dateStr.substring(0, 16)
}

function navToDetail(item) {
  uni.navigateTo({ url: `/pages/approval/detail?id=${item.id}&type=dayoff` })
}

async function loadList(reset = true) {
  if (reset) { pageNum.value = 1; hasMore.value = true }
  loading.value = true
  try {
    const query = { pageNum: pageNum.value, pageSize: 10 }
    if (currentTab.value !== '') query.status = currentTab.value
    const res = await listDayoff(query)
    const rows = res.rows || res.data || []
    list.value = reset ? rows : [...list.value, ...rows]
    hasMore.value = rows.length >= 10
  } catch (e) { console.error(e) }
  finally { loading.value = false; setTimeout(() => { refreshing.value = false }, 500) }
}

function loadMore() { if (!hasMore.value || loading.value) return; pageNum.value++; loadList(false) }
async function onRefresh() { refreshing.value = true; await loadList(true) }

async function handleCancel(item) {
  try {
    await proxy.$modal.confirm('确认撤销该调休申请？')
    const res = await cancelDayoff(item.id)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('撤销成功')
      loadList()
    } else {
      proxy.$modal.msgError(res.msg || '撤销失败')
    }
  } catch (e) {}
}

onMounted(() => loadList())
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  position: relative;
  overflow: hidden;
}

.top-deco {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}

.glow-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80rpx);
}

.orb-1 {
  width: 400rpx; height: 400rpx;
  background: #66BB6A;
  top: -100rpx; right: -100rpx;
  opacity: 0.12;
  animation: orbFloat 8s ease-in-out infinite;
}

.orb-2 {
  width: 300rpx; height: 300rpx;
  background: #26C6DA;
  top: -50rpx; left: -150rpx;
  opacity: 0.1;
  animation: orbFloat 10s ease-in-out infinite 1s;
}

.orb-3 {
  width: 250rpx; height: 250rpx;
  background: #66BB6A;
  top: 200rpx; left: 30%;
  opacity: 0.06;
  animation: orbFloat 12s ease-in-out infinite 2s;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 20rpx) 40rpx 20rpx;
  position: relative;

  .header-glow {
    position: absolute;
    width: 120rpx; height: 120rpx;
    background: radial-gradient(circle, rgba(102, 187, 106, 0.25) 0%, transparent 70%);
    top: calc(var(--status-bar-height) + 10rpx);
    left: 30rpx;
    border-radius: 50%;
    animation: pulse 3s ease-in-out infinite;
    pointer-events: none;
  }

  .header-icon {
    width: 88rpx; height: 88rpx;
    background: linear-gradient(135deg, #66BB6A 0%, #26C6DA 100%);
    border-radius: 24rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: 0 8rpx 24rpx rgba(102, 187, 106, 0.25);
    position: relative;
    z-index: 1;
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
      color: var(--success-warm);
      font-weight: 600;
      background: var(--success-warm-bg);
    }

    .tab-indicator {
      position: absolute;
      bottom: 4rpx;
      left: 50%;
      transform: translateX(-50%);
      width: 32rpx;
      height: 6rpx;
      background: linear-gradient(135deg, #66BB6A 0%, #26C6DA 100%);
      border-radius: 3rpx;
    }
  }
}

.list-scroll {
  height: calc(100vh - 340rpx);
  padding: 20rpx 30rpx;
}

.skeleton-wrap { padding-top: 20rpx; }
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
    display: flex;
    align-items: center;
    justify-content: center;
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
  }
}

/* ===== 艺术卡片 ===== */
.art-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  margin-bottom: 20rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  overflow: hidden;
  animation: cardReveal 0.4s cubic-bezier(0.4, 0, 0.2, 1) both;
  transition: transform 0.2s;
  position: relative;

  &:active { transform: scale(0.98); }

  &.full-day {
    --accent: var(--success-warm);
    --accent-bg: var(--success-warm-bg);
    --accent-rgb: 102, 187, 106;
  }

  &.half-day {
    --accent: var(--amber);
    --accent-bg: var(--amber-bg);
    --accent-rgb: 255, 152, 0;
  }
}

.card-top-bar {
  height: 6rpx;
  background: linear-gradient(90deg, var(--accent) 0%, rgba(var(--accent-rgb), 0.4) 100%);
  opacity: 0.8;
}

.card-body {
  display: flex;
  align-items: stretch;
  padding: 20rpx 16rpx 20rpx 0;
}

.card-art {
  position: relative;
  width: 100rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  .art-circle {
    width: 72rpx; height: 72rpx;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(var(--accent-rgb), 0.12);
    position: relative;
    z-index: 2;

    &.full-day { background: rgba(102, 187, 106, 0.12); }
    &.half-day { background: rgba(255, 152, 0, 0.12); }
  }

  .art-ring {
    position: absolute;
    width: 90rpx; height: 90rpx;
    border-radius: 50%;
    border: 2rpx solid var(--accent);
    opacity: 0;
    z-index: 1;
    animation: ringPulse 2.5s ease-out infinite;

    &.full-day { border-color: var(--success-warm); }
    &.half-day { border-color: var(--amber); }
  }
}

.card-content {
  flex: 1;
  padding-left: 8rpx;
}

.date-art {
  position: relative;
  display: inline-flex;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 8rpx;

  .date-num {
    font-size: 28rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .date-range-sep {
    font-size: 22rpx;
    color: var(--text-muted);
  }

  .date-glow {
    position: absolute;
    width: 100%; height: 100%;
    background: radial-gradient(ellipse at center, rgba(var(--accent-rgb), 0.15) 0%, transparent 70%);
    filter: blur(12rpx);
    top: -4rpx; left: -4rpx;
    pointer-events: none;
    z-index: -1;

    &.full-day { background: radial-gradient(ellipse at center, rgba(102, 187, 106, 0.15) 0%, transparent 70%); }
    &.half-day { background: radial-gradient(ellipse at center, rgba(255, 152, 0, 0.15) 0%, transparent 70%); }
  }
}

.days-display {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-bottom: 8rpx;

  .days-num {
    font-size: 44rpx;
    font-weight: 800;
    color: var(--accent);
    font-variant-numeric: tabular-nums;
    line-height: 1;
    text-shadow: 0 0 20rpx rgba(var(--accent-rgb), 0.4);
  }

  .days-unit {
    font-size: 24rpx;
    color: var(--text-muted);
    font-weight: 500;
  }

  .dayoff-type-badge {
    font-size: 20rpx;
    padding: 4rpx 12rpx;
    border-radius: 8rpx;
    font-weight: 600;

    &.full {
      background: var(--success-warm-bg);
      color: var(--success-warm);
    }
    &.half {
      background: var(--amber-bg);
      color: #E69500;
    }
  }

  .quota-type-badge {
    font-size: 20rpx;
    padding: 4rpx 12rpx;
    border-radius: 8rpx;
    font-weight: 600;

    &.normal {
      background: rgba(38, 198, 218, 0.12);
      color: var(--cyan);
    }
    &.legal {
      background: rgba(255, 138, 101, 0.14);
      color: var(--coral);
    }
  }
}

.item-reason {
  .reason-text {
    font-size: 22rpx;
    color: var(--text-secondary);
    line-height: 1.4;
    overflow: hidden;
    text-overflow: ellipsis;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }
}

.item-meta {
  margin-top: 6rpx;

  .meta-time {
    font-size: 20rpx;
    color: var(--text-disabled);
  }
}

.card-status {
  display: flex;
  align-items: center;
  padding-left: 12rpx;
}

.status-ring {
  width: 80rpx; height: 80rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  flex-shrink: 0;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    border-radius: 50%;
    background: inherit;
    filter: blur(8rpx);
    opacity: 0.4;
  }

  .ring-text {
    font-size: 20rpx;
    font-weight: 700;
    position: relative;
    z-index: 1;
    text-align: center;
    line-height: 1.2;
  }

  &.ring-pending {
    background: var(--status-pending-bg);
    color: var(--coral);
    &::before { background: var(--coral); }
  }
  &.ring-approved {
    background: var(--status-approved-bg);
    color: var(--success-warm);
    &::before { background: var(--success-warm); }
  }
  &.ring-rejected {
    background: var(--status-rejected-bg);
    color: var(--error);
    &::before { background: var(--error); }
  }
  &.ring-cancelled {
    background: var(--bg-inset);
    color: var(--text-muted);
    &::before { background: var(--text-muted); }
  }
}

.card-action {
  position: absolute;
  right: 16rpx;
  bottom: 20rpx;

  .cancel-circle {
    width: 52rpx; height: 52rpx;
    border-radius: 50%;
    background: var(--status-rejected-bg);
    display: flex;
    justify-content: center;
    align-items: center;
    transition: all 0.2s;

    &:active {
      transform: scale(0.9);
      background: var(--error);
    }
  }
}

.list-end {
  text-align: center;
  padding: 30rpx 0;
  color: var(--text-disabled);
  font-size: 22rpx;
}

@keyframes orbFloat {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-20rpx) scale(1.05); }
}

@keyframes pulse {
  0%, 100% { opacity: 0.6; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.1); }
}

@keyframes ringPulse {
  0% { opacity: 0.6; transform: scale(0.9); }
  50% { opacity: 0.2; transform: scale(1.1); }
  100% { opacity: 0; transform: scale(1.3); }
}

@keyframes twinkle {
  0%, 100% { opacity: 0.4; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.3); }
}

@keyframes cardReveal {
  from { opacity: 0; transform: translateY(16rpx); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes breathe {
  0%, 100% { transform: scale(1); opacity: 0.8; }
  50% { transform: scale(1.03); opacity: 1; }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.dark-mode {
  .orb-1 { opacity: 0.06; }
  .orb-2 { opacity: 0.05; }
  .orb-3 { opacity: 0.03; }

  .header-glow {
    background: radial-gradient(circle, rgba(102, 187, 106, 0.15) 0%, transparent 70%);
  }

  .filter-bar {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
  }
  .filter-tab.active {
    background: rgba(102, 187, 106, 0.15);
  }

  .art-card {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .art-circle.full-day { background: rgba(102, 187, 106, 0.18); }
  .art-circle.half-day { background: rgba(255, 152, 0, 0.18); }
}

/* 图标样式 - 已迁移到 uni-icons 和 CSS */
.icon-moon-empty {
  width: 80rpx;
  height: 80rpx;
  background: #26C6DA;
  border-radius: 50%;
  opacity: 0.3;
}
.icon-moon-card {
  width: 32rpx;
  height: 32rpx;
  background: #26C6DA;
  border-radius: 50%;
}
.icon-sun-card {
  width: 32rpx;
  height: 32rpx;
  background: #FFB74D;
  border-radius: 50%;
}
.card-action:active .cancel-circle {
  background: #EF4444;
}
</style>
