<template>
  <div class="app-container message-page">
    <div class="message-toolbar">
      <div>
        <h2 class="page-title">我的通知</h2>
        <p class="page-subtitle">与 App 消息中心保持一致，统一展示审批、客户提醒和 Agent 跟进待办。</p>
      </div>
      <div class="toolbar-actions">
        <el-badge :value="totalUnread" :hidden="totalUnread === 0" class="unread-badge">
          <el-button @click="loadMessages">刷新</el-button>
        </el-badge>
        <el-button type="primary" :disabled="totalUnread === 0" @click="handleAllRead">全部已读</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="message-tabs">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="系统" name="system" />
      <el-tab-pane label="业务" name="business" />
    </el-tabs>

    <div v-loading="loading" class="message-list">
      <el-empty v-if="displayGroups.length === 0 && !loading" description="暂无待办事项" />

      <div v-for="group in displayGroups" :key="group.type" class="message-group" :class="{ unread: group.unreadCount > 0 }">
        <div class="group-summary" @click="openGroup(group)">
          <div class="type-dot" :class="'dot-' + group.type"></div>
          <div class="group-main">
            <div class="group-title-row">
              <span class="group-title">{{ group.title || getTypeTitle(group.type) }}</span>
              <el-tag v-if="group.unreadCount > 0" type="danger" effect="light" round>{{ group.unreadCount }}条未读</el-tag>
              <el-tag v-else type="success" effect="light" round>已读</el-tag>
            </div>
            <div class="group-detail">{{ group.detail || '点击查看详情' }}</div>
            <div class="group-meta">{{ getTypeTitle(group.type) }} · {{ formatTimeText(group.time) }}</div>
          </div>
          <div class="group-actions" @click.stop>
            <el-button link type="primary" @click="openGroup(group)">查看</el-button>
            <el-button v-if="group.unreadCount > 0" link type="primary" @click="markGroupAllRead(group)">全部已读</el-button>
          </div>
        </div>

        <div v-if="group.items && group.items.length > 0" class="message-items">
          <div v-for="item in group.items.slice(0, 5)" :key="item.id || item.businessId" class="message-item" @click="openItem(group, item)">
            <div class="item-main">
              <div class="item-title">{{ item.title || group.title || getTypeTitle(group.type) }}</div>
              <div class="item-content">{{ item.detail || item.content || group.detail || '点击查看详情' }}</div>
            </div>
            <div class="item-side">
              <span>{{ formatTimeText(item.time) }}</span>
              <span v-if="isUnread(item)" class="item-unread">未读</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup name="UserNotice">
import { computed, getCurrentInstance, onMounted, ref } from 'vue'
import { getDashboardData, markMessageRead, markTypeAllRead } from '@/api/system/dashboard'
import { useRouter } from 'vue-router'

const { proxy } = getCurrentInstance()
const router = useRouter()
const loading = ref(false)
const activeTab = ref('all')
const messageGroups = ref([])

const systemTypes = [
  'system',
  'leave',
  'makeup',
  'dayoff',
  'leave_application',
  'makeup_clock_application',
  'day_off_request'
]

const businessTypes = [
  'customer_next_follow',
  'customer_overdue_follow',
  'customer_pool_warning',
  'customer_pool_entered',
  'customer_assigned',
  'agent_follow_todo'
]
const parkEntryDeadlinePrefix = 'park_entry_deadline_'

const routeMap = {
  leave: '/attendance/leave',
  makeup: '/attendance/makeup',
  dayoff: '/attendance/dayoff',
  leave_application: '/attendance/leave',
  makeup_clock_application: '/attendance/makeup',
  day_off_request: '/attendance/dayoff',
  customer_next_follow: '/customer/list',
  customer_overdue_follow: '/customer/list',
  customer_pool_warning: '/customer/list',
  customer_pool_entered: '/customer/list',
  customer_assigned: '/customer/list',
  agent_follow_todo: '/sales-agent/workbench'
}

const typeTitleMap = {
  leave: '请假审批通知',
  makeup: '补卡审批通知',
  dayoff: '调休审批通知',
  customer_next_follow: '客户下次跟进提醒',
  customer_overdue_follow: '客户超期未跟进提醒',
  customer_pool_warning: '客户即将进入公海池',
  customer_pool_entered: '客户已进入公海池',
  customer_assigned: '客户分配提醒',
  agent_follow_todo: 'Agent跟进待办'
}

const displayGroups = computed(() => {
  if (activeTab.value === 'system') {
    return messageGroups.value.filter(item => systemTypes.includes(item.type))
  }
  if (activeTab.value === 'business') {
    return messageGroups.value.filter(item => businessTypes.includes(item.type) || isParkEntryDeadlineType(item.type))
  }
  return messageGroups.value
})

const totalUnread = computed(() => {
  return messageGroups.value.reduce((total, item) => total + Number(item.unreadCount || 0), 0)
})

function loadMessages() {
  loading.value = true
  getDashboardData().then(res => {
    messageGroups.value = (res.data?.todoList || []).map(group => ({
      ...group,
      title: group.title || getTypeTitle(group.type),
      items: Array.isArray(group.items) ? group.items : []
    }))
  }).finally(() => {
    loading.value = false
  })
}

function openGroup(group) {
  const route = resolveNoticeRoute(group)
  const task = group.id && group.type ? markMessageRead(group.type, group.id).catch(() => {}) : Promise.resolve()
  task.finally(() => {
    loadMessages()
    if (route) {
      router.push(route)
    }
  })
}

function openItem(group, item) {
  const type = item.type || group.type
  const id = item.id || item.businessId || group.id
  const route = resolveNoticeRoute({ ...item, type }) || resolveNoticeRoute(group)
  const task = id && type ? markMessageRead(type, id).catch(() => {}) : Promise.resolve()
  task.finally(() => {
    loadMessages()
    if (route) {
      router.push(route)
    }
  })
}

function resolveNoticeRoute(item) {
  if (item?.type === 'agent_follow_todo') {
    return {
      path: '/customer/follow',
      query: buildAgentTodoQuery(item)
    }
  }
  if (isParkEntryDeadlineType(item?.type)) {
    return {
      path: '/parkEntry',
      query: { orderId: item.parkEntryOrderId || item.businessId || item.id }
    }
  }
  return routeMap[item?.type]
}

function buildAgentTodoQuery(item) {
  const customerId = item.customerId || item.businessId || item.id
  return {
    openAgentTodo: '1',
    customerId,
    todoId: item.todoId || '',
    customerName: extractAgentTodoCustomerName(item.title || item.detail || item.content || '')
  }
}

function extractAgentTodoCustomerName(value) {
  const text = String(value || '')
  const matched = text.match(/(?:跟进客户|客户)[：:]\s*([^\n]+)/)
  return matched ? matched[1].trim() : ''
}

function markGroupAllRead(group) {
  if (!group.type) return
  markTypeAllRead(group.type).then(() => {
    proxy.$modal.msgSuccess('已标记为已读')
    loadMessages()
  })
}

function handleAllRead() {
  const types = [...new Set(displayGroups.value.map(item => item.type).filter(Boolean))]
  if (types.length === 0) return
  Promise.all(types.map(type => markTypeAllRead(type))).then(() => {
    proxy.$modal.msgSuccess('已全部标记为已读')
    loadMessages()
  })
}

function isUnread(item) {
  const value = item?.isRead
  return value == null || value === false || Number(value) === 0
}

function getTypeTitle(type) {
  if (isParkEntryDeadlineType(type)) return '成交档案临期提醒'
  return typeTitleMap[type] || '业务通知'
}

function isParkEntryDeadlineType(type) {
  return String(type || '').startsWith(parkEntryDeadlinePrefix)
}

function formatTimeText(value) {
  if (!value) return ''
  if (typeof value === 'string') {
    return value.length > 16 ? value.slice(0, 16) : value
  }
  return ''
}

onMounted(loadMessages)
</script>

<style scoped>
.message-page {
  min-height: calc(100vh - 84px);
}
.message-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}
.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: #1f2937;
}
.page-subtitle {
  margin: 8px 0 0;
  color: #6b7280;
  font-size: 13px;
}
.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.message-tabs {
  margin-bottom: 12px;
}
.message-list {
  min-height: 320px;
}
.message-group {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  margin-bottom: 12px;
  overflow: hidden;
}
.message-group.unread {
  border-left: 3px solid #409eff;
}
.group-summary {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  cursor: pointer;
}
.group-summary:hover {
  background: #f8fafc;
}
.type-dot {
  width: 10px;
  height: 10px;
  margin-top: 7px;
  border-radius: 50%;
  background: #8b5cf6;
  flex-shrink: 0;
}
.dot-leave { background: #3b82f6; }
.dot-makeup { background: #f59e0b; }
.dot-dayoff { background: #10b981; }
.dot-customer_overdue_follow { background: #ef4444; }
.dot-customer_pool_warning { background: #f59e0b; }
.dot-customer_pool_entered { background: #64748b; }
.dot-customer_assigned { background: #10b981; }
.dot-agent_follow_todo { background: #8b5cf6; }
.group-main {
  flex: 1;
  min-width: 0;
}
.group-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}
.group-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}
.group-detail {
  color: #4b5563;
  font-size: 13px;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.group-meta {
  margin-top: 6px;
  color: #9ca3af;
  font-size: 12px;
}
.group-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}
.message-items {
  border-top: 1px solid #f0f2f5;
  padding: 4px 16px 10px 38px;
}
.message-item {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 0;
  cursor: pointer;
  border-bottom: 1px dashed #edf2f7;
}
.message-item:last-child {
  border-bottom: none;
}
.message-item:hover .item-title {
  color: #409eff;
}
.item-main {
  min-width: 0;
}
.item-title {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}
.item-content {
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.item-side {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #9ca3af;
  font-size: 12px;
  flex-shrink: 0;
}
.item-unread {
  color: #ef4444;
}
@media (max-width: 768px) {
  .message-toolbar,
  .group-summary,
  .message-item {
    flex-direction: column;
  }
  .toolbar-actions,
  .group-actions {
    width: 100%;
    justify-content: flex-start;
  }
  .message-items {
    padding-left: 16px;
  }
}
</style>
