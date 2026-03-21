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

    <scroll-view scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <view v-if="list.length === 0 && !loading" class="empty"><text>暂无调休记录</text></view>
      <view v-for="(item, index) in list" :key="item.id" class="list-item" :style="{ animationDelay: index * 0.06 + 's' }" @click="navToDetail(item)">
        <view class="item-header">
          <text class="item-date">{{ item.dayOffDate }}{{ item.dayOffEndDate ? ' ~ ' + item.dayOffEndDate : '' }}</text>
          <text class="item-status" :class="getStatusClass(item.status)">{{ getStatusText(item.status) }}</text>
        </view>
        <view class="item-body">
          <view class="item-row"><text class="label">调休类型</text><text class="value">{{ item.dayOffType === 2 || item.dayOffType === '2' ? '半天' : '全天' }}</text></view>
          <view class="item-row" v-if="item.dayOffDays"><text class="label">调休天数</text><text class="value">{{ item.dayOffDays }}天</text></view>
          <view class="item-row"><text class="label">调休原因</text><text class="value">{{ item.reason }}</text></view>
          <view class="item-row" v-if="item.createTime"><text class="label">申请时间</text><text class="value">{{ item.createTime }}</text></view>
        </view>
        <view class="item-footer" v-if="item.status === 0 || item.status === '0'">
          <button class="cancel-btn" size="mini" @click.stop="handleCancel(item)">撤销申请</button>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listDayoff, cancelDayoff } from '@/api/dayoff'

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

function getStatusText(s) { return { 0: '待审批', 1: '已通过', 2: '已拒绝', 3: '已撤销', '待审批': '待审批', '已通过': '已通过', '已拒绝': '已拒绝' }[s] || s || '未知' }
function getStatusClass(s) { const v = String(s); if (v==='0'||v==='待审批') return 'pending'; if (v==='1'||v==='已通过') return 'approved'; if (v==='2'||v==='已拒绝') return 'rejected'; return '' }

function navToDetail(item) {
  uni.navigateTo({
    url: `/pages/approval/detail?id=${item.id}&type=dayoff`
  })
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
  } catch (e) {
    // 用户取消
  }
}

onMounted(() => loadList())

</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: #f5f6fa; }
.filter-bar {
  display: flex; background: #fff; padding: 20rpx 30rpx;
  .filter-tab {
    flex: 1; text-align: center; padding: 14rpx 0; font-size: 26rpx; color: #666;
    border-radius: 30rpx; transition: all 0.2s;
    &.active { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: #fff; font-weight: 600; }
  }
}
.list-scroll { height: calc(100vh - 120rpx); padding: 20rpx 30rpx; }
.empty { text-align: center; padding: 100rpx 0; color: #999; font-size: 28rpx; }
.list-item {
  background: #fff; border-radius: 24rpx; padding: 28rpx; margin-bottom: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.05); animation: slideInUp 0.3s ease-out both;
  .item-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16rpx;
    .item-date { font-size: 30rpx; font-weight: 600; color: #1a1a2e; }
    .item-status { font-size: 22rpx; padding: 6rpx 16rpx; border-radius: 20rpx;
      &.pending { background: #fff3e0; color: #ef6c00; }
      &.approved { background: #e8f5e9; color: #43a047; }
      &.rejected { background: #fce4ec; color: #e53935; }
    }
  }
  .item-body { .item-row { display: flex; padding: 6rpx 0;
    .label { font-size: 24rpx; color: #999; width: 140rpx; }
    .value { font-size: 24rpx; color: #333; flex: 1; }
  }}
  .item-footer { display: flex; justify-content: flex-end; margin-top: 16rpx; padding-top: 16rpx; border-top: 1rpx solid #f0f0f0;
    .cancel-btn { background: #fff; color: #e53935; border: 1rpx solid #e53935; font-size: 24rpx; padding: 8rpx 24rpx; border-radius: 30rpx; }
  }
}
@keyframes slideInUp { from { opacity: 0; transform: translateY(20rpx); } to { opacity: 1; transform: translateY(0); } }

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .dayoff-item {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }
}
</style>
