<template>
  <view v-if="!isIOSPlatform" class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="bind-card">
      <view class="bind-head">
        <view class="wechat-mark">
          <text>微</text>
        </view>
        <view class="bind-copy">
          <text class="bind-title">微信绑定</text>
          <text class="bind-sub">同一个微信账号绑定到当前系统账号，App 端使用移动应用授权。</text>
        </view>
      </view>

      <view class="status-panel">
        <view class="status-dot" :class="{ active: bindInfo.bound }"></view>
        <view class="status-main">
          <text class="status-title">{{ bindInfo.bound ? '已绑定微信' : '未绑定微信' }}</text>
          <text class="status-desc">{{ bindInfo.bound ? '可使用微信登录当前系统账号' : '绑定后即可使用微信快捷登录' }}</text>
          <text v-if="bindInfo.nickname" class="status-meta">微信昵称：{{ bindInfo.nickname }}</text>
          <text v-if="bindInfo.bindTime" class="status-meta">绑定时间：{{ bindInfo.bindTime }}</text>
        </view>
      </view>

      <button v-if="!bindInfo.bound" class="primary-btn" :disabled="binding" @click="handleBind">
        {{ binding ? '绑定中...' : '立即绑定微信' }}
      </button>
      <button v-else class="ghost-btn" :disabled="unbinding" @click="handleUnbind">
        {{ unbinding ? '解绑中...' : '解除绑定' }}
      </button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { getWechatBindStatus, bindWechatCurrentApp, unbindWechat } from '@/api/login'
import { getCurrentInstance, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import { getWechatLoginProvider } from '@/platform-native/wechat'
import { getHarmonyFeatureDisabledMessage, isHarmonyFeatureEnabled } from '@/utils/platform/HarmonyFeatureFlags'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const binding = ref(false)
const unbinding = ref(false)
const isIOSPlatform = ref(false)
const bindInfo = ref({
  bound: false,
  nickname: '',
  bindTime: ''
})

function isIOSSystemInfo(sysInfo = {}) {
  return [
    sysInfo.platform,
    sysInfo.osName,
    sysInfo.system,
    sysInfo.model,
    sysInfo.deviceModel
  ].some(value => /ios|iphone|ipad|ipod/i.test(String(value || '')))
}

try {
  isIOSPlatform.value = isIOSSystemInfo(uni.getSystemInfoSync())
} catch (e) {
  isIOSPlatform.value = false
}

async function loadStatus() {
  loading.value = true
  try {
    const res = await getWechatBindStatus()
    const data = res.data || {}
    bindInfo.value = {
      bound: !!data.bindStatus && data.bindStatus !== '0',
      nickname: data.nickname || '',
      bindTime: data.bindTime || ''
    }
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '获取微信绑定状态失败')
  } finally {
    loading.value = false
  }
}

async function handleBind() {
  if (binding.value) return
  if (!isHarmonyFeatureEnabled('wechatBind')) {
    uni.showToast({ title: getHarmonyFeatureDisabledMessage('wechatBind'), icon: 'none' })
    return
  }
  const provider = getWechatLoginProvider()
  if (!provider) {
    uni.showToast({ title: '当前平台暂不支持微信绑定', icon: 'none' })
    return
  }
  binding.value = true
  try {
    const code = await provider.requestWechatCode('wechatBind')
    await bindWechatCurrentApp(code)
    proxy.$modal.msgSuccess('绑定成功')
    await loadStatus()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '微信绑定失败')
  } finally {
    binding.value = false
  }
}

async function handleUnbind() {
  try {
    await proxy.$modal.confirm('确定要解除微信绑定吗？')
  } catch (e) {
    return
  }
  unbinding.value = true
  try {
    await unbindWechat()
    proxy.$modal.msgSuccess('解绑成功')
    await loadStatus()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '解绑失败')
  } finally {
    unbinding.value = false
  }
}

onShow(() => {
  if (isIOSPlatform.value) {
    return
  }
  loadStatus()
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding: 32rpx;
  position: relative;
  overflow: hidden;
}

.ambient-blob {
  position: absolute;
  top: -10vh;
  right: -20vw;
  width: 70vw;
  height: 70vw;
  border-radius: 50%;
  background: rgba(191, 162, 219, 0.4);
  filter: blur(80px);
  z-index: 0;
  pointer-events: none;
}

.bind-card {
  position: relative;
  z-index: 1;
  margin-top: 24rpx;
  padding: 40rpx 32rpx;
  border-radius: 36rpx;
  background: rgba(255,255,255,0.72);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border: 1px solid rgba(255,255,255,0.82);
  box-shadow: var(--shadow-sm);
}

.bind-head {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding-bottom: 32rpx;
  border-bottom: 1px solid rgba(191,162,219,0.2);
}

.wechat-mark {
  width: 96rpx;
  height: 96rpx;
  border-radius: 30rpx;
  background: linear-gradient(135deg, #19be6b, #10b981);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  text {
    color: #fff;
    font-size: 38rpx;
    font-weight: 800;
  }
}

.bind-copy {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.bind-title {
  color: var(--text-title);
  font-size: 36rpx;
  font-weight: 800;
}

.bind-sub {
  margin-top: 10rpx;
  color: var(--text-secondary);
  font-size: 24rpx;
  line-height: 1.6;
}

.status-panel {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
  margin-top: 32rpx;
  padding: 28rpx;
  border-radius: 28rpx;
  background: rgba(255,255,255,0.58);
  border: 1px solid rgba(191,162,219,0.18);
}

.status-dot {
  width: 24rpx;
  height: 24rpx;
  margin-top: 8rpx;
  border-radius: 50%;
  background: #cbd5e1;
  flex-shrink: 0;
}

.status-dot.active {
  background: #19be6b;
  box-shadow: 0 0 0 8rpx rgba(25,190,107,0.12);
}

.status-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.status-title {
  color: var(--text-title);
  font-size: 30rpx;
  font-weight: 800;
}

.status-desc,
.status-meta {
  margin-top: 10rpx;
  color: var(--text-secondary);
  font-size: 24rpx;
  line-height: 1.5;
}

.primary-btn,
.ghost-btn {
  width: 100%;
  height: 112rpx;
  line-height: 112rpx;
  margin-top: 44rpx;
  border-radius: 36rpx;
  font-size: 32rpx;
  font-weight: 800;
}

.primary-btn {
  color: #fff;
  background: linear-gradient(135deg, #19be6b, #10b981);
  box-shadow: 0 12rpx 32rpx rgba(16,185,129,0.28);
}

.ghost-btn {
  color: var(--error);
  background: rgba(255,255,255,0.78);
  border: 1px solid rgba(239,68,68,0.18);
}

.dark-mode {
  .bind-card {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
  }

  .status-panel {
    background: rgba(15,23,42,0.6);
  }
}
</style>
