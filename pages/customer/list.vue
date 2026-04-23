<template>
  <view class="container" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 沉浸式毛玻璃吸顶头 -->
    <view class="page-header-wrap">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="page-header">
        <text class="page-title">客户管理</text>
        <text class="page-count">{{ totalCount }}家</text>
      </view>
    </view>

    <!-- 搜索栏 -->
    <view class="search-bar" v-if="canList">
      <view class="search-input-wrap">
        <image src="/static/icons/search.svg" class="search-icon-img" mode="aspectFit" />
        <input class="search-input" v-model="keyword" placeholder="搜索客户名称、联系人..." @confirm="loadList()" />
      </view>
    </view>

    <!-- 筛选标签 -->
    <view class="filter-bar" v-if="canList">
      <scroll-view scroll-x class="filter-scroll">
        <view v-for="tab in tabs" :key="tab.value" class="filter-tab" :class="{ active: currentTab === tab.value }" @click="switchTab(tab.value)">
          <text>{{ tab.label }}</text>
        </view>
      </scroll-view>
    </view>

    <!-- 无列表权限 -->
    <view v-if="!canList" class="perm-deny">
      <text class="perm-deny-title">无访问权限</text>
      <text class="perm-deny-desc">需要菜单权限：system:customer:list</text>
    </view>

    <!-- 客户列表 -->
    <view v-else class="list-container">
      <view v-if="list.length === 0 && !loading" class="empty"><text>暂无客户数据</text></view>
      <view v-for="(item, index) in list" :key="item.id" class="cust-card" :style="{ animationDelay: index * 0.05 + 's' }" @click="goDetail(item.id)">
        <view class="cust-top">
          <text class="cust-name">{{ item.customerName }}</text>
          <uni-icons type="right" size="16" color="#CBD5E1"></uni-icons>
        </view>
        <view class="cust-tags">
          <text class="cust-tag" :class="'level-' + getIntentionLevel(item.intention)">{{ getIntentionLabel(item.intention) }}</text>
          <text class="cust-tag" :class="getStatusClass(item)">{{ getStatusText(item) }}</text>
        </view>
        <view class="cust-meta">
          <view class="contact-info">
            <text>{{ item.contactPerson || '暂无联系人' }}</text>
            <text v-if="item.contactPerson && item.contactPhone"> · </text>
            <text>{{ item.contactPhone || '暂无电话' }}</text>
          </view>
          <text class="time-text">{{ formatTimeAgo(item.lastFollowTime || item.createTime) }}</text>
        </view>
      </view>
    </view>

    <!-- 添加客户按钮（system:customer:add） -->
    <view v-if="canList && canAdd" class="fab-btn" @click="goAdd">
      <text class="fab-icon">+</text>
    </view>

    <CustomTabBar :current="1" />
  </view>
</template>

<script setup>
import { ref, onMounted, getCurrentInstance } from 'vue'
import { onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { listCustomer } from '@/api/customer'
import { useThemeStore } from '@/store/modules/theme'
import CustomTabBar from '@/components/CustomTabBar.vue'
import { canCustomerList, canCustomerAdd, canViewCustomerDetail } from '@/utils/customerPerms'

const { proxy } = getCurrentInstance()
const themeStore = useThemeStore()

const canList = canCustomerList()
const canAdd = canCustomerAdd()

onShow(() => { uni.hideTabBar({ animation: false }) })

const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const totalCount = ref(0)

const list = ref([])
const loading = ref(false)
const keyword = ref('')
const currentTab = ref('')
const pageNum = ref(1)
const hasMore = ref(true)

const tabs = [
  { label: '全部', value: '' },
  { label: 'A级', value: 'A' },
  { label: 'B级', value: 'B' },
  { label: 'C级', value: 'C' },
  { label: 'D级', value: 'D' },
  { label: '已成交', value: 'deal' },
  { label: '公海', value: 'pool' }
]

/** 从 intention 值（"A类客户"等）提取等级字母 */
function getIntentionLevel(intention) {
  if (!intention) return 'D'
  const m = intention.match(/^([A-D])/)
  return m ? m[1] : 'D'
}

function getIntentionLabel(intention) {
  if (!intention) return '-'
  return getIntentionLevel(intention) + '级'
}

/** 客户状态文本：0=潜在 1=意向 2=成交 */
function getStatusText(item) {
  if (item.isInPool === 1) return '公海'
  const s = item.customerStatus
  if (s === 0) return '潜在客户'
  if (s === 1) return '意向客户'
  if (s === 2) return '已成交'
  return '潜在客户'
}

function getStatusClass(item) {
  if (item.isInPool === 1) return 'pool'
  const s = item.customerStatus
  if (s === 2) return 'deal'
  if (s === 1) return 'active'
  return 'potential'
}

function formatDate(d) {
  if (!d) return ''
  return d.substring(0, 10)
}

function formatTimeAgo(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr.replace(/-/g, '/'))
  const now = new Date()
  const diff = now - date
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days <= 30) return `${days}天前`
  if (days <= 365) return `${Math.floor(days / 30)}个月前`
  return `${Math.floor(days / 365)}年前`
}

function switchTab(val) {
  currentTab.value = val
  loadList()
}

async function loadList(reset = true) {
  if (!canList) {
    list.value = []
    totalCount.value = 0
    return
  }
  if (reset) { pageNum.value = 1; hasMore.value = true }
  loading.value = true
  try {
    const query = { pageNum: pageNum.value, pageSize: 10 }
    // 与后端 CustomerInfo.searchKeyword 一致：名称 / 联系人 / 电话 综合模糊
    if (keyword.value) query.searchKeyword = keyword.value
    if (currentTab.value === 'pool') {
      query.isInPool = 1
    } else if (currentTab.value === 'deal') {
      query.customerStatus = 2
    } else if (currentTab.value) {
      // A/B/C/D → 后端期望 intention = "A类客户"
      query.intention = currentTab.value + '类客户'
    }
    const res = await listCustomer(query)
    const rows = res.rows || res.data || []
    if (reset && res.total) totalCount.value = res.total
    list.value = reset ? rows : [...list.value, ...rows]
    hasMore.value = rows.length >= 10
  } catch (e) { console.error('加载客户列表失败', e) }
  finally { loading.value = false }
}

function goDetail(id) {
  if (!canViewCustomerDetail()) {
    uni.showToast({ title: '无客户详情查看权限', icon: 'none' })
    return
  }
  proxy.$tab.navigateTo('/pages/customer/detail?id=' + id)
}
function goAdd() {
  if (!canAdd) {
    uni.showToast({ title: '无新增客户权限', icon: 'none' })
    return
  }
  proxy.$tab.navigateTo('/pages/customer/customer-add')
}

onMounted(() => loadList())

onPullDownRefresh(async () => {
  await loadList(true)
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (!hasMore.value || loading.value) return
  pageNum.value++
  loadList(false)
})
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base, #F5F5F7); padding-bottom: 120rpx; position: relative; overflow: hidden; }

.perm-deny {
  margin: 48rpx 48rpx 0;
  padding: 48rpx 32rpx;
  text-align: center;
  background: rgba(255, 255, 255, 0.85);
  border-radius: 24rpx;
  border: 1px solid rgba(191, 162, 219, 0.25);
}
.perm-deny-title { display: block; font-size: 32rpx; font-weight: 800; color: var(--text-title); margin-bottom: 16rpx; }
.perm-deny-desc { font-size: 26rpx; color: var(--text-muted); line-height: 1.5; }

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 80vw; height: 80vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

/* 毛玻璃吸顶头 */
.page-header-wrap {
  position: sticky; top: 0; z-index: 100;
  background: rgba(252,250,251,0.7);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-bottom: 1px solid rgba(191,162,219,0.2);
}
.page-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 24px 14px;
}
.page-title { font-size: 18px; font-weight: 700; color: var(--text-title, #0F172A); letter-spacing: -0.02em; }
.page-count { font-size: 12px; font-weight: 700; color: var(--text-muted, #94A3B8); }

.search-bar {
  padding: 12px 24px;
  .search-input-wrap {
    display: flex; align-items: center;
    background: rgba(255,255,255,0.6);
    backdrop-filter: blur(12px);
    border-radius: 20px; padding: 0 16px; height: 52px;
    border: 1px solid rgba(255,255,255,0.8);
    box-shadow: 0 2px 10px rgba(191,162,219,0.1);
    transition: all 0.3s ease;
    
    &:focus-within {
      background: #fff;
      border-color: var(--brand);
      box-shadow: 0 4px 16px rgba(191,162,219,0.2);
    }
    
    .search-icon-img { width: 18px; height: 18px; margin-right: 12px; flex-shrink: 0; opacity: 0.6; }
    .search-input { flex: 1; font-size: 15px; color: var(--text-title); font-weight: 600; }
  }
}

.filter-bar {
  padding: 0 0 12px;
  .filter-scroll { white-space: nowrap; padding: 0 24px; }
  .filter-tab {
    display: inline-block; padding: 8px 18px; margin-right: 10px;
    font-size: 12px; color: var(--text-secondary); border-radius: 20px;
    background: rgba(255,255,255,0.4); backdrop-filter: blur(8px);
    border: 1px solid rgba(255,255,255,0.6); transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); font-weight: 700;
    box-shadow: 0 2px 6px rgba(0,0,0,0.02);
    
    &.active {
      background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #FFF;
      border-color: transparent;
      box-shadow: 0 4px 12px rgba(191,162,219,0.3);
      transform: translateY(-1px);
    }
  }
}

.list-container { padding: 8px 24px; position: relative; z-index: 1; }
.empty { text-align: center; padding: 100rpx 0; color: var(--text-muted, #94A3B8); font-size: 28rpx; }

.cust-card {
  position: relative; z-index: 1;
  padding: 24px; background: rgba(255,255,255,0.6); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36px; border: 1px solid rgba(255,255,255,0.8);
  margin-bottom: 16px; transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.1);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  
  &:active { transform: scale(0.96); box-shadow: 0 4px 12px rgba(191,162,219,0.05); }

  .cust-top { 
    display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 16px; 
    .cust-name { font-size: 17px; font-weight: 800; color: var(--text-title); line-height: 1.4; }
  }

  .cust-tags { 
    display: flex; gap: 8px; margin-bottom: 20px; 
    .cust-tag {
      padding: 4px 12px; border-radius: 8px;
      font-size: 11px; font-weight: 800; border: 1px solid transparent;
      &.level-A { background: rgba(220,38,38,0.1); color: var(--error); }
      &.level-B { background: rgba(245,158,11,0.1); color: var(--warning); }
      &.level-C { background: rgba(2,132,199,0.1); color: var(--info); }
      &.level-D { background: rgba(148,163,184,0.1); color: var(--text-secondary); }
      &.deal { background: rgba(5,150,105,0.1); color: var(--success); }
      &.active { background: rgba(191,162,219,0.15); color: var(--brand); border: 1px solid rgba(191,162,219,0.3); }
      &.potential { background: rgba(245,158,11,0.1); color: var(--warning); }
      &.pool { background: rgba(8,145,178,0.1); color: var(--cyan); border: 1px solid rgba(154,209,224,0.3); }
    }
  }

  .cust-meta {
    display: flex; justify-content: space-between; align-items: center;
    font-size: 12px; color: var(--text-secondary); font-weight: 600;
  }
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(20rpx); } to { opacity: 1; transform: translateY(0); } }

.fab-btn {
  position: fixed; right: 28px; bottom: 100px; z-index: 999;
  width: 60px; height: 60px; border-radius: 20px;
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8px 24px rgba(191,162,219,0.4), inset 0 2px 4px rgba(255,255,255,0.4);
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  border: 1px solid rgba(255,255,255,0.6);
  &:active { transform: scale(0.9); box-shadow: 0 4px 12px rgba(191,162,219,0.2); }
  .fab-icon { font-size: 28px; color: #fff; font-weight: 300; }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .page-header-wrap {
    background: rgba(11,15,26,0.8);
    border-bottom-color: rgba(30,41,59,0.5);
  }

  .search-bar .search-input-wrap {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 2px 10px rgba(0,0,0,0.3);

    &:focus-within {
      background: rgba(30,41,59,0.8);
      border-color: var(--brand);
      box-shadow: 0 4px 16px rgba(191,162,219,0.3);
    }

    .search-icon-img { opacity: 0.5; }
  }

  .filter-bar .filter-tab {
    background: rgba(30,41,59,0.5);
    border-color: rgba(255,255,255,0.1);
    color: var(--text-secondary);

    &.active {
      background: linear-gradient(135deg, var(--brand), var(--brand-light));
      color: #FFF;
      border-color: transparent;
    }
  }

  .cust-card {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }

  .fab-btn .fab-icon { color: #141414; }
}
</style>

