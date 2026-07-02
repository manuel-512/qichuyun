<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 公海统计 3个独立的卡片 -->
    <view class="stats-grid" v-if="canList">
      <view class="stat-card">
        <text class="stat-num text-black">{{ poolStats.poolCount || 0 }}</text>
        <text class="stat-label">总客户</text>
      </view>
      <view class="stat-card">
        <text class="stat-num text-green">{{ poolStats.intentionCount || 0 }}</text>
        <text class="stat-label">意向客户</text> <!-- 根据原型可以是今日新增或意向，我们沿用真实数据字段 -->
      </view>
      <view class="stat-card">
        <text class="stat-num text-orange">{{ poolStats.dealCount || 0 }}</text>
        <text class="stat-label">成交客户</text>
      </view>
    </view>

    <view v-if="!canList" class="perm-deny">
      <text class="perm-deny-title">无访问权限</text>
      <text class="perm-deny-desc">需要 system:customer:list</text>
    </view>

    <!-- 公海客户列表 -->
    <scroll-view v-else scroll-y class="list-scroll" @scrolltolower="loadMore" refresher-enabled @refresherrefresh="onRefresh" :refresher-triggered="refreshing">
      <view v-if="list.length === 0 && !loading" class="empty"><text>公海暂无客户</text></view>
      
      <view v-for="(item, index) in list" :key="item.id" class="pool-card" :style="{ animationDelay: index * 0.05 + 's' }">
        <view class="card-top">
          <text class="customer-name">{{ item.customerName }}</text>
          <text class="level-badge" :class="'level-' + getCategoryLevel(item)">{{ getCategoryLabel(item) }}</text>
        </view>
        <view class="card-body">
          <text class="info-text">释放原因：<text class="info-val">{{ item.releaseReason || '超过30天未跟进' }}</text> · 原负责人：<text class="info-val">{{ item.ownerName || '暂无' }}</text></text>
        </view>
        <view class="card-actions">
          <button class="action-btn outline-btn" size="mini" @click="goDetail(item.id)">查看详情</button>
          <button v-if="canClaim" class="action-btn solid-btn" size="mini" @click="handleClaim(item)">领取客户</button>
        </view>
      </view>
      <view style="height: 60rpx;"></view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listCustomer, claimCustomer, getCustomerStatistics } from '@/api/customer'
import { canCustomerList, canCustomerEdit } from '@/utils/customerPerms'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const canList = canCustomerList()
const canClaim = canCustomerEdit()
const list = ref([])
const poolStats = ref({})
const loading = ref(false)
const refreshing = ref(false)
const pageNum = ref(1)
const hasMore = ref(true)

function formatDate(d) { return d ? d.substring(0, 10) : '' }

function normalizeCategory(value) {
  if (!value) return ''
  const m = String(value).trim().match(/^([A-D])/i)
  return m ? m[1].toUpperCase() : ''
}
function getCategoryLevel(item) {
  return normalizeCategory(item.customerCategory || item.intention) || 'D'
}
function getCategoryLabel(item) {
  const category = normalizeCategory(item.customerCategory || item.intention)
  return category ? `${category}类` : '-'
}

async function loadStats() {
  if (!canList) return
  try {
    const res = await getCustomerStatistics({ isInPool: 1 })
    if (res.code === 200 && res.data) poolStats.value = res.data
  } catch (e) {}
}

async function loadList(reset = true) {
  if (!canList) {
    list.value = []
    return
  }
  if (reset) { pageNum.value = 1; hasMore.value = true }
  loading.value = true
  try {
    const res = await listCustomer({ pageNum: pageNum.value, pageSize: 10, isInPool: 1 })
    const rows = res.rows || res.data || []
    list.value = reset ? rows : [...list.value, ...rows]
    hasMore.value = rows.length >= 10
  } catch (e) { console.error(e) }
  finally { loading.value = false; setTimeout(() => { refreshing.value = false }, 500) }
}

function loadMore() { if (!hasMore.value || loading.value) return; pageNum.value++; loadList(false) }
function onRefresh() { refreshing.value = true; loadList(true); loadStats() }

async function handleClaim(item) {
  if (!canClaim) {
    uni.showToast({ title: '无认领权限（需 system:customer:edit）', icon: 'none' })
    return
  }
  try {
    await proxy.$modal.confirm(`确认认领客户"${item.customerName}"？`)
    const res = await claimCustomer(item.id)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('认领成功')
      loadList(); loadStats()
    } else { proxy.$modal.msgError(res.msg || '认领失败') }
  } catch (e) {}
}

function goDetail(id) { proxy.$tab.navigateTo('/pages/customer/detail?id=' + id) }

onMounted(() => { loadList(); loadStats() })
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding-bottom: 20rpx;
  position: relative;
  overflow: hidden;
}

.perm-deny {
  margin: 32rpx;
  padding: 40rpx 28rpx;
  text-align: center;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 20rpx;
}
.perm-deny-title { display: block; font-size: 30rpx; font-weight: 800; margin-bottom: 12rpx; }
.perm-deny-desc { font-size: 24rpx; color: #64748b; }

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: 10vh; left: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.35); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.stats-grid {
  display: flex;
  gap: 20rpx;
  padding: 32rpx;
  position: relative; z-index: 1;
}

.stat-card {
  flex: 1;
  background: rgba(255,255,255,0.6); backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
  border-radius: 36rpx;
  padding: 32rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
  transition: all 0.4s ease;
  
  .stat-num {
    font-size: 48rpx;
    font-weight: 800;
    margin-bottom: 8rpx;
    font-family: var(--font-mono);
  }
  .stat-label {
    font-size: 24rpx;
    color: var(--text-secondary);
    font-weight: 600;
  }
  
  .text-black { color: var(--text-title); }
  .text-green { color: var(--brand); /* 将原本的强色系替换为主题色 */ }
  .text-orange { color: var(--cyan); }
}

.list-scroll {
  height: calc(100vh - 240rpx);
  padding: 0 32rpx;
  position: relative; z-index: 1;
}

.empty {
  text-align: center;
  padding: 100rpx 0;
  color: #94A3B8;
  font-size: 28rpx;
}

.pool-card {
  position: relative; z-index: 1;
  background: rgba(255,255,255,0.6); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  padding: 40rpx;
  margin-bottom: 32rpx;
  box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.1);
  border: 1px solid rgba(255,255,255,0.8);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);

  &:active { transform: scale(0.96); box-shadow: 0 4px 12rpx rgba(191,162,219,0.05); }

  .card-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 24rpx;

    .customer-name {
      font-size: 34rpx;
      font-weight: 800;
      color: var(--text-title);
      flex: 1;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      margin-right: 16rpx;
    }

    .level-badge {
      padding: 6rpx 20rpx;
      border-radius: 12rpx;
      font-size: 22rpx;
      font-weight: 800;
      &.level-A { background: rgba(220,38,38,0.1); color: var(--error); border: 1px solid rgba(220,38,38,0.2); }
      &.level-B { background: rgba(245,158,11,0.1); color: var(--warning); border: 1px solid rgba(245,158,11,0.2); }
      &.level-C { background: rgba(2,132,199,0.1); color: var(--info); border: 1px solid rgba(2,132,199,0.2); }
      &.level-D { background: rgba(148,163,184,0.1); color: var(--text-secondary); border: 1px solid rgba(148,163,184,0.2); }
    }
  }

  .card-body {
    margin-bottom: 40rpx;
    .info-text {
      font-size: 26rpx;
      color: var(--text-secondary);
      line-height: 1.6;
      font-weight: 600;
    }
    .info-val {
      color: var(--text-muted); font-weight: 500;
    }
  }

  .card-actions {
    display: flex;
    gap: 24rpx;

    .action-btn {
      flex: 1;
      height: 88rpx;
      line-height: 88rpx;
      border-radius: 32rpx;
      font-size: 30rpx;
      font-weight: 800;
      margin: 0;
      &::after { border: none; }
      transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
      &:active { transform: scale(0.94); }
    }

    .outline-btn {
      background: rgba(255,255,255,0.6);
      color: var(--text-title);
      border: 1px solid rgba(255,255,255,0.8);
      box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.02);
    }

    .solid-btn {
      background: linear-gradient(135deg, var(--brand), var(--brand-light));
      color: #FFFFFF;
      box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4);
      border: 1px solid rgba(255,255,255,0.5);
    }
  }
}

@keyframes slideInUp {
  from { opacity: 0; transform: translateY(24rpx); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
