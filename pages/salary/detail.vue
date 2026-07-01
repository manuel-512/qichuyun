<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view v-if="loading" class="loading-text"><text>加载中...</text></view>
    <template v-else-if="salary">
      <!-- 实发金额 -->
      <view class="total-card">
        <text class="total-label">实发工资</text>
        <text class="total-amount">¥{{ formatMoney(salary.netSalary) }}</text>
        <text class="total-month">{{ salary.month || '-' }}</text>
      </view>

      <!-- 收入明细 -->
      <view class="detail-card">
        <text class="card-title">收入项</text>
        <view class="detail-row"><text class="label">基本工资</text><text class="value">¥{{ formatMoney(salary.baseSalary) }}</text></view>
        <view class="detail-row"><text class="label">考勤工资</text><text class="value">¥{{ formatMoney(salary.attendanceSalary) }}</text></view>
        <view class="detail-row"><text class="label">加班工资</text><text class="value">¥{{ formatMoney(salary.overtimePay) }}</text></view>
      </view>

      <!-- 扣除明细 -->
      <view class="detail-card">
        <text class="card-title">扣除项</text>
        <view class="detail-row"><text class="label">考勤扣款</text><text class="value deduct">-¥{{ formatMoney(salary.attendanceDeduction) }}</text></view>
        <view class="detail-row"><text class="label">社保个人</text><text class="value deduct">-¥{{ formatMoney(salary.socialInsurance) }}</text></view>
        <view class="detail-row"><text class="label">公积金</text><text class="value deduct">-¥{{ formatMoney(salary.housingFund) }}</text></view>
        <view class="detail-row"><text class="label">个人所得税</text><text class="value deduct">-¥{{ formatMoney(salary.tax) }}</text></view>
        <view class="detail-row"><text class="label">综合扣款</text><text class="value deduct">-¥{{ formatMoney(salary.totalDeduction) }}</text></view>
      </view>

      <!-- 出勤信息 -->
      <view class="detail-card">
        <text class="card-title">出勤信息</text>
        <view class="detail-row"><text class="label">应出勤</text><text class="value">{{ salary.requiredDays || '-' }}天</text></view>
        <view class="detail-row"><text class="label">实际出勤</text><text class="value">{{ salary.actualDays || '-' }}天</text></view>
        <view class="detail-row"><text class="label">迟到次数</text><text class="value">{{ salary.lateCount || 0 }}次</text></view>
        <view class="detail-row"><text class="label">早退次数</text><text class="value">{{ salary.earlyLeaveCount || 0 }}次</text></view>
        <view class="detail-row"><text class="label">缺卡次数</text><text class="value">{{ salary.missedPunchCount || 0 }}次</text></view>
        <view class="detail-row"><text class="label">缺勤天数</text><text class="value">{{ salary.absentDays || 0 }}天</text></view>
        <view class="detail-row"><text class="label">发放状态</text><text class="value">{{ salary.statusText }}</text></view>
      </view>
    </template>
    <view v-else class="loading-text"><text>暂无工资数据</text></view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onPullDownRefresh, onLoad } from '@dcloudio/uni-app'
import { getPersonalReport, getSalary } from '@/api/salary'
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()
const loading = ref(true)
const salary = ref(null)
const SALARY_STATUS_MAP = { '0': '已发放', '1': '已作废' }

function toNumber(v) {
  if (v === null || v === undefined || v === '') return 0
  const num = Number(v)
  return Number.isNaN(num) ? 0 : num
}

function formatMoney(v) {
  if (v === null || v === undefined || v === '') return '0.00'
  return Number(v).toFixed(2)
}

function normalizeSalary(data) {
  if (!data) return null
  const attendanceDeduction = toNumber(data.attendanceDeduction)
  const socialInsurance = toNumber(data.socialInsurance)
  const housingFund = toNumber(data.housingFund)
  const tax = toNumber(data.tax)
  return {
    ...data,
    baseSalary: toNumber(data.baseSalary),
    attendanceSalary: toNumber(data.attendanceSalary),
    overtimePay: toNumber(data.overtimePay),
    attendanceDeduction,
    socialInsurance,
    housingFund,
    tax,
    requiredDays: toNumber(data.requiredDays),
    actualDays: toNumber(data.actualDays),
    lateCount: toNumber(data.lateCount),
    earlyLeaveCount: toNumber(data.earlyLeaveCount),
    missedPunchCount: toNumber(data.missedPunchCount),
    absentDays: toNumber(data.absentDays),
    netSalary: toNumber(data.netSalary),
    totalDeduction: attendanceDeduction + socialInsurance + housingFund + tax,
    statusText: SALARY_STATUS_MAP[String(data.status)] || '处理中'
  }
}

async function loadDetail(id) {
  loading.value = true
  try {
    const res = await getSalary(id)
    if (res.code === 200 && res.data) {
      salary.value = normalizeSalary(res.data)
      return
    }
    salary.value = null
  } catch (e) {
    console.error('加载工资详情失败', e)
    salary.value = null
  } finally {
    loading.value = false
  }
}

async function loadDetailByMonth(employeeId, month) {
  loading.value = true
  try {
    const res = await getPersonalReport(employeeId)
    if (res.code !== 200) {
      salary.value = null
      return
    }
    const list = Array.isArray(res.data) ? res.data : []
    const target = list.find(item => item.month === month)
    salary.value = target ? normalizeSalary(target) : null
  } catch (e) {
    console.error('按月份加载工资详情失败', e)
    salary.value = null
  } finally {
    loading.value = false
  }
}

onLoad((options) => {
  const id = options.id
  const month = options.month
  const employeeId = options.employeeId || userStore.id
  if (id) {
    loadDetail(id)
    return
  }
  if (month && employeeId) {
    loadDetailByMonth(employeeId, month)
    return
  }
  loading.value = false
})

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
