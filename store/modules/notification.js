import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getDashboardData } from '@/api/dashboard'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref(0)

  async function fetchUnreadCount() {
    try {
      const res = await getDashboardData()
      if (res.code === 200 && res.data) {
        const todoList = res.data.todoList || []
        let total = 0
        todoList.forEach(group => {
          total += group.unreadCount || 0
        })
        unreadCount.value = total
      }
    } catch (e) { /* ignore */ }
  }

  function setUnreadCount(count) {
    unreadCount.value = count
  }

  return { unreadCount, fetchUnreadCount, setUnreadCount }
})
