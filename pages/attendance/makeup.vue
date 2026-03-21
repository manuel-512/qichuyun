<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 1. 补卡日期（当月月历，仅异常日期可选） -->
    <view class="form-card">
      <view class="form-title">补卡日期 <text class="required">*</text></view>
      <view class="tip-text">仅可选择当月存在考勤异常的日期（标红日期）</view>

      <!-- 月历头部 -->
      <view class="calendar-header">
        <text class="calendar-month">{{ currentYear }}年{{ currentMonth }}月</text>
        <text class="abnormal-hint" v-if="abnormalDates.length > 0">共{{ abnormalDates.length }}天异常</text>
      </view>

      <!-- 星期标题行 -->
      <view class="calendar-weekdays">
        <text v-for="w in ['日','一','二','三','四','五','六']" :key="w" class="weekday-cell">{{ w }}</text>
      </view>

      <!-- 日期网格 -->
      <view v-if="dateLoading" class="no-dates">
        <text>加载中...</text>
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

      <!-- 选中日期信息 -->
      <view v-if="form.makeupDate" class="selected-date-info">
        <text class="selected-label">已选：</text>
        <text class="selected-value">{{ form.makeupDate }}（{{ getWeekday(form.makeupDate) }}）</text>
      </view>

      <view v-if="!dateLoading && abnormalDates.length === 0" class="no-dates">
        <text>当月无考勤异常记录，无需补卡</text>
      </view>
    </view>

    <!-- 2. 补卡时间 -->
    <view class="form-card" v-if="form.makeupDate">
      <view class="form-title">补卡时间 <text class="required">*</text></view>
      <picker mode="time" :value="form.makeupTime" @change="onTimeChange">
        <view class="picker-row">
          <text class="picker-label">选择时间</text>
          <text class="picker-value" :class="{ placeholder: !form.makeupTime }">{{ form.makeupTime || '请选择补卡时间' }}</text>
        </view>
      </picker>
    </view>

    <!-- 3. 打卡类型 -->
    <view class="form-card" v-if="form.makeupDate">
      <view class="form-title">打卡类型 <text class="required">*</text></view>
      <view class="type-select">
        <view class="type-opt" :class="{ active: form.clockType === 1 }" @click="form.clockType = 1">
          <text class="type-icon">🌅</text>
          <text class="type-text">上班打卡</text>
        </view>
        <view class="type-opt" :class="{ active: form.clockType === 2 }" @click="form.clockType = 2">
          <text class="type-icon">🌆</text>
          <text class="type-text">下班打卡</text>
        </view>
      </view>
    </view>

    <!-- 4. 未打卡原因（必填） -->
    <view class="form-card">
      <view class="form-title">未打卡原因 <text class="required">*</text></view>
      <textarea
        v-model="form.reason"
        class="reason-input"
        placeholder="请输入未打卡原因"
        :maxlength="500"
      />
      <text class="char-count">{{ (form.reason || '').length }}/500</text>
    </view>

    <!-- 5. 证明材料（选填） -->
    <view class="form-card">
      <view class="form-title">证明材料</view>
      <view class="upload-area" v-if="!form.attachmentUrl" @click="chooseFile">
        <text class="upload-icon">📎</text>
        <text class="upload-text">点击上传证明材料</text>
        <text class="upload-hint">支持图片格式</text>
      </view>
      <view class="upload-preview" v-else>
        <image :src="getFullUrl(form.attachmentUrl)" mode="aspectFit" class="preview-img" @click="previewImage" />
        <view class="remove-btn" @click="form.attachmentUrl = ''">✕</view>
      </view>
      <view v-if="uploading" class="upload-progress">
        <text>上传中...</text>
      </view>
    </view>

    <!-- 6. 是否申请特批 -->
    <view class="form-card">
      <view class="form-title">是否申请特批</view>
      <view class="tip-text">当月补卡次数≥3次时需申请特批</view>
      <view class="type-select">
        <view class="type-opt" :class="{ active: form.isSpecialApproval === 0 }" @click="form.isSpecialApproval = 0">
          <text class="type-text">否</text>
        </view>
        <view class="type-opt special" :class="{ active: form.isSpecialApproval === 1 }" @click="form.isSpecialApproval = 1">
          <text class="type-text">是</text>
        </view>
      </view>
    </view>

    <!-- 7. 特批原因（特批时必填） -->
    <view class="form-card" v-if="form.isSpecialApproval === 1">
      <view class="form-title">特批原因 <text class="required">*</text></view>
      <textarea
        v-model="form.specialReason"
        class="reason-input"
        placeholder="请输入特批原因"
        :maxlength="500"
      />
    </view>

    <!-- 8. 备注（选填） -->
    <view class="form-card">
      <view class="form-title">备注</view>
      <textarea
        v-model="form.remark"
        class="remark-input"
        placeholder="请输入备注（选填）"
        :maxlength="200"
      />
    </view>

    <!-- 提交 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting || uploading">
        {{ submitting ? '提交中...' : '提交申请' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, getCurrentInstance } from 'vue'
import { addMakeup, getAbnormalDates } from '@/api/makeup'
import upload from '@/utils/upload'
import config from '@/config'

const { proxy } = getCurrentInstance()
const submitting = ref(false)
const uploading = ref(false)
const dateLoading = ref(false)
const abnormalDates = ref([])          // 原始日期字符串数组
const abnormalDatesSet = ref(new Set()) // Set 用于快速查找（与Web端一致）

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

// ===== 月历相关 =====
const now = new Date()
const currentYear = now.getFullYear()
const currentMonth = now.getMonth() + 1
const todayStr = `${currentYear}-${String(currentMonth).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`

/** 生成当月日历网格（含前置空格对齐星期） */
const calendarDays = computed(() => {
  const year = currentYear
  const month = currentMonth
  const firstDay = new Date(year, month - 1, 1).getDay()   // 当月1号是星期几
  const daysInMonth = new Date(year, month, 0).getDate()    // 当月天数
  const cells = []

  // 前置空白格（对齐星期）
  for (let i = 0; i < firstDay; i++) {
    cells.push({ day: 0, dateStr: '', abnormal: false, isToday: false })
  }

  // 每一天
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
}

function onTimeChange(e) {
  form.value.makeupTime = e.detail.value
}

/** 拼完整URL（用于图片预览） */
function getFullUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return config.baseUrl + url
}

/** 选择并上传证明材料 */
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
          // 后端返回 { url, fileName }，attachmentUrl 存储 fileName（相对路径）
          form.value.attachmentUrl = result.fileName || result.url
        }
      }).catch(err => {
        console.error('上传失败', err)
        proxy.$modal.msgError('文件上传失败')
      }).finally(() => {
        uploading.value = false
      })
    }
  })
}

/** 预览已上传的图片 */
function previewImage() {
  if (!form.value.attachmentUrl) return
  uni.previewImage({
    urls: [getFullUrl(form.value.attachmentUrl)]
  })
}

/** 归一化异常日期数据 */
function normalizeAbnormalDates(data) {
  if (!Array.isArray(data)) return []
  return data
    .map(item => {
      if (typeof item === 'string') return item
      if (item && typeof item === 'object') return item.date || item.makeupDate || ''
      return ''
    })
    .filter(Boolean)
}

/** 加载考勤异常日期（当月所有异常日期，与Web端getAbnormalDates一致） */
async function loadAbnormalDates() {
  dateLoading.value = true
  try {
    const res = await getAbnormalDates()
    const dates = res.code === 200 ? normalizeAbnormalDates(res.data) : []
    abnormalDates.value = dates
    abnormalDatesSet.value = new Set(dates)  // 与Web端 abnormalDates = new Set(response.data) 一致
  } catch (e) {
    console.error('获取异常日期失败', e)
    abnormalDates.value = []
    abnormalDatesSet.value = new Set()
  } finally {
    dateLoading.value = false
  }
}

/** 表单校验 & 提交 —— 与Web端rules完全一致 */
async function handleSubmit() {
  if (!form.value.makeupDate) {
    proxy.$modal.msgError('补卡日期不能为空')
    return
  }
  if (!form.value.makeupTime) {
    proxy.$modal.msgError('补卡时间不能为空')
    return
  }
  if (!form.value.clockType) {
    proxy.$modal.msgError('打卡类型不能为空')
    return
  }
  if (!form.value.reason || !form.value.reason.trim()) {
    proxy.$modal.msgError('未打卡原因不能为空')
    return
  }
  if (form.value.isSpecialApproval === 1 && (!form.value.specialReason || !form.value.specialReason.trim())) {
    proxy.$modal.msgError('请输入特批原因')
    return
  }

  try {
    submitting.value = true
    // 构造提交数据，字段与Web端addMakeup完全一致
    const data = {
      makeupDate: form.value.makeupDate,
      makeupTime: form.value.makeupTime + ':00',       // HH:mm → HH:mm:ss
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
    } else {
      proxy.$modal.msgError(res.msg || '提交失败')
    }
  } catch (e) {
    console.error('提交补卡申请失败', e)
    proxy.$modal.msgError(e.msg || '提交失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadAbnormalDates()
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
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.05);

  .form-title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1a1a2e;
    margin-bottom: 16rpx;

    .required {
      color: #e53935;
      margin-left: 4rpx;
    }
  }
}

.tip-text {
  font-size: 24rpx;
  color: #999;
  margin-bottom: 16rpx;
}

/* 月历头部 */
.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;

  .calendar-month {
    font-size: 30rpx;
    font-weight: 700;
    color: #1a1a2e;
  }

  .abnormal-hint {
    font-size: 22rpx;
    color: #e53935;
    background: rgba(229, 57, 53, 0.08);
    padding: 4rpx 16rpx;
    border-radius: 20rpx;
  }
}

/* 星期标题行 */
.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 8rpx;

  .weekday-cell {
    text-align: center;
    font-size: 22rpx;
    color: #999;
    padding: 8rpx 0;
  }
}

/* 日期网格 */
.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6rpx;
}

.calendar-cell {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 72rpx;
  border-radius: 12rpx;
  transition: all 0.2s;

  &.empty {
    visibility: hidden;
  }

  &.disabled {
    .cell-day { color: #d0d0d0; }
  }

  &.abnormal {
    background: rgba(229, 57, 53, 0.06);
    cursor: pointer;

    .cell-day {
      color: #e53935;
      font-weight: 600;
    }
  }

  &.selected {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    .cell-day { color: #fff; font-weight: 700; }
    .cell-dot { background: #fff; }
  }

  &.today:not(.selected) {
    border: 2rpx solid #667eea;
  }

  .cell-day {
    font-size: 26rpx;
    color: #333;
    line-height: 1;
  }

  .cell-dot {
    width: 8rpx;
    height: 8rpx;
    border-radius: 50%;
    background: #e53935;
    margin-top: 4rpx;
  }
}

/* 选中日期信息 */
.selected-date-info {
  display: flex;
  align-items: center;
  margin-top: 16rpx;
  padding: 16rpx 20rpx;
  background: rgba(102, 126, 234, 0.06);
  border-radius: 12rpx;

  .selected-label {
    font-size: 24rpx;
    color: #999;
  }

  .selected-value {
    font-size: 26rpx;
    color: #667eea;
    font-weight: 600;
    margin-left: 8rpx;
  }
}

.no-dates {
  text-align: center;
  padding: 60rpx 0;
  color: #999;
  font-size: 28rpx;
}

/* 时间选择 */
.picker-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;

  .picker-label {
    font-size: 28rpx;
    color: #666;
  }

  .picker-value {
    font-size: 28rpx;
    color: #1a1a2e;
    font-weight: 500;

    &.placeholder {
      color: #ccc;
    }
  }
}

/* 打卡类型 / 特批选择 */
.type-select {
  display: flex;
  gap: 20rpx;

  .type-opt {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 24rpx 0;
    border-radius: 20rpx;
    background: #f5f6fa;
    transition: all 0.2s;

    &.active {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      .type-text, .type-icon { color: #fff; }
    }

    &.special.active {
      background: linear-gradient(135deg, #f59e0b 0%, #ef6c00 100%);
    }

    .type-icon {
      font-size: 36rpx;
      margin-bottom: 8rpx;
    }

    .type-text {
      font-size: 28rpx;
      color: #666;
      font-weight: 500;
    }
  }
}

/* 原因输入 */
.reason-input {
  width: 100%;
  height: 180rpx;
  background: #f5f6fa;
  border-radius: 16rpx;
  padding: 20rpx;
  font-size: 28rpx;
  color: #333;
  box-sizing: border-box;
}

.remark-input {
  width: 100%;
  height: 120rpx;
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
  color: #999;
  margin-top: 8rpx;
}

/* 文件上传 */
.upload-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40rpx 0;
  background: #f5f6fa;
  border-radius: 16rpx;
  border: 2rpx dashed #d0d0d0;

  .upload-icon {
    font-size: 48rpx;
    margin-bottom: 12rpx;
  }

  .upload-text {
    font-size: 28rpx;
    color: #666;
  }

  .upload-hint {
    font-size: 22rpx;
    color: #bbb;
    margin-top: 8rpx;
  }
}

.upload-preview {
  position: relative;
  display: inline-block;

  .preview-img {
    width: 200rpx;
    height: 200rpx;
    border-radius: 12rpx;
  }

  .remove-btn {
    position: absolute;
    top: -12rpx;
    right: -12rpx;
    width: 40rpx;
    height: 40rpx;
    line-height: 40rpx;
    text-align: center;
    background: #e53935;
    color: #fff;
    border-radius: 50%;
    font-size: 24rpx;
  }
}

.upload-progress {
  text-align: center;
  padding: 16rpx 0;
  font-size: 24rpx;
  color: #667eea;
}

/* 提交按钮 */
.submit-area {
  padding: 20rpx 0 40rpx;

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
