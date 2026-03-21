<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="header">
      <text class="header-title">财务管理</text>
      <text class="header-desc">薪资与财务服务</text>
    </view>
    <view class="module-list">
      <view v-for="(item, index) in modules" :key="item.id" class="module-item" :style="{ animationDelay: index * 0.08 + 's' }" @click="navigateTo(item.path)">
        <view class="module-icon" :style="{ background: item.gradient }"><text>{{ item.emoji }}</text></view>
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
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { ref, getCurrentInstance } from 'vue'
const { proxy } = getCurrentInstance()
const modules = ref([
  { id: 1, name: '薪资查询', desc: '查看每月工资明细', emoji: '💰', gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', path: '/pages/salary/index' }
])
function navigateTo(path) { proxy.$tab.navigateTo(path) }

onPullDownRefresh(() => { uni.stopPullDownRefresh() })
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base); }
.header { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); padding: 60rpx 40rpx 50rpx; border-radius: 0 0 40rpx 40rpx;
  .header-title { font-size: 44rpx; font-weight: 700; color: var(--text-inverse); display: block; }
  .header-desc { font-size: 26rpx; color: rgba(255,255,255,0.8); margin-top: 8rpx; display: block; }
}
.module-list { padding: 30rpx; }
.module-item { display: flex; align-items: center; background: var(--bg-card); border-radius: 24rpx; padding: 30rpx; margin-bottom: 20rpx; box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.05); animation: slideInUp 0.4s ease-out both; transition: transform 0.2s;
  &:active { transform: scale(0.97); }
  .module-icon { width: 96rpx; height: 96rpx; border-radius: 24rpx; display: flex; align-items: center; justify-content: center; flex-shrink: 0; text { font-size: 44rpx; } }
  .module-info { flex: 1; margin-left: 24rpx;
    .module-name { font-size: 30rpx; font-weight: 600; color: var(--text-title); display: block; }
    .module-desc { font-size: 24rpx; color: var(--text-muted); margin-top: 6rpx; display: block; }
  }
  .module-arrow text { font-size: 40rpx; color: var(--text-disabled); }
}
@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }
</style>
