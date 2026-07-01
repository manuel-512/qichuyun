<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 顶部装饰 blobs -->
    <view class="top-deco">
      <view class="deco-blob blob-1"></view>
      <view class="deco-blob blob-2"></view>
    </view>

    <!-- 页面标题 -->
    <view class="page-header">
      <view class="header-icon">
        <!-- 时钟CSS图标 -->
        <view class="icon-clock"></view>
      </view>
      <view class="header-text">
        <text class="header-title">补卡申请</text>
        <text class="header-sub">忘打卡了？及时补上就好</text>
      </view>
    </view>

    <!-- 1. 补卡日期 -->
    <view class="form-card">
      <view class="form-title">补卡日期 <text class="required">*</text></view>
      <view class="tip-text">仅可选择当月存在考勤异常的日期</view>

      <view class="calendar-header">
        <text class="calendar-month">{{ currentYear }}年{{ currentMonth }}月</text>
        <text class="abnormal-hint" v-if="abnormalSlots.length > 0">
          <text class="hint-dot"></text>
          {{ abnormalSlots.length }}项异常
        </text>
      </view>

      <view v-if="dateLoading" class="loading-state">
        <view class="loading-dots">
          <view class="dot"></view><view class="dot"></view><view class="dot"></view>
        </view>
        <text>加载考勤记录中...</text>
      </view>

      <view v-else-if="abnormalSlots.length === 0" class="no-dates">
        <view class="no-dates-icon">
          <uni-icons type="checkmarkempty" :size="32" color="#66BB6A"></uni-icons>
        </view>
        <text class="no-dates-text">当月无考勤异常，很棒！</text>
      </view>

      <view v-else class="calendar-grid">
        <view
          v-for="(cell, idx) in calendarDays"
          :key="idx"
          class="calendar-cell"
          :class="{
            empty: !cell.day,
            disabled: cell.day && !cell.abnormal,
            abnormal: cell.day && cell.abnormal,
            selected: cell.dateStr === form.makeupDate,
            today: cell.isToday
          }"
          @click="cell.abnormal && selectDate(cell.dateStr)"
        >
          <text v-if="cell.day" class="cell-day">{{ cell.day }}</text>
          <view v-if="cell.abnormal" class="cell-dot"></view>
        </view>
      </view>

      <view v-if="form.makeupDate" class="selected-date-info">
        <view class="selected-date-badge">
          <uni-icons type="calendar" :size="18" color="#FF8A65"></uni-icons>
          <text class="badge-text">{{ form.makeupDate }}（{{ getWeekday(form.makeupDate) }}）</text>
        </view>
      </view>
    </view>

    <!-- 2. 补卡时间 -->
    <view class="form-card slide-up" v-if="form.makeupDate">
      <view class="form-title">补卡时间 <text class="required">*</text></view>

      <!-- 自定义时间选择器触发区 -->
      <view class="time-picker-trigger" @click="showTimePicker = true">
        <view class="trigger-left">
          <view class="time-dot-icon">
            <view class="icon-clock-sm"></view>
          </view>
          <text class="trigger-label">选择时间</text>
        </view>
        <view class="trigger-right">
          <text class="trigger-value" :class="{ placeholder: !form.makeupTime }">
            {{ form.makeupTime || '请选择' }}
          </text>
          <uni-icons type="arrowright" :size="20" color="#A197A8"></uni-icons>
        </view>
      </view>
    </view>

    <!-- 3. 打卡类型 -->
    <view class="form-card slide-up" v-if="form.makeupDate">
      <view class="form-title">打卡类型 <text class="required">*</text></view>

      <view v-if="getSlotHint()" class="smart-hint">
        <view class="hint-dot-left"></view>
        <text class="hint-text">{{ getSlotHint() }}</text>
      </view>

      <view class="type-select">
        <view
          class="type-opt"
          :class="{ active: form.clockType === 1, disabled: !canSelectClockType(1) }"
          @click="canSelectClockType(1) && (form.clockType = 1)"
        >
          <view class="type-icon morning">
            <view class="icon-sun"></view>
          </view>
          <text class="type-text">上班打卡</text>
          <text class="type-desc">上午</text>
        </view>
        <view
          class="type-opt"
          :class="{ active: form.clockType === 2, disabled: !canSelectClockType(2) }"
          @click="canSelectClockType(2) && (form.clockType = 2)"
        >
          <view class="type-icon evening">
            <view class="icon-moon"></view>
          </view>
          <text class="type-text">下班打卡</text>
          <text class="type-desc">下午</text>
        </view>
      </view>
    </view>

    <!-- 4. 未打卡原因 -->
    <view class="form-card">
      <view class="form-title">未打卡原因 <text class="required">*</text></view>
      <textarea
        v-model="form.reason"
        class="reason-input"
        placeholder="请输入未打卡原因，如：早上地铁延误"
        :maxlength="500"
      />
      <text class="char-count">{{ (form.reason || '').length }}<text class="char-total">/500</text></text>
    </view>

    <!-- 5. 证明材料 -->
    <view class="form-card">
      <view class="form-title">证明材料 <text class="optional">选填</text></view>
      <view class="upload-area" v-if="!form.attachmentUrl" @click="chooseFile">
        <view class="upload-icon-wrap">
          <uni-icons type="upload" :size="28" color="#FF8A65"></uni-icons>
        </view>
        <text class="upload-text">点击上传证明材料</text>
        <text class="upload-hint">图片格式，支持截图、照片</text>
      </view>
      <view class="upload-preview" v-else>
        <image :src="getFullUrl(form.attachmentUrl)" mode="aspectFit" class="preview-img" @click="previewImage" />
        <view class="remove-btn" @click="form.attachmentUrl = ''">
          <uni-icons type="close" :size="14" color="#FFFFFF"></uni-icons>
        </view>
      </view>
      <view v-if="uploading" class="upload-progress">
        <view class="progress-bar"><view class="progress-fill"></view></view>
        <text>上传中...</text>
      </view>
    </view>

    <!-- 6. 是否申请特批 -->
    <view class="form-card">
      <view class="form-title">是否申请特批</view>
      <view class="tip-text">当月补卡次数≥3次时需申请特批</view>
      <view class="toggle-row">
        <view
          class="toggle-opt"
          :class="{ active: form.isSpecialApproval === 0 }"
          @click="form.isSpecialApproval = 0"
        >
          <view class="toggle-circle" v-if="form.isSpecialApproval === 0">
            <uni-icons type="checkmarkempty" :size="14" color="#FFFFFF"></uni-icons>
          </view>
          <text>否</text>
        </view>
        <view
          class="toggle-opt amber"
          :class="{ active: form.isSpecialApproval === 1 }"
          @click="form.isSpecialApproval = 1"
        >
          <view class="toggle-circle amber" v-if="form.isSpecialApproval === 1">
            <uni-icons type="checkmarkempty" :size="14" color="#FFFFFF"></uni-icons>
          </view>
          <text>是</text>
        </view>
      </view>
    </view>

    <!-- 7. 特批原因 -->
    <view class="form-card slide-up" v-if="form.isSpecialApproval === 1">
      <view class="form-title">特批原因 <text class="required">*</text></view>
      <textarea
        v-model="form.specialReason"
        class="reason-input"
        placeholder="请输入申请特批的原因"
        :maxlength="500"
      />
    </view>

    <!-- 8. 备注 -->
    <view class="form-card">
      <view class="form-title">备注 <text class="optional">选填</text></view>
      <textarea
        v-model="form.remark"
        class="remark-input"
        placeholder="其他补充说明"
        :maxlength="200"
      />
    </view>

    <!-- 提交 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting || uploading">
        <view class="btn-inner" v-if="!submitting">
          <uni-icons type="arrowup" :size="20" color="#FFFFFF"></uni-icons>
          <text>提交申请</text>
        </view>
        <view class="btn-inner" v-else>
          <view class="btn-loading"><view class="bdot"></view><view class="bdot"></view><view class="bdot"></view></view>
          <text>提交中...</text>
        </view>
      </button>
    </view>

    <!-- 自定义时间选择器弹窗 -->
    <view class="picker-overlay" v-if="showTimePicker" @click="showTimePicker = false">
      <view class="time-picker-sheet" @click.stop>
        <view class="sheet-header">
          <text class="sheet-cancel" @click="showTimePicker = false">取消</text>
          <text class="sheet-title">选择时间</text>
          <text class="sheet-confirm" @click="confirmTime">确定</text>
        </view>
        <view class="sheet-body">
          <view class="wheel-container">
            <view class="wheel-col">
              <view class="wheel-scroll" :scroll-top="hourScrollTop" @scroll="onHourScroll">
                <view v-for="h in 24" :key="h" class="wheel-item" :class="{ active: selectedHour === h - 1 }">
                  <text>{{ String(h - 1).padStart(2, '0') }}</text>
                </view>
              </view>
              <view class="wheel-mask top"></view>
              <view class="wheel-mask bottom"></view>
              <view class="wheel-indicator"></view>
            </view>
            <text class="wheel-sep">:</text>
            <view class="wheel-col">
              <view class="wheel-scroll" :scroll-top="minuteScrollTop" @scroll="onMinuteScroll">
                <view v-for="m in 60" :key="m" class="wheel-item" :class="{ active: selectedMinute === m - 1 }">
                  <text>{{ String(m - 1).padStart(2, '0') }}</text>
                </view>
              </view>
              <view class="wheel-mask top"></view>
              <view class="wheel-mask bottom"></view>
              <view class="wheel-indicator"></view>
            </view>
          </view>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, onMounted, getCurrentInstance } from 'vue'
import { addMakeup, listAbnormalMakeupSlots } from '@/api/makeup'
import upload from '@/utils/upload'
import config from '@/config'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import HarmonyPermissionGuide from '@/utils/platform/permission/HarmonyPermissionGuide.js'

const { proxy } = getCurrentInstance()
const submitting = ref(false)
const uploading = ref(false)
const dateLoading = ref(false)
const abnormalSlots = ref([])
const abnormalDatesSet = ref(new Set())
const showTimePicker = ref(false)
const selectedHour = ref(9)
const selectedMinute = ref(0)
const hourScrollTop = ref(0)
const minuteScrollTop = ref(0)

const form = ref({
  makeupDate: '',
  makeupTime: '',
  clockType: null,
  reason: '',
  attachmentUrl: '',
  isSpecialApproval: 0,
  specialReason: '',
  remark: ''
})

const now = new Date()
const currentYear = now.getFullYear()
const currentMonth = now.getMonth() + 1
const todayStr = `${currentYear}-${String(currentMonth).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`

function setDefaultMakeupTime(force = false) {
  if (!force && form.value.makeupTime) return
  const cur = new Date()
  selectedHour.value = cur.getHours()
  selectedMinute.value = cur.getMinutes()
  hourScrollTop.value = selectedHour.value * 80
  minuteScrollTop.value = selectedMinute.value * 80
  form.value.makeupTime = `${String(selectedHour.value).padStart(2, '0')}:${String(selectedMinute.value).padStart(2, '0')}`
}

const calendarDays = computed(() => {
  const year = currentYear
  const month = currentMonth
  const firstDay = new Date(year, month - 1, 1).getDay()
  const daysInMonth = new Date(year, month, 0).getDate()
  const cells = []
  for (let i = 0; i < firstDay; i++) {
    cells.push({ day: 0, dateStr: '', abnormal: false, isToday: false })
  }
  for (let d = 1; d <= daysInMonth; d++) {
    const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    cells.push({
      day: d,
      dateStr,
      abnormal: abnormalDatesSet.value.has(dateStr),
      isToday: dateStr === todayStr
    })
  }
  return cells
})

const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

function getWeekday(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return weekdays[d.getDay()]
}

function selectDate(d) {
  form.value.makeupDate = d
  setDefaultMakeupTime()
  const slotsForDate = abnormalSlots.value.filter(s => s.makeupDate === d)
  if (slotsForDate.length === 1) {
    form.value.clockType = slotsForDate[0].clockType
  } else {
    form.value.clockType = null
  }
}

function getSlotHint() {
  if (!form.value.makeupDate) return ''
  const slotsForDate = abnormalSlots.value.filter(s => s.makeupDate === form.value.makeupDate)
  if (slotsForDate.length === 0) return ''
  if (slotsForDate.length === 1) {
    const typeText = slotsForDate[0].clockType === 1 ? '上班打卡' : '下班打卡'
    return `已自动识别为 ${typeText}`
  }
  return '该日期缺上班和下班打卡，请选择'
}

function canSelectClockType(type) {
  if (!form.value.makeupDate) return false
  const slotsForDate = abnormalSlots.value.filter(s => s.makeupDate === form.value.makeupDate)
  return slotsForDate.some(s => s.clockType === type)
}

function onHourScroll(e) {
  const scrollTop = e.detail.scrollTop
  const itemHeight = 80
  const idx = Math.round(scrollTop / itemHeight)
  selectedHour.value = Math.max(0, Math.min(23, idx))
}

function onMinuteScroll(e) {
  const scrollTop = e.detail.scrollTop
  const itemHeight = 80
  const idx = Math.round(scrollTop / itemHeight)
  selectedMinute.value = Math.max(0, Math.min(59, idx))
}

function confirmTime() {
  form.value.makeupTime = `${String(selectedHour.value).padStart(2, '0')}:${String(selectedMinute.value).padStart(2, '0')}`
  showTimePicker.value = false
}

function getFullUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return config.baseUrl + url
}

function chooseFile() {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: (res) => {
      const filePath = res.tempFilePaths[0]
      uploading.value = true
      upload({
        url: '/common/upload',
        filePath: filePath,
        name: 'file'
      }).then(result => {
        if (result.url) {
          form.value.attachmentUrl = result.fileName || result.url
        }
      }).catch(err => {
        console.error('上传失败', err)
        proxy.$modal.msgError('文件上传失败')
      }).finally(() => {
        uploading.value = false
      })
    },
    fail: (error) => {
      const message = String(error?.errMsg || error?.message || error || '')
      if (message.includes('cancel')) return
      const guided = HarmonyPermissionGuide.handleMediaFailure(error, {
        content: '当前无法选择或拍摄证明材料。请确认已允许起初云访问相机和相册。'
      })
      if (!guided) {
        proxy.$modal.msgError('选择证明材料失败')
      }
    }
  })
}

function previewImage() {
  if (!form.value.attachmentUrl) return
  uni.previewImage({ urls: [getFullUrl(form.value.attachmentUrl)] })
}

async function loadAbnormalDates() {
  dateLoading.value = true
  try {
    const res = await listAbnormalMakeupSlots()
    const slots = res.code === 200 ? (res.data || []) : []
    abnormalSlots.value = slots
    const dates = [...new Set(slots.map(s => s.makeupDate))]
    abnormalDatesSet.value = new Set(dates)
  } catch (e) {
    console.error('获取异常补卡槽位失败', e)
    abnormalSlots.value = []
    abnormalDatesSet.value = new Set()
  } finally {
    dateLoading.value = false
  }
}

async function handleSubmit() {
  if (!form.value.makeupDate) { proxy.$modal.msgError('补卡日期不能为空'); return }
  if (!form.value.makeupTime) { proxy.$modal.msgError('补卡时间不能为空'); return }
  if (!form.value.clockType) { proxy.$modal.msgError('打卡类型不能为空'); return }
  if (!form.value.reason || !form.value.reason.trim()) { proxy.$modal.msgError('未打卡原因不能为空'); return }
  if (form.value.isSpecialApproval === 1 && (!form.value.specialReason || !form.value.specialReason.trim())) { proxy.$modal.msgError('请输入特批原因'); return }

  try {
    submitting.value = true
    const data = {
      makeupDate: form.value.makeupDate,
      makeupTime: form.value.makeupTime + ':00',
      clockType: form.value.clockType,
      reason: form.value.reason.trim(),
      attachmentUrl: form.value.attachmentUrl || null,
      isSpecialApproval: form.value.isSpecialApproval,
      specialReason: form.value.isSpecialApproval === 1 ? (form.value.specialReason || '').trim() : null,
      remark: (form.value.remark || '').trim() || null
    }
    const res = await addMakeup(data)
    if (res.code === 200) {
      proxy.$modal.msgSuccess('补卡申请提交成功')
      setTimeout(() => uni.navigateBack(), 1500)
    } else { proxy.$modal.msgError(res.msg || '提交失败') }
  } catch (e) {
    console.error('提交补卡申请失败', e)
    proxy.$modal.msgError(e.msg || '提交失败')
  } finally { submitting.value = false }
}

onMounted(() => {
  setDefaultMakeupTime(true)
  loadAbnormalDates()
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding: 20rpx 30rpx 40rpx;
  position: relative;
  overflow: hidden;
}

/* 顶部装饰 */
.top-deco {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 400rpx;
  pointer-events: none;
  overflow: hidden;
}
.deco-blob { position: absolute; border-radius: 50%; filter: blur(80rpx); }
.blob-1 {
  width: 350rpx; height: 350rpx;
  background: #FFB74D;
  top: -80rpx; right: -80rpx;
  opacity: 0.12;
}
.blob-2 {
  width: 250rpx; height: 250rpx;
  background: #26C6DA;
  top: -60rpx; left: -120rpx;
  opacity: 0.08;
}

/* ========== 图标样式 ========== */
.icon-clock {
  width: 40rpx;
  height: 40rpx;
  border: 3rpx solid #FFB74D;
  border-radius: 50%;
  position: relative;
}
.icon-clock::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 3rpx;
  height: 12rpx;
  background: #FFB74D;
  transform: translate(-50%, -100%);
}
.icon-clock::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 3rpx;
  height: 10rpx;
  background: #FFB74D;
  transform: translate(-50%, -50%) rotate(90deg);
}

.icon-clock-sm {
  width: 32rpx;
  height: 32rpx;
  border: 2rpx solid #A197A8;
  border-radius: 50%;
  position: relative;
}
.icon-clock-sm::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 2rpx;
  height: 8rpx;
  background: #A197A8;
  transform: translate(-50%, -100%);
}
.icon-clock-sm::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 2rpx;
  height: 6rpx;
  background: #A197A8;
  transform: translate(-50%, -50%) rotate(90deg);
}

.icon-sun {
  width: 28rpx;
  height: 28rpx;
  background: #FFB74D;
  border-radius: 50%;
}

.icon-moon {
  width: 28rpx;
  height: 28rpx;
  background: #26C6DA;
  border-radius: 50%;
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: calc(var(--status-bar-height) + 10rpx) 4rpx 16rpx;
  position: relative;

  .header-icon {
    width: 88rpx; height: 88rpx;
    background: linear-gradient(135deg, #FFB74D 0%, #FF8A65 100%);
    border-radius: 24rpx;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: var(--shadow-warm-btn);

    .icon-clock {
      width: 44rpx; height: 44rpx;
    }
  }

  .header-text {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  .header-title {
    font-size: 36rpx;
    font-weight: 700;
    color: var(--text-title);
  }

  .header-sub {
    font-size: 22rpx;
    color: var(--text-muted);
  }
}

/* 表单卡片 */
.form-card {
  background: var(--bg-card);
  border-radius: var(--r-warm-lg);
  padding: 32rpx;
  margin-bottom: 20rpx;
  box-shadow: var(--shadow-warm-sm);
  border: 1rpx solid var(--border);
  animation: slideInUp 0.3s ease-out both;

  &.slide-up { animation: slideInUp 0.35s cubic-bezier(0.4, 0, 0.2, 1) both; }

  .form-title {
    font-size: 30rpx;
    font-weight: 700;
    color: var(--text-title);
    margin-bottom: 8rpx;
    display: flex;
    align-items: center;
    gap: 4rpx;

    .required { color: var(--coral); font-size: 28rpx; }
    .optional { color: var(--text-muted); font-size: 22rpx; font-weight: 400; margin-left: 8rpx; }
  }
}

.tip-text {
  font-size: 22rpx;
  color: var(--text-muted);
  margin-bottom: 16rpx;
}

/* 日历 */
.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;

  .calendar-month { font-size: 30rpx; font-weight: 700; color: var(--text-title); }

  .abnormal-hint {
    font-size: 22rpx;
    color: var(--coral);
    background: var(--coral-bg);
    padding: 6rpx 16rpx;
    border-radius: 20rpx;
    display: flex;
    align-items: center;
    gap: 6rpx;

    .hint-dot {
      width: 8rpx; height: 8rpx;
      background: var(--coral);
      border-radius: 50%;
    }
  }
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 8rpx;

  .weekday-cell {
    text-align: center;
    font-size: 20rpx;
    color: var(--text-muted);
    padding: 8rpx 0;
    font-weight: 600;
  }
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4rpx;
}

.calendar-cell {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 72rpx;
  border-radius: 16rpx;
  transition: all 0.2s;

  &.empty { visibility: hidden; }
  &.disabled .cell-day { color: var(--text-disabled); }
  &.abnormal {
    background: var(--coral-bg);
    cursor: pointer;
    .cell-day { color: var(--coral); font-weight: 600; }
  }
  &.selected {
    background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
    box-shadow: 0 4rpx 16rpx var(--coral-glow);
    .cell-day { color: #fff; font-weight: 700; }
    .cell-dot { background: #fff; }
  }
  &.today:not(.selected) { border: 2rpx solid var(--coral); }

  .cell-day {
    font-size: 26rpx;
    color: var(--text-secondary);
    line-height: 1;
  }

  .cell-dot {
    width: 6rpx; height: 6rpx;
    border-radius: 50%;
    background: var(--coral);
    position: absolute;
    bottom: 8rpx;
  }
}

.selected-date-info {
  margin-top: 16rpx;

  .selected-date-badge {
    display: inline-flex;
    align-items: center;
    gap: 10rpx;
    padding: 12rpx 20rpx;
    background: var(--coral-bg);
    border-radius: var(--r-warm-md);
    border: 1rpx solid var(--coral-border);

    .icon-calendar {
      width: 28rpx; height: 28rpx;
      flex-shrink: 0;
    }
    .badge-text { font-size: 26rpx; color: var(--coral); font-weight: 600; }
  }
}

/* 加载状态 */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60rpx 0;
  gap: 16rpx;
  color: var(--text-muted);
  font-size: 26rpx;

  .loading-dots {
    display: flex;
    gap: 8rpx;

    .dot {
      width: 12rpx; height: 12rpx;
      background: var(--coral);
      border-radius: 50%;
      animation: bounce 1.2s infinite;

      &:nth-child(2) { animation-delay: 0.2s; }
      &:nth-child(3) { animation-delay: 0.4s; }
    }
  }
}

/* 无异常 */
.no-dates {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 48rpx 0;
  gap: 16rpx;

  .no-dates-icon {
    width: 80rpx; height: 80rpx;
    background: var(--success-warm-bg);
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;

    .icon-check-circle { width: 48rpx; height: 48rpx; }
  }

  .no-dates-text { font-size: 28rpx; color: var(--text-muted); }
}

/* 自定义时间选择器触发 */
.time-picker-trigger {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 24rpx;
  background: var(--bg-inset);
  border-radius: var(--r-warm-md);
  border: 1rpx solid var(--border);
  margin-top: 8rpx;
  transition: border-color 0.2s;
  &:active { border-color: var(--coral); }

  .trigger-left {
    display: flex;
    align-items: center;
    gap: 12rpx;
  }

  .time-dot-icon .icon-clock-sm { width: 36rpx; height: 36rpx; }

  .trigger-label {
    font-size: 28rpx;
    color: var(--text-secondary);
  }

  .trigger-right {
    display: flex;
    align-items: center;
    gap: 8rpx;
  }

  .trigger-value {
    font-size: 32rpx;
    color: var(--text-title);
    font-weight: 600;
    font-variant-numeric: tabular-nums;
    &.placeholder { color: var(--text-muted); font-weight: 400; }
  }

  .icon-chevron-right { width: 28rpx; height: 28rpx; }
}

/* 打卡类型 */
.smart-hint {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 14rpx 20rpx;
  margin-bottom: 20rpx;
  background: var(--coral-bg);
  border-radius: var(--r-warm-md);
  border-left: 4rpx solid var(--coral);

  .hint-dot-left {
    width: 8rpx; height: 8rpx;
    background: var(--coral);
    border-radius: 50%;
    flex-shrink: 0;
  }

  .hint-text { font-size: 24rpx; color: var(--coral-dark); font-weight: 500; }
}

.type-select {
  display: flex;
  gap: 20rpx;

  .type-opt {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 28rpx 0;
    border-radius: var(--r-warm-lg);
    background: var(--bg-inset);
    border: 2rpx solid transparent;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);

    &.active { border-color: var(--coral); background: var(--coral-bg); }
    &.disabled { opacity: 0.35; pointer-events: none; }

    .type-icon {
      width: 64rpx; height: 64rpx;
      border-radius: 50%;
      display: flex;
      justify-content: center;
      align-items: center;
      margin-bottom: 12rpx;

      .icon-sun { width: 40rpx; height: 40rpx; }
      .icon-moon { width: 40rpx; height: 40rpx; }
    }

    .type-text { font-size: 28rpx; color: var(--text-title); font-weight: 600; margin-bottom: 4rpx; }
    .type-desc { font-size: 20rpx; color: var(--text-muted); }
  }
}

/* 输入框 */
.reason-input, .remark-input {
  width: 100%;
  background: var(--bg-inset);
  border-radius: var(--r-warm-md);
  padding: 24rpx;
  font-size: 28rpx;
  color: var(--text-title);
  box-sizing: border-box;
  border: 1rpx solid transparent;
  transition: border-color 0.2s;

  &:focus { border-color: var(--coral-border); }
}
.remark-input { height: 120rpx; }

.char-count {
  display: block;
  text-align: right;
  font-size: 22rpx;
  color: var(--text-muted);
  margin-top: 8rpx;
  .char-total { color: var(--text-disabled); }
}

/* 上传 */
.upload-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48rpx 0;
  background: var(--bg-inset);
  border-radius: var(--r-warm-lg);
  border: 2rpx dashed var(--border);
  gap: 8rpx;
  transition: border-color 0.2s;
  &:active { border-color: var(--coral); }

  .upload-icon-wrap {
    width: 88rpx; height: 88rpx;
    background: var(--coral-bg);
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;
    margin-bottom: 12rpx;

    .icon-upload { width: 44rpx; height: 44rpx; }
  }

  .upload-text { font-size: 28rpx; color: var(--text-secondary); font-weight: 500; }
  .upload-hint { font-size: 22rpx; color: var(--text-muted); margin-top: 4rpx; }
}

.upload-preview {
  position: relative;
  display: inline-block;

  .preview-img { width: 180rpx; height: 180rpx; border-radius: var(--r-warm-md); border: 1rpx solid var(--border); }

  .remove-btn {
    position: absolute;
    top: -12rpx; right: -12rpx;
    width: 44rpx; height: 44rpx;
    background: var(--error);
    color: #fff;
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;
    box-shadow: 0 4rpx 12rpx rgba(239, 68, 68, 0.3);

    .icon-x { width: 20rpx; height: 20rpx; }
  }
}

.upload-progress {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 16rpx 0;
  color: var(--coral);
  font-size: 24rpx;

  .progress-bar {
    flex: 1;
    height: 6rpx;
    background: var(--border);
    border-radius: 3rpx;
    overflow: hidden;

    .progress-fill {
      width: 60%;
      height: 100%;
      background: linear-gradient(90deg, var(--coral) 0%, var(--amber) 100%);
      border-radius: 3rpx;
      animation: progress 1.5s ease-in-out infinite;
    }
  }
}

/* 特批开关 */
.toggle-row {
  display: flex;
  gap: 16rpx;

  .toggle-opt {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10rpx;
    padding: 20rpx 0;
    border-radius: var(--r-warm-md);
    background: var(--bg-inset);
    border: 2rpx solid transparent;
    font-size: 28rpx;
    color: var(--text-secondary);
    transition: all 0.2s;

    &.active { border-color: var(--coral); background: var(--coral-bg); color: var(--coral); font-weight: 600; }
    &.amber.active { border-color: var(--amber); background: var(--amber-bg); color: #E69500; }

    .toggle-circle {
      width: 32rpx; height: 32rpx;
      border-radius: 50%;
      background: var(--coral);
      display: flex;
      justify-content: center;
      align-items: center;

      .icon-check-sm { width: 14rpx; height: 14rpx; }
      &.amber { background: var(--amber); }
    }
  }
}

/* 时间选择器弹窗 */
.picker-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 999;
  display: flex;
  align-items: flex-end;
  animation: fadeIn 0.2s ease;

  .time-picker-sheet {
    width: 100%;
    background: var(--bg-card);
    border-radius: 32rpx 32rpx 0 0;
    padding-bottom: calc(env(safe-area-inset-bottom) + 20rpx);
    box-shadow: 0 -8rpx 40rpx rgba(0, 0, 0, 0.15);
    animation: slideUpSheet 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .sheet-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 28rpx 40rpx 20rpx;
    border-bottom: 1rpx solid var(--border);

    .sheet-cancel { font-size: 28rpx; color: var(--text-muted); }
    .sheet-title { font-size: 30rpx; font-weight: 700; color: var(--text-title); }
    .sheet-confirm { font-size: 28rpx; color: var(--coral); font-weight: 700; }
  }

  .sheet-body {
    padding: 20rpx 40rpx 40rpx;
  }
}

.wheel-container {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
  height: 400rpx;
  position: relative;
}

.wheel-col {
  flex: 1;
  height: 400rpx;
  position: relative;
  overflow: hidden;
  border-radius: 16rpx;
  background: var(--bg-inset);
}

.wheel-scroll {
  position: absolute;
  width: 100%;
  height: 100%;

  .wheel-item {
    height: 80rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    text {
      font-size: 36rpx;
      font-weight: 600;
      color: var(--text-muted);
      font-variant-numeric: tabular-nums;
      transition: color 0.2s;
    }

    &.active text { color: var(--text-title); font-size: 40rpx; }
  }
}

.wheel-mask {
  position: absolute;
  left: 0; right: 0;
  height: 160rpx;
  pointer-events: none;
  z-index: 2;

  &.top {
    top: 0;
    background: linear-gradient(to bottom, var(--bg-inset) 0%, transparent 100%);
  }
  &.bottom {
    bottom: 0;
    background: linear-gradient(to top, var(--bg-inset) 0%, transparent 100%);
  }
}

.wheel-indicator {
  position: absolute;
  top: 50%;
  left: 0; right: 0;
  height: 80rpx;
  transform: translateY(-50%);
  border-top: 1rpx solid var(--coral);
  border-bottom: 1rpx solid var(--coral);
  pointer-events: none;
  z-index: 3;
  border-radius: 8rpx;
  background: rgba(255, 138, 101, 0.05);
}

.wheel-sep {
  font-size: 48rpx;
  font-weight: 800;
  color: var(--text-title);
  font-variant-numeric: tabular-nums;
  padding-bottom: 120rpx;
}

/* 提交按钮 */
.submit-area {
  padding: 10rpx 0 40rpx;

  .submit-btn {
    width: 100%;
    height: 100rpx;
    background: linear-gradient(135deg, #FF8A65 0%, #FFB74D 100%);
    border-radius: 50rpx;
    border: none;
    box-shadow: var(--shadow-warm-btn);
    display: flex;
    justify-content: center;
    align-items: center;

    &[disabled] { opacity: 0.6; }

    .btn-inner {
      display: flex;
      align-items: center;
      gap: 12rpx;

      text { font-size: 32rpx; font-weight: 700; color: #fff; }
      .icon-arrow-up { width: 28rpx; height: 28rpx; }
    }

    .btn-loading {
      display: flex;
      gap: 6rpx;

      .bdot {
        width: 10rpx; height: 10rpx;
        background: rgba(255, 255, 255, 0.8);
        border-radius: 50%;
        animation: bounce 1s infinite;

        &:nth-child(2) { animation-delay: 0.2s; }
        &:nth-child(3) { animation-delay: 0.4s; }
      }
    }
  }
}

/* 动画 */
@keyframes slideInUp {
  from { opacity: 0; transform: translateY(20rpx); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes slideUpSheet {
  from { transform: translateY(100%); }
  to { transform: translateY(0); }
}
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}
@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.5; }
  40% { transform: scale(1); opacity: 1; }
}
@keyframes progress {
  0% { width: 20%; }
  50% { width: 80%; }
  100% { width: 20%; }
}

/* 暗色模式 */
.dark-mode {
  .blob-1 { opacity: 0.06; }
  .blob-2 { opacity: 0.04; }

  .form-card {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.08);
    box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.2);
  }

  .calendar-cell.disabled .cell-day { color: rgba(255,255,255,0.15); }
  .no-dates-icon { background: rgba(102, 187, 106, 0.1); }
  .type-opt { background: rgba(255, 255, 255, 0.05); }
  .type-opt.active { background: rgba(255, 138, 101, 0.15); }

  .time-picker-sheet { background: rgba(30, 41, 59, 0.95); backdrop-filter: blur(24px); }
  .wheel-col { background: rgba(255, 255, 255, 0.05); }
  .wheel-mask.top { background: linear-gradient(to bottom, rgba(30, 41, 59, 0.9) 0%, transparent 100%); }
  .wheel-mask.bottom { background: linear-gradient(to top, rgba(30, 41, 59, 0.9) 0%, transparent 100%); }
}
</style>
