<template>
  <el-popover placement="bottom" :width="420" trigger="click" @show="fetchMessages">
    <template #reference>
      <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="todo-badge">
        <el-icon :size="20"><Bell /></el-icon>
      </el-badge>
    </template>
    <div class="todo-container">
      <div class="todo-header">
        <span class="todo-title">我的通知</span>
        <el-link type="primary" :underline="false" @click="handleViewAll">查看全部</el-link>
      </div>
      <el-scrollbar max-height="400px">
        <div v-if="todoList.length === 0" class="todo-empty">暂无待办事项</div>
        <div v-else class="todo-list">
          <div
            v-for="item in todoList"
            :key="item.type"
            class="todo-item"
            :class="{ 'is-unread': item.unreadCount > 0 }"
            @click="handleTodoClick(item)"
          >
            <div class="todo-item-main">
              <div class="todo-item-title-row">
                <span class="todo-item-title">{{ item.title || getTypeTitle(item.type) }}</span>
                <span v-if="getCategoryLabel(item.type)" class="todo-category" :class="'is-' + getCategoryKey(item.type)">
                  {{ getCategoryLabel(item.type) }}
                </span>
              </div>
              <div class="todo-item-content">{{ item.detail || '点击查看详情' }}</div>
              <div class="todo-item-time">{{ formatTimeText(item.time) }}</div>
            </div>
            <span v-if="item.unreadCount > 0" class="todo-item-count">{{ item.unreadCount > 99 ? '99+' : item.unreadCount }}</span>
          </div>
        </div>
      </el-scrollbar>
    </div>
  </el-popover>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import { getDashboardData, markMessageRead } from '@/api/system/dashboard'
import { useRouter } from 'vue-router'

const router = useRouter()
const unreadCount = ref(0)
const todoList = ref([])
let timer = null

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
  'agent_follow_todo',
  'employee_contract_expiry'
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
  agent_follow_todo: '/sales-agent/workbench',
  employee_contract_expiry: '/system/employee'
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
  agent_follow_todo: 'Agent跟进待办',
  employee_contract_expiry: '劳动合同到期提醒'
}

function fetchMessages() {
  getDashboardData().then(res => {
    const groups = res.data?.todoList || []
    unreadCount.value = groups.reduce((total, item) => total + Number(item.unreadCount || 0), 0)
    todoList.value = groups
      .filter(item => Number(item.unreadCount || 0) > 0)
      .slice(0, 10)
  }).catch(() => {
    unreadCount.value = 0
    todoList.value = []
  })
}

function handleTodoClick(item) {
  const route = resolveTodoRoute(item)
  const readTask = item.id && item.type ? markMessageRead(item.type, item.id).catch(() => {}) : Promise.resolve()
  readTask.finally(() => {
    fetchMessages()
    if (route) {
      router.push(route)
    }
  })
}

function resolveTodoRoute(item) {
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
    customerName: extractAgentTodoCustomerName(item.title || item.detail || '')
  }
}

function extractAgentTodoCustomerName(value) {
  const text = String(value || '')
  const matched = text.match(/(?:跟进客户|客户)[：:]\s*([^\n]+)/)
  return matched ? matched[1].trim() : ''
}

function handleViewAll() {
  router.push('/userNotice')
}

function getTypeTitle(type) {
  if (isParkEntryDeadlineType(type)) return '成交档案临期提醒'
  return typeTitleMap[type] || '业务通知'
}

function getCategoryKey(type) {
  if (systemTypes.includes(type)) return 'system'
  if (businessTypes.includes(type) || isParkEntryDeadlineType(type)) return 'business'
  return ''
}

function isParkEntryDeadlineType(type) {
  return String(type || '').startsWith(parkEntryDeadlinePrefix)
}

function getCategoryLabel(type) {
  const key = getCategoryKey(type)
  if (key === 'system') return '系统'
  if (key === 'business') return '业务'
  return ''
}

function formatTimeText(value) {
  if (!value) return ''
  if (typeof value === 'string') {
    return value.length > 16 ? value.slice(0, 16) : value
  }
  return ''
}

onMounted(() => {
  fetchMessages()
  timer = setInterval(fetchMessages, 30000)
})

onUnmounted(() => {
  if (timer) {
    clearInterval(timer)
  }
})
</script>

<style scoped>
.todo-badge {
  cursor: pointer;
  display: flex;
  align-items: center;
}
.todo-container {
  padding: 0;
}
.todo-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
}
.todo-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.todo-empty {
  text-align: center;
  padding: 40px 0;
  color: #909399;
  font-size: 14px;
}
.todo-list {
  padding: 8px 0;
}
.todo-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.2s;
  border-left: 3px solid transparent;
}
.todo-item:hover {
  background-color: #f5f7fa;
}
.todo-item.is-unread {
  background-color: #ecf5ff;
  border-left-color: #409eff;
}
.todo-item-main {
  min-width: 0;
  flex: 1;
}
.todo-item-title-row {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  margin-bottom: 4px;
}
.todo-item-title {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.todo-category {
  flex-shrink: 0;
  padding: 1px 6px;
  border-radius: 999px;
  font-size: 11px;
  line-height: 16px;
}
.todo-category.is-system {
  color: #409eff;
  background: #ecf5ff;
}
.todo-category.is-business {
  color: #67c23a;
  background: #f0f9eb;
}
.todo-item-content {
  font-size: 13px;
  color: #606266;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.todo-item-time {
  font-size: 12px;
  color: #909399;
}
.todo-item-count {
  flex-shrink: 0;
  min-width: 24px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: #f56c6c;
  color: #fff;
  font-size: 12px;
  line-height: 20px;
  text-align: center;
}
</style>
