<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="profile-header">
      <view class="avatar-wrap">
        <image v-if="userStore.avatar" :src="userStore.avatar" mode="aspectFill" class="avatar-img" />
        <view v-else class="avatar-circle">
          <text>{{ displayNameChar }}</text>
        </view>
      </view>
      <text class="user-name">{{ displayName }}</text>
      <text class="user-role">{{ roleGroup }} · {{ postGroup }}</text>
    </view>

    <view class="info-card">
      <view class="info-row">
        <view class="row-left">
          <uni-icons type="person-filled" size="20" color="#8B5CF6" class="row-icon"></uni-icons>
          <text class="row-label">姓名</text>
        </view>
        <text class="row-value">{{ displayName }}</text>
      </view>
      
      <view class="info-row">
        <view class="row-left">
          <uni-icons type="phone-filled" size="20" color="#3B82F6" class="row-icon"></uni-icons>
          <text class="row-label">手机号码</text>
        </view>
        <text class="row-value">{{ user.phonenumber || '暂无' }}</text>
      </view>

      <view class="info-row">
        <view class="row-left">
          <uni-icons type="email-filled" size="20" color="#10B981" class="row-icon"></uni-icons>
          <text class="row-label">邮箱</text>
        </view>
        <text class="row-value">{{ user.email || '暂无' }}</text>
      </view>
    </view>

    <view class="info-card">
      <view class="info-row">
        <view class="row-left">
          <uni-icons type="auth-filled" size="20" color="#F59E0B" class="row-icon"></uni-icons>
          <text class="row-label">岗位</text>
        </view>
        <text class="row-value">{{ postGroup || '暂无' }}</text>
      </view>
      
      <view class="info-row">
        <view class="row-left">
          <uni-icons type="staff-filled" size="20" color="#F43F5E" class="row-icon"></uni-icons>
          <text class="row-label">角色</text>
        </view>
        <text class="row-value">{{ roleGroup || '暂无' }}</text>
      </view>

      <view class="info-row">
        <view class="row-left">
          <uni-icons type="calendar-filled" size="20" color="#6366F1" class="row-icon"></uni-icons>
          <text class="row-label">创建日期</text>
        </view>
        <text class="row-value">{{ user.createTime || '暂无' }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
  import { getUserProfile } from "@/api/system/user"
  import { ref, computed } from "vue"
  import { useUserStore } from '@/store'

  const user = ref({})
  const roleGroup = ref("")
  const postGroup = ref("")
  const userStore = useUserStore()

  /** 仅展示库表 real_name，与需求一致；未设置时显示暂无 */
  const displayName = computed(() => {
    const u = user.value || {}
    const r = u.realName != null ? String(u.realName).trim() : ''
    return r || '暂无'
  })

  const displayNameChar = computed(() => {
    const s = displayName.value
    if (!s || s === '暂无') return '用'
    return s.substring(0, 1)
  })

  function getUser() {
    getUserProfile().then(response => {
      user.value = response.data
      roleGroup.value = response.roleGroup
      postGroup.value = response.postGroup
    })
  }

  getUser()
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

.profile-header {
  position: relative; z-index: 1;
  display: flex; flex-direction: column; align-items: center;
  margin-bottom: 60rpx; margin-top: 40rpx;
  
  .avatar-wrap {
    width: 176rpx; height: 176rpx; margin-bottom: 24rpx;
    border-radius: 50%;
    background: rgba(255,255,255,0.8);
    backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
    box-shadow: 0 8rpx 32rpx rgba(191,162,219,0.2), inset 0 2rpx 8rpx rgba(255,255,255,0.8);
    display: flex; justify-content: center; align-items: center;
    border: 4rpx solid rgba(255,255,255,0.6);

    .avatar-img, .avatar-circle {
      width: 152rpx; height: 152rpx; border-radius: 50%;
    }
    .avatar-circle {
      background: var(--bg-inset, #F1F5F9);
      display: flex; justify-content: center; align-items: center;
      text { font-size: 60rpx; color: var(--brand, #141414); font-weight: 700; }
    }
  }

  .user-name { font-size: 40rpx; font-weight: 800; color: var(--text-title); margin-bottom: 12rpx; letter-spacing: 2rpx; }
  .user-role { font-size: 26rpx; font-weight: 600; color: var(--text-secondary); }
}

.info-card {
  position: relative; z-index: 1;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 10rpx 40rpx; margin-bottom: 32rpx;
  box-shadow: var(--shadow-sm); border: 1px solid rgba(255,255,255,0.8);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  .info-row {
    display: flex; justify-content: space-between; align-items: center;
    padding: 32rpx 0;
    border-bottom: 1px dashed rgba(191,162,219,0.3);

    &:last-child { border-bottom: none; }

    .row-left {
      display: flex; align-items: center; gap: 16rpx;
      .row-icon { display: flex; align-items: center; justify-content: center; padding: 12rpx; background: rgba(255,255,255,0.8); border-radius: 16rpx; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.03); }
      .row-label { font-size: 28rpx; color: var(--text-title); font-weight: 700; }
    }
    
    .row-value { font-size: 28rpx; color: var(--text-secondary); font-weight: 600; }
  }
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.dark-mode {
  .info-card { background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); }
  .row-left .row-icon { background: rgba(15,23,42,0.6); }
}
</style>
