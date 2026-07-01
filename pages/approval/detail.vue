<template>
  <view class="approval-container" :class="{'dark-mode': $isDark}">
    <!-- 自定义导航栏 (透明/沉浸) -->
    <view class="custom-nav" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-content">
        <view class="nav-left" @click="handleBack">
          <text class="back-icon">‹</text>
        </view>
        <view class="nav-title">{{ pageTitle }}</view>
        <view class="nav-right"></view>
      </view>
    </view>

    <!-- 加载中状态 -->
    <view v-if="loading" class="loading-wrap">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 加载失败 -->
    <view v-else-if="loadError" class="error-wrap">
      <text class="error-icon">⚠️</text>
      <text class="error-text">{{ loadError }}</text>
      <view class="retry-btn" @click="fetchDetail">重新加载</view>
    </view>

    <!-- 滚动内容区 -->
    <scroll-view v-else scroll-y class="main-scroll" :style="{ height: scrollHeight }">
      
      <!-- 1. 顶部状态卡片 (艺术印章 & 沉浸感) -->
      <view class="status-card">
        <view class="status-header">
          <text class="submitter-name">{{ detail.employeeName || '未知' }} 提交的{{ detail.typeName }}</text>
        </view>
        <view class="company-name">
          <text class="cp-icon">🏢</text>
          <text>{{ detail.deptName || '未知部门' }}</text>
        </view>
        <view class="approval-sn">
          <text>申请时间：{{ detail.applyTime || '—' }}</text>
        </view>
        
        <!-- 琉璃艺术印章 -->
        <view class="art-stamp" :class="stampClass">
          <view class="stamp-inner">
            <text class="stamp-text">{{ statusLabel }}</text>
          </view>
        </view>

        <view class="status-text" :class="statusTextClass">
          {{ statusLabel }}
        </view>
      </view>

      <!-- 2. 核心详情卡片 -->
      <view class="detail-card">
        <view class="card-title">申请详情</view>
        
        <view class="detail-inner-box">
          <view class="inner-header">
            <text class="inner-title">{{ detail.typeName }} {{ detail.duration || '' }}</text>
          </view>
          
          <!-- 时间流向图 -->
          <view class="time-flow" v-if="detail.startTime">
            <view class="flow-track">
              <view class="flow-dot top"></view>
              <view class="flow-line"></view>
              <view class="flow-dot bottom"></view>
            </view>
            <view class="flow-texts">
              <text class="flow-time">{{ detail.startTime }}</text>
              <text class="flow-time">{{ detail.endTime || '—' }}</text>
            </view>
          </view>

          <!-- 补卡类型 - 只有单个时间 -->
          <view class="single-time" v-if="!detail.startTime && detail.clockTime">
            <text class="flow-time">补卡时间：{{ detail.clockTime }}</text>
          </view>
        </view>

        <!-- 详情字段列表 -->
        <view class="detail-section" v-if="applicationDetailRows.length">
          <view
            class="detail-row"
            v-for="row in applicationDetailRows"
            :key="'app-' + row.label"
          >
            <text class="row-label">{{ row.label }}</text>
            <text class="row-value" :class="row.className">{{ row.value }}</text>
          </view>
        </view>

        <view class="detail-section approval-detail-section" v-if="approvalDetailRows.length">
          <view class="section-subtitle">审批详情</view>
          <view
            class="detail-row"
            v-for="row in approvalDetailRows"
            :key="'approval-' + row.label"
          >
            <text class="row-label">{{ row.label }}</text>
            <text class="row-value" :class="row.className">{{ row.value }}</text>
          </view>
        </view>
      </view>

      <!-- 3. 审批流程 (悬浮头像与呼吸点) -->
      <view class="workflow-card">
        <view class="card-title">审批流程</view>
        
        <view class="timeline">
          <!-- 发起人节点 -->
          <view class="timeline-node">
            <view class="avatar-box">
              <view class="node-avatar text-avatar" :style="{ background: '#3B82F6' }">{{ (detail.employeeName || '?').substring(0,1) }}</view>
              <view class="node-status pass">✓</view>
            </view>
            <view class="node-info">
              <view class="node-top">
                <text class="node-action">发起申请</text>
                <text class="node-time">{{ formatShortTime(detail.applyTime || detail.createTime) }}</text>
              </view>
              <text class="node-person">{{ detail.employeeName || '申请人' }}</text>
            </view>
          </view>

          <view class="timeline-line"></view>

          <!-- 审批人节点 -->
          <view class="timeline-node">
            <view class="avatar-box">
              <view class="node-avatar text-avatar" :style="{ background: approvalNodeColor }">{{ approvalNodeIcon }}</view>
              <view class="node-status" :class="approvalNodeStatus">{{ approvalNodeStatusIcon }}</view>
            </view>
            <view class="node-info">
              <view class="node-top">
                <text class="node-action">{{ approvalNodeTitle }}</text>
                <text class="node-time">{{ formatShortTime(detail.approveTime || detail.approvalTime || detail.updateTime) }}</text>
              </view>
              <text class="node-person">{{ approvalNodeDesc }}</text>
            </view>
          </view>
        </view>
      </view>

      <view style="height: 180rpx;"></view>
    </scroll-view>

    <!-- 底部操作栏 - 根据角色和状态动态显示 -->
    <view class="glass-bottom-bar" v-if="!loading && !loadError">
      <!-- 待审批 + 当前用户是审批角色 → 显示通过/拒绝按钮 -->
      <template v-if="Number(detail.status) === 0 && canApprove">
        <view class="approve-bar">
          <view class="reject-btn" @click="handleReject">
            <text class="btn-text">拒绝</text>
          </view>
          <view class="approve-btn" @click="handleApprove">
            <text class="btn-text">通过</text>
          </view>
        </view>
      </template>
      <!-- 待审批 + 申请人本人 → 显示撤销按钮 -->
      <template v-else-if="Number(detail.status) === 0 && isOwner && currentType !== 'makeup'">
        <view class="approve-bar">
          <view class="cancel-btn" @click="handleCancel">
            <text class="btn-text">撤销申请</text>
          </view>
        </view>
      </template>
      <!-- 其他状态 → 显示状态信息 -->
      <template v-else>
        <view class="status-bar-info">
          <text class="status-bar-text">{{ statusLabel }}</text>
        </view>
      </template>
    </view>

    <!-- 拒绝原因弹窗 -->
    <view class="modal-mask" v-if="showRejectModal" @click="showRejectModal = false">
      <view class="modal-box" @click.stop>
        <view class="modal-title">请输入拒绝原因</view>
        <textarea class="modal-textarea" v-model="rejectReason" placeholder="请填写拒绝原因（必填）" maxlength="200"></textarea>
        <view class="modal-btns">
          <view class="modal-btn cancel" @click="showRejectModal = false">取消</view>
          <view class="modal-btn confirm" @click="confirmReject">确定拒绝</view>
        </view>
      </view>
    </view>

  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { useNotificationStore } from '@/store/modules/notification'
import { getLeave, approveLeave, rejectLeave, cancelLeave } from '@/api/leave'
import { getMakeup, approveMakeup, rejectMakeup } from '@/api/makeup'
import { getDayoff, approveDayoff, rejectDayoff, cancelDayoff } from '@/api/dayoff'
import { markMessageRead } from '@/api/dashboard'
import { isApprover, isGM, isAdminDeptApprover } from '@/utils/permission'
import { STATUS_MAP, LEAVE_TYPE_MAP } from '@/constants/roles'

const userStore = useUserStore()
const notificationStore = useNotificationStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const scrollHeight = computed(() => `calc(100vh - ${statusBarHeight.value + 44}px - 0rpx)`)

// 页面参数
const currentId = ref('')
const currentType = ref('')
const currentSource = ref('')

// 数据
const detail = ref({})
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)

// 拒绝弹窗
const showRejectModal = ref(false)
const rejectReason = ref('')

// 页面标题
const pageTitle = computed(() => {
  const map = { leave: '请假详情', makeup: '补卡详情', dayoff: '调休详情' }
  return map[currentType.value] || '审批详情'
})

// 状态
const statusLabel = computed(() => {
  const s = Number(detail.value.status)
  return STATUS_MAP[s]?.label || '未知'
})
const stampClass = computed(() => {
  const s = Number(detail.value.status)
  if (s === 1) return 'passed'
  if (s === 2) return 'rejected'
  return 'pending'
})
const statusTextClass = computed(() => {
  const s = Number(detail.value.status)
  if (s === 1) return 'text-green'
  if (s === 2) return 'text-red'
  return 'text-orange'
})

// 是否是申请人本人
const isOwner = computed(() => {
  return detail.value.employeeId && String(detail.value.employeeId) === String(userStore.id)
})

// 是否可以审批（角色检查 + 特殊逻辑）
const canApprove = computed(() => {
  if (!isApprover()) return false

  if (currentType.value === 'leave' || currentType.value === 'dayoff') {
    if (needsGeneralManagerApproval(detail.value)) {
      return isGM()
    }
    return isAdminDeptApprover()
  }
  return true
})

const applicationDetailRows = computed(() => {
  const d = detail.value || {}
  return compactRows([
    { label: '申请类型', value: d.typeName },
    { label: '申请人', value: d.employeeName },
    { label: '所在部门', value: d.deptName },
    { label: '申请时间', value: d.applyTime || d.createTime },
    { label: currentType.value === 'makeup' ? '补卡时间' : '时间范围', value: d.timeRangeText || d.clockTime },
    { label: '申请天数', value: currentType.value !== 'makeup' ? d.duration : '' },
    { label: '请假类型', value: currentType.value === 'leave' ? d.leaveTypeName : '' },
    { label: '调休类型', value: currentType.value === 'dayoff' ? d.dayOffTypeName : '' },
    { label: '额度类型', value: currentType.value === 'dayoff' ? d.quotaTypeName : '' },
    { label: '打卡类型', value: currentType.value === 'makeup' ? d.clockTypeName : '' },
    { label: '本月已补卡', value: currentType.value === 'makeup' && d.monthCount != null ? `${d.monthCount}次` : '' },
    { label: '特批原因', value: currentType.value === 'makeup' ? d.specialReason : '' },
    { label: '事由', value: d.reason }
  ])
})

const approvalDetailRows = computed(() => {
  const d = detail.value || {}
  return compactRows([
    { label: '审批状态', value: statusLabel.value, className: statusTextClass.value },
    { label: '审批节点', value: approvalNodeTitle.value },
    { label: '审批人', value: d.approverName || (Number(d.status) === 0 ? '待审批' : ''), className: 'approver-text' },
    { label: '审批时间', value: Number(d.status) === 0 ? '待审批' : (d.approveTime || d.approvalTime) },
    { label: '审批意见', value: d.approvalComment || d.approveRemark },
    { label: '拒绝原因', value: d.rejectReason, className: 'reject-text' }
  ])
})

function needsGeneralManagerApproval(row) {
  const value = row?.needGeneralManagerApproval
  if (value === true || value === 'true' || value === 1 || value === '1') return true
  if (value === false || value === 'false' || value === 0 || value === '0') return false
  const days = Number(currentType.value === 'leave' ? row?.leaveDays : row?.dayOffDays)
  return Number.isFinite(days) && days >= 3
}

// 审批流程节点计算
const approvalNodeColor = computed(() => {
  const s = Number(detail.value.status)
  if (s === 1) return '#10B981'
  if (s === 2) return '#EF4444'
  return '#F59E0B'
})
const approvalNodeIcon = computed(() => {
  if (detail.value.approverName) return detail.value.approverName.substring(0, 1)
  return '审'
})
const approvalNodeStatus = computed(() => {
  const s = Number(detail.value.status)
  if (s === 1) return 'pass'
  if (s === 2) return 'reject'
  return 'waiting'
})
const approvalNodeStatusIcon = computed(() => {
  const s = Number(detail.value.status)
  if (s === 1) return '✓'
  if (s === 2) return '✕'
  return '…'
})
const approvalNodeTitle = computed(() => {
  if (currentType.value === 'leave' || currentType.value === 'dayoff') {
    return needsGeneralManagerApproval(detail.value) ? '总经理审批' : '行政部审批'
  }
  return '审批'
})
const approvalNodeDesc = computed(() => {
  const s = Number(detail.value.status)
  const name = detail.value.approverName || '审批人'
  if (s === 0) return '等待审批中...'
  if (s === 1) return `${name} (已同意)`
  if (s === 2) return `${name} (已拒绝)`
  return name
})

// 格式化短时间
function formatShortTime(timeStr) {
  if (!timeStr) return ''
  try {
    return timeStr.substring(5, 16) // MM-DD HH:mm
  } catch (e) {
    return timeStr
  }
}

function compactRows(rows) {
  return rows.filter(row => !isBlank(row.value)).map(row => ({
    ...row,
    value: String(row.value)
  }))
}

function isBlank(value) {
  return value === undefined || value === null || value === ''
}

function formatDays(days, fallback = '') {
  if (isBlank(days)) return fallback
  const value = Number(days)
  if (!Number.isFinite(value)) return String(days)
  return `${value % 1 === 0 ? value.toFixed(0) : value}天`
}

function getPeriodName(period) {
  const map = { 1: '上午', 2: '下午', 3: '全天' }
  return map[Number(period)] || ''
}

function appendPeriod(date, period) {
  const periodName = getPeriodName(period)
  return periodName ? `${date} ${periodName}` : date
}

function joinDateRange(start, end, startPeriod, endPeriod) {
  if (!start && !end) return ''
  if (start && end && start !== end) {
    return `${appendPeriod(start, startPeriod)} 至 ${appendPeriod(end, endPeriod)}`
  }
  return appendPeriod(start || end, startPeriod || endPeriod)
}

function getDayOffTypeName(type) {
  return Number(type) === 2 ? '半天' : '全天'
}

function getClockTypeName(type) {
  const map = { 1: '上班打卡', 2: '下班打卡' }
  return map[Number(type)] || ''
}

function joinClockTime(date, time) {
  if (!date && !time) return ''
  return [date, time].filter(Boolean).join(' ')
}

// 获取详情数据
async function fetchDetail() {
  if (!currentId.value || !currentType.value) {
    loadError.value = '缺少必要参数'
    loading.value = false
    return
  }
  
  loading.value = true
  loadError.value = ''
  
  try {
    let res
    switch (currentType.value) {
      case 'leave':
        res = await getLeave(currentId.value)
        break
      case 'makeup':
        res = await getMakeup(currentId.value)
        break
      case 'dayoff':
        res = await getDayoff(currentId.value)
        break
      default:
        loadError.value = '未知的申请类型'
        loading.value = false
        return
    }

    if (res.code === 200 && res.data) {
      mapDetail(res.data)
      // 申请人视角（source === 'notification'）：点击即标记已读
      // 审批人视角（source !== 'notification'）：不在此处标记，等审批操作后再标记
      if (currentSource.value === 'notification') {
        markMessageRead(currentType.value, currentId.value).then(() => {
          notificationStore.fetchUnreadCount()
          // 通知 App.vue 更新系统通知栏
          uni.$emit('refreshApprovalNotification')
        }).catch(err => {
          console.error('标记已读失败:', err)
        })
      }
    } else {
      loadError.value = res.msg || '获取详情失败'
    }
  } catch (e) {
    console.error('获取详情失败:', e)
    loadError.value = '网络请求失败，请重试'
  } finally {
    loading.value = false
  }
}

// 统一映射不同类型的数据到模板字段
function mapDetail(data) {
  const d = { ...data }
  
  switch (currentType.value) {
    case 'leave':
      d.typeName = '请假申请'
      d.leaveTypeName = LEAVE_TYPE_MAP[d.leaveType] || '请假'
      d.duration = formatDays(d.leaveDays)
      d.applyTime = d.applyTime || d.createTime
      d.timeRangeText = joinDateRange(d.startTime, d.endTime, d.startPeriod, d.endPeriod)
      d.approvalComment = d.approvalComment || d.approveRemark || ''
      d.approvalLevel = d.approvalLevel || 0
      break
    case 'makeup':
      d.typeName = '补卡申请'
      d.clockTypeName = getClockTypeName(d.clockType)
      d.clockTime = d.clockTime || joinClockTime(d.makeupDate, d.makeupTime) || ''
      d.startTime = null // 补卡无起止时间
      d.duration = ''
      d.applyTime = d.applyTime || d.createTime
      d.approvalComment = d.approvalComment || d.approveRemark || ''
      break
    case 'dayoff':
      d.typeName = '调休申请'
      d.startTime = d.dayOffDate || d.startTime || ''
      d.endTime = d.dayOffEndDate || d.endTime || d.dayOffDate || ''
      d.duration = formatDays(d.dayOffDays)
      d.timeRangeText = joinDateRange(d.startTime, d.endTime, d.startPeriod, d.endPeriod)
      d.dayOffTypeName = getDayOffTypeName(d.dayOffType)
      d.quotaTypeName = Number(d.quotaType || 1) === 2 ? '法定带薪假期' : '普通调休'
      d.applyTime = d.applyTime || d.createTime
      d.approvalComment = d.approveRemark || d.approvalComment || ''
      break
  }
  
  detail.value = d
}

// 审批通过
async function handleApprove() {
  if (submitting.value) return
  
  uni.showModal({
    title: '确认审批',
    content: '确定通过此申请吗？',
    success: async (res) => {
      if (res.confirm) {
        submitting.value = true
        try {
          let result
          switch (currentType.value) {
            case 'leave':
              result = await approveLeave(currentId.value, '')
              break
            case 'makeup':
              result = await approveMakeup(currentId.value)
              break
            case 'dayoff':
              result = await approveDayoff(currentId.value, '')
              break
          }
          if (result.code === 200) {
            uni.showToast({ title: '审批通过', icon: 'success' })
            // 审批操作后标记已读
            markMessageRead(currentType.value, currentId.value).then(() => {
              notificationStore.fetchUnreadCount()
              uni.$emit('refreshApprovalNotification')
            }).catch(err => {
              console.error('标记已读失败:', err)
            })
            setTimeout(() => fetchDetail(), 500)
          } else {
            uni.showToast({ title: result.msg || '操作失败', icon: 'none' })
          }
        } catch (e) {
          uni.showToast({ title: '网络错误', icon: 'none' })
        } finally {
          submitting.value = false
        }
      }
    }
  })
}

// 审批拒绝 - 打开弹窗
function handleReject() {
  rejectReason.value = ''
  showRejectModal.value = true
}

// 确认拒绝
async function confirmReject() {
  if (!rejectReason.value.trim()) {
    uni.showToast({ title: '请填写拒绝原因', icon: 'none' })
    return
  }
  if (submitting.value) return
  
  submitting.value = true
  showRejectModal.value = false
  
  try {
    let result
    switch (currentType.value) {
      case 'leave':
        result = await rejectLeave(currentId.value, rejectReason.value)
        break
      case 'makeup':
        result = await rejectMakeup(currentId.value, rejectReason.value)
        break
      case 'dayoff':
        result = await rejectDayoff(currentId.value, rejectReason.value)
        break
    }
    if (result.code === 200) {
      uni.showToast({ title: '已拒绝', icon: 'none' })
      // 审批操作后标记已读
      markMessageRead(currentType.value, currentId.value).then(() => {
        notificationStore.fetchUnreadCount()
        uni.$emit('refreshApprovalNotification')
      }).catch(err => {
        console.error('标记已读失败:', err)
      })
      setTimeout(() => fetchDetail(), 500)
    } else {
      uni.showToast({ title: result.msg || '操作失败', icon: 'none' })
    }
  } catch (e) {
    uni.showToast({ title: '网络错误', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

// 撤销申请
async function handleCancel() {
  uni.showModal({
    title: '撤销申请',
    content: '确定撤销此申请吗？撤销后不可恢复。',
    success: async (res) => {
      if (res.confirm) {
        submitting.value = true
        try {
          let result
          switch (currentType.value) {
            case 'leave':
              result = await cancelLeave(currentId.value)
              break
            case 'dayoff':
              result = await cancelDayoff(currentId.value)
              break
            default:
              uni.showToast({ title: '该类型不支持撤销', icon: 'none' })
              return
          }
          if (result.code === 200) {
            uni.showToast({ title: '已撤销', icon: 'success' })
            setTimeout(() => fetchDetail(), 500)
          } else {
            uni.showToast({ title: result.msg || '撤销失败', icon: 'none' })
          }
        } catch (e) {
          uni.showToast({ title: '网络错误', icon: 'none' })
        } finally {
          submitting.value = false
        }
      }
    }
  })
}

function handleBack() {
  uni.navigateBack({ delta: 1 })
}

// 页面加载
onLoad((options) => {
  console.log('approval/detail onLoad, options:', JSON.stringify(options))
  currentId.value = options.id || ''
  currentType.value = options.type || ''
  currentSource.value = options.source || ''
  console.log('currentId:', currentId.value, 'currentType:', currentType.value, 'currentSource:', currentSource.value)
  fetchDetail()
})
</script>

<style lang="scss" scoped>
.approval-container {
  min-height: 100vh;
  background: var(--bg-base);
  position: relative;
}

/* 加载 & 错误状态 */
.loading-wrap, .error-wrap {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  height: 60vh;
}
.loading-spinner {
  width: 60rpx; height: 60rpx; border: 4rpx solid var(--border); border-top-color: var(--info);
  border-radius: 50%; animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.loading-text { font-size: 28rpx; color: var(--text-muted); margin-top: 24rpx; }
.error-icon { font-size: 80rpx; margin-bottom: 16rpx; }
.error-text { font-size: 28rpx; color: var(--text-label); margin-bottom: 32rpx; }
.retry-btn {
  padding: 16rpx 48rpx; background: var(--info); color: var(--text-inverse); border-radius: 16rpx;
  font-size: 28rpx; font-weight: 600;
}

/* 自定义透明导航栏 */
.custom-nav {
  background: var(--bg-base);
  position: sticky;
  top: 0;
  z-index: 99;
}

.nav-content {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 32rpx;
  
  .nav-left {
    display: flex; align-items: center; width: 80rpx;
    .back-icon { font-size: 56rpx; color: var(--text-title); font-weight: 300; transform: translateY(-4rpx); }
  }
  
  .nav-title {
    font-size: 34rpx;
    font-weight: 600;
    color: var(--text-title);
  }
  
  .nav-right { width: 80rpx; }
}

.main-scroll {
  padding: 24rpx 32rpx;
  box-sizing: border-box;
}

/* 公共卡片样式 */
.status-card, .detail-card, .workflow-card {
  background: var(--bg-card);
  border-radius: 32rpx;
  padding: 40rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.02);
}

/* 顶部状态卡片 */
.status-card {
  position: relative;
  overflow: hidden;
  
  .submitter-name {
    font-size: 38rpx;
    font-weight: 800;
    color: var(--text-title);
    letter-spacing: 1rpx;
    margin-bottom: 16rpx;
    display: block;
  }
  
  .company-name {
    display: flex; align-items: center;
    font-size: 26rpx; color: var(--text-label); margin-bottom: 12rpx;
    .cp-icon { margin-right: 12rpx; font-size: 28rpx; }
  }
  
  .approval-sn {
    font-size: 24rpx; color: var(--text-muted); margin-bottom: 32rpx;
  }
  
  .status-text {
    font-size: 28rpx; font-weight: 700;
    &.text-green { color: var(--success); }
    &.text-orange { color: var(--warning); }
    &.text-red { color: var(--error); }
  }

  .art-stamp {
    position: absolute; right: -20rpx; top: 40rpx;
    transform: rotate(-15deg); opacity: 0.8;
    
    .stamp-inner {
      width: 160rpx; height: 160rpx; border-radius: 50%;
      border: 6rpx solid; display: flex; flex-direction: column;
      align-items: center; justify-content: center;
      background: rgba(255,255,255,0.9);
      .stamp-text { font-size: 30rpx; font-weight: 900; }
    }

    &.passed .stamp-inner { border-color: var(--success); color: var(--success); box-shadow: 0 0 20rpx rgba(16,185,129,0.1); }
    &.pending .stamp-inner { border-color: var(--warning); color: var(--warning); box-shadow: 0 0 20rpx rgba(245,158,11,0.1); }
    &.rejected .stamp-inner { border-color: var(--error); color: var(--error); box-shadow: 0 0 20rpx rgba(239,68,68,0.1); }
  }
}

/* 详情卡片 */
.card-title {
  font-size: 32rpx; font-weight: 700; color: var(--text-title); margin-bottom: 32rpx;
}

.detail-inner-box {
  background: var(--bg-input); border-radius: 24rpx; padding: 32rpx; margin-bottom: 32rpx;
  
  .inner-header {
    display: flex; justify-content: space-between; align-items: center; margin-bottom: 24rpx;
    .inner-title { font-size: 34rpx; font-weight: 600; color: var(--text-title); }
  }
  
  .time-flow {
    display: flex;
    .flow-track {
      width: 20rpx; display: flex; flex-direction: column; align-items: center;
      margin-right: 20rpx; padding-top: 12rpx;
      .flow-dot { width: 12rpx; height: 12rpx; border-radius: 50%; background: var(--text-disabled); }
      .flow-line { width: 2rpx; height: 40rpx; background: var(--border); margin: 4rpx 0; }
    }
    .flow-texts {
      display: flex; flex-direction: column; justify-content: space-between; height: 80rpx;
      .flow-time { font-size: 28rpx; color: var(--text-secondary); font-family: monospace; font-weight: 500; }
    }
  }
  
  .single-time {
    .flow-time { font-size: 28rpx; color: var(--text-secondary); font-family: monospace; font-weight: 500; }
  }
}

.detail-row {
  display: flex; flex-direction: column; margin-bottom: 24rpx;
  .row-label { font-size: 26rpx; color: var(--text-muted); margin-bottom: 8rpx; }
  .row-value { font-size: 30rpx; font-weight: 600; color: var(--text-title); line-height: 1.6; }
  .text-green { color: var(--success); }
  .text-orange { color: var(--warning); }
  .text-red { color: var(--error); }
  .reject-text { color: var(--error); }
  .approver-text { color: var(--info); }
}

.detail-section {
  margin-top: 8rpx;
}

.approval-detail-section {
  padding-top: 28rpx;
  margin-top: 28rpx;
  border-top: 1rpx solid var(--border-light);
}

.section-subtitle {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--text-title);
  margin-bottom: 24rpx;
}

/* 流程轴 */
.timeline {
  display: flex; flex-direction: column;
  
  .timeline-node {
    display: flex; align-items: flex-start;
    
    .avatar-box {
      position: relative; margin-right: 24rpx;
      .node-avatar {
        width: 80rpx; height: 80rpx; border-radius: 24rpx;
        background: var(--info); color: var(--text-inverse); display: flex; justify-content: center; align-items: center;
        font-size: 32rpx; font-weight: 600;
        box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.06);
      }
      .text-avatar {
        display: flex; justify-content: center; align-items: center; color: var(--text-inverse);
      }
      .node-status {
        position: absolute; bottom: -4rpx; right: -4rpx; width: 32rpx; height: 32rpx;
        border-radius: 50%; border: 4rpx solid var(--bg-card);
        display: flex; justify-content: center; align-items: center; font-size: 20rpx; font-weight: bold; color: var(--text-inverse);
        &.pass { background: var(--success); }
        &.reject { background: var(--error); }
        &.waiting { background: var(--warning); }
      }
    }
    
    .node-info {
      flex: 1; min-height: 80rpx; display: flex; flex-direction: column; justify-content: center;
      .node-top {
        display: flex; justify-content: space-between; margin-bottom: 8rpx;
        .node-action { font-size: 28rpx; color: var(--text-label); }
        .node-time { font-size: 24rpx; color: var(--text-muted); }
      }
      .node-person { font-size: 32rpx; font-weight: 600; color: var(--text-title); }
    }
  }

  .timeline-line {
    width: 2rpx; height: 60rpx; background: var(--border);
    margin-left: 38rpx; margin-top: 8rpx; margin-bottom: 8rpx;
  }
}

/* 底部操作栏 */
.glass-bottom-bar {
  position: fixed; bottom: 0; left: 0; right: 0;
  padding-bottom: env(safe-area-inset-bottom);
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border-top: 1rpx solid var(--border-light);
  box-shadow: 0 -8rpx 32rpx rgba(0,0,0,0.03);
  z-index: 100;
}

.approve-bar {
  display: flex; gap: 24rpx; padding: 24rpx 32rpx;
}

.approve-btn {
  flex: 1; height: 88rpx; border-radius: 20rpx;
  background: var(--success);
  display: flex; align-items: center; justify-content: center;
  box-shadow: 0 8rpx 24rpx rgba(16,185,129,0.3);
  .btn-text { color: var(--text-inverse); font-size: 30rpx; font-weight: 700; }
}
.approve-btn:active { transform: scale(0.97); }

.reject-btn {
  flex: 1; height: 88rpx; border-radius: 20rpx;
  background: var(--bg-card); border: 2rpx solid #FEE2E2;
  display: flex; align-items: center; justify-content: center;
  .btn-text { color: var(--error); font-size: 30rpx; font-weight: 700; }
}
.reject-btn:active { transform: scale(0.97); background: #FEF2F2; }

.cancel-btn {
  flex: 1; height: 88rpx; border-radius: 20rpx;
  background: var(--bg-card); border: 2rpx solid var(--border);
  display: flex; align-items: center; justify-content: center;
  .btn-text { color: var(--text-label); font-size: 30rpx; font-weight: 600; }
}
.cancel-btn:active { transform: scale(0.97); background: var(--bg-input); }

.status-bar-info {
  padding: 28rpx 32rpx; text-align: center;
  .status-bar-text { font-size: 28rpx; font-weight: 600; color: var(--text-muted); }
}

/* 拒绝原因弹窗 */
.modal-mask {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: var(--bg-overlay); z-index: 999;
  display: flex; align-items: center; justify-content: center;
}
.modal-box {
  width: 80%; background: var(--bg-card); border-radius: 32rpx; padding: 40rpx;
  box-shadow: 0 20rpx 60rpx rgba(0,0,0,0.15);
}
.modal-title {
  font-size: 34rpx; font-weight: 700; color: var(--text-title); margin-bottom: 24rpx;
}
.modal-textarea {
  width: 100%; height: 200rpx; border: 2rpx solid var(--border); border-radius: 16rpx;
  padding: 20rpx; font-size: 28rpx; color: var(--text-body); box-sizing: border-box;
}
.modal-btns {
  display: flex; gap: 20rpx; margin-top: 32rpx;
}
.modal-btn {
  flex: 1; height: 80rpx; border-radius: 16rpx;
  display: flex; align-items: center; justify-content: center;
  font-size: 28rpx; font-weight: 600;
  &.cancel { background: var(--bg-inset); color: var(--text-label); }
  &.confirm { background: var(--error); color: var(--text-inverse); }
}
.modal-btn:active { transform: scale(0.97); }
</style>
