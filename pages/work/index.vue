<template>
  <view class="workbench-page" :class="{ 'dark-mode': themeStore.isDark }">
    <view class="page-header">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="header-inner">
        <view>
          <text class="header-title">工作台</text>
          <text class="header-desc">{{ userStore.name || '当前账号' }}的快捷入口</text>
        </view>
        <view class="header-action" @click="refreshWorkbench">
          <uni-icons type="refresh" size="18" color="var(--brand)"></uni-icons>
        </view>
      </view>
    </view>

    <scroll-view scroll-y class="content-scroll">
      <view class="summary-card">
        <view class="summary-item">
          <text class="summary-value">{{ visibleEntryCount }}</text>
          <text class="summary-label">可用入口</text>
        </view>
        <view class="summary-divider"></view>
        <view class="summary-item">
          <text class="summary-value">{{ visibleGroups.length }}</text>
          <text class="summary-label">功能分组</text>
        </view>
        <view class="summary-divider"></view>
        <view class="summary-item">
          <text class="summary-value">{{ userStore.roleName || roleText }}</text>
          <text class="summary-label">当前角色</text>
        </view>
      </view>

      <view v-if="visibleGroups.length === 0" class="empty-card">
        <uni-icons type="locked-filled" size="36" color="var(--text-muted)"></uni-icons>
        <text class="empty-title">暂无可用入口</text>
        <text class="empty-desc">当前账号还没有分配 APP 可用的菜单权限</text>
      </view>

      <view v-for="group in visibleGroups" :key="group.key" class="module-section">
        <view class="section-head">
          <view class="section-mark" :style="{ background: group.color }"></view>
          <text class="section-title">{{ group.title }}</text>
          <text class="section-count">{{ group.items.length }}</text>
        </view>
        <view class="entry-grid">
          <view
            v-for="item in group.items"
            :key="item.key"
            class="entry-card"
            @click="openEntry(item)"
          >
            <view class="entry-icon" :style="{ background: item.bg }">
              <uni-icons :type="item.icon" size="24" :color="item.color"></uni-icons>
            </view>
            <view class="entry-main">
              <text class="entry-title">{{ item.title }}</text>
              <text class="entry-desc">{{ item.desc }}</text>
            </view>
            <uni-icons type="right" size="16" color="var(--text-muted)"></uni-icons>
          </view>
        </view>
      </view>
    </scroll-view>

    <CustomTabBar :current="1" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { useThemeStore } from '@/store/modules/theme'
import { useUserStore } from '@/store/modules/user'
import { canViewEmployeeArchive } from '@/utils/permission'
import CustomTabBar from '@/components/CustomTabBar.vue'

const themeStore = useThemeStore()
const userStore = useUserStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const allPermission = '*:*:*'
const MARKETING_DEPT_ID = 102

onShow(() => {
  uni.hideTabBar({ animation: false })
})

const permissionSet = computed(() => new Set(userStore.permissions || []))
const roleSet = computed(() => new Set(userStore.roles || []))
const roleText = computed(() => (userStore.roles || []).join('、') || '未分配')
const hasAllPermission = computed(() => permissionSet.value.has(allPermission))

const moduleGroups = [
  {
    key: 'sales',
    title: '招商管理',
    color: 'linear-gradient(135deg, #14B8A6, #0F766E)',
    entries: [
      {
        key: 'customer-list',
        title: '客户管理',
        desc: '客户、公海与跟进',
        icon: 'person-filled',
        color: '#0F766E',
        bg: 'rgba(20, 184, 166, 0.14)',
        path: '/pages/customer/list',
        perms: ['system:customer:list']
      },
      {
        key: 'customer-add',
        title: '新增客户',
        desc: '录入客户资料',
        icon: 'personadd-filled',
        color: '#2563EB',
        bg: 'rgba(37, 99, 235, 0.12)',
        path: '/pages/customer/customer-add',
        perms: ['system:customer:add']
      },
      {
        key: 'customer-import',
        title: '批量导入',
        desc: '客情台账导入',
        icon: 'upload-filled',
        color: '#7C3AED',
        bg: 'rgba(124, 58, 237, 0.12)',
        path: '/pages/customer/import',
        perms: ['system:customer:import']
      },
      {
        key: 'customer-pool',
        title: '公海池',
        desc: '可认领客户',
        icon: 'shop-filled',
        color: '#0891B2',
        bg: 'rgba(8, 145, 178, 0.12)',
        path: '/pages/customer/list?tab=pool',
        perms: ['system:customer:list']
      },
      {
        key: 'sales-control',
        title: '销控看板',
        desc: '房源状态与面积',
        icon: 'map-filled',
        color: '#D97706',
        bg: 'rgba(217, 119, 6, 0.12)',
        path: '/pages/salesControl/index',
        perms: ['system:building:list']
      },
      {
        key: 'sales-daily',
        title: '招商日报',
        desc: '填报与查看日报',
        icon: 'calendar-filled',
        color: '#DB2777',
        bg: 'rgba(219, 39, 119, 0.12)',
        path: '/pages/salesDaily/index',
        visible: () => roleSet.value.has('admin') || roleSet.value.has('general_manager') || Number(userStore.deptId) === MARKETING_DEPT_ID
      }
    ]
  },
  {
    key: 'attendance',
    title: '考勤审批',
    color: 'linear-gradient(135deg, #6366F1, #8B5CF6)',
    entries: [
      {
        key: 'clock',
        title: '考勤打卡',
        desc: '上下班定位打卡',
        icon: 'location-filled',
        color: '#4F46E5',
        bg: 'rgba(99, 102, 241, 0.12)',
        path: '/pages/admin/index',
        visible: () => true
      },
      {
        key: 'record',
        title: '考勤记录',
        desc: '查看个人记录',
        icon: 'list',
        color: '#0EA5E9',
        bg: 'rgba(14, 165, 233, 0.12)',
        path: '/pages/attendance/records',
        perms: ['system:record:list', 'system:attendance:list']
      },
      {
        key: 'gps-management',
        title: 'GPS定位',
        desc: '实时位置与轨迹回放',
        icon: 'map-filled',
        color: '#2563EB',
        bg: 'rgba(37, 99, 235, 0.12)',
        path: '/pages/gps/index',
        visible: () => hasGpsPagePermission()
      },
      {
        key: 'leave-list',
        title: '请假记录',
        desc: '请假申请与审批',
        icon: 'calendar',
        color: '#16A34A',
        bg: 'rgba(22, 163, 74, 0.12)',
        path: '/pages/attendance/leave-list',
        perms: ['system:leave:list', 'system:leave:approve']
      },
      {
        key: 'leave-add',
        title: '请假申请',
        desc: '提交新的请假',
        icon: 'compose',
        color: '#15803D',
        bg: 'rgba(22, 163, 74, 0.1)',
        path: '/pages/attendance/leave',
        perms: ['system:leave:add']
      },
      {
        key: 'makeup-list',
        title: '补卡记录',
        desc: '查看补卡进度',
        icon: 'wallet-filled',
        color: '#EA580C',
        bg: 'rgba(234, 88, 12, 0.12)',
        path: '/pages/attendance/makeup-list',
        perms: ['system:makeup:list', 'system:makeup:approve']
      },
      {
        key: 'dayoff-list',
        title: '调休记录',
        desc: '调休额度与记录',
        icon: 'flag-filled',
        color: '#7C3AED',
        bg: 'rgba(124, 58, 237, 0.12)',
        path: '/pages/attendance/dayoff-list',
        perms: ['system:dayoff:list']
      }
    ]
  },
  {
    key: 'finance',
    title: '财务薪资',
    color: 'linear-gradient(135deg, #F59E0B, #EF4444)',
    entries: [
      {
        key: 'salary',
        title: '薪资查询',
        desc: '查看个人工资',
        icon: 'wallet',
        color: '#D97706',
        bg: 'rgba(245, 158, 11, 0.14)',
        path: '/pages/salary/index',
        perms: ['salary:calculation:list', 'salary:report:list']
      },
      {
        key: 'finance',
        title: '财务管理',
        desc: '财务工作入口',
        icon: 'bars',
        color: '#DC2626',
        bg: 'rgba(220, 38, 38, 0.1)',
        path: '/pages/finance/index',
        perms: ['salary:calculation:list', 'salary:report:list']
      }
    ]
  },
  {
    key: 'hr',
    title: '人事管理',
    color: 'linear-gradient(135deg, #64748B, #334155)',
    entries: [
      {
        key: 'employee',
        title: '员工档案',
        desc: '员工与合同档案',
        icon: 'staff-filled',
        color: '#475569',
        bg: 'rgba(71, 85, 105, 0.12)',
        path: '/pages/employee/index',
        visible: () => canViewEmployeeArchive()
      }
    ]
  }
]

const visibleGroups = computed(() => {
  return moduleGroups
    .map(group => ({
      ...group,
      items: group.entries.filter(canShowEntry)
    }))
    .filter(group => group.items.length > 0)
})

const visibleEntryCount = computed(() => visibleGroups.value.reduce((sum, group) => sum + group.items.length, 0))

function canShowEntry(entry) {
  if (hasAllPermission.value) return true
  if (typeof entry.visible === 'function' && entry.visible()) return true
  const perms = entry.perms || []
  if (!perms.length) return false
  return perms.some(item => permissionSet.value.has(item))
}

function hasGpsPagePermission() {
  return true
}

function openEntry(item) {
  if (item.disabledTip) {
    uni.showToast({ title: item.disabledTip, icon: 'none' })
    return
  }
  if (!item.path) return
  uni.navigateTo({ url: item.path })
}

function refreshWorkbench() {
  userStore.getInfo().then(() => {
    uni.showToast({ title: '已刷新权限', icon: 'success' })
  }).catch(() => {
    uni.showToast({ title: '刷新失败', icon: 'none' })
  })
}

onPullDownRefresh(async () => {
  try {
    await userStore.getInfo()
  } finally {
    uni.stopPullDownRefresh()
  }
})
</script>

<style lang="scss" scoped>
.workbench-page {
  min-height: 100vh;
  background: var(--bg-base);
  position: relative;
  overflow: hidden;
}

.page-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-bottom: 1px solid rgba(226, 232, 240, 0.72);
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 40rpx 24rpx;
}

.header-title {
  display: block;
  font-size: 42rpx;
  line-height: 1.2;
  font-weight: 900;
  color: var(--text-title);
}

.header-desc {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-muted);
  font-weight: 600;
}

.header-action {
  width: 72rpx;
  height: 72rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(20, 184, 166, 0.1);
  border: 1px solid rgba(20, 184, 166, 0.18);
}

.content-scroll {
  position: relative;
  z-index: 1;
  height: calc(100vh - 170rpx);
  box-sizing: border-box;
  padding: 28rpx 28rpx 180rpx;
}

.summary-card {
  display: flex;
  align-items: stretch;
  padding: 28rpx;
  margin-bottom: 28rpx;
  border-radius: 32rpx;
  background: rgba(255, 255, 255, 0.76);
  border: 1px solid rgba(255, 255, 255, 0.82);
  box-shadow: var(--shadow-sm);
}

.summary-item {
  flex: 1;
  min-width: 0;
}

.summary-value {
  display: block;
  font-size: 34rpx;
  line-height: 1.2;
  font-weight: 900;
  color: var(--text-title);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.summary-label {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-muted);
  font-weight: 600;
}

.summary-divider {
  width: 1px;
  margin: 0 22rpx;
  background: rgba(148, 163, 184, 0.24);
}

.module-section {
  margin-bottom: 30rpx;
}

.section-head {
  display: flex;
  align-items: center;
  padding: 0 8rpx 18rpx;
}

.section-mark {
  width: 12rpx;
  height: 32rpx;
  border-radius: 999rpx;
  margin-right: 14rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 900;
  color: var(--text-title);
}

.section-count {
  margin-left: 12rpx;
  padding: 2rpx 12rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  font-weight: 800;
  color: var(--text-muted);
  background: rgba(148, 163, 184, 0.12);
}

.entry-grid {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.entry-card {
  display: flex;
  align-items: center;
  padding: 26rpx 24rpx;
  border-radius: 28rpx;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.82);
  box-shadow: 0 10rpx 26rpx rgba(15, 23, 42, 0.05);
}

.entry-card:active {
  transform: scale(0.98);
}

.entry-icon {
  width: 82rpx;
  height: 82rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.entry-main {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}

.entry-title {
  display: block;
  font-size: 29rpx;
  font-weight: 900;
  color: var(--text-title);
}

.entry-desc {
  display: block;
  margin-top: 7rpx;
  font-size: 23rpx;
  line-height: 1.35;
  color: var(--text-muted);
  font-weight: 600;
}

.empty-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 80rpx 40rpx;
  border-radius: 32rpx;
  background: rgba(255, 255, 255, 0.76);
  border: 1px solid rgba(255, 255, 255, 0.82);
}

.empty-title {
  margin-top: 18rpx;
  font-size: 30rpx;
  font-weight: 900;
  color: var(--text-title);
}

.empty-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: var(--text-muted);
}

.dark-mode {
  .page-header {
    background: rgba(11, 15, 26, 0.82);
    border-bottom-color: rgba(30, 41, 59, 0.5);
  }

  .summary-card,
  .entry-card,
  .empty-card {
    background: rgba(30, 41, 59, 0.7);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 12rpx 30rpx rgba(0, 0, 0, 0.26);
  }

  .summary-divider {
    background: rgba(255, 255, 255, 0.1);
  }
}
</style>
