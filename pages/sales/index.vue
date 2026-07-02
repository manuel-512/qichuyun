<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <view class="header">
      <text class="header-title">招商管理</text>
      <text class="header-desc">建立与维系优质的客户关系</text>
    </view>
    <view class="module-list">
      <view v-for="(item, index) in modules" :key="item.id" class="module-item" :style="{ animationDelay: index * 0.08 + 's' }" @click="navigateTo(item.path)">
        <view class="module-icon" :style="{ background: item.gradient }">
          <text>{{ item.emoji }}</text>
        </view>
        <view class="module-info">
          <text class="module-name">{{ item.name }}</text>
          <text class="module-desc">{{ item.desc }}</text>
        </view>
        <view class="module-arrow"><text>›</text></view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'
import { useUserStore } from '@/store/modules/user'
import { hasGMRole } from '@/constants/roles'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const MARKETING_DEPT_ID = 102

const modules = ref([
  { id: 1, name: '客户管理', desc: '管理客户、公海与跟进记录', emoji: '客', gradient: 'linear-gradient(135deg, var(--brand), var(--brand-light))', path: '/pages/customer/list' },
  { id: 2, name: '招商日报', desc: '填报并查看每日招商情况', emoji: '报', gradient: 'linear-gradient(135deg, #2563EB, #38BDF8)', path: '/pages/salesDaily/index' },
  { id: 3, name: '销控看板', desc: '查看厂房、展厅和宿舍房号状态与面积', emoji: '控', gradient: 'linear-gradient(135deg, #0F766E, #14B8A6)', path: '/pages/salesControl/index' }
])

function navigateTo(path) {
  if (path === '/pages/customer/list') {
    proxy.$tab.navigateTo(path)
    return
  }
  if (path === '/pages/salesDaily/index') {
    const tab = hasGMRole(userStore.roles) || Number(userStore.deptId) !== MARKETING_DEPT_ID ? 'dashboard' : 'mine'
    proxy.$tab.navigateTo(`${path}?tab=${tab}`)
    return
  }
  proxy.$tab.navigateTo(path)
}
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base); position: relative; overflow: hidden; }

/* 光晕背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.35); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.header {
  padding: 80rpx 40rpx 40rpx; position: relative; z-index: 1;
  background: transparent;
  .header-title { font-size: 48rpx; font-weight: 800; color: var(--text-title); display: block; letter-spacing: -0.02em; }
  .header-desc { font-size: 26rpx; color: var(--text-secondary); margin-top: 12rpx; display: block; font-weight: 600; }
}

.module-list {
  padding: 32rpx; position: relative; z-index: 2;
  display: flex; flex-direction: column; gap: 24rpx;
}
.module-item {
  display: flex; align-items: center; padding: 32rpx 28rpx;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 32rpx; border: 1px solid rgba(255,255,255,0.7);
  box-shadow: var(--shadow-sm); transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  animation: slideInUp 0.5s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  
  &:active { transform: scale(0.95); box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.15); }
  
  .module-icon {
    width: 100rpx; height: 100rpx; border-radius: 28rpx;
    display: flex; align-items: center; justify-content: center; flex-shrink: 0;
    box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.2); border: 1px solid rgba(255,255,255,0.4);
    position: relative; overflow: hidden;
    &::before { content: ''; position: absolute; inset: 0; background: linear-gradient(135deg, rgba(255,255,255,0.3), transparent); }
    text { font-size: 46rpx; position: relative; z-index: 1; }
  }
  .module-info {
    flex: 1; margin-left: 30rpx;
    .module-name { font-size: 32rpx; font-weight: 800; color: var(--text-title); display: block; }
    .module-desc { font-size: 24rpx; color: var(--text-muted); margin-top: 8rpx; display: block; font-weight: 500; line-height: 1.4; }
  }
  .module-arrow {
    width: 60rpx; height: 60rpx; background: rgba(255,255,255,0.6); border-radius: 50%; display: flex; align-items: center; justify-content: center;
    border: 1px solid rgba(255,255,255,0.8);
    text { font-size: 32rpx; color: var(--text-disabled); margin-bottom: 2rpx; }
  }
}
@keyframes slideInUp { from { opacity: 0; transform: translateY(40rpx); } to { opacity: 1; transform: translateY(0); } }
</style>
