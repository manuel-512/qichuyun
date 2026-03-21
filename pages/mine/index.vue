<template>
  <view class="mine-container" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <view class="ambient-blob"></view>
    <!-- 顶部玻璃态背景区 -->
    <view class="header-bg-wrapper">
      <!-- 自定义导航栏 -->
      <view :style="{ paddingTop: statusBarHeight + 'px' }">
        <view class="custom-nav">
          <view class="nav-left">
            <view class="back-btn" @click="handleBack">
              <image :src="themeStore.isDark ? '/static/icons/back-light.svg' : '/static/icons/back.svg'" class="back-icon-img" mode="aspectFit" />
            </view>
            <text class="nav-title">个人中心</text>
          </view>
          <view class="nav-right">
            <view class="theme-toggle-sm" :class="{ 'is-dark': themeStore.isDark }" @click="handleToggleTheme">
              <view class="icon-anim" v-if="!themeStore.isDark" key="sun">
                <image src="/static/icons/sun.svg" class="toggle-icon" mode="aspectFit" />
              </view>
              <view class="icon-anim" v-else key="moon">
                <image src="/static/icons/moon.svg" class="toggle-icon" mode="aspectFit" />
              </view>
            </view>
          </view>
        </view>
      </view>
      <!-- 个人信息区 -->
      <view class="profile-section">
        <view class="avatar-wrap" @click="handleToAvatar">
          <image v-if="avatar" :src="avatar" mode="aspectFill" class="avatar-img" />
          <view v-else class="avatar-circle">
            <text>{{ (name || '张').substring(0, 1) }}</text>
          </view>
          <!-- 绿点在线状态 -->
          <view class="status-dot"></view>
        </view>
        
        <text class="user-name">{{ name || '张明远' }}</text>
        <view class="user-role-badge" @click="handleToInfo">
          <text>{{ userStore.roleName ? (userStore.roleName + ' · ' + userStore.deptName) : userStore.deptName || '暂无部门信息' }}</text>
        </view>
      </view>
    </view>

    <!-- 核心数据看板区 -->
    <view class="dashboard-wrapper">
      
      <!-- 1. 客户数据 -->
      <view class="dash-section">
        <view class="section-title">客户数据</view>
        <view class="cards-row">
          <view class="data-card">
            <view class="data-value">{{ perfData.totalCustomers || 0 }}</view>
            <view class="data-label">客户总数</view>
          </view>
          <view class="data-card">
            <view class="data-value">{{ perfData.dealCount || 0 }}</view>
            <view class="data-label">成交数量</view>
          </view>
          <view class="data-card">
            <view class="data-value-wrap">
              <text class="data-value">{{ perfData.dealArea || 0 }}</text>
              <text class="data-unit">㎡</text>
            </view>
            <view class="data-label">成交面积</view>
          </view>
        </view>
      </view>

      <!-- 2. 目标完成率（仅招商部显示） -->
      <view class="dash-section" v-if="isSalesDept">
        <view class="section-title">目标完成率</view>

        <view class="progress-card">
          <view class="progress-header">
            <text class="prog-title">季度目标</text>
            <text class="prog-num">{{ targetData.quarterlyDealArea || 0 }}㎡ / {{ targetData.quarterlyTarget || 0 }}㎡</text>
          </view>
          <view class="progress-track">
            <view class="progress-fill" :style="{ width: targetData.quarterlyCompletion + '%', background: 'linear-gradient(90deg, #1F9479, #3B8AA7)' }"></view>
          </view>
          <view class="progress-percent">{{ targetData.quarterlyCompletion?.toFixed(1) || 0 }}%</view>
        </view>

        <view class="progress-card">
          <view class="progress-header">
            <text class="prog-title">年度目标</text>
            <text class="prog-num">{{ targetData.annualDealArea || 0 }}㎡ / {{ targetData.annualTarget || 0 }}㎡</text>
          </view>
          <view class="progress-track">
            <view class="progress-fill" :style="{ width: targetData.annualCompletion + '%', background: 'linear-gradient(90deg, #1F9479, #3B8AA7)' }"></view>
          </view>
          <view class="progress-percent">{{ targetData.annualCompletion?.toFixed(1) || 0 }}%</view>
        </view>
      </view>

      <!-- 3. 活动完成率（仅招商部显示） -->
      <view class="dash-section" style="margin-bottom: 20rpx;" v-if="isSalesDept">
        <view class="section-title">活动完成率</view>
        <view class="cards-row gap-large">
          <view class="activity-card">
            <view class="act-percent">{{ targetData.phoneCompletion?.toFixed(0) || 0 }}%</view>
            <view class="act-label">电话拜访 ({{ targetData.phoneFollowedCount || 0 }}/{{ targetData.totalCustomers || 0 }})</view>
          </view>
          <view class="activity-card">
            <view class="act-percent">{{ targetData.visitCompletion?.toFixed(0) || 0 }}%</view>
            <view class="act-label">陌生拜访 ({{ targetData.visitFollowedCount || 0 }}/{{ targetData.totalCustomers || 0 }})</view>
          </view>
        </view>
      </view>

      <!-- ====== 底部菜单列表 保留原样 ====== -->
      <view class="menu-section">
        <view class="menu-group">
          <view class="menu-item" @click="handleToInfo">
            <view class="menu-icon" style="background: #e3f2fd;">
              <image src="/static/icons/menu/person.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">个人资料</text>
            <text class="menu-arrow">›</text>
          </view>
          <view class="menu-item" @click="handleToEditInfo">
            <view class="menu-icon" style="background: #e8f5e9;">
              <image src="/static/icons/menu/edit.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">编辑资料</text>
            <text class="menu-arrow">›</text>
          </view>
          <view class="menu-item" @click="handleToPwd">
            <view class="menu-icon" style="background: #fff3e0;">
              <image src="/static/icons/menu/lock.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">修改密码</text>
            <text class="menu-arrow">›</text>
          </view>
        </view>

        <view class="menu-group">
          <view class="menu-item" @click="goSalary">
            <view class="menu-icon" style="background: #fce4ec;">
              <image src="/static/icons/menu/salary.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">薪资查询</text>
            <text class="menu-arrow">›</text>
          </view>
          <view class="menu-item" @click="goMessages">
            <view class="menu-icon" style="background: #f3e5f5;">
              <image src="/static/icons/menu/bell.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">消息通知</text>
            <text class="menu-arrow">›</text>
          </view>
        </view>

        <view class="menu-group">
          <view class="menu-item" @click="handleToSetting">
            <view class="menu-icon" style="background: #f5f6fa;">
              <image src="/static/icons/menu/settings.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">应用设置</text>
            <text class="menu-arrow">›</text>
          </view>
          <view class="menu-item" @click="handleHelp">
            <view class="menu-icon" style="background: #e0f7fa;">
              <image src="/static/icons/menu/help.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">常见问题</text>
            <text class="menu-arrow">›</text>
          </view>
          <view class="menu-item" @click="handleAbout">
            <view class="menu-icon" style="background: #e8eaf6;">
              <image src="/static/icons/menu/about.svg" class="menu-icon-img" mode="aspectFit" />
            </view>
            <text class="menu-text">关于起初云</text>
            <text class="menu-arrow">›</text>
          </view>
        </view>
      </view>

      <!-- 退出登录 -->
      <view class="logout-section" v-if="name">
        <button class="logout-btn" @click="handleLogout">退出登录</button>
      </view>

    </view>

    <CustomTabBar :current="3" />
  </view>
</template>

<script setup>
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { computed, ref, onMounted, getCurrentInstance } from 'vue'
import { useUserStore } from '@/store'
import { useThemeStore } from '@/store/modules/theme'
import { getDashboardData } from '@/api/dashboard'
import { getTargetCompletion } from '@/api/salesTarget'
import CustomTabBar from '@/components/CustomTabBar.vue'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const themeStore = useThemeStore()

onShow(() => { uni.hideTabBar({ animation: false }) })
const name = computed(() => userStore.name)
const avatar = computed(() => userStore.avatar)
const perfData = ref({})
const targetData = ref({})
const isSalesDept = computed(() => userStore.deptId === 102)

const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)

function handleToggleTheme() {
  themeStore.toggleTheme()
}

async function loadPerformance() {
  try {
    const res = await getDashboardData()
    if (res.code === 200 && res.data) {
      const stats = res.data.stats || {}
      perfData.value = {
        totalCustomers: stats.customerCount || 0,
        dealCount: stats.dealCount || 0,
        dealArea: stats.dealArea || 0
      }
    }
  } catch (e) {}
}

async function loadTargetData() {
  if (!isSalesDept.value) return
  try {
    const res = await getTargetCompletion()
    if (res.code === 200 && res.data) {
      targetData.value = res.data
    }
  } catch (e) {}
}

function handleBack() { uni.switchTab({ url: '/pages/index' }) }
function handleToInfo() { proxy.$tab.navigateTo('/pages/mine/info/index') }     
function handleToEditInfo() { proxy.$tab.navigateTo('/pages/mine/info/edit') }  
function handleToSetting() { proxy.$tab.navigateTo('/pages/mine/setting/index') }                                                                               
function handleToLogin() { proxy.$tab.reLaunch('/pages/login') }
function handleToAvatar() { proxy.$tab.navigateTo('/pages/mine/avatar/index') } 
function handleToPwd() { proxy.$tab.navigateTo('/pages/mine/pwd/index') }       
function handleHelp() { proxy.$tab.navigateTo('/pages/mine/help/index') }       
function handleAbout() { proxy.$tab.navigateTo('/pages/mine/about/index') }     
function goSalary() { proxy.$tab.navigateTo('/pages/salary/index') }
function goMessages() { proxy.$tab.switchTab('/pages/messages/index') }

async function handleLogout() {
  try {
    await proxy.$modal.confirm('确定要退出登录吗？')
    await userStore.logOut()
    proxy.$tab.reLaunch('/pages/login')
  } catch (e) {}
}

onMounted(() => {
  if (name.value) {
    loadPerformance()
    loadTargetData()
  }
})

onPullDownRefresh(async () => {
  await Promise.all([loadPerformance(), loadTargetData()])
  uni.stopPullDownRefresh()
})
</script>

<style lang="scss" scoped>
.mine-container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding-bottom: 60rpx;
  position: relative;
  overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: fixed; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

/* 顶部透明化 */
.header-bg-wrapper {
  background: transparent;
  padding-bottom: 20rpx;
  position: relative; z-index: 1;
}

.custom-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10rpx 40rpx;
  height: 88rpx;
  
  .nav-left {
    display: flex;
    align-items: center;
    gap: 12px;
    .back-btn {
      width: 32px; height: 32px; border-radius: 50%;
      background: var(--bg-card, #FFF);
      border: 1px solid rgba(226,232,240,0.6);
      display: flex; justify-content: center; align-items: center;
      box-shadow: 0 1px 3px rgba(0,0,0,0.04);
      &:active { transform: scale(0.9); }
      .back-icon-img { width: 20px; height: 20px; }
    }
    .nav-title { font-size: 34rpx; color: var(--text-title, #0F172A); font-weight: 700; }
  }
  
  .nav-right {
    display: flex;
    align-items: center;
  }
}

/* 个人中心主题切换 (32px = 64rpx) */
.theme-toggle-sm {
  width: 64rpx; height: 64rpx; border-radius: 50%;
  background: var(--bg-card, #FFF);
  border: 1px solid rgba(226,232,240,0.6);
  display: flex; justify-content: center; align-items: center;
  cursor: pointer; position: relative; overflow: hidden;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
  &:active { transform: scale(0.88); }
  &.is-dark {
    background: var(--bg-elevated, #1C2333);
    border-color: var(--border, #1E293B);
    box-shadow: 0 0 12px rgba(56, 189, 248, 0.06);
  }
  .icon-anim {
    display: flex; align-items: center; justify-content: center;
    animation: iconSpin 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  }
  .toggle-icon {
    width: 18px; height: 18px;
  }
}
@keyframes iconSpin {
  0%   { opacity: 0; transform: scale(0.3) rotate(-90deg); }
  60%  { opacity: 1; transform: scale(1.05) rotate(5deg); }
  100% { opacity: 1; transform: scale(1) rotate(0deg); }
}

.profile-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 30rpx;
}

.avatar-wrap {
  position: relative;
  width: 192rpx;
  height: 192rpx;
  margin-bottom: 32rpx;

  .avatar-img {
    width: 100%; height: 100%; border-radius: 50%;
    border: 8rpx solid var(--bg-card, #FFF);
    background: var(--bg-inset, #e2e8f0);
    position: relative; z-index: 2;
    box-shadow: 0 8rpx 32rpx rgba(0,0,0,0.08);
  }
  .avatar-circle {
    width: 100%; height: 100%; border-radius: 50%;
    background: var(--bg-inset, #F1F5F9);
    border: 8rpx solid var(--bg-card, #FFF);
    display: flex; justify-content: center; align-items: center;
    position: relative; z-index: 2;
    box-shadow: 0 8rpx 32rpx rgba(0,0,0,0.08);
    text { font-size: 72rpx; color: var(--brand, #141414); font-weight: 700; }
  }

  .status-dot {
    position: absolute; bottom: 8rpx; right: 8rpx; z-index: 3;
    width: 40rpx; height: 40rpx;
    background: #059669;
    border: 8rpx solid var(--bg-card, #FFF);
    border-radius: 50%;
  }
}

.user-name { font-size: 40rpx; font-weight: 800; color: var(--text-title, #0F172A); margin-bottom: 16rpx; letter-spacing: 2rpx; }
.user-role-badge { 
  background: var(--bg-inset, #F1F5F9); border-radius: 40rpx; padding: 10rpx 32rpx;
  text { font-size: 24rpx; color: var(--text-secondary, #94A3B8); font-weight: 500; }
}

/* 主体看板区 */
.dashboard-wrapper {
  padding: 0;
  margin-top: -10rpx;
}

.dash-section {
  padding: 0 40rpx;
  margin-top: 50rpx;
  
  .section-title {
    font-size: 28rpx; color: var(--text-body, #475569); font-weight: 700; margin-bottom: 24rpx;
  }
}

.cards-row {
  display: flex; justify-content: space-between;
  &.gap-large { gap: 24rpx; }
}

.data-card {
  width: 31%; aspect-ratio: 0.88;
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; 
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9), inset 0 -4rpx 16rpx rgba(255,255,255,0.2);
  border: 1px solid rgba(255,255,255,0.8);
  display: flex; flex-direction: column; justify-content: center; align-items: center;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  &:active { transform: scale(0.96) translateY(4rpx); box-shadow: 0 8rpx 16rpx rgba(191,162,219,0.1); }
  
  .data-value { font-size: 46rpx; font-weight: 800; color: var(--text-title, #0F172A); margin-bottom: 12rpx; }
  
  .data-value-wrap {
    display: flex; flex-direction: column; align-items: center;
    margin-bottom: 8rpx;
    .data-value { margin-bottom: 0; line-height: 1.1; }
    .data-unit { font-size: 26rpx; font-weight: 700; color: var(--text-body, #475569); margin-top: 4rpx; }
  }
  
  .data-label { font-size: 22rpx; color: var(--text-secondary, #94A3B8); font-weight: 500; font-family: sans-serif;}
}

.progress-card {
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 36rpx; margin-bottom: 24rpx;
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9), inset 0 -4rpx 16rpx rgba(255,255,255,0.2);
  border: 1px solid rgba(255,255,255,0.8);
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  &:active { transform: scale(0.98) translateY(4rpx); box-shadow: 0 8rpx 16rpx rgba(191,162,219,0.1); }

  .progress-header {
    display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: 24rpx;
    .prog-title { font-size: 28rpx; font-weight: 600; color: var(--text-body, #475569); }
    .prog-num { font-size: 30rpx; font-weight: 800; color: var(--text-title, #0F172A); }
  }

  .progress-track {
    height: 16rpx; background: var(--bg-inset, #F1F5F9); border-radius: 8rpx; overflow: hidden;
    position: relative;
    .progress-fill { position: absolute; left: 0; top: 0; height: 100%; border-radius: 8rpx; }
  }

  .progress-percent {
    margin-top: 12rpx; text-align: right; font-size: 24rpx; font-weight: 700; color: var(--text-body, #475569);
  }
}

.activity-card {
  flex: 1; 
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 40rpx 32rpx;
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9), inset 0 -4rpx 16rpx rgba(255,255,255,0.2);
  border: 1px solid rgba(255,255,255,0.8);
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  &:active { transform: scale(0.96) translateY(4rpx); box-shadow: 0 8rpx 16rpx rgba(191,162,219,0.1); }
  
  .act-percent { font-size: 44rpx; font-weight: 800; color: var(--text-title, #0F172A); margin-bottom: 12rpx; }
  .act-label { font-size: 24rpx; color: var(--text-secondary, #94A3B8); font-weight: 500; }
}

/* ================== 下方保留区样式 ================== */
.menu-section {
  padding: 0 40rpx;
  margin-top: 40rpx;
}

.menu-group {
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  margin-bottom: 32rpx;
  overflow: hidden;
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9), inset 0 -4rpx 16rpx rgba(255,255,255,0.2);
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
    width: 64rpx;
    height: 64rpx;
    border-radius: 16rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .menu-icon-img {
    width: 36rpx;
    height: 36rpx;
  }

  .menu-text {
    flex: 1;
    margin-left: 20rpx;
    font-size: 28rpx;
    color: var(--text-body, #334155);
    font-weight: 500;
  }

  .menu-arrow {
    font-size: 36rpx;
    color: var(--text-secondary, #cbd5e1);
    font-weight: 300;
  }
}

.logout-section {
  padding: 40rpx;

  .logout-btn {
    background: rgba(255,255,255,0.8); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
    color: var(--error); border: 1px solid rgba(255,255,255,0.8);
    border-radius: 36rpx; height: 112rpx; line-height: 112rpx;
    font-size: 30rpx; font-weight: 800;
    box-shadow: var(--shadow-sm);
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
    
    &:active { transform: scale(0.95); box-shadow: 0 4rpx 12rpx rgba(239, 68, 68, 0.1); }
    
    &::after {
      border: none;
    }
  }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .back-btn, .theme-toggle-sm { border-color: rgba(255,255,255,0.1); background: rgba(30,41,59,0.8); backdrop-filter: blur(12px); }
  .data-card, .progress-card, .activity-card, .menu-group, .logout-btn { 
    background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); 
  }
}
</style>
