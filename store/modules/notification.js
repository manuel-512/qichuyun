import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getDashboardData } from '@/api/dashboard'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref(0)

  function emitUnreadChanged(count) {
    try {
      if (typeof uni !== 'undefined' && typeof uni.$emit === 'function') {
        uni.$emit('notificationUnreadChanged', count)
      }
    } catch (e) { /* ignore */ }
  }

  function isUnreadMessage(item) {
    const isRead = item?.isRead
    if (isRead === undefined || isRead === null) return true
    if (isRead === false) return true
    if (typeof isRead === 'number') return isRead === 0
    if (typeof isRead === 'string') return isRead === '0' || isRead.toLowerCase() === 'false'
    return false
  }

  async function fetchUnreadCount() {
    try {
      const res = await getDashboardData()
      if (res.code === 200 && res.data) {
        const todoList = res.data.todoList || []
        let total = 0
        todoList.forEach(group => {
          const explicit = Number(group?.unreadCount)
          if (Number.isFinite(explicit)) {
            total += explicit
            return
          }
          const items = Array.isArray(group?.items) ? group.items : []
          total += items.filter(isUnreadMessage).length
        })
        setUnreadCount(total)
        return unreadCount.value
      }
    } catch (e) { /* ignore */ }
    return unreadCount.value
  }

  function setUnreadCount(count) {
    const value = Math.max(0, Math.floor(Number(count) || 0))
    if (unreadCount.value === value) return unreadCount.value
    unreadCount.value = value
    emitUnreadChanged(value)
    return unreadCount.value
  }

  function resetUnreadCount() {
    return setUnreadCount(0)
  }

  return { unreadCount, fetchUnreadCount, setUnreadCount, resetUnreadCount }
})
