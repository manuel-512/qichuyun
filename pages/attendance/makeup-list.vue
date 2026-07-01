<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部艺术光晕 -->
    <view class="ambient-glow">
      <view class="glow-orb orb-1"></view>
      <view class="glow-orb orb-2"></view>
      <view class="glow-orb orb-3"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-icon-wrap">
        <view class="header-icon">
          <uni-icons type="checkmarkempty" :size="24" color="#FFB74D"></uni-icons>
        </view>
        <view class="header-glow"></view>
      </view>
      <view class="header-text">
        <text class="header-title">补卡记录</text>
        <text class="header-sub">每一次补救，都是认真的态度</text>
      </view>
    </view>

    <!-- 艺术化筛选栏 -->
    <view class="filter-bar">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="filter-tab"
        :class="{ active: currentTab === tab.value }"
        @click="currentTab = tab.value; loadList()"
      >
        <view v-if="currentTab === tab.value" class="tab-pill"></view>
        <text>{{ tab.label }}</text>
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <!-- 骨架屏 -->
      <view v-if="loading && list.length === 0" class="skeleton-wrap">
        <view v-for="i in 3" :key="i" class="skeleton-card">
          <view class="skeleton-top">
            <view class="skeleton-line short"></view>
            <view class="skeleton-badge"></view>
          </view>
          <view class="skeleton-line"></view>
          <view class="skeleton-line medium"></view>
        </view>
      </view>

      <!-- 空状态 -->
      <view v-else-if="list.length === 0 && !loading" class="empty-state">
        <view class="empty-visual">
          <view class="icon-moon-empty"></view>
          <view class="icon-star-empty"></view>
          <view class="icon-star-empty-sm"></view>
        </view>
        <text class="empty-title">{{ getEmptyTitle() }}</text>
        <text class="empty-desc">{{ getEmptyDesc() }}</text>
      </view>

      <!-- 列表项 - 艺术卡片 -->
      <view
        v-for="(item, index) in list"
        :key="item.id"
        class="art-card"
        :class="getClockTypeClass(item.clockType)"
        :style="{ animationDelay: index * 0.06 + 's' }"
        @click="navToDetail(item)"
      >
        <!-- 卡片顶部装饰条 -->
        <view class="card-top-bar" :class="getClockTypeClass(item.clockType)"></view>

        <view class="card-body">
          <!-- 左侧艺术区 -->
          <view class="card-art">
            <view class="art-circle" :class="getClockTypeClass(item.clockType)">
              <view v-if="item.clockType == 1 || item.clockType == '1'" class="icon-sun-card"></view>
              <view v-else class="icon-moon-card"></view>
            </view>
            <view class="art-ring" :class="getClockTypeClass(item.clockType)"></view>
          </view>

          <!-- 主体内容 -->
          <view class="card-content">
            <view class="content-top">
              <view class="type-tag" :class="getClockTypeClass(item.clockType)">
                <text>{{ item.clockType == 1 || item.clockType == '1' ? '上班' : '下班' }}</text>
              </view>
              <text class="item-date">{{ item.makeupDate }}</text>
              <text class="item-weekday">{{ getWeekday(item.makeupDate) }}</text>
            </view>

            <view class="time-art">
              <text class="time-num">{{ formatTime(item.makeupTime) }}</text>
              <view class="time-glow" :class="getClockTypeClass(item.clockType)"></view>
            </view>

            <view class="reason-art" v-if="item.reason">
              <text class="reason-text">{{ item.reason }}</text>
            </view>
          </view>

          <!-- 右侧状态 -->
          <view class="card-status">
            <view class="status-ring" :class="'ring-' + getStatusKey(item.status)">
              <text class="ring-text">{{ getStatusText(item.status) }}</text>
            </view>
          </view>
        </view>

        <!-- 撤销按钮 -->
        <view class="card-action" v-if="item.status === 0 || item.status === '0'" @click.stop="handleCancel(item)">
          <view class="action-btn">
            <uni-icons type="close" :size="16" color="#A197A8"></uni-icons>
          </view>
        </view>
      </view>

      <view v-if="list.length > 0 && !hasMore" class="list-end">
        <view class="end-line"></view>
        <text>已展示全部记录</text>
        <view class="end-line"></view>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listMakeup, delMakeup } from '@/api/makeup'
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

function getClockTypeClass(type) {
  return type == 1 || type == '1' ? 'morning' : 'evening'
}

function getStatusKey(status) {
  const map = { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'cancelled' }
  return map[status] || 'pending'
}

function getStatusText(s) {
  const map = { 0: '待审批', 1: '已通过', 2: '已拒绝', 3: '已撤销' }
  return map[s] || s || '未知'
}

function getEmptyTitle() {
  const map = { '': '暂无补卡记录', '0': '没有待审批的申请', '1': '还没有通过的记录', '2': '没有被拒绝的申请' }
  return map[currentTab.value] || '暂无记录'
}

function getEmptyDesc() {
  const map = {
    '': '没有忘打卡的记录，很棒！',
    '0': '有需要补卡的情况吗？',
    '1': '补卡通过后这里会显示',
    '2': '没有被拒绝过，很棒！'
  }
  return map[currentTab.value] || ''
}

const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
function getWeekday(dateStr) {
  if (!dateStr) return ''
  try { return weekdays[new Date(dateStr).getDay()] } catch { return '' }
}

function formatTime(t) {
  if (!t) return '--:--'
  if (t.includes(' ')) return t.split(' ')[1].substring(0, 5)
  if (t.includes('T')) return t.split('T')[1].substring(0, 5)
  return t.substring(0, 5)
}

function navToDetail(item) {
  uni.navigateTo({ url: `/pages/approval/detail?id=${item.id}&type=makeup` })
}

async function loadList(reset = true) {
  if (reset) { pageNum.value = 1; hasMore.value = true }
  loading.value = true
  try {
    const query = { pageNum: pageNum.value, pageSize: 10 }
    if (currentTab.value !== '') query.status = currentTab.value
    const res = await listMakeup(query)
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
    await proxy.$modal.confirm('确认撤销该补卡申请？')
    const res = await delMakeup(item.id)
    if (res.code === 200) { proxy.$modal.msgSuccess('撤销成功'); loadList() }
    else { proxy.$modal.msgError(res.msg || '撤销失败') }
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

/* 艺术光晕 */
.ambient-glow {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 600rpx;
  pointer-events: none;
  overflow: hidden;
}
.glow-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(100rpx);
}
.orb-1 {
  width: 400rpx; height: 400rpx;
  background: radial-gradient(circle, rgba(255, 183, 77, 0.12) 0%, transparent 70%);
  top: -100rpx; right: -100rpx;
  animation: orbFloat 8s ease-in-out infinite;
}
.orb-2 {
  width: 300rpx; height: 300rpx;
  background: radial-gradient(circle, rgba(38, 198, 218, 0.08) 0%, transparent 70%);
  top: 0; left: -150rpx;
  animation: orbFloat 10s ease-in-out infinite 2s;
}
.orb-3 {
  width: 200rpx; height: 200rpx;
  background: radial-gradient(circle, rgba(255, 138, 101, 0.06) 0%, transparent 70%);
  top: 200rpx; right: 100rpx;
  animation: orbFloat 6s ease-in-out infinite 4s;
}
@keyframes orbFloat {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-20rpx) scale(1.05); }
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 20rpx) 40rpx 20rpx;
  position: relative;

  .header-icon-wrap {
    position: relative;
    width: 88rpx; height: 88rpx;
  }

  .header-icon {
    width: 88rpx; height: 88rpx;
    background: linear-gradient(135deg, #FFB74D 0%, #FF8A65 100%);
    border-radius: 26rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    position: relative;
    z-index: 2;
    box-shadow: 0 8rpx 24rpx rgba(255, 183, 77, 0.25);

    .icon-check-header { width: 44rpx; height: 44rpx; position: relative; }
  }

  .header-glow {
    position: absolute;
    width: 120rpx; height: 120rpx;
    background: radial-gradient(circle, rgba(255, 183, 77, 0.2) 0%, transparent 70%);
    top: -16rpx; left: -16rpx;
    border-radius: 50%;
    z-index: 1;
    animation: pulse 3s ease-in-out infinite;
  }

  .header-text {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  .header-title { font-size: 36rpx; font-weight: 700; color: var(--text-title); }
  .header-sub { font-size: 22rpx; color: var(--text-muted); }
}

@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 0.5; }
  50% { transform: scale(1.15); opacity: 0.8; }
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  background: var(--bg-card);
  margin: 0 30rpx;
  border-radius: 20rpx;
  padding: 8rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  position: relative;

  .filter-tab {
    flex: 1;
    text-align: center;
    padding: 14rpx 0;
    font-size: 26rpx;
    color: var(--text-muted);
    border-radius: 14rpx;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    font-weight: 500;

    &.active {
      color: #E69500;
      font-weight: 700;
    }

    .tab-pill {
      position: absolute;
      bottom: 6rpx;
      left: 50%;
      transform: translateX(-50%);
      width: 36rpx; height: 6rpx;
      background: linear-gradient(135deg, #FFB74D 0%, #FF8A65 100%);
      border-radius: 3rpx;
    }
  }
}

.list-scroll {
  height: calc(100vh - 340rpx);
  padding: 20rpx 30rpx;
}

/* 骨架屏 */
.skeleton-wrap { padding-top: 20rpx; }
.skeleton-card {
  background: var(--bg-card);
  border-radius: 24rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  border: 1rpx solid var(--border);

  .skeleton-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;
  }

  .skeleton-line {
    height: 22rpx;
    background: linear-gradient(90deg, var(--bg-inset) 25%, var(--border) 50%, var(--bg-inset) 75%);
    background-size: 200% 100%;
    border-radius: 11rpx;
    margin-bottom: 16rpx;
    animation: shimmer 1.5s infinite;

    &.short { width: 35%; }
    &.medium { width: 55%; }
  }

  .skeleton-badge {
    width: 80rpx; height: 36rpx;
    background: linear-gradient(90deg, var(--bg-inset) 25%, var(--border) 50%, var(--bg-inset) 75%);
    background-size: 200% 100%;
    border-radius: 18rpx;
    animation: shimmer 1.5s infinite;
  }
}

/* 空状态 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 40rpx;
  animation: fadeIn 0.5s ease-out;
}

.empty-visual {
  position: relative;
  width: 200rpx; height: 200rpx;
  margin-bottom: 32rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
}

.icon-star {
  color: #FFB74D;
  opacity: 0.6;
  animation: twinkle 2s ease-in-out infinite;
}
.icon-star-sm {
  color: #FFB74D;
  opacity: 0.4;
  animation: twinkle 2s ease-in-out infinite 0.5s;
}

@keyframes twinkle {
  0%, 100% { opacity: 0.3; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1.1); }
}

.empty-title { font-size: 32rpx; font-weight: 600; color: var(--text-title); margin-bottom: 10rpx; }
.empty-desc { font-size: 26rpx; color: var(--text-muted); text-align: center; }

/* 艺术卡片 */
.art-card {
  background: var(--bg-card);
  border-radius: 24rpx;
  margin-bottom: 18rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  overflow: hidden;
  animation: cardReveal 0.5s cubic-bezier(0.4, 0, 0.2, 1) both;
  position: relative;
  transition: transform 0.25s, box-shadow 0.25s;

  &:active { transform: scale(0.98); }

  &.morning { --accent: #FFB74D; --accent-light: rgba(255, 183, 77, 0.08); }
  &.evening { --accent: #26C6DA; --accent-light: rgba(38, 198, 218, 0.08); }
}

@keyframes cardReveal {
  from { opacity: 0; transform: translateY(16rpx); }
  to { opacity: 1; transform: translateY(0); }
}

.card-top-bar {
  height: 6rpx;
  background: linear-gradient(90deg, var(--accent, transparent));
  opacity: 0.6;
}

.card-body {
  display: flex;
  align-items: center;
  padding: 24rpx 20rpx;
  gap: 20rpx;
}

/* 左侧艺术区 */
.card-art {
  position: relative;
  width: 80rpx; height: 80rpx;
  flex-shrink: 0;

  .art-circle {
    width: 64rpx; height: 64rpx;
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;
    position: relative;
    z-index: 2;

    &.morning { background: rgba(255, 183, 77, 0.12); }
    &.evening { background: rgba(38, 198, 218, 0.12); }
  }

  .art-ring {
    position: absolute;
    width: 80rpx; height: 80rpx;
    border-radius: 50%;
    border: 1rpx solid var(--accent);
    opacity: 0.2;
    top: 0; right: 0;
    animation: ringPulse 3s ease-in-out infinite;

    &.morning { border-color: #FFB74D; }
    &.evening { border-color: #26C6DA; }
  }
}

@keyframes ringPulse {
  0%, 100% { transform: scale(1); opacity: 0.2; }
  50% { transform: scale(1.1); opacity: 0.35; }
}

/* 主体内容 */
.card-content {
  flex: 1;
  min-width: 0;

  .content-top {
    display: flex;
    align-items: center;
    gap: 10rpx;
    margin-bottom: 8rpx;
    flex-wrap: wrap;
  }

  .type-tag {
    font-size: 20rpx;
    padding: 4rpx 14rpx;
    border-radius: 8rpx;
    font-weight: 600;

    &.morning { background: rgba(255, 183, 77, 0.12); color: #E69500; }
    &.evening { background: rgba(38, 198, 218, 0.12); color: #00ACC1; }
  }

  .item-date { font-size: 28rpx; font-weight: 700; color: var(--text-title); }
  .item-weekday { font-size: 20rpx; color: var(--text-muted); }
}

.time-art {
  position: relative;
  display: inline-block;
  margin: 6rpx 0;

  .time-num {
    font-size: 40rpx;
    font-weight: 800;
    color: var(--text-title);
    font-variant-numeric: tabular-nums;
    position: relative;
    z-index: 2;
  }

  .time-glow {
    position: absolute;
    width: 100rpx; height: 40rpx;
    border-radius: 20rpx;
    top: 50%;
    left: 0;
    transform: translateY(-50%);
    filter: blur(12rpx);
    opacity: 0.15;
    z-index: 1;

    &.morning { background: #FFB74D; }
    &.evening { background: #26C6DA; }
  }
}

.reason-art {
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

/* 状态环 */
.card-status {
  flex-shrink: 0;

  .status-ring {
    width: 80rpx; height: 80rpx;
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;
    position: relative;

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      border-radius: 50%;
      opacity: 0.12;
    }

    .ring-text {
      font-size: 20rpx;
      font-weight: 700;
      text-align: center;
      line-height: 1.2;
    }

    &.ring-pending {
      border: 2rpx solid var(--coral);
      &::before { background: var(--coral); }
      .ring-text { color: var(--coral); }
    }
    &.ring-approved {
      border: 2rpx solid var(--success-warm);
      &::before { background: var(--success-warm); }
      .ring-text { color: var(--success-warm); }
    }
    &.ring-rejected {
      border: 2rpx solid var(--error);
      &::before { background: var(--error); }
      .ring-text { color: var(--error); }
    }
    &.ring-cancelled {
      border: 2rpx solid var(--text-muted);
      &::before { background: var(--text-muted); }
      .ring-text { color: var(--text-muted); }
    }
  }
}

/* 撤销按钮 */
.card-action {
  position: absolute;
  top: 20rpx; right: 16rpx;

  .action-btn {
    width: 48rpx; height: 48rpx;
    border-radius: 50%;
    background: var(--status-rejected-bg);
    display: flex;
    justify-content: center;
    align-items: center;
    transition: all 0.2s;

    &:active {
      transform: scale(0.88);
      background: var(--error);
    }
  }
}

/* 列表底部 */
.list-end {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
  padding: 30rpx 0;
  color: var(--text-disabled);
  font-size: 22rpx;

  .end-line {
    width: 60rpx; height: 1rpx;
    background: var(--border);
  }
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* 暗色模式 */
.dark-mode {
  .glow-orb.orb-1 { background: radial-gradient(circle, rgba(255, 183, 77, 0.06) 0%, transparent 70%); }
  .glow-orb.orb-2 { background: radial-gradient(circle, rgba(38, 198, 218, 0.04) 0%, transparent 70%); }
  .glow-orb.orb-3 { background: radial-gradient(circle, rgba(255, 138, 101, 0.03) 0%, transparent 70%); }

  .filter-bar { background: rgba(30, 41, 59, 0.6); border-color: rgba(255,255,255,0.08); }
  .filter-tab.active { color: #FFB74D; }

  .art-card { background: rgba(30, 41, 59, 0.6); border-color: rgba(255,255,255,0.08); box-shadow: 0 8rpx 32rpx rgba(0,0,0,0.25); }

  .skeleton-card { background: rgba(30, 41, 59, 0.4); border-color: rgba(255,255,255,0.06); }
}

/* 图标样式 - 已迁移到 uni-icons 和 CSS */
.icon-moon-empty {
  width: 48rpx;
  height: 48rpx;
  background: #26C6DA;
  border-radius: 50%;
}
.icon-star-empty {
  width: 24rpx;
  height: 24rpx;
  background: #FFB74D;
  border-radius: 50%;
  opacity: 0.6;
}
.icon-star-empty-sm {
  width: 16rpx;
  height: 16rpx;
  background: #FFB74D;
  border-radius: 50%;
  opacity: 0.4;
}
.icon-sun-card {
  width: 32rpx;
  height: 32rpx;
  background: #FFB74D;
  border-radius: 50%;
}
.icon-moon-card {
  width: 32rpx;
  height: 32rpx;
  background: #26C6DA;
  border-radius: 50%;
}
</style>
