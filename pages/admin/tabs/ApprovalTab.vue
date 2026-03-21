<template>
  <view class="approval-tab">
    <scroll-view scroll-y class="scroll-view" @scrolltolower="loadMore">

      <!-- 筛选器 -->
      <view class="filter-bar">
        <view class="filter-item" :class="{ active: filterType === 'all' }" @click="filterType = 'all'; loadList(true)">全部</view>
        <view class="filter-item" :class="{ active: filterType === 'leave' }" @click="filterType = 'leave'; loadList(true)">请假</view>
        <view class="filter-item" :class="{ active: filterType === 'makeup' }" @click="filterType = 'makeup'; loadList(true)">补卡</view>
        <view class="filter-item" :class="{ active: filterType === 'dayoff' }" @click="filterType = 'dayoff'; loadList(true)">调休</view>
      </view>

      <!-- 列表 -->
      <view v-if="list.length === 0 && !loading" class="empty">
        <view class="empty-icon-wrap">
          <view class="icon-inbox"></view>
        </view>
        <text class="empty-text">暂无待审批申请</text>
      </view>

      <view v-for="item in list" :key="item.id" class="approval-item" @click="goDetail(item)">
        <view class="item-header">
          <text class="employee-name">{{ item.employeeName }}</text>
          <text class="type-tag" :class="'tag-' + item.type">{{ getTypeName(item.type) }}</text>
        </view>
        <view class="item-content">
          <text class="content-text">{{ item.reason || item.content }}</text>
        </view>
        <view class="item-footer">
          <text class="time-text">{{ formatTime(item.createTime) }}</text>
          <text class="status-text">待审批</text>
        </view>
      </view>

      <view v-if="loading" class="loading">加载中...</view>
      <view v-if="!hasMore && list.length > 0" class="no-more">没有更多了</view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { listLeave } from '@/api/leave'
import { listMakeup } from '@/api/makeup'
import { listDayoff } from '@/api/dayoff'

const filterType = ref('all')
const list = ref([])
const loading = ref(false)
const hasMore = ref(true)
const pageNum = ref(1)

function getTypeName(type) {
  const map = { leave: '请假', makeup: '补卡', dayoff: '调休' }
  return map[type] || '申请'
}

function formatTime(time) {
  if (!time) return ''
  return time.substring(0, 16).replace('T', ' ')
}

async function loadList(reset = false) {
  if (reset) {
    pageNum.value = 1
    list.value = []
    hasMore.value = true
  }

  if (loading.value || !hasMore.value) return
  loading.value = true

  try {
    const promises = []
    const types = filterType.value === 'all' ? ['leave', 'makeup', 'dayoff'] : [filterType.value]

    for (const type of types) {
      const query = { pageNum: pageNum.value, pageSize: 20, status: 0 }
      if (type === 'leave') promises.push(listLeave(query).then(res => ({ type: 'leave', data: res })))
      if (type === 'makeup') promises.push(listMakeup(query).then(res => ({ type: 'makeup', data: res })))
      if (type === 'dayoff') promises.push(listDayoff(query).then(res => ({ type: 'dayoff', data: res })))
    }

    const results = await Promise.all(promises)
    const items = []

    results.forEach(({ type, data }) => {
      if (data.code === 200 && data.rows) {
        data.rows.forEach(row => {
          items.push({
            id: row.id,
            type,
            employeeName: row.employeeName,
            reason: row.leaveReason || row.makeupReason || row.reason,
            content: row.leaveReason || row.makeupReason || row.reason,
            createTime: row.createTime || row.applyTime
          })
        })
      }
    })

    items.sort((a, b) => (b.createTime || '').localeCompare(a.createTime || ''))
    list.value = reset ? items : [...list.value, ...items]
    hasMore.value = items.length >= 20
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  pageNum.value++
  loadList(false)
}

function goDetail(item) {
  uni.navigateTo({ url: `/pages/approval/detail?id=${item.id}&type=${item.type}` })
}

onMounted(() => loadList(true))
</script>

<style scoped>
.approval-tab { height: 100%; display: flex; flex-direction: column; }
.scroll-view { flex: 1; }

.filter-bar {
  display: flex; gap: 12px; padding: 12px 20px;
  background: rgba(255,255,255,0.6); backdrop-filter: blur(24px);
  border-bottom: 1px solid rgba(255,255,255,0.5);
  box-shadow: 0 2px 10px rgba(191,162,219,0.05); position: sticky; top: 0; z-index: 10;
}
.filter-item {
  padding: 8px 18px; border-radius: 20px;
  background: rgba(255,255,255,0.5); color: var(--text-muted);
  font-size: 13px; font-weight: 700; border: 1px solid rgba(255,255,255,0.8);
  transition: all 0.3s ease; box-shadow: 0 2px 8px rgba(0,0,0,0.02);
}
.filter-item.active { background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; border-color: transparent; box-shadow: 0 4px 12px rgba(191,162,219,0.3); }

.empty {
  display: flex; flex-direction: column; align-items: center;
  padding: 80px 0;
}
.empty-icon-wrap { width: 48px; height: 48px; margin-bottom: 12px; opacity: 0.5; }
.icon-inbox {
  width: 48px; height: 48px; position: relative;
}
.icon-inbox::before {
  content: ''; position: absolute; width: 40px; height: 32px;
  border: 3px solid var(--text-muted); border-radius: 6px;
  left: 4px; top: 12px;
}
.icon-inbox::after {
  content: ''; position: absolute; width: 20px; height: 12px;
  border-left: 3px solid var(--text-muted); border-right: 3px solid var(--text-muted);
  border-bottom: 3px solid var(--text-muted); left: 14px; top: 4px;
}
.empty-text { font-size: 14px; color: var(--text-muted); }

.approval-item {
  margin: 16px 20px; padding: 20px;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px);
  border-radius: 24px; border: 1px solid rgba(255,255,255,0.8);
  box-shadow: var(--shadow-sm); transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.approval-item:active { transform: scale(0.96); box-shadow: 0 4px 12px rgba(191,162,219,0.15); }

.item-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 12px;
}
.employee-name { font-size: 15px; font-weight: 800; color: var(--text-title); }
.type-tag {
  padding: 4px 12px; border-radius: 8px;
  font-size: 11px; font-weight: 800;
}
.tag-leave { background: rgba(191,162,219,0.15); color: var(--brand); border: 1px solid var(--brand-border); }
.tag-makeup { background: rgba(245,158,11,0.15); color: var(--warning); border: 1px solid rgba(245,158,11,0.2); }
.tag-dayoff { background: rgba(154,209,224,0.15); color: var(--cyan); border: 1px solid rgba(154,209,224,0.2); }

.item-content { margin-bottom: 12px; }
.content-text { font-size: 13px; color: var(--text-secondary); line-height: 1.6; font-weight: 500; }

.item-footer {
  display: flex; justify-content: space-between; align-items: center;
  border-top: 1px dashed rgba(191,162,219,0.2); padding-top: 12px;
}
.time-text { font-size: 12px; color: var(--text-muted); font-family: var(--font-mono); }
.status-text { font-size: 12px; color: var(--warning); font-weight: 800; }

.loading, .no-more {
  text-align: center; padding: 16px;
  font-size: 12px; color: var(--text-muted);
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode .filter-bar {
  background: rgba(30,41,59,0.6);
  border-bottom-color: rgba(255,255,255,0.1);
}
.dark-mode .filter-item {
  background: rgba(30,41,59,0.5);
  border-color: rgba(255,255,255,0.1);
}
.dark-mode .approval-item {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
</style>
