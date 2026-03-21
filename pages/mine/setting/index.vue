<template>
  <view class="setting-container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="menu-section">
      <view class="menu-group">
        <view class="menu-item" @click="handleToPwd">
          <view class="menu-icon" style="background: #e3f2fd;">
            <uni-icons type="locked-filled" size="18" color="#3B82F6"></uni-icons>
          </view>
          <text class="menu-text">修改密码</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @click="handleToUpgrade">
          <view class="menu-icon" style="background: #e8f5e9;">
            <uni-icons type="loop" size="18" color="#10B981"></uni-icons>
          </view>
          <text class="menu-text">检查更新</text>
          <text class="menu-arrow">›</text>
        </view>
        <view class="menu-item" @click="handleCleanTmp">
          <view class="menu-icon" style="background: #fff3e0;">
            <uni-icons type="trash-filled" size="18" color="#F59E0B"></uni-icons>
          </view>
          <text class="menu-text">清理缓存</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>
    </view>

    <view class="logout-section">
      <button class="logout-btn" @click="handleLogout">退出登录</button>
    </view>
  </view>
</template>

<script setup>
  import { useUserStore } from '@/store'
  import { ref, computed , getCurrentInstance } from "vue"

  const { proxy } = getCurrentInstance()
  const windowHeight = computed(() => uni.getSystemInfoSync().windowHeight - 50)

  function handleToPwd() {
    proxy.$tab.navigateTo('/pages/mine/pwd/index')
  }

  function handleToUpgrade() {
    proxy.$modal.showToast('模块建设中~')
  }

  function handleCleanTmp() {
    proxy.$modal.showToast('模块建设中~')
  }

  function handleLogout() {
    proxy.$modal.confirm('确定注销并退出系统吗？').then(() => {
      useUserStore().logOut().then(() => {}).finally(()=>{
        proxy.$tab.reLaunch('/pages/index')
      })
    })
  }
</script>

<style lang="scss" scoped>
.setting-container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding-top: 32rpx;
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

.menu-section {
  padding: 0 40rpx;
  position: relative; z-index: 1;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.menu-group {
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  margin-bottom: 32rpx;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 32rpx 28rpx;
  border-bottom: 1px dashed rgba(191,162,219,0.3);

  &:last-child {
    border-bottom: none;
  }

  &:active {
    background: rgba(255,255,255,0.9);
  }

  .menu-icon {
    width: 64rpx; height: 64rpx;
    border-radius: 16rpx; display: flex; align-items: center; justify-content: center;
    flex-shrink: 0; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.03);
  }

  .menu-text {
    flex: 1; margin-left: 20rpx; font-size: 30rpx; color: var(--text-title); font-weight: 700;
  }

  .menu-arrow {
    font-size: 36rpx; color: var(--text-secondary); font-weight: 300;
  }
}

.logout-section {
  padding: 40rpx; position: relative; z-index: 1;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both; animation-delay: 0.1s;

  .logout-btn {
    background: rgba(255,255,255,0.8); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
    color: var(--error); border: 1px solid rgba(255,255,255,0.8);
    border-radius: 36rpx; height: 112rpx; line-height: 112rpx;
    font-size: 30rpx; font-weight: 800;
    box-shadow: var(--shadow-sm);
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
    
    &:active { transform: scale(0.95); box-shadow: 0 4rpx 12rpx rgba(239, 68, 68, 0.1); }
    &::after { border: none; }
  }
}

.dark-mode {
  .menu-group, .logout-btn { background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); }
  .menu-item .menu-icon { background: rgba(15,23,42,0.6) !important; }
}
</style>
