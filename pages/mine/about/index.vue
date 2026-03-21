<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="header-section text-center">
      <view class="logo-wrap">
        <image style="width: 150rpx;height: 150rpx;" src="/static/logo200.png" mode="aspectFit"></image>
      </view>
      <text class="app-title">起初云移动端</text>
    </view>

    <view class="content-section">
      <view class="menu-group">
        <view class="menu-item">
          <text class="menu-label">版本信息</text>
          <text class="menu-value">v{{version}}</text>
        </view>
        <view class="menu-item">
          <text class="menu-label">官方邮箱</text>
          <text class="menu-value">qichuyun@company.com</text>
        </view>
        <view class="menu-item">
          <text class="menu-label">服务热线</text>
          <text class="menu-value">400-999-9999</text>
        </view>
        <view class="menu-item">
          <text class="menu-label">公司网站</text>
          <view class="menu-value">
            <uni-link :href="url" :text="url" color="#3B82F6"></uni-link>
          </view>
        </view>
      </view>
    </view>

    <view class="copyright">
      <view>Copyright &copy; 2026 qichuyun All Rights Reserved.</view>
    </view>
  </view>
</template>

<script setup>
  import { useConfigStore } from '@/store'

  const url = useConfigStore().config.appInfo.site_url
  const version = useConfigStore().config.appInfo.version
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding: 40rpx 32rpx;
  position: relative;
  overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.header-section {
  display: flex; flex-direction: column; align-items: center;
  padding: 60rpx 0; position: relative; z-index: 1;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  .logo-wrap {
    width: 200rpx; height: 200rpx; border-radius: 48rpx;
    background: rgba(255,255,255,0.8); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
    display: flex; justify-content: center; align-items: center;
    box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.2), inset 0 2rpx 8rpx rgba(255,255,255,0.8);
    border: 4rpx solid rgba(255,255,255,0.6); margin-bottom: 32rpx;
  }

  .app-title {
    font-size: 44rpx; font-weight: 800; color: var(--text-title); letter-spacing: 2rpx;
  }
}

.content-section {
  position: relative; z-index: 1;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both; animation-delay: 0.1s;
}

.menu-group {
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 10rpx 40rpx;
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9);
  border: 1px solid rgba(255,255,255,0.8);
}

.menu-item {
  display: flex; justify-content: space-between; align-items: center;
  padding: 32rpx 0; border-bottom: 1px dashed rgba(191,162,219,0.3);
  
  &:last-child { border-bottom: none; }

  .menu-label { font-size: 30rpx; color: var(--text-title); font-weight: 700; }
  .menu-value { font-size: 28rpx; color: var(--text-secondary); font-weight: 600; }
}

.copyright {
  position: relative; z-index: 1; margin-top: 80rpx; text-align: center;
  font-size: 24rpx; color: var(--text-muted); font-weight: 500;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both; animation-delay: 0.2s;
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.dark-mode {
  .logo-wrap, .menu-group { background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); }
}
</style>
