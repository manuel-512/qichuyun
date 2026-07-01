<template>
  <view class="page" :class="{ 'dark-mode': $isDark }">
    <view class="tip" v-if="isAdminMode">管理员指派：不校验原负责人权限，请谨慎操作。</view>
    <view class="search-wrap">
      <input v-model="keyword" class="search" type="text" placeholder="搜索姓名、账号" confirm-type="search" />
    </view>
    <view v-if="loadError" class="empty">{{ loadError }}</view>
    <scroll-view v-else scroll-y class="list">
      <view v-if="filteredUsers.length === 0" class="empty">无匹配用户</view>
      <view
        v-for="u in filteredUsers"
        :key="u.userId"
        class="user-row"
        @click="onPickUser(u)"
      >
        <text class="name">{{ u.nickName || u.userName }}</text>
        <text class="sub">{{ u.userName }}</text>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { listUser } from '@/api/system/user'
import { transferCustomer, adminAssignCustomer } from '@/api/customer'
import { canListUsersForTransfer, canAdminAssignCustomer, canCustomerEdit } from '@/utils/customerPerms'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const customerId = ref(null)
const isAdminMode = ref(false)
const keyword = ref('')
const users = ref([])
const loadError = ref('')

const filteredUsers = computed(() => {
  const k = (keyword.value || '').trim().toLowerCase()
  if (!k) return users.value
  return users.value.filter(u => {
    const n = (u.nickName || '').toLowerCase()
    const un = (u.userName || '').toLowerCase()
    return n.includes(k) || un.includes(k)
  })
})

async function loadUsers() {
  loadError.value = ''
  if (!canListUsersForTransfer()) {
    loadError.value = '无「用户查询」权限，无法加载接手人列表。请联系管理员分配 system:user:list，或由管理员使用「指派」。'
    return
  }
  try {
    const res = await listUser({ pageNum: 1, pageSize: 500, status: '0' })
    const rows = res.rows || []
    users.value = rows.map(r => ({
      userId: r.userId,
      userName: r.userName,
      nickName: r.nickName
    }))
  } catch (e) {
    loadError.value = '加载用户列表失败'
  }
}

function onPickUser(u) {
  const name = u.nickName || u.userName || ''
  uni.showModal({
    title: '确认',
    content: `将客户转移给「${name}」？`,
    success: async (res) => {
      if (!res.confirm) return
      try {
        if (isAdminMode.value) {
          const r = await adminAssignCustomer(customerId.value, u.userId, name)
          if (r.code === 200) {
            proxy.$modal.msgSuccess('指派成功')
            setTimeout(() => uni.navigateBack(), 800)
          } else {
            proxy.$modal.msgError(r.msg || '指派失败')
          }
        } else {
          const r = await transferCustomer(customerId.value, u.userId, name)
          if (r.code === 200) {
            proxy.$modal.msgSuccess('转移成功')
            setTimeout(() => uni.navigateBack(), 800)
          } else {
            proxy.$modal.msgError(r.msg || '转移失败')
          }
        }
      } catch (err) {
        proxy.$modal.msgError(isAdminMode.value ? '指派失败' : '转移失败')
      }
    }
  })
}

onLoad((options) => {
  if (!options.id) {
    loadError.value = '缺少客户 ID'
    return
  }
  customerId.value = options.id
  isAdminMode.value = options.mode === 'admin'
  if (isAdminMode.value && !canAdminAssignCustomer()) {
    loadError.value = '仅管理员可强制指派'
    return
  }
  if (!isAdminMode.value && !canCustomerEdit()) {
    loadError.value = '无客户编辑权限，无法转移'
    return
  }
  loadUsers()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  background: var(--bg-base, #f5f5f7);
  display: flex;
  flex-direction: column;
}
.tip {
  margin: 12px 16px;
  padding: 10px 12px;
  font-size: 12px;
  color: #92400e;
  background: #fef3c7;
  border-radius: 8px;
}
.search-wrap {
  padding: 8px 16px 12px;
}
.search {
  height: 44px;
  padding: 0 14px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(0, 0, 0, 0.06);
  font-size: 15px;
}
.list {
  flex: 1;
  height: 0;
  padding: 0 16px 24px;
}
.user-row {
  padding: 14px 16px;
  margin-bottom: 8px;
  background: #fff;
  border-radius: 12px;
  border: 1px solid rgba(0, 0, 0, 0.06);
}
.name {
  display: block;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-title, #0f172a);
}
.sub {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-muted, #64748b);
}
.empty {
  text-align: center;
  padding: 48px 24px;
  font-size: 14px;
  color: var(--text-muted, #64748b);
}
</style>
