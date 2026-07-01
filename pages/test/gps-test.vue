<template>
  <view class="container">
    <view class="header">
      <text class="title">GPS定位测试</text>
    </view>

    <!-- 当前位置信息 -->
    <view class="card">
      <view class="card-title">当前位置</view>
      <view class="info-item">
        <text class="label">纬度：</text>
        <text class="value">{{ currentLocation.latitude || '未获取' }}</text>
      </view>
      <view class="info-item">
        <text class="label">经度：</text>
        <text class="value">{{ currentLocation.longitude || '未获取' }}</text>
      </view>
      <view class="info-item">
        <text class="label">精度：</text>
        <text class="value">{{ currentLocation.accuracy ? currentLocation.accuracy + '米' : '未获取' }}</text>
      </view>
      <view class="info-item">
        <text class="label">时间：</text>
        <text class="value">{{ currentLocation.time || '未获取' }}</text>
      </view>
    </view>

    <!-- 操作按钮 -->
    <view class="btn-group">
      <button class="btn-primary" @click="getLocation">获取位置</button>
      <button class="btn-success" @click="startContinuous" v-if="!isTracking">开始持续定位</button>
      <button class="btn-danger" @click="stopContinuous" v-else>停止持续定位</button>
    </view>

    <!-- 定位历史 -->
    <view class="card">
      <view class="card-title">定位历史（最近10条）</view>
      <view class="history-list">
        <view class="history-item" v-for="(item, index) in locationHistory" :key="index">
          <text class="history-time">{{ item.time }}</text>
          <text class="history-info">{{ item.latitude }}, {{ item.longitude }}</text>
          <text class="history-accuracy">精度: {{ item.accuracy }}米</text>
        </view>
        <view v-if="locationHistory.length === 0" class="empty">暂无记录</view>
      </view>
    </view>
  </view>
</template>

<script>
import LocationService from '@/utils/LocationServiceV2.js';
import { startUnifiedGpsTracking, stopUnifiedGpsTracking, getUnifiedGpsTrackingState } from '@/utils/GpsTrackingAdapter';

export default {
  data() {
    return {
      currentLocation: {},
      locationHistory: [],
      isTracking: false
    }
  },
  onLoad() {},
  methods: {
    // 获取单次位置
    getLocation() {
      uni.showLoading({ title: '定位中...' });

      LocationService.getCurrentLocation()
        .then(res => {
          console.log('定位成功:', res);

          const location = {
            latitude: res.latitude.toFixed(6),
            longitude: res.longitude.toFixed(6),
            accuracy: res.accuracy.toFixed(2),
            time: this.formatTime(new Date())
          };

          this.currentLocation = location;
          this.addToHistory(location);

          uni.hideLoading();
          uni.showToast({ title: '定位成功', icon: 'success' });
        })
        .catch(err => {
          console.error('定位失败:', err);
          uni.hideLoading();
          uni.showToast({ title: '定位失败', icon: 'none' });
        });
    },

    // 开始持续定位
    startContinuous() {
      const result = startUnifiedGpsTracking({
        interval: 15000,
        callback: (location) => {
          const loc = {
            latitude: location.latitude.toFixed(6),
            longitude: location.longitude.toFixed(6),
            accuracy: location.accuracy.toFixed(2),
            time: this.formatTime(new Date())
          };

          this.currentLocation = loc;
          this.addToHistory(loc);
        },
        source: 'pages/test/gps-test'
      });

      this.isTracking = !!result.started;
      if (!result.started) {
        uni.showToast({ title: result.reason || 'GPS未启动', icon: 'none' });
        return;
      }

      uni.showToast({ title: '已开始持续定位', icon: 'success' });
    },

    // 停止持续定位
    stopContinuous() {
      this.isTracking = false;
      stopUnifiedGpsTracking();
      uni.showToast({ title: '已停止持续定位', icon: 'success' });
    },

    refreshTrackingState() {
      const state = getUnifiedGpsTrackingState();
      this.isTracking = !!state.isTracking;
    },

    // 添加到历史记录
    addToHistory(location) {
      this.locationHistory.unshift(location);
      if (this.locationHistory.length > 10) {
        this.locationHistory.pop();
      }
    },

    // 格式化时间
    formatTime(date) {
      const h = date.getHours().toString().padStart(2, '0');
      const m = date.getMinutes().toString().padStart(2, '0');
      const s = date.getSeconds().toString().padStart(2, '0');
      return `${h}:${m}:${s}`;
    }
  },

  onUnload() {
    // 页面卸载时停止定位
    this.stopContinuous();
  }
}
</script>

<style scoped>
.container {
  padding: 20rpx;
  background-color: #f5f6fa;
  min-height: 100vh;
}

.header {
  padding: 30rpx 0;
  text-align: center;
}

.title {
  font-size: 40rpx;
  font-weight: bold;
  color: #141414;
}

.card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
}

.card-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #141414;
  margin-bottom: 20rpx;
}

.info-item {
  display: flex;
  padding: 15rpx 0;
  border-bottom: 1px solid #f0f0f0;
}

.info-item:last-child {
  border-bottom: none;
}

.label {
  font-size: 28rpx;
  color: #64748b;
  width: 150rpx;
}

.value {
  font-size: 28rpx;
  color: #141414;
  flex: 1;
}

.btn-group {
  display: flex;
  gap: 20rpx;
  margin-bottom: 20rpx;
}

.btn-primary, .btn-success, .btn-danger {
  flex: 1;
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 12rpx;
  font-size: 28rpx;
  border: none;
}

.btn-primary {
  background-color: #141414;
  color: #ffffff;
}

.btn-success {
  background-color: #10b981;
  color: #ffffff;
}

.btn-danger {
  background-color: #ef4444;
  color: #ffffff;
}

.history-list {
  max-height: 600rpx;
  overflow-y: auto;
}

.history-item {
  padding: 20rpx;
  background-color: #f8fafc;
  border-radius: 12rpx;
  margin-bottom: 15rpx;
}

.history-time {
  display: block;
  font-size: 24rpx;
  color: #94a3b8;
  margin-bottom: 8rpx;
}

.history-info {
  display: block;
  font-size: 26rpx;
  color: #141414;
  margin-bottom: 5rpx;
}

.history-accuracy {
  display: block;
  font-size: 24rpx;
  color: #64748b;
}

.empty {
  text-align: center;
  padding: 40rpx;
  color: #94a3b8;
  font-size: 28rpx;
}
</style>
