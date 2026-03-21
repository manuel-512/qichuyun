<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="form-card">
      <view class="form-title">调休时间</view>
      <picker mode="date" :value="form.dayOffDate" @change="onStartDateChange">
        <view class="picker-row">
          <text class="picker-label">开始日期</text>
          <text class="picker-value">{{ form.dayOffDate || '请选择' }}</text>
        </view>
      </picker>
      <view class="period-row">
        <text class="picker-label">开始时段</text>
        <picker class="period-picker" :range="startPeriodOptions" range-key="label" :value="startPeriodIndex" @change="onStartPeriodChange">
          <view class="picker-value">{{ startPeriodLabel }}</view>
        </picker>
      </view>
      <picker mode="date" :value="form.dayOffEndDate" @change="onEndDateChange">
        <view class="picker-row">
          <text class="picker-label">结束日期</text>
          <text class="picker-value">{{ form.dayOffEndDate || '请选择' }}</text>
        </view>
      </picker>
      <view class="period-row">
        <text class="picker-label">结束时段</text>
        <picker class="period-picker" :range="endPeriodOptions" range-key="label" :value="endPeriodIndex" @change="onEndPeriodChange">
          <view class="picker-value">{{ endPeriodLabel }}</view>
        </picker>
      </view>
      <view class="picker-row" v-if="dayOffDays > 0">
        <text class="picker-label">调休天数</text>
        <text class="picker-value days-val">{{ dayOffDays }}天</text>
      </view>
    </view>

    <view class="form-card">
      <view class="form-title">调休原因</view>
      <textarea v-model="form.reason" class="reason-input" placeholder="请输入申请原因" :maxlength="500" />
      <text class="char-count">{{ (form.reason || '').length }}/500</text>
    </view>

    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : '提交申请' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { addDayoff } from '@/api/dayoff'
import { listLeave } from '@/api/leave'

const { proxy } = getCurrentInstance()
const submitting = ref(false)
const occupiedLeaveDates = ref([])
const form = ref({
  dayOffDate: '',
  dayOffEndDate: '',
  startPeriod: 1,
  endPeriod: 1,
  reason: ''
})

const startPeriodOptions = [
  { label: '全天', value: 1 },
  { label: '下午', value: 2 }
]

const endPeriodOptions = [
  { label: '全天', value: 1 },
  { label: '上午', value: 2 }
]

const startPeriodIndex = computed(() => {
  const idx = startPeriodOptions.findIndex(item => item.value === form.value.startPeriod)
  return Math.max(idx, 0)
})

const endPeriodIndex = computed(() => {
  const idx = endPeriodOptions.findIndex(item => item.value === form.value.endPeriod)
  return Math.max(idx, 0)
})

const startPeriodLabel = computed(() => startPeriodOptions[startPeriodIndex.value]?.label || '全天')
const endPeriodLabel = computed(() => endPeriodOptions[endPeriodIndex.value]?.label || '全天')

const dayOffDays = computed(() => {
  if (!form.value.dayOffDate || !form.value.dayOffEndDate) return 0
  const start = new Date(form.value.dayOffDate)
  const end = new Date(form.value.dayOffEndDate)
  let days = Math.floor((end - start) / (1000 * 60 * 60 * 24)) + 1
  if (form.value.startPeriod === 2) days -= 0.5
  if (form.value.endPeriod === 2) days -= 0.5
  return Math.max(days, 0)
})

function onStartPeriodChange(e) {
  const idx = Number(e?.detail?.value || 0)
  form.value.startPeriod = startPeriodOptions[idx]?.value || 1
}

function onEndPeriodChange(e) {
  const idx = Number(e?.detail?.value || 0)
  form.value.endPeriod = endPeriodOptions[idx]?.value || 1
}

// 加载已占用的请假日期
async function loadOccupiedLeaveDates() {
  try {
    const res = await listLeave({ status: 1, pageNum: 1, pageSize: 1000 })
    const dates = []
    res.rows.forEach(item => {
      const start = new Date(item.startTime)
      const end = new Date(item.endTime)
      for (let d = new Date(start); d <= end; d.setDate(d.getDate() + 1)) {
        dates.push(d.toISOString().split('T')[0])
      }
    })
    occupiedLeaveDates.value = dates
  } catch (e) {
    console.error('加载请假日期失败', e)
  }
}

// 检查日期是否冲突
function checkDateConflict(date) {
  return occupiedLeaveDates.value.includes(date)
}

// 开始日期变化
function onStartDateChange(e) {
  const date = e.detail.value
  if (checkDateConflict(date)) {
    uni.showToast({ title: '该日期已是请假日期，不能调休', icon: 'none' })
    form.value.dayOffDate = ''
    return
  }
  form.value.dayOffDate = date
}

// 结束日期变化
function onEndDateChange(e) {
  const date = e.detail.value
  if (checkDateConflict(date)) {
    uni.showToast({ title: '该日期已是请假日期，不能调休', icon: 'none' })
    form.value.dayOffEndDate = ''
    return
  }
  form.value.dayOffEndDate = date
}

async function handleSubmit() {
  if (!form.value.dayOffDate) { proxy.$modal.msgError('请选择开始日期'); return }
  if (!form.value.dayOffEndDate) { proxy.$modal.msgError('请选择结束日期'); return }
  if (dayOffDays.value <= 0) { proxy.$modal.msgError('结束日期不能早于开始日期'); return }
  if (!form.value.reason || !form.value.reason.trim()) { proxy.$modal.msgError('请输入调休原因'); return }
  try {
    submitting.value = true
    const data = {
      dayOffDate: form.value.dayOffDate,
      dayOffEndDate: form.value.dayOffEndDate,
      startPeriod: form.value.startPeriod,
      endPeriod: form.value.endPeriod,
      dayOffDays: dayOffDays.value,
      reason: form.value.reason.trim()
    }
    const res = await addDayoff(data)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('调休申请提交成功')
      setTimeout(() => uni.navigateBack(), 1500)
    } else { proxy.$modal.msgError(res.msg || '提交失败') }
  } catch (e) {
    proxy.$modal.msgError(e.msg || e.message || '提交失败')
  }
  finally { submitting.value = false }
}

onMounted(() => {
  loadOccupiedLeaveDates()
})
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: #f5f6fa; padding: 20rpx 30rpx 40rpx; }
.form-card {
  background: #fff; border-radius: 24rpx; padding: 30rpx;
  margin-bottom: 20rpx; box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.05);
  .form-title { font-size: 30rpx; font-weight: 600; color: #1a1a2e; margin-bottom: 16rpx; }
}
.picker-row {
  display: flex; justify-content: space-between; align-items: center; padding: 20rpx 0;
  border-bottom: 1rpx solid #f0f0f0;
  &:last-child { border-bottom: none; }
  .picker-label { font-size: 28rpx; color: #666; }
  .picker-value { font-size: 28rpx; color: #1a1a2e; }
  .days-val { color: #667eea; font-weight: 700; }
}

.period-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #f0f0f0;
}

.period-picker {
  min-width: 120rpx;
  text-align: right;
}

.reason-input { width: 100%; height: 160rpx; background: #f5f6fa; border-radius: 16rpx; padding: 20rpx; font-size: 28rpx; box-sizing: border-box; }
.char-count { display: block; text-align: right; font-size: 22rpx; color: #ccc; margin-top: 10rpx; }
.submit-area { padding: 20rpx 0;
  .submit-btn { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: #fff; border-radius: 48rpx; height: 96rpx; line-height: 96rpx; font-size: 32rpx; font-weight: 600; border: none; &[disabled] { opacity: 0.6; } }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .form-card, .picker-item {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }
}
</style>
