<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 请假类型选择 -->
    <view class="form-card">
      <view class="form-title">请假类型</view>
      <view class="type-grid">
        <view
          v-for="t in leaveTypes"
          :key="t.value"
          class="type-item"
          :class="{ active: form.leaveType === t.value }"
          @click="selectLeaveType(t.value)"
        >
          <text class="type-emoji">{{ t.emoji }}</text>
          <text class="type-name">{{ t.label }}</text>
        </view>
      </view>
      <!-- 年假余额提示 -->
      <view v-if="form.leaveType === 3 && annualLeaveQuota !== null" class="quota-tip">
        <text class="quota-label">年假余额：</text>
        <text class="quota-value">{{ annualLeaveQuota.remainingDays }}天</text>
        <text class="quota-total">（共{{ annualLeaveQuota.totalDays }}天）</text>
      </view>
    </view>

    <!-- 时间选择 -->
    <view class="form-card">
      <view class="form-title">请假时间</view>
      <view class="time-row">
        <text class="time-label">开始时间</text>
        <picker mode="date" :value="form.startDate" @change="onStartDateChange">
          <view class="time-value">{{ form.startDate || '请选择' }}</view>
        </picker>
      </view>
      <view class="time-row">
        <text class="time-label">结束时间</text>
        <picker mode="date" :value="form.endDate" @change="onEndDateChange">
          <view class="time-value">{{ form.endDate || '请选择' }}</view>
        </picker>
      </view>
      <view class="time-row" v-if="form.startDate && form.endDate">
        <text class="time-label">请假天数</text>
        <text class="time-value days">{{ leaveDays }}天</text>
      </view>
      <view v-if="leaveDays > 1" style="padding: 8rpx 0 0;">
        <text style="font-size: 22rpx; color: #999;">实际天数以审批结果为准（自动扣除节假日）</text>
      </view>
    </view>

    <!-- 请假原因 -->
    <view class="form-card">
      <view class="form-title">请假原因</view>
      <textarea
        v-model="form.reason"
        class="reason-input"
        placeholder="请输入请假原因..."
        :maxlength="500"
      />
      <text class="char-count">{{ (form.reason || '').length }}/500</text>
    </view>

    <!-- 提交按钮 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : '提交申请' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { addLeave } from '@/api/leave'
import { listDayoff } from '@/api/dayoff'
import request from '@/utils/request'

const { proxy } = getCurrentInstance()

const submitting = ref(false)
const annualLeaveQuota = ref(null)
const occupiedDayOffDates = ref([])
const form = ref({
  leaveType: '',
  startDate: '',
  endDate: '',
  reason: ''
})

const leaveTypes = [
  { value: 2, label: '事假', emoji: '📋' },
  { value: 1, label: '病假', emoji: '🏥' },
  { value: 3, label: '年假', emoji: '🏖️' },
  { value: 4, label: '婚假', emoji: '💒' },
  { value: 5, label: '产假', emoji: '👶' }
]

// 选择请假类型
async function selectLeaveType(type) {
  form.value.leaveType = type
  if (type === 3) {
    await loadAnnualLeaveQuota()
  }
}

// 加载年假余额
async function loadAnnualLeaveQuota() {
  try {
    const year = new Date().getFullYear()
    const res = await request({
      url: `/system/annualLeave/quota/${year}`,
      method: 'get'
    })
    if (res.code === 200) {
      annualLeaveQuota.value = res.data
    }
  } catch (e) {
    console.error('获取年假余额失败', e)
  }
}

// 加载已占用的调休日期
async function loadOccupiedDayOffDates() {
  try {
    const res = await listDayoff({ status: 1, pageNum: 1, pageSize: 1000 })
    const dates = []
    res.rows.forEach(item => {
      const start = new Date(item.dayOffDate)
      const end = new Date(item.dayOffEndDate || item.dayOffDate)
      for (let d = new Date(start); d <= end; d.setDate(d.getDate() + 1)) {
        dates.push(d.toISOString().split('T')[0])
      }
    })
    occupiedDayOffDates.value = dates
  } catch (e) {
    console.error('加载调休日期失败', e)
  }
}

// 检查日期是否冲突
function checkDateConflict(date) {
  return occupiedDayOffDates.value.includes(date)
}

// 开始日期变化
function onStartDateChange(e) {
  const date = e.detail.value
  if (checkDateConflict(date)) {
    uni.showToast({ title: '该日期已是调休日期，不能请假', icon: 'none' })
    form.value.startDate = ''
    return
  }
  form.value.startDate = date
}

// 结束日期变化
function onEndDateChange(e) {
  const date = e.detail.value
  if (checkDateConflict(date)) {
    uni.showToast({ title: '该日期已是调休日期，不能请假', icon: 'none' })
    form.value.endDate = ''
    return
  }
  form.value.endDate = date
}

const leaveDays = computed(() => {
  if (!form.value.startDate || !form.value.endDate) return 0
  const start = new Date(form.value.startDate)
  const end = new Date(form.value.endDate)
  const diff = Math.ceil((end - start) / (1000 * 60 * 60 * 24)) + 1
  return diff > 0 ? diff : 0
})

// 检查是否超过申请时间限制
function checkLeaveDeadline(startDate) {
  const now = new Date()
  const start = new Date(startDate)
  const deadline = new Date(start)
  deadline.setDate(deadline.getDate() - 1)
  deadline.setHours(17, 30, 0, 0)
  return now > deadline
}

async function handleSubmit() {
  if (!form.value.leaveType) {
    proxy.$modal.msgError('请选择请假类型')
    return
  }
  if (!form.value.startDate || !form.value.endDate) {
    proxy.$modal.msgError('请选择请假时间')
    return
  }
  if (leaveDays.value <= 0) {
    proxy.$modal.msgError('结束时间不能早于开始时间')
    return
  }
  if (!form.value.reason || form.value.reason.trim().length === 0) {
    proxy.$modal.msgError('请输入请假原因')
    return
  }

  // 年假余额检查
  if (form.value.leaveType === 3) {
    if (!annualLeaveQuota.value) {
      proxy.$modal.msgError('无法获取年假余额，请重试')
      return
    }
    if (leaveDays.value > annualLeaveQuota.value.remainingDays) {
      proxy.$modal.msgError(`年假余额不足，剩余${annualLeaveQuota.value.remainingDays}天`)
      return
    }
  }

  // 检查是否超过申请时间限制
  const isOverdue = checkLeaveDeadline(form.value.startDate)
  if (isOverdue) {
    uni.showModal({
      title: '提示',
      content: '当天请假申请已超过截止时间（前一天17:30），需要总经理特批。是否确认提交？',
      success: (res) => {
        if (res.confirm) {
          submitLeaveApplication()
        }
      }
    })
    return
  }

  submitLeaveApplication()
}

async function submitLeaveApplication() {
  try {
    submitting.value = true
    const data = {
      leaveType: form.value.leaveType,
      startTime: form.value.startDate,
      endTime: form.value.endDate,
      reason: form.value.reason,
      leaveDays: leaveDays.value
    }
    const res = await addLeave(data)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('请假申请提交成功')
      setTimeout(() => {
        uni.navigateBack()
      }, 1500)
    } else {
      proxy.$modal.msgError(res.msg || '提交失败')
    }
  } catch (e) {
    proxy.$modal.msgError('提交失败：' + (e.msg || '网络异常'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadOccupiedDayOffDates()
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: #f5f6fa;
  padding: 20rpx 30rpx 40rpx;
}

.form-card {
  background: #fff;
  border-radius: 24rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.05);

  .form-title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1a1a2e;
    margin-bottom: 20rpx;
  }
}

.type-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;

  .type-item {
    width: calc(25% - 12rpx);
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 20rpx 0;
    border-radius: 16rpx;
    background: #f5f6fa;
    transition: all 0.2s;

    &.active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);

      .type-name { color: #fff; }
    }

    .type-emoji {
      font-size: 40rpx;
      margin-bottom: 8rpx;
    }

    .type-name {
      font-size: 24rpx;
      color: #666;
    }
  }
}

.quota-tip {
  margin-top: 20rpx;
  padding: 16rpx 20rpx;
  background: #fff7e6;
  border-radius: 12rpx;
  border-left: 6rpx solid #faad14;

  .quota-label {
    font-size: 26rpx;
    color: #666;
  }

  .quota-value {
    font-size: 32rpx;
    font-weight: 600;
    color: #faad14;
    margin: 0 8rpx;
  }

  .quota-total {
    font-size: 24rpx;
    color: #999;
  }
}

.time-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #f0f0f0;

  &:last-child { border-bottom: none; }

  .time-label {
    font-size: 28rpx;
    color: #666;
  }

  .time-value {
    font-size: 28rpx;
    color: #1a1a2e;

    &.days {
      color: #667eea;
      font-weight: 600;
    }
  }
}

.reason-input {
  width: 100%;
  height: 200rpx;
  background: #f5f6fa;
  border-radius: 16rpx;
  padding: 20rpx;
  font-size: 28rpx;
  color: #333;
  box-sizing: border-box;
}

.char-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: #ccc;
  margin-top: 10rpx;
}

.submit-area {
  padding: 20rpx 0;

  .submit-btn {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: #fff;
    border-radius: 48rpx;
    height: 96rpx;
    line-height: 96rpx;
    font-size: 32rpx;
    font-weight: 600;
    border: none;

    &[disabled] {
      opacity: 0.6;
    }
  }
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
