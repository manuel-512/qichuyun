<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部操作区 -->
    <view class="action-bar">
      <!-- 员工选择器 (仅总经理或管理员可见) -->
      <view class="filter-pill" v-if="isManager" @click="openEmployeePicker">
        <text class="pill-label">员工：</text>
        <text class="pill-value">{{ currentEmployee.name || '全部' }}</text>
        <text class="pill-arrow">▾</text>
      </view>
      <view class="spacer"></view>
      <!-- 月份选择器 -->
      <picker mode="date" fields="month" :value="currentDateStr" @change="onMonthChange">
        <view class="filter-pill">
          <text class="pill-value">{{ formatMonthText(currentDateStr) }}</text>
          <text class="pill-arrow">▾</text>
        </view>
      </picker>
    </view>

    <!-- 主卡片：实发工资 -->
    <view class="master-card-wrap">
      <view class="master-card-bg"></view>
      <view class="master-card">
        <view class="mc-title">{{ formatMonthText(currentDateStr) }} 实发工资</view>
        <view class="mc-amount">
          <text class="symbol">¥</text> 
          <text class="num">{{ formatNumber(currentSalary.actualSalary) }}</text>
        </view>
        <view class="mc-status">
          <text>{{ currentSalary.payStatus || '待发放' }}</text>
        </view>
      </view>
    </view>

    <!-- 2x2 模块化数据方阵 -->
    <view class="grid-container">
      <!-- 基本工资 -->
      <view class="grid-item">
        <view class="g-label">基本工资</view>
        <view class="g-value">¥ {{ formatNumber(currentSalary.baseSalary) }}</view>
      </view>
      <!-- 绩效奖金 -->
      <view class="grid-item">
        <view class="g-label">绩效奖金</view>
        <view class="g-value green">¥ {{ formatNumber(currentSalary.performanceBonus) }}</view>
        <view class="indicator green" v-if="currentSalary.performanceRate">
          ↑ {{ currentSalary.performanceRate }}
        </view>
      </view>
      <!-- 加班补贴 -->
      <view class="grid-item">
        <view class="g-label">加班补贴</view>
        <view class="g-value">¥ {{ formatNumber(currentSalary.overtimeAllowance) }}</view>
      </view>
      <!-- 五险一金 -->
      <view class="grid-item">
        <view class="g-label">五险一金</view>
        <view class="g-value red">-¥ {{ formatNumber(currentSalary.socialDeduction) }}</view>
      </view>
    </view>

    <!-- 近6月趋势微图表 -->
    <view class="trend-card">
      <view class="tc-header">近6月趋势</view>
      <view class="chart-container">
        <view class="bar-col" v-for="(item, index) in trendData" :key="index">
          <!-- bar height map to value, max height 200rpx -->
          <view class="bar-wrap">
            <view class="bar-fill" 
                  :class="{ active: index === trendData.length - 1 }" 
                  :style="{ height: getBarHeight(item.value) + '%' }">
            </view>
          </view>
          <view class="bar-label" :class="{ active: index === trendData.length - 1 }">{{ item.month }}</view>
        </view>
      </view>
    </view>

    <!-- 员工选择弹窗（总经理视角） -->
    <uni-popup ref="employeePopup" type="bottom" background-color="#F5F5F7">
      <view class="popup-header">
        <text class="cancel" @click="closeEmployeePicker">取消</text>
        <text class="title">选择员工</text>
        <text class="confirm" @click="confirmEmployeePicker">确定</text>
      </view>
      <view class="popup-body">
        <picker-view :value="[employeeIndex]" @change="e => tempEmployeeIndex = e.detail.value[0]" class="picker-view">
          <picker-view-column>
            <view class="picker-item" v-for="(emp, i) in employeeList" :key="emp.id">{{ emp.name }}</view>
          </picker-view-column>
        </picker-view>
      </view>
    </uni-popup>

  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()
const employeePopup = ref(null)

// 权限判定: 假设 roles 中包含 admin / default 或是特定权限
const isManager = computed(() => {
  const roles = userStore.roles || []
  return roles.includes('admin') || roles.includes('manager') || roles.includes('boss') || true // 暂时默认开启用于演示
})

// 时间状态
const now = new Date()
const currentDateStr = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)

// 数据模型
const currentSalary = ref({
  baseSalary: 8000,
  performanceBonus: 3200,
  performanceRate: '12%',
  overtimeAllowance: 1800,
  socialDeduction: 1420,
  actualSalary: 12580,
  payStatus: '已于 1月15日 发放至工商银行 ****6789'
})

const trendData = ref([
  { month: '8月', value: 10000 },
  { month: '9月', value: 11000 },
  { month: '10月', value: 10500 },
  { month: '11月', value: 11500 },
  { month: '12月', value: 12000 },
  { month: '1月', value: 12580 },
])

// 员工选择器 (Mock Data)
const employeeList = ref([
  { id: '', name: '全部' },
  { id: '1', name: '李明' },
  { id: '2', name: '王强' },
  { id: '3', name: '张磊' }
])
const currentEmployee = ref(employeeList.value[0])
const employeeIndex = ref(0)
const tempEmployeeIndex = ref(0)

function formatMonthText(dateStr) {
  if (!dateStr) return ''
  const parts = dateStr.split('-')
  const y = parseInt(parts[0])
  const m = parseInt(parts[1])
  if (y === now.getFullYear()) {
    return `${m}月`
  }
  return `${y}年${m}月`
}

function formatNumber(num) {
  if (num === null || num === undefined) return '0'
  return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ",")
}

function getBarHeight(val) {
  const max = Math.max(...trendData.value.map(item => item.value)) || 1
  let percent = (val / max) * 95
  return percent < 10 ? 10 : percent
}

function onMonthChange(e) {
  currentDateStr.value = e.detail.value
  loadData()
}

function openEmployeePicker() {
  if (employeePopup.value) employeePopup.value.open()
}

function closeEmployeePicker() {
  if (employeePopup.value) employeePopup.value.close()
}

function confirmEmployeePicker() {
  employeeIndex.value = tempEmployeeIndex.value
  currentEmployee.value = employeeList.value[employeeIndex.value]
  closeEmployeePicker()
  loadData()
}

function loadData() {
  uni.showLoading({ title: '加载中...' })
  setTimeout(() => {
    uni.hideLoading()
    // 简单模拟重新请求后数据变化
    const factor = Math.random() * 0.2 + 0.9 
    currentSalary.value.actualSalary = Math.floor(12580 * factor)
    currentSalary.value.baseSalary = 8000
    currentSalary.value.performanceBonus = Math.floor(3200 * factor)
    currentSalary.value.performanceRate = Math.floor(Math.random() * 20) + '%'
    currentSalary.value.overtimeAllowance = Math.floor(1800 * factor)
    currentSalary.value.socialDeduction = 1420
    
    const monthStrs = currentDateStr.value.split('-')
    const mStr = parseInt(monthStrs[1]) + '月'
    trendData.value[5] = { month: mStr, value: currentSalary.value.actualSalary }
  }, 400)
}

onLoad(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding: 24rpx;
  padding-bottom: 60rpx;
}

/* 顶部操作区 */
.action-bar {
  display: flex;
  align-items: center;
  margin-bottom: 24rpx;
  padding: 0 8rpx;
  
  .spacer { flex: 1; }
  
  .filter-pill {
    display: flex;
    align-items: center;
    background: var(--bg-card);
    height: 64rpx;
    padding: 0 32rpx;
    border-radius: 32rpx;
    box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.03);
    transition: transform 0.1s;
    
    &:active { transform: scale(0.96); }
    
    .pill-label { font-size: 26rpx; color: var(--text-label); }
    .pill-value { font-size: 28rpx; color: var(--text-title); font-weight: 600; margin-right: 8rpx; }
    .pill-arrow { font-size: 24rpx; color: var(--text-muted); }
  }
}

/* 主卡片（叠层设计） */
.master-card-wrap {
  position: relative;
  margin-bottom: 32rpx;
  margin-top: 10rpx;
  
  .master-card-bg {
    position: absolute;
    top: -12rpx;
    left: 20rpx;
    right: 20rpx;
    height: 80rpx;
    background: var(--brand);
    border-radius: 40rpx;
    z-index: 0;
  }
  
  .master-card {
    position: relative;
    z-index: 1;
    background: var(--bg-card);
    border-radius: 40rpx;
    padding: 48rpx 32rpx;
    text-align: center;
    box-shadow: 0 12rpx 32rpx rgba(0,0,0,0.04);
    
    .mc-title {
      font-size: 28rpx;
      color: var(--text-label);
      font-weight: 600;
      margin-bottom: 16rpx;
    }
    
    .mc-amount {
      display: flex;
      justify-content: center;
      align-items: baseline;
      color: var(--text-title);
      margin-bottom: 32rpx;
      
      .symbol { font-size: 48rpx; font-weight: 600; margin-right: 8rpx; }
      .num { font-size: 80rpx; font-weight: 700; letter-spacing: -2rpx; }
    }
    
    .mc-status {
      display: inline-block;
      background: var(--bg-inset);
      padding: 12rpx 28rpx;
      border-radius: 40rpx;
      
      text { font-size: 24rpx; color: var(--text-label); font-weight: 500; }
    }
  }
}

/* 2x2 网格 */
.grid-container {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24rpx;
  margin-bottom: 32rpx;
}

.grid-item {
  background: var(--bg-card);
  border-radius: 32rpx;
  padding: 32rpx;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);
  position: relative;
  
  .g-label {
    font-size: 26rpx;
    color: var(--text-label);
    font-weight: 600;
    margin-bottom: 16rpx;
  }
  
  .g-value {
    font-size: 40rpx;
    font-weight: 700;
    color: var(--text-title);
    
    &.green { color: var(--success); }
    &.red { color: var(--error); }
  }
  
  .indicator {
    position: absolute;
    right: 24rpx;
    bottom: 32rpx;
    font-size: 22rpx;
    font-weight: 600;
    
    &.green { color: var(--success); }
    &.red { color: var(--error); }
  }
}

/* 近6月趋势 */
.trend-card {
  background: var(--bg-card);
  border-radius: 40rpx;
  padding: 40rpx 32rpx;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);
  
  .tc-header {
    font-size: 30rpx;
    font-weight: 700;
    color: var(--text-title);
    margin-bottom: 40rpx;
  }
  
  .chart-container {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    height: 240rpx;
    padding: 0 10rpx;
  }
  
  .bar-col {
    display: flex;
    flex-direction: column;
    align-items: center;
    width: 60rpx;
    
    .bar-wrap {
      height: 180rpx;
      width: 100%;
      display: flex;
      align-items: flex-end;
      margin-bottom: 16rpx;
    }
    
    .bar-fill {
      width: 100%;
      background: var(--bg-inset);
      border-radius: 12rpx;
      transition: height 0.6s cubic-bezier(0.4, 0, 0.2, 1);
      
      &.active {
        background: var(--brand);
        box-shadow: 0 8rpx 16rpx rgba(15, 23, 42, 0.2);
      }
    }
    
    .bar-label {
      font-size: 24rpx;
      color: var(--text-muted);
      font-weight: 600;
      
      &.active {
        color: var(--text-title);
        font-weight: 700;
      }
    }
  }
}

/* 弹窗样式 */
.popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 30rpx 40rpx;
  background: var(--bg-card);
  border-top-left-radius: 32rpx;
  border-top-right-radius: 32rpx;
  border-bottom: 2rpx solid var(--border-light);
  
  .cancel { font-size: 30rpx; color: var(--text-label); }
  .title { font-size: 32rpx; font-weight: 700; color: var(--text-title); }
  .confirm { font-size: 30rpx; color: var(--text-title); font-weight: 700; }
}
.popup-body {
  background: var(--bg-card);
  height: 500rpx;
}
.picker-view {
  width: 100%;
  height: 100%;
}
.picker-item {
  line-height: 88rpx;
  text-align: center;
  font-size: 32rpx;
  color: var(--text-title);
  font-weight: 500;
}
</style>
