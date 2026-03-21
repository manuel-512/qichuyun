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
const { proxy } = getCurrentInstance()
const modules = ref([
  { id: 1, name: '客户列表', desc: '查看和管理所有客户', emoji: '👥', gradient: 'linear-gradient(135deg, var(--brand), var(--brand-light))', path: '/pages/customer/list' },
  { id: 2, name: '公海池', desc: '发现并认领公海客户资源', emoji: '🌊', gradient: 'linear-gradient(135deg, var(--cyan), #A5F3FC)', path: '/pages/customer/pool' },
  { id: 3, name: '添加跟进', desc: '快速添加沟通纪要', emoji: '✍️', gradient: 'linear-gradient(135deg, var(--warning), #FCD34D)', path: '/pages/customer/follow-add' }
])
function navigateTo(path) { proxy.$tab.navigateTo(path) }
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
