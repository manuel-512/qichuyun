<template>
  <view class="container">
    <view class="header">
      <text class="title">通话记录</text>
    </view>

    <view class="list" v-if="list.length > 0">
      <view class="call-item" v-for="item in list" :key="item.id" @click="goDetail(item)">
        <view class="call-header">
          <view class="call-type">
            <text class="icon">{{ item.callType === 1 ? '📞' : '📲' }}</text>
            <text class="type-text">{{ item.callType === 1 ? '呼出' : '呼入' }}</text>
          </view>
          <text class="call-time">{{ formatTime(item.callTime) }}</text>
        </view>
        <view class="call-customer">{{ item.customerName || '未知客户' }}</view>
        <view class="call-content">{{ item.callContent || '暂无内容' }}</view>
        <view class="call-footer">
          <text class="duration">时长: {{ item.callDuration || 0 }}秒</text>
          <text class="ai-badge" v-if="item.fromLlm === 1">🤖 已分析</text>
          <view class="sync-btn" v-if="item.fromLlm === 1 && !item.syncedToFollow" @click.stop="handleSync(item)">
            <text>同步到跟进</text>
          </view>
        </view>
      </view>
    </view>

    <view class="empty" v-else>
      <text class="empty-text">暂无通话记录</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getCallList } from '@/api/call'
import { syncToFollow } from '@/api/audioAnalysis'

const list = ref([])
const loading = ref(false)

onLoad(() => {
  loadList()
})

onShow(() => {
  loadList()
})

const loadList = async () => {
  loading.value = true
  try {
    const res = await getCallList({})
    if (res.code === 200) {
      list.value = res.rows || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const formatTime = (time) => {
  if (!time) return ''
  return time.substring(0, 16).replace('T', ' ')
}

const goDetail = (item) => {
  // 可以跳转到详情页查看AI分析结果
  uni.showToast({ title: '查看详情功能待开发', icon: 'none' })
}

const handleSync = async (item) => {
  uni.showModal({
    title: '同步到跟进',
    content: '确定将此通话记录同步到跟进记录吗?',
    success: async (res) => {
      if (res.confirm) {
        try {
          const result = await syncToFollow(item.id)
          if (result.code === 200) {
            uni.showToast({ title: '同步成功', icon: 'success' })
            loadList()
          } else {
            uni.showToast({ title: result.msg || '同步失败', icon: 'none' })
          }
        } catch (e) {
          uni.showToast({ title: '同步失败', icon: 'none' })
        }
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: #f5f5f5;
}

.header {
  background: white;
  padding: 88rpx 32rpx 32rpx;
}

.title {
  font-size: 48rpx;
  font-weight: 700;
  color: #141414;
}

.list {
  padding: 32rpx;
}

.call-item {
  background: white;
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
}

.call-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;
}

.call-type {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.icon {
  font-size: 32rpx;
}

.type-text {
  font-size: 28rpx;
  font-weight: 600;
  color: #333;
}

.call-time {
  font-size: 24rpx;
  color: #999;
}

.call-customer {
  font-size: 32rpx;
  font-weight: 600;
  color: #141414;
  margin-bottom: 12rpx;
}

.call-content {
  font-size: 28rpx;
  color: #666;
  line-height: 1.6;
  margin-bottom: 16rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.call-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 16rpx;
  border-top: 1px solid #f0f0f0;
}

.duration {
  font-size: 24rpx;
  color: #999;
}

.ai-badge {
  font-size: 24rpx;
  color: #059669;
  background: #d1fae5;
  padding: 4rpx 16rpx;
  border-radius: 24rpx;
}

.sync-btn {
  font-size: 24rpx;
  color: #2563eb;
  background: #dbeafe;
  padding: 4rpx 16rpx;
  border-radius: 24rpx;
  margin-left: 12rpx;
}

.empty {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 600rpx;
}

.empty-text {
  font-size: 28rpx;
  color: #999;
}
</style>
