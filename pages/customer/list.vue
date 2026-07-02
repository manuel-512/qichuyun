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
          <text class="page-title">客户管理</text>
        </view>
        <text class="page-count">{{ totalCount }}家</text>
      </view>
    </view>

    <!-- 搜索栏 -->
    <view class="search-bar" v-if="canList">
      <view class="search-input-wrap">
        <image src="/static/icons/search.svg" class="search-icon-img" mode="aspectFit" />
        <input class="search-input" v-model="keyword" placeholder="搜索客户名称、联系人..." @confirm="loadList()" />
      </view>
      <view class="filter-action" :class="{ active: activeFilterCount > 0 }" @click="openFilter">
        <uni-icons type="settings-filled" size="18" :color="activeFilterCount > 0 ? '#fff' : 'var(--brand)'"></uni-icons>
        <text v-if="activeFilterCount > 0" class="filter-badge">{{ activeFilterCount }}</text>
      </view>
    </view>

    <!-- 筛选标签 -->
    <view class="filter-bar" v-if="canList">
      <scroll-view scroll-x class="filter-scroll">
        <view v-for="tab in tabs" :key="tab.value" class="filter-tab" :class="{ active: isTabActive(tab.value) }" @click="switchTab(tab.value)">
          <text>{{ tab.label }}</text>
        </view>
      </scroll-view>
    </view>

    <view v-if="canList && activeFilterCount > 0" class="active-filter-row">
      <text class="active-filter-text">已启用 {{ activeFilterCount }} 个筛选条件</text>
      <text class="active-filter-clear" @click="resetFilters">清除</text>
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
          <text class="cust-tag" :class="'level-' + getCategoryLevel(item)">{{ getCategoryLabel(item) }}</text>
          <text class="cust-tag intention">{{ getIntentionText(item.intention) }}</text>
          <text v-if="item.visitStatus" class="cust-tag visit">{{ item.visitStatus }}</text>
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

    <view v-if="canList && canImport && !filterSheetVisible" class="batch-import-btn" @click="goBatchImport">
      <uni-icons type="upload-filled" size="20" color="#fff"></uni-icons>
    </view>

    <!-- 添加客户按钮（system:customer:add） -->
    <view v-if="canList && canAdd && !filterSheetVisible" class="fab-btn" @click="goAdd">
      <text class="fab-icon">+</text>
    </view>

    <AppBottomSheet v-model="filterSheetVisible">
      <view class="filter-sheet">
        <view class="sheet-head">
          <text class="sheet-cancel" @click="closeFilter">取消</text>
          <text class="sheet-title">筛选客户</text>
          <text class="sheet-confirm" @click="applyFilters">完成</text>
        </view>
        <scroll-view scroll-y class="sheet-body">
          <view class="sheet-section">
            <text class="sheet-label">客户状态</text>
            <view class="chip-grid">
              <view v-for="item in customerStatusOptions" :key="item.value" class="sheet-chip" :class="{ active: filters.customerStatus === item.value }" @click="filters.customerStatus = filters.customerStatus === item.value ? '' : item.value">{{ item.label }}</view>
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">状态</text>
            <view class="chip-grid">
              <view v-for="item in visitStatusOptions" :key="item.value" class="sheet-chip" :class="{ active: filters.visitStatus === item.value }" @click="filters.visitStatus = filters.visitStatus === item.value ? '' : item.value">{{ item.label }}</view>
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">意向</text>
            <view class="chip-grid">
              <view v-for="item in intentionOptions" :key="item.value" class="sheet-chip" :class="{ active: filters.intention === item.value }" @click="filters.intention = filters.intention === item.value ? '' : item.value">{{ item.label }}</view>
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">客户分类</text>
            <view class="chip-grid">
              <view v-for="item in categoryOptions" :key="item.value" class="sheet-chip" :class="{ active: filters.customerCategory === item.value }" @click="filters.customerCategory = filters.customerCategory === item.value ? '' : item.value">{{ item.label }}</view>
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">跟进时间排序</text>
            <view class="chip-grid">
              <view v-for="item in followTimeSortOptions" :key="item.value" class="sheet-chip" :class="{ active: filters.followTimeSort === item.value }" @click="filters.followTimeSort = filters.followTimeSort === item.value ? '' : item.value">{{ item.label }}</view>
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">面积范围</text>
            <view class="range-row">
              <input class="range-input" type="digit" v-model="filters.areaMin" placeholder="最小" />
              <text class="range-sep">-</text>
              <input class="range-input" type="digit" v-model="filters.areaMax" placeholder="最大" />
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">需求面积范围</text>
            <view class="range-row">
              <input class="range-input" type="digit" v-model="filters.requiredAreaMin" placeholder="最小" />
              <text class="range-sep">-</text>
              <input class="range-input" type="digit" v-model="filters.requiredAreaMax" placeholder="最大" />
            </view>
          </view>
          <view class="sheet-section">
            <text class="sheet-label">更多条件</text>
            <input class="sheet-input" v-model="filters.region" placeholder="区域" />
            <input class="sheet-input" v-model="filters.mainProducts" placeholder="主营产品" />
            <input class="sheet-input" v-model="filters.industryType" placeholder="行业类型" />
            <input class="sheet-input" v-model="filters.visitChannel" placeholder="渠道" />
            <AppPickerField
              :model-value="filters.createBy"
              :options="salesAgentPickerOptions"
              title="选择招商专员"
              @change="handleSalesAgentChange"
            >
              <view class="sheet-input sheet-select" :class="{ placeholder: !filters.createBy }">
                <text>{{ getSalesAgentLabel(filters.createBy) || '招商专员' }}</text>
              </view>
            </AppPickerField>
          </view>
          <button class="sheet-reset" @click="resetFilters">重置筛选</button>
        </scroll-view>
      </view>
    </AppBottomSheet>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, onMounted, getCurrentInstance } from 'vue'
import { onLoad, onShow, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { listCustomer, getCustomerStatistics } from '@/api/customer'
import { useThemeStore } from '@/store/modules/theme'
import { canCustomerList, canCustomerAdd, canCustomerImport, canViewCustomerDetail } from '@/utils/customerPerms'
import AppPickerField from '@/components/AppPickerField.vue'
import AppBottomSheet from '@/components/AppBottomSheet.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const themeStore = useThemeStore()

const canList = canCustomerList()
const canAdd = canCustomerAdd()
const canImport = canCustomerImport()

onShow(() => { uni.hideTabBar({ animation: false }) })

const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const totalCount = ref(0)

const list = ref([])
const loading = ref(false)
const keyword = ref('')
const selectedTabs = ref([])
const pageNum = ref(1)
const hasMore = ref(true)
const filterSheetVisible = ref(false)
const salesAgentOptions = ref([])

const tabs = [
  { label: '全部', value: '' },
  { label: 'A级', value: 'A' },
  { label: 'B级', value: 'B' },
  { label: 'C级', value: 'C' },
  { label: 'D级', value: 'D' },
  { label: '已成交', value: 'deal' },
  { label: '公海', value: 'pool' }
]

const customerStatusOptions = [
  { label: '潜在客户', value: 0 },
  { label: '意向客户', value: 1 },
  { label: '成交客户', value: 2 }
]
const visitStatusOptions = ['到访', '非到访', '交付', '签约'].map(v => ({ label: v, value: v }))
const intentionOptions = ['高', '一般', '无', '非本案客户'].map(v => ({ label: v, value: v }))
const categoryOptions = ['A', 'B', 'C', 'D'].map(v => ({ label: `${v}类客户`, value: v }))
const followTimeSortOptions = [
  { label: '最新跟进优先', value: 'desc' },
  { label: '最老跟进优先', value: 'asc' }
]

const filters = ref({
  customerStatus: '',
  visitStatus: '',
  intention: '',
  customerCategory: '',
  followTimeSort: '',
  areaMin: '',
  areaMax: '',
  requiredAreaMin: '',
  requiredAreaMax: '',
  region: '',
  mainProducts: '',
  industryType: '',
  visitChannel: '',
  createBy: ''
})

onLoad((options = {}) => {
  if (options.tab) {
    selectedTabs.value = [options.tab]
  }
})

const salesAgentPickerOptions = computed(() => [
  { label: '全部招商专员', value: '' },
  ...salesAgentOptions.value
])

const salesAgentPickerIndex = computed(() => {
  const index = salesAgentPickerOptions.value.findIndex(item => sameOptionValue(item.value, filters.value.createBy))
  return index >= 0 ? index : 0
})

const activeFilterCount = computed(() => {
  return Object.values(filters.value).filter(v => v !== '' && v !== null && v !== undefined).length
})

function normalizeCategory(value) {
  if (!value) return ''
  const m = String(value).trim().match(/^([A-D])/i)
  return m ? m[1].toUpperCase() : ''
}

function getCategoryLevel(item) {
  return normalizeCategory(item.customerCategory || item.intention)
}

function getCategoryLabel(item) {
  const category = normalizeCategory(item.customerCategory || item.intention)
  return category ? `${category}类` : '-'
}

function getIntentionText(intention) {
  const legacyCategory = normalizeCategory(intention)
  if (legacyCategory && String(intention || '').includes('类客户')) return '意向未设置'
  return intention || '意向未设置'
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

function isTabActive(val) {
  return val === '' ? selectedTabs.value.length === 0 : selectedTabs.value.includes(val)
}

function switchTab(val) {
  if (val === '') {
    selectedTabs.value = []
  } else if (selectedTabs.value.includes(val)) {
    selectedTabs.value = selectedTabs.value.filter(item => item !== val)
  } else {
    selectedTabs.value = [...selectedTabs.value, val]
  }
  if (selectedTabs.value.some(item => ['A', 'B', 'C', 'D'].includes(item))) filters.value.customerCategory = ''
  if (selectedTabs.value.includes('deal')) filters.value.customerStatus = ''
  loadList()
}

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
    return
  }
  uni.switchTab({ url: '/pages/work/index' })
}

function openFilter() {
  filterSheetVisible.value = true
}

function closeFilter() {
  filterSheetVisible.value = false
}

function applyFilters() {
  selectedTabs.value = []
  closeFilter()
  loadList()
}

function resetFilters() {
  Object.keys(filters.value).forEach(key => { filters.value[key] = '' })
  selectedTabs.value = []
  closeFilter()
  loadList()
}

function toNumber(value) {
  if (value === '' || value === null || value === undefined) return undefined
  const num = Number(value)
  return Number.isFinite(num) ? num : undefined
}

function sameOptionValue(a, b) {
  return String(a ?? '') === String(b ?? '')
}

function getSalesAgentLabel(value) {
  const item = salesAgentPickerOptions.value.find(option => sameOptionValue(option.value, value))
  return item && item.value !== '' ? item.label : ''
}

function handleSalesAgentChange(e) {
  const index = Number(e.detail.value || 0)
  filters.value.createBy = salesAgentPickerOptions.value[index]?.value || ''
}

async function loadSalesAgentOptions() {
  try {
    const res = await getCustomerStatistics()
    const data = res.data || res || {}
    salesAgentOptions.value = (data.salesAgentOptions || [])
      .map(item => ({ label: item.label || item.value, value: item.value }))
      .filter(item => item.value !== undefined && item.value !== null && item.value !== '')
  } catch (e) {
    console.error('加载招商专员选项失败', e)
  }
}

function buildQuery() {
  const query = { pageNum: pageNum.value, pageSize: 10 }
  if (keyword.value) query.searchKeyword = keyword.value.trim()

  const tabValues = selectedTabs.value
  const categoryTabs = tabValues.filter(value => ['A', 'B', 'C', 'D'].includes(value))
  if (tabValues.includes('pool')) {
    query.isInPool = 1
  }
  if (tabValues.includes('deal')) {
    query.customerStatus = 2
  }
  if (categoryTabs.length === 1) {
    query.customerCategory = categoryTabs[0]
  } else if (categoryTabs.length > 1) {
    query.customerCategoryList = categoryTabs
  }

  Object.entries(filters.value).forEach(([key, value]) => {
    if (value === '' || value === null || value === undefined) return
    if (['areaMin', 'areaMax', 'requiredAreaMin', 'requiredAreaMax'].includes(key)) {
      const num = toNumber(value)
      if (num !== undefined) query[key] = num
    } else {
      query[key] = value
    }
  })
  return query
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
    const query = buildQuery()
    const res = await listCustomer(query)
    const rows = res.rows || res.data || []
    if (reset) totalCount.value = Number(res.total || 0)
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

function goBatchImport() {
  if (!canImport) {
    uni.showToast({ title: '无客户导入权限', icon: 'none' })
    return
  }
  proxy.$tab.navigateTo('/pages/customer/import')
}

onMounted(() => {
  loadList()
  loadSalesAgentOptions()
})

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
.container { min-height: 100vh; background: var(--bg-base, #F5F5F7); padding-bottom: 48rpx; position: relative; overflow: hidden; }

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
.header-left {
  display: flex;
  align-items: center;
  min-width: 0;
}
.back-btn {
  width: 36px;
  height: 36px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 10px;
  background: rgba(255,255,255,0.62);
  border: 1px solid rgba(255,255,255,0.8);
}
.back-icon-img {
  width: 18px;
  height: 18px;
}
.page-title { font-size: 18px; font-weight: 700; color: var(--text-title, #0F172A); letter-spacing: -0.02em; }
.page-count { font-size: 12px; font-weight: 700; color: var(--text-muted, #94A3B8); }

.search-bar {
  padding: 12px 24px;
  display: flex;
  gap: 12px;
  align-items: center;
  .search-input-wrap {
    flex: 1;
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
  .filter-action {
    position: relative;
    width: 52px;
    height: 52px;
    border-radius: 18px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255,255,255,0.6);
    border: 1px solid rgba(255,255,255,0.8);
    box-shadow: 0 2px 10px rgba(191,162,219,0.1);
    &.active {
      background: linear-gradient(135deg, var(--brand), var(--brand-light));
      border-color: transparent;
    }
  }
  .filter-badge {
    position: absolute;
    top: 6px;
    right: 6px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    border-radius: 999px;
    background: #EF4444;
    color: #fff;
    font-size: 10px;
    line-height: 16px;
    text-align: center;
    font-weight: 800;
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

.active-filter-row {
  position: relative;
  z-index: 1;
  margin: 0 24px 10px;
  padding: 10px 14px;
  border-radius: 14px;
  background: rgba(31,148,121,0.08);
  border: 1px solid rgba(31,148,121,0.16);
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.active-filter-text { font-size: 12px; font-weight: 700; color: var(--brand); }
.active-filter-clear { font-size: 12px; font-weight: 800; color: var(--text-title); }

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
      &.intention { background: rgba(59,130,246,0.08); color: #2563EB; }
      &.visit { background: rgba(15,118,110,0.08); color: #0F766E; }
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
  position: fixed; right: 28px; bottom: 28px; z-index: 999;
  width: 60px; height: 60px; border-radius: 20px;
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8px 24px rgba(191,162,219,0.4), inset 0 2px 4px rgba(255,255,255,0.4);
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  border: 1px solid rgba(255,255,255,0.6);
  &:active { transform: scale(0.9); box-shadow: 0 4px 12px rgba(191,162,219,0.2); }
  .fab-icon { font-size: 28px; color: #fff; font-weight: 300; }
}

.batch-import-btn {
  position: fixed; right: 28px; bottom: 100px; z-index: 999;
  width: 52px; height: 52px; border-radius: 18px;
  background: linear-gradient(135deg, #0F766E, #14B8A6);
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8px 24px rgba(20,184,166,0.28), inset 0 2px 4px rgba(255,255,255,0.28);
  border: 1px solid rgba(255,255,255,0.55);
  transition: all 0.25s ease;
  &:active { transform: scale(0.92); }
}

.filter-sheet {
  height: 82vh;
  max-height: 82vh;
  border-radius: 24px 24px 0 0;
  overflow: hidden;
  background: var(--bg-base, #F5F5F7);
}
.sheet-head {
  height: 56px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255,255,255,0.92);
  border-bottom: 1px solid rgba(148,163,184,0.18);
}
.sheet-title { font-size: 16px; font-weight: 800; color: var(--text-title); }
.sheet-cancel,
.sheet-confirm { font-size: 14px; font-weight: 800; }
.sheet-cancel { color: var(--text-muted); }
.sheet-confirm { color: var(--brand); }
.sheet-body {
  height: calc(82vh - 56px);
  padding: 18px 20px calc(34px + env(safe-area-inset-bottom));
  box-sizing: border-box;
}
.sheet-section { margin-bottom: 20px; }
.sheet-label {
  display: block;
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 800;
  color: var(--text-title);
}
.chip-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.sheet-chip {
  min-width: 76px;
  padding: 9px 12px;
  border-radius: 14px;
  text-align: center;
  font-size: 12px;
  font-weight: 800;
  color: var(--text-secondary);
  background: rgba(255,255,255,0.75);
  border: 1px solid rgba(203,213,225,0.7);
  box-sizing: border-box;
  &.active {
    color: #fff;
    background: linear-gradient(135deg, var(--brand), var(--brand-light));
    border-color: transparent;
  }
}
.range-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.range-input,
.sheet-input {
  height: 44px;
  border-radius: 14px;
  padding: 0 14px;
  font-size: 14px;
  font-weight: 700;
  color: var(--text-title);
  background: rgba(255,255,255,0.82);
  border: 1px solid rgba(203,213,225,0.7);
  box-sizing: border-box;
}
.range-input { flex: 1; min-width: 0; }
.range-sep { color: var(--text-muted); font-weight: 800; }
.sheet-input { display: block; width: 100%; margin-bottom: 10px; }
.sheet-select {
  display: flex;
  align-items: center;
}
.sheet-select.placeholder { color: var(--text-muted); }
.sheet-reset {
  height: 48px;
  border-radius: 16px;
  background: rgba(15,23,42,0.06);
  color: var(--text-title);
  font-size: 14px;
  font-weight: 800;
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .page-header-wrap {
    background: rgba(11,15,26,0.8);
    border-bottom-color: rgba(30,41,59,0.5);
  }

  .back-btn {
    background: rgba(30,41,59,0.7);
    border-color: rgba(255,255,255,0.1);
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

  .search-bar .filter-action {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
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

  .active-filter-row {
    background: rgba(31,148,121,0.14);
    border-color: rgba(31,148,121,0.28);
  }

  .sheet-head,
  .filter-sheet {
    background: var(--bg-base);
  }

  .sheet-chip,
  .range-input,
  .sheet-input {
    background: rgba(30,41,59,0.72);
    border-color: rgba(255,255,255,0.12);
  }

  .fab-btn .fab-icon { color: #141414; }
}
</style>
