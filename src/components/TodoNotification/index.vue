<template>
  <el-popover placement="bottom" :width="350" trigger="click">
    <template #reference>
      <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="todo-badge">
        <el-icon :size="20"><Bell /></el-icon>
      </el-badge>
    </template>
    <div class="todo-container">
      <div class="todo-header">
        <span class="todo-title">{{ todoTitle }}</span>
        <el-link type="primary" :underline="false" @click="handleViewAll">查看全部</el-link>
      </div>
      <el-scrollbar max-height="400px">
        <div v-if="todoList.length === 0" class="todo-empty">暂无待办事项</div>
        <div v-else class="todo-list">
          <div v-for="item in todoList" :key="item.id" class="todo-item" :class="{ 'is-unread': item.isRead === 0 }" @click="handleTodoClick(item)">
            <div class="todo-item-title">{{ item.title }}</div>
            <div class="todo-item-content">{{ item.content }}</div>
            <div class="todo-item-time">{{ item.createTime }}</div>
          </div>
        </div>
      </el-scrollbar>
    </div>
  </el-popover>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import { getUnreadCount, listTodo, markAsRead } from '@/api/system/todo'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'

const router = useRouter()
const userStore = useUserStore()
const unreadCount = ref(0)
const todoList = ref([])

const todoTitle = computed(() => {
  const roles = userStore.roles || []
  const isApprover = roles.some(role => ['admin', 'general_manager', 'admin_manager'].includes(role.roleKey))
  return isApprover ? '待审批通知' : '审批通知'
})

function fetchUnreadCount() {
  getUnreadCount().then(res => {
    unreadCount.value = res.data
  })
}

function fetchTodoList() {
  listTodo({ isRead: 0, pageNum: 1, pageSize: 10 }).then(res => {
    todoList.value = res.rows
  })
}

function handleTodoClick(item) {
  markAsRead({ businessType: item.businessType, businessId: item.businessId }).then(() => {
    fetchUnreadCount()
    fetchTodoList()
    const routeMap = {
      'leave_application': '/attendance/leave',
      'overtime_application': '/attendance/overtime',
      'day_off_request': '/attendance/dayoff',
      'makeup_clock_application': '/attendance/makeup'
    }
    const route = routeMap[item.businessType]
    if (route) router.push(route)
  })
}

function handleViewAll() {
  router.push('/system/todo')
}

onMounted(() => {
  fetchUnreadCount()
  fetchTodoList()
  setInterval(fetchUnreadCount, 30000)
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
.todo-item-title {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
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
</style>

