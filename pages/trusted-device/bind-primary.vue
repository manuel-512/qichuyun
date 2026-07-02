<template>
  <view class="bind-page">
    <view class="hero">
      <view class="badge">主设备</view>
      <text class="title">绑定主考勤手机</text>
      <text class="subtitle">当前账号还没有主考勤设备，请确认将这台手机作为以后登录和打卡的主设备。</text>
    </view>

    <view class="panel">
      <view class="row">
        <text class="label">员工</text>
        <text class="value">{{ userStore.name || '-' }}</text>
      </view>
      <view class="row">
        <text class="label">部门</text>
        <text class="value">{{ userStore.deptName || '-' }}</text>
      </view>
      <view class="row">
        <text class="label">设备</text>
        <text class="value">{{ deviceLabel }}</text>
      </view>
    </view>

    <button class="confirm-btn" :loading="binding" :disabled="binding || loading" @click="confirmBind">
      确认绑定当前手机
    </button>
    <button class="logout-btn" :disabled="binding" @click="logout">退出登录</button>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()
const loading = ref(false)
const binding = ref(false)
const systemInfo = ref({})

const deviceLabel = computed(() => {
  const info = systemInfo.value || {}
  return [info.brand, info.model || info.deviceModel].filter(Boolean).join(' ') || '当前手机'
})

function refreshSystemInfo() {
  try {
    systemInfo.value = uni.getSystemInfoSync() || {}
  } catch (e) {
    systemInfo.value = {}
  }
}

async function loadUserInfo() {
  loading.value = true
  try {
    await userStore.getInfo()
  } catch (error) {
    uni.showToast({ title: error?.message || '获取账号信息失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function confirmBind() {
  if (binding.value || loading.value) return
  binding.value = true
  try {
    await userStore.bindPrimaryTrustedDevice()
    uni.showToast({ title: '绑定成功', icon: 'success' })
    uni.$emit('userLoginSuccess')
    uni.reLaunch({ url: '/pages/index' })
  } catch (error) {
    const message = error?.msg || error?.message || error || '绑定失败，请联系管理员'
    uni.showToast({ title: String(message).slice(0, 24), icon: 'none' })
  } finally {
    binding.value = false
  }
}

async function logout() {
  await userStore.logOut()
  uni.reLaunch({ url: '/pages/login' })
}

onLoad(() => {
  refreshSystemInfo()
  loadUserInfo()
})
</script>

<style lang="scss" scoped>
.bind-page {
  min-height: 100vh;
  padding: 96rpx 40rpx 48rpx;
  box-sizing: border-box;
  background: #f6f7fb;
  color: #172033;
}

.hero {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
  margin-bottom: 48rpx;
}

.badge {
  align-self: flex-start;
  padding: 10rpx 18rpx;
  border-radius: 999rpx;
  background: #efe7ff;
  color: #7d35f8;
  font-size: 24rpx;
  font-weight: 700;
}

.title {
  font-size: 48rpx;
  font-weight: 800;
  line-height: 1.2;
}

.subtitle {
  color: #657084;
  font-size: 28rpx;
  line-height: 1.7;
}

.panel {
  padding: 8rpx 32rpx;
  margin-bottom: 56rpx;
  border: 1rpx solid #e5e8f0;
  border-radius: 24rpx;
  background: #fff;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 104rpx;
  border-bottom: 1rpx solid #edf0f6;
  gap: 28rpx;
}

.row:last-child {
  border-bottom: 0;
}

.label {
  color: #7a8497;
  font-size: 28rpx;
}

.value {
  flex: 1;
  color: #172033;
  font-size: 30rpx;
  font-weight: 700;
  text-align: right;
  word-break: break-all;
}

.confirm-btn,
.logout-btn {
  height: 96rpx;
  line-height: 96rpx;
  border-radius: 20rpx;
  font-size: 30rpx;
  font-weight: 800;
}

.confirm-btn {
  color: #fff;
  background: #7d35f8;
}

.logout-btn {
  margin-top: 24rpx;
  color: #657084;
  background: #fff;
  border: 1rpx solid #e5e8f0;
}
</style>
