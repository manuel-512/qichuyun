<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view v-if="!salary.id" class="loading-text"><text>加载中...</text></view>
    <template v-else>
      <!-- 实发金额 -->
      <view class="total-card">
        <text class="total-label">实发工资</text>
        <text class="total-amount">¥{{ formatMoney(salary.actualSalary || salary.netSalary) }}</text>
        <text class="total-month">{{ salary.month || salary.salaryMonth }}</text>
      </view>

      <!-- 收入明细 -->
      <view class="detail-card">
        <text class="card-title">收入项</text>
        <view class="detail-row"><text class="label">基本工资</text><text class="value">¥{{ formatMoney(salary.baseSalary) }}</text></view>
        <view class="detail-row"><text class="label">岗位工资</text><text class="value">¥{{ formatMoney(salary.positionSalary || salary.postSalary) }}</text></view>
        <view class="detail-row"><text class="label">绩效奖金</text><text class="value">¥{{ formatMoney(salary.performanceBonus || salary.meritPay) }}</text></view>
        <view class="detail-row"><text class="label">全勤奖</text><text class="value">¥{{ formatMoney(salary.fullAttendanceBonus) }}</text></view>
        <view class="detail-row"><text class="label">其他补贴</text><text class="value">¥{{ formatMoney(salary.otherAllowance || salary.otherSubsidy) }}</text></view>
      </view>

      <!-- 扣除明细 -->
      <view class="detail-card">
        <text class="card-title">扣除项</text>
        <view class="detail-row"><text class="label">迟到扣款</text><text class="value deduct">-¥{{ formatMoney(salary.lateDeduction) }}</text></view>
        <view class="detail-row"><text class="label">早退扣款</text><text class="value deduct">-¥{{ formatMoney(salary.earlyLeaveDeduction) }}</text></view>
        <view class="detail-row"><text class="label">缺勤扣款</text><text class="value deduct">-¥{{ formatMoney(salary.absentDeduction) }}</text></view>
        <view class="detail-row"><text class="label">请假扣款</text><text class="value deduct">-¥{{ formatMoney(salary.leaveDeduction) }}</text></view>
        <view class="detail-row"><text class="label">社保个人</text><text class="value deduct">-¥{{ formatMoney(salary.socialInsurance) }}</text></view>
        <view class="detail-row"><text class="label">公积金</text><text class="value deduct">-¥{{ formatMoney(salary.housingFund) }}</text></view>
        <view class="detail-row"><text class="label">个人所得税</text><text class="value deduct">-¥{{ formatMoney(salary.personalTax || salary.incomeTax) }}</text></view>
      </view>

      <!-- 出勤信息 -->
      <view class="detail-card">
        <text class="card-title">出勤信息</text>
        <view class="detail-row"><text class="label">应出勤</text><text class="value">{{ salary.requiredDays || '-' }}天</text></view>
        <view class="detail-row"><text class="label">实际出勤</text><text class="value">{{ salary.actualDays || salary.attendanceDays || '-' }}天</text></view>
        <view class="detail-row"><text class="label">迟到次数</text><text class="value">{{ salary.lateTimes || 0 }}次</text></view>
        <view class="detail-row"><text class="label">早退次数</text><text class="value">{{ salary.earlyLeaveTimes || 0 }}次</text></view>
        <view class="detail-row"><text class="label">请假天数</text><text class="value">{{ salary.leaveDays || 0 }}天</text></view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onPullDownRefresh, onLoad } from '@dcloudio/uni-app'
import { getSalary } from '@/api/salary'

const salary = ref({})
function formatMoney(v) { if (!v && v !== 0) return '0.00'; return Number(v).toFixed(2) }

async function loadDetail(id) {
  try {
    const res = await getSalary(id)
    if (res.code === 200 && res.data) salary.value = res.data
  } catch (e) { console.error('加载工资详情失败', e) }
}

onLoad((options) => { if (options.id) loadDetail(options.id) })

onPullDownRefresh(() => { uni.stopPullDownRefresh() })
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base); padding-bottom: 40rpx; }
.loading-text { text-align: center; padding: 100rpx 0; color: var(--text-muted); font-size: 28rpx; }

.total-card {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  margin: 20rpx 30rpx; border-radius: 24rpx; padding: 50rpx 40rpx; text-align: center;
  .total-label { font-size: 26rpx; color: rgba(255,255,255,0.8); display: block; }
  .total-amount { font-size: 56rpx; font-weight: 700; color: #fff; margin: 12rpx 0; display: block; }
  .total-month { font-size: 24rpx; color: rgba(255,255,255,0.7); display: block; }
}

.detail-card {
  background: var(--bg-card); margin: 20rpx 30rpx; border-radius: 24rpx; padding: 28rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.05);
  .card-title { font-size: 30rpx; font-weight: 600; color: var(--text-title); margin-bottom: 16rpx; display: block; }
  .detail-row { display: flex; justify-content: space-between; padding: 10rpx 0;
    .label { font-size: 26rpx; color: var(--text-muted); }
    .value { font-size: 26rpx; color: var(--text-body); &.deduct { color: var(--error); } }
  }
}
</style>
