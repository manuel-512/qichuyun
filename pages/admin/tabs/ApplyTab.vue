<template>
  <scroll-view scroll-y class="apply-tab">
    <view class="section-label"><text>申请</text></view>
    <view class="card-grid">
      <view class="card-item" @click="go('/pages/attendance/leave')">
        <view class="card-icon-wrap leave-gradient">
          <view class="icon-leave"></view>
        </view>
        <text class="card-name">请假申请</text>
      </view>
      <view class="card-item" @click="go('/pages/attendance/makeup')">
        <view class="card-icon-wrap makeup-gradient">
          <view class="icon-makeup"></view>
        </view>
        <text class="card-name">补卡申请</text>
      </view>
      <view class="card-item" @click="go('/pages/attendance/dayoff')">
        <view class="card-icon-wrap dayoff-gradient">
          <view class="icon-dayoff"></view>
        </view>
        <text class="card-name">调休申请</text>
      </view>
    </view>
    <view class="section-label"><text>记录</text></view>
    <view class="card-grid">
      <view class="card-item" @click="go('/pages/attendance/leave-list')">
        <view class="card-icon-wrap record-gradient">
          <view class="icon-list"></view>
        </view>
        <text class="card-name">请假记录</text>
      </view>
      <view class="card-item" @click="go('/pages/attendance/makeup-list')">
        <view class="card-icon-wrap record-gradient">
          <view class="icon-history"></view>
        </view>
        <text class="card-name">补卡记录</text>
      </view>
      <view class="card-item" @click="go('/pages/attendance/dayoff-list')">
        <view class="card-icon-wrap record-gradient">
          <view class="icon-calendar"></view>
        </view>
        <text class="card-name">调休记录</text>
      </view>
    </view>
  </scroll-view>
</template>

<script setup>
function go(url) { uni.navigateTo({ url }) }
</script>

<style scoped>
.apply-tab { height: 100%; padding: 0 28rpx 40rpx; box-sizing: border-box; }
.section-label { margin: 28rpx 0 20rpx; }
.section-label text { font-size: 30rpx; font-weight: 800; color: var(--text-title); }
.card-grid { display: flex; flex-wrap: wrap; gap: 20rpx; }
.card-item {
  width: calc(50% - 10rpx); background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 32rpx; padding: 48rpx 24rpx; display: flex; flex-direction: column; align-items: center;
  border: 1px solid rgba(255,255,255,0.8);
  box-shadow: var(--shadow-sm);
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  position: relative; overflow: hidden;
}
.card-item::before {
  content: ''; position: absolute; top: 0; left: 0; right: 0; height: 1rpx;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.9), transparent);
}
.card-item:active {
  transform: translateY(2rpx) scale(0.94);
  box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.15);
}
.card-icon-wrap {
  width: 96rpx; height: 96rpx; border-radius: 28rpx;
  display: flex; align-items: center; justify-content: center;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.3);
  position: relative; border: 1px solid rgba(255,255,255,0.5);
}
.card-icon-wrap::before {
  content: ''; position: absolute; inset: 0; border-radius: 28rpx;
  background: linear-gradient(135deg, rgba(255,255,255,0.3), transparent);
}

.leave-gradient { background: linear-gradient(135deg, var(--brand), var(--brand-light)); }
.makeup-gradient { background: linear-gradient(135deg, var(--warning), #FCD34D); }
.dayoff-gradient { background: linear-gradient(135deg, var(--cyan), #A5F3FC); }
.record-gradient { background: linear-gradient(135deg, var(--text-secondary), var(--text-muted)); }

/* 图标样式 */
.icon-leave, .icon-makeup, .icon-dayoff, .icon-list, .icon-history, .icon-calendar {
  width: 44rpx; height: 44rpx; position: relative; z-index: 1;
}

.icon-leave::before {
  content: ''; position: absolute; width: 32rpx; height: 32rpx;
  border: 3rpx solid #fff; border-radius: 50%; left: 6rpx; top: 6rpx;
}
.icon-leave::after {
  content: ''; position: absolute; width: 16rpx; height: 3rpx;
  background: #fff; left: 14rpx; top: 20rpx;
}

.icon-makeup::before {
  content: ''; position: absolute; width: 32rpx; height: 32rpx;
  border: 3rpx solid #fff; border-radius: 6rpx; left: 6rpx; top: 6rpx;
}
.icon-makeup::after {
  content: ''; position: absolute; width: 12rpx; height: 3rpx;
  background: #fff; left: 16rpx; top: 18rpx;
  box-shadow: 0 6rpx 0 0 #fff;
}

.icon-dayoff::before {
  content: ''; position: absolute; width: 28rpx; height: 28rpx;
  border: 3rpx solid #fff; border-radius: 6rpx; left: 8rpx; top: 10rpx;
}
.icon-dayoff::after {
  content: ''; position: absolute; width: 16rpx; height: 3rpx;
  background: #fff; left: 14rpx; top: 22rpx;
}

.icon-list::before {
  content: ''; position: absolute; width: 4rpx; height: 4rpx;
  background: #fff; border-radius: 50%; left: 8rpx; top: 12rpx;
  box-shadow: 0 8rpx 0 0 #fff, 0 16rpx 0 0 #fff;
}
.icon-list::after {
  content: ''; position: absolute; width: 16rpx; height: 2rpx;
  background: #fff; left: 18rpx; top: 13rpx;
  box-shadow: 0 8rpx 0 0 #fff, 0 16rpx 0 0 #fff;
}

.icon-history::before {
  content: ''; position: absolute; width: 28rpx; height: 28rpx;
  border: 3rpx solid #fff; border-radius: 50%; left: 8rpx; top: 8rpx;
}
.icon-history::after {
  content: ''; position: absolute; width: 2rpx; height: 10rpx;
  background: #fff; left: 21rpx; top: 12rpx;
}

.icon-calendar::before {
  content: ''; position: absolute; width: 28rpx; height: 24rpx;
  border: 3rpx solid #fff; border-radius: 4rpx; left: 8rpx; top: 12rpx;
}
.icon-calendar::after {
  content: ''; position: absolute; width: 28rpx; height: 2rpx;
  background: #fff; left: 8rpx; top: 18rpx;
}

.card-name { font-size: 28rpx; font-weight: 800; color: var(--text-title); }

/* ===== 暗色模式覆盖 ===== */
.dark-mode .card-item {
  background: rgba(30,41,59,0.6);
  border-color: rgba(255,255,255,0.1);
  box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
}
.dark-mode .card-item::before {
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.1), transparent);
}
</style>
