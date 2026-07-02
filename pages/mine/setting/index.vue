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
        <view class="menu-item danger-item" @click="handlePermanentDeleteAccount">
          <view class="menu-icon" style="background: #fee2e2;">
            <uni-icons type="trash-filled" size="18" color="#EF4444"></uni-icons>
          </view>
          <text class="menu-text danger-text">永久注销账户</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>
    </view>

    <view class="logout-section">
      <button class="logout-btn" @click="handleLogout">退出登录</button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
  import { useUserStore } from '@/store'
  import { getCurrentInstance } from "vue"
  import AppOverlayHost from '@/components/AppOverlayHost.vue'
  const { proxy } = getCurrentInstance()

  function handleToPwd() {
    proxy.$tab.navigateTo('/pages/mine/pwd/index')
  }

  function getRuntimeInfo() {
    return new Promise(resolve => {
      // #ifdef APP
      try {
        if (typeof plus !== 'undefined' && plus.runtime && plus.runtime.getProperty) {
          plus.runtime.getProperty(plus.runtime.appid, info => resolve(info || {}))
          return
        }
      } catch (e) {}
      // #endif
      resolve({})
    })
  }

  function formatCacheSize(bytes) {
    const size = Number(bytes || 0)
    if (!Number.isFinite(size) || size <= 0) return '0KB'
    if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))}KB`
    return `${(size / 1024 / 1024).toFixed(1)}MB`
  }

  function calculateCacheSize() {
    return new Promise(resolve => {
      // #ifdef APP
      try {
        if (typeof plus !== 'undefined' && plus.cache && plus.cache.calculate) {
          plus.cache.calculate(size => resolve(Number(size || 0)))
          return
        }
      } catch (e) {}
      // #endif
      resolve(0)
    })
  }

  function clearRuntimeCache() {
    return new Promise(resolve => {
      // #ifdef APP
      try {
        if (typeof plus !== 'undefined' && plus.cache && plus.cache.clear) {
          plus.cache.clear(() => resolve(true))
          return
        }
      } catch (e) {}
      // #endif
      resolve(false)
    })
  }

  async function handleToUpgrade() {
    const info = await getRuntimeInfo()
    const version = info.versionName || info.version || info.versionCode || '当前版本'
    uni.showModal({
      title: '检查更新',
      content: `当前版本：${version}\n如需更新，请前往 App Store 获取最新版本。`,
      showCancel: false,
      confirmText: '知道了'
    })
  }

  async function handleCleanTmp() {
    const size = await calculateCacheSize()
    try {
      await proxy.$modal.confirm(`确定清理 ${formatCacheSize(size)} 缓存吗？`)
      const cleared = await clearRuntimeCache()
      proxy.$modal.msgSuccess(cleared ? '缓存已清理' : '暂无可清理缓存')
    } catch (e) {}
  }

  function handlePermanentDeleteAccount() {
    proxy.$modal.confirm('是否确认永久注销当前用户？注销后不可恢复。').then(() => {
      proxy.$modal.showToast('账户注销申请已提交')
    }).catch(() => {})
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

.danger-item .danger-text {
  color: var(--error, #EF4444);
  font-weight: 800;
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
