<template>
  <view class="container">
    <view class="form-card">
      <view class="form-item">
        <text class="label">通话类型</text>
        <AppPickerField v-model="form.callType" :options="callTypes" title="选择通话类型" @change="onCallTypeChange">
          <view class="picker">{{ callTypes[form.callType - 1]?.label || '请选择' }}</view>
        </AppPickerField>
      </view>

      <view class="form-item">
        <text class="label">通话时间</text>
        <AppPickerField v-model="form.callTime" type="datetime" title="选择通话时间" @change="onTimeChange">
          <view class="picker">{{ form.callTime || '请选择' }}</view>
        </AppPickerField>
      </view>

      <view class="form-item">
        <text class="label">通话时长（秒）</text>
        <input class="input" type="number" v-model="form.callDuration" placeholder="请输入通话时长" />
      </view>

      <view class="form-item full">
        <text class="label">通话内容</text>
        <textarea class="textarea" v-model="form.callContent" placeholder="请输入通话内容，AI将自动分析客户意向..." maxlength="2000" />
      </view>
    </view>

    <view class="btn-group">
      <button class="btn primary" @click="handleSubmit" :loading="loading">保存并分析</button>
    </view>

    <!-- AI分析结果 -->
    <view class="ai-result" v-if="aiResult">
      <view class="result-title">🤖 AI分析结果</view>
      <view class="result-item">
        <text class="r-label">意向度评分</text>
        <text class="r-value">{{ aiResult.intentScore }}分</text>
      </view>
      <view class="result-item">
        <text class="r-label">当前阶段</text>
        <text class="r-value">{{ aiResult.stage }}</text>
      </view>
      <view class="result-item">
        <text class="r-label">客户情绪</text>
        <text class="r-value">{{ aiResult.sentiment }}</text>
      </view>
      <view class="result-item full">
        <text class="r-label">AI建议</text>
        <text class="r-value">{{ aiResult.suggestion }}</text>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { addCall, analyzeCall } from '@/api/call'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const customerId = ref('')
const form = ref({
  callType: 1,
  callTime: '',
  callDuration: null,
  callContent: ''
})
const callTypes = [
  { value: 1, label: '呼出' },
  { value: 2, label: '呼入' }
]
const loading = ref(false)
const aiResult = ref(null)

onLoad((options) => {
  if (options.customerId) customerId.value = options.customerId
  form.value.callTime = new Date().toISOString().slice(0, 16).replace('T', ' ')
})

const onCallTypeChange = (e) => {
  form.value.callType = callTypes[e.detail.value].value
}

const onTimeChange = (e) => {
  form.value.callTime = e.detail.value.replace('T', ' ')
}

const handleSubmit = async () => {
  if (!form.value.callContent) {
    uni.showToast({ title: '请输入通话内容', icon: 'none' })
    return
  }

  loading.value = true
  try {
    const res = await addCall({
      customerId: customerId.value,
      ...form.value
    })

    if (res.code === 200) {
      uni.showToast({ title: '保存成功', icon: 'success' })

      // 调用AI分析
      const analyzeRes = await analyzeCall(res.data.id || res.data)
      if (analyzeRes.code === 200 && analyzeRes.data.aiAnalysis) {
        aiResult.value = JSON.parse(analyzeRes.data.aiAnalysis)
      }

      setTimeout(() => {
        uni.navigateBack()
      }, 2000)
    }
  } catch (e) {
    uni.showToast({ title: '保存失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: #f5f5f5;
  padding: 32rpx;
}

.form-card {
  background: white;
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 32rpx;
}

.form-item {
  margin-bottom: 32rpx;

  &.full {
    margin-bottom: 0;
  }
}

.label {
  display: block;
  font-size: 28rpx;
  color: #333;
  margin-bottom: 16rpx;
  font-weight: 600;
}

.picker, .input {
  height: 88rpx;
  line-height: 88rpx;
  background: #f8f8f8;
  border-radius: 16rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
}

.textarea {
  width: 100%;
  min-height: 300rpx;
  background: #f8f8f8;
  border-radius: 16rpx;
  padding: 24rpx;
  font-size: 28rpx;
}

.btn-group {
  padding: 0 32rpx 32rpx;
}

.btn {
  width: 100%;
  height: 96rpx;
  border-radius: 48rpx;
  font-size: 32rpx;
  font-weight: 600;

  &.primary {
    background: #141414;
    color: white;
  }
}

.ai-result {
  background: white;
  border-radius: 24rpx;
  padding: 32rpx;
  margin-top: 32rpx;
}

.result-title {
  font-size: 32rpx;
  font-weight: 700;
  margin-bottom: 24rpx;
}

.result-item {
  display: flex;
  justify-content: space-between;
  padding: 16rpx 0;
  border-bottom: 1px solid #f0f0f0;

  &.full {
    flex-direction: column;
    border-bottom: none;
  }
}

.r-label {
  font-size: 28rpx;
  color: #666;
}

.r-value {
  font-size: 28rpx;
  color: #333;
  font-weight: 600;
}
</style>
