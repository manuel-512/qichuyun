<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 状态筛选标签 -->
    <view class="filter-bar">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="filter-tab"
        :class="{ active: currentTab === tab.value }"
        @click="currentTab = tab.value; loadList()"
      >
        <text>{{ tab.label }}</text>
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <view v-if="list.length === 0 && !loading" class="empty">
        <text class="empty-text">暂无记录</text>
      </view>
      <view
        v-for="(item, index) in list"
        :key="item.id"
        class="list-item"
        :style="{ animationDelay: index * 0.06 + 's' }"
        @click="navToDetail(item)"
      >
        <view class="item-header">
          <view class="type-wrapper">
            <text class="item-type">{{ getLeaveTypeName(item.leaveType) }}</text>
            <text v-if="item.leaveType === 3" class="paid-badge">带薪</text>
          </view>
          <text class="item-status" :class="getStatusClass(item.status)">{{ getStatusText(item.status) }}</text>
        </view>
        <view class="item-body">
          <view class="item-row">
            <text class="item-label">请假时间</text>
            <text class="item-value">{{ formatDate(item.startTime) }} ~ {{ formatDate(item.endTime) }}</text>
          </view>
          <view class="item-row">
            <text class="item-label">请假天数</text>
            <text class="item-value">{{ item.leaveDays || '-' }}天</text>
          </view>
          <view class="item-row">
            <text class="item-label">请假原因</text>
            <text class="item-value reason">{{ item.reason }}</text>
          </view>
        </view>
        <view class="item-footer" v-if="item.status === 0 || item.status === '待审批'">
          <button class="cancel-btn" size="mini" @click.stop="handleCancel(item)">撤销申请</button>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listLeave, cancelLeave } from '@/api/leave'

const { proxy } = getCurrentInstance()
const list = ref([])
const loading = ref(false)
const refreshing = ref(false)
const currentTab = ref('')
const pageNum = ref(1)
const hasMore = ref(true)

const tabs = [
  { label: '全部', value: '' },
  { label: '待审批', value: '0' },
  { label: '已通过', value: '1' },
  { label: '已拒绝', value: '2' }
]

function getStatusText(status) {
  const map = { 0: '待审批', 1: '已通过', 2: '已拒绝', 3: '已撤销' }
  return map[status] || status || '未知'
}

function getLeaveTypeName(type) {
  const map = { 1: '病假', 2: '事假', 3: '年假', 4: '婚假', 5: '产假' }
  return map[type] || '其他'
}

function getStatusClass(status) {
  const s = String(status)
  if (s === '0' || s === '待审批') return 'pending'
  if (s === '1' || s === '已通过') return 'approved'
  if (s === '2' || s === '已拒绝') return 'rejected'
  return ''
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
    }
  } catch (e) {
    console.error('加载请假列表失败', e)
  } finally {
    loading.value = false
    setTimeout(() => { refreshing.value = false }, 500)
  }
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
}

.filter-bar {
  display: flex;
  background: var(--bg-card);
  padding: 20rpx 30rpx;

  .filter-tab {
    flex: 1;
    text-align: center;
    padding: 14rpx 0;
    font-size: 26rpx;
    color: var(--text-label);
    border-radius: 30rpx;
    transition: all 0.2s;

    &.active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      color: var(--text-inverse);
      font-weight: 600;
    }
  }
}

.list-scroll {
  height: calc(100vh - 120rpx);
  padding: 20rpx 30rpx;
}

.empty {
  display: flex;
  justify-content: center;
  padding: 100rpx 0;

  .empty-text { color: var(--text-muted); font-size: 28rpx; }
}

.list-item {
  background: var(--bg-card);
  border-radius: 24rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.05);
  animation: slideInUp 0.3s ease-out both;

  .item-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16rpx;

    .type-wrapper {
      display: flex;
      align-items: center;
      gap: 12rpx;
    }

    .item-type {
      font-size: 30rpx;
      font-weight: 600;
      color: var(--text-title);
    }

    .paid-badge {
      font-size: 20rpx;
      padding: 4rpx 12rpx;
      background: #fff7e6;
      color: #faad14;
      border-radius: 8rpx;
      border: 1px solid #ffe7ba;
    }

    .item-status {
      font-size: 22rpx;
      padding: 6rpx 16rpx;
      border-radius: 20rpx;

      &.pending { background: var(--status-pending-bg); color: var(--warning); }
      &.approved { background: var(--status-approved-bg); color: var(--success); }
      &.rejected { background: var(--status-rejected-bg); color: var(--error); }
    }
  }

  .item-body {
    .item-row {
      display: flex;
      padding: 8rpx 0;

      .item-label {
        font-size: 24rpx;
        color: var(--text-muted);
        width: 140rpx;
        flex-shrink: 0;
      }

      .item-value {
        font-size: 24rpx;
        color: var(--text-title);
        flex: 1;

        &.reason {
          overflow: hidden;
          text-overflow: ellipsis;
          display: -webkit-box;
          -webkit-line-clamp: 2;
          -webkit-box-orient: vertical;
        }
      }
    }
  }

  .item-footer {
    margin-top: 16rpx;
    display: flex;
    justify-content: flex-end;

    .cancel-btn {
      font-size: 24rpx;
      color: var(--error);
      background: var(--status-rejected-bg);
      border: none;
      border-radius: 30rpx;
      padding: 8rpx 24rpx;
    }
  }
}

@keyframes slideInUp {
  from { opacity: 0; transform: translateY(20rpx); }
  to { opacity: 1; transform: translateY(0); }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .leave-item {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }
}
</style>
