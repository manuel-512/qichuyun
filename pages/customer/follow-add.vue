<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 选择客户（从列表跳转传参 OR 手动选择） -->
    <view class="form-card" v-if="!customerId">
      <view class="form-title">选择客户</view>
      <view class="tip-text">请从客户列表进入添加跟进</view>
    </view>

    <view class="agent-prefill-card" v-if="agentPrefillApplied">
      <text class="agent-prefill-title">已载入 AI 跟进草稿</text>
      <text class="agent-prefill-desc">请确认内容准确后再提交为正式跟进记录。</text>
    </view>

    <view class="form-card">
      <view class="form-title">跟进类型</view>
      <view class="type-grid">
        <view v-for="t in followTypes" :key="t.value" class="type-item" :class="{ active: form.followType === t.value }" @click="form.followType = t.value">
           <uni-icons :type="t.icon" :size="20" :color="form.followType === t.value ? '#ffffff' : 'var(--text-secondary)'" class="type-icon"></uni-icons>
          <text class="type-name">{{ t.label }}</text>
        </view>
      </view>
    </view>

    <view class="form-card">
      <view class="form-title">跟进内容</view>
      <view class="textarea-wrap">
        <textarea v-model="form.followContent" class="form-textarea" placeholder="请输入跟进详情..." :maxlength="1000" />
        <text class="char-count">{{ (form.followContent || '').length }}/1000</text>
      </view>
    </view>

    <view class="form-card">
      <view class="form-title">下次跟进时间</view>
      <AppPickerField v-model="form.nextFollowDate" type="date" title="选择下次跟进日期">
        <view class="picker-row">
          <text class="picker-label">选择日期</text>
          <text :class="form.nextFollowDate ? 'picker-value' : 'picker-placeholder'">{{ form.nextFollowDate || '请选择（可选）' }}</text>
          <text class="picker-arrow">›</text>
        </view>
      </AppPickerField>
    </view>

    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : (isEdit ? '保存修改' : '提交跟进') }}
      </button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { addFollow, getFollow, updateFollow } from '@/api/follow'
import { canFollowAdd, canFollowEdit } from '@/utils/customerPerms'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const customerId = ref(null)
const followId = ref(null)
const isEdit = ref(false)
const submitting = ref(false)
const agentPrefillApplied = ref(false)
const form = ref({ followType: null, followContent: '', nextFollowDate: '' })

/** 与后端约定一致：0 电话 1 拜访 2 其他 */
const followTypes = [
  { value: 0, label: '电话', icon: 'phone-filled' },
  { value: 1, label: '拜访', icon: 'location-filled' },
  { value: 2, label: '其他', icon: 'chatbubble-filled' }
]

async function loadFollowData() {
  try {
    const res = await getFollow(followId.value)
    if (res.code === 200 && res.data) {
      const d = res.data
      form.value.followType = d.followType
      form.value.followContent = d.followContent || ''
      form.value.nextFollowDate = d.nextFollowTime ? d.nextFollowTime.substring(0, 10) : ''
    }
  } catch (e) { console.error('加载跟进记录失败', e) }
}

function applyAgentPrefill(options = {}) {
  if (options.agentPrefill !== '1' || isEdit.value) return
  const prefill = uni.getStorageSync('salesAgentFollowPrefill')
  uni.removeStorageSync('salesAgentFollowPrefill')
  if (!prefill || String(prefill.customerId || '') !== String(customerId.value || '')) return
  if (prefill.followType !== null && prefill.followType !== undefined && prefill.followType !== '') {
    form.value.followType = normalizeFollowType(prefill.followType)
  }
  if (prefill.followContent) {
    form.value.followContent = String(prefill.followContent).slice(0, 1000)
  }
  if (prefill.nextFollowDate) {
    form.value.nextFollowDate = normalizeDateOnly(prefill.nextFollowDate)
  }
  agentPrefillApplied.value = true
  uni.showToast({ title: '已填入AI草稿', icon: 'none' })
}

function normalizeFollowType(value) {
  if (value === 0 || value === 1 || value === 2) return value
  const text = String(value || '').toLowerCase()
  if (text.includes('电话') || text.includes('phone') || text.includes('call')) return 0
  if (text.includes('拜访') || text.includes('visit') || text.includes('到访')) return 1
  return 2
}

function normalizeDateOnly(value) {
  if (!value) return ''
  const match = String(value).match(/\d{4}[-/]\d{1,2}[-/]\d{1,2}/)
  return match ? match[0].replace(/\//g, '-') : ''
}

async function handleSubmit() {
  if (!customerId.value) { proxy.$modal.msgError('请先选择客户'); return }
  if (form.value.followType === null || form.value.followType === undefined || form.value.followType === '') {
    proxy.$modal.msgError('请选择跟进类型')
    return
  }
  if (!form.value.followContent || !form.value.followContent.trim()) { proxy.$modal.msgError('请输入跟进内容'); return }
  try {
    submitting.value = true
    if (isEdit.value) {
      const data = {
        id: followId.value,
        customerId: customerId.value,
        followType: form.value.followType,
        followContent: form.value.followContent,
        nextFollowTime: form.value.nextFollowDate ? form.value.nextFollowDate + ' 09:00:00' : null
      }
      const res = await updateFollow(data)
      if (res.code === 200) {
        proxy.$modal.msgSuccess('修改成功')
        setTimeout(() => uni.navigateBack(), 1500)
      } else { proxy.$modal.msgError(res.msg || '修改失败') }
    } else {
      const data = {
        customerId: customerId.value,
        followType: form.value.followType,
        followContent: form.value.followContent,
        followTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
        nextFollowTime: form.value.nextFollowDate ? form.value.nextFollowDate + ' 09:00:00' : null
      }
      const res = await addFollow(data)
      if (res.code === 200) {
        proxy.$modal.msgSuccess('跟进记录添加成功')
        setTimeout(() => uni.navigateBack(), 1500)
      } else { proxy.$modal.msgError(res.msg || '提交失败') }
    }
  } catch (e) { proxy.$modal.msgError(isEdit.value ? '修改失败' : '提交失败') }
  finally { submitting.value = false }
}

onLoad((options) => {
  if (options.customerId) customerId.value = options.customerId
  if (options.id) {
    if (!canFollowEdit()) {
      proxy.$modal.msgError('无编辑跟进权限（system:follow:edit）')
      setTimeout(() => uni.navigateBack(), 1200)
      return
    }
    followId.value = options.id
    isEdit.value = true
    uni.setNavigationBarTitle({ title: '编辑跟进记录' })
    loadFollowData()
  } else if (!canFollowAdd()) {
    if (options.agentPrefill === '1') {
      uni.removeStorageSync('salesAgentFollowPrefill')
    }
    proxy.$modal.msgError('无新增跟进权限（system:follow:add）')
    setTimeout(() => uni.navigateBack(), 1200)
  } else {
    applyAgentPrefill(options)
  }
})
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base); padding: 32rpx; position: relative; overflow: hidden; }

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.form-card {
  position: relative; z-index: 1;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 40rpx 32rpx; margin-bottom: 24rpx;
  box-shadow: var(--shadow-sm); border: 1px solid rgba(255,255,255,0.8);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  
  .form-title { font-size: 34rpx; font-weight: 800; color: var(--text-title); margin-bottom: 32rpx; padding-bottom: 24rpx; border-bottom: 1px solid rgba(191,162,219,0.2); }
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.tip-text { padding: 40rpx 0; text-align: center; color: var(--text-secondary); font-size: 28rpx; font-weight: 600; }

.agent-prefill-card {
  position: relative; z-index: 1;
  padding: 24rpx 28rpx; margin-bottom: 24rpx;
  border-radius: 28rpx; background: rgba(154,209,224,0.16);
  border: 1px solid rgba(154,209,224,0.28);
  .agent-prefill-title { display: block; font-size: 28rpx; font-weight: 800; color: var(--text-title); }
  .agent-prefill-desc { display: block; margin-top: 8rpx; font-size: 24rpx; line-height: 1.5; color: var(--text-secondary); }
}

.type-grid { display: flex; gap: 16rpx; flex-wrap: wrap;
  .type-item {
    flex: 1 1 calc(50% - 16rpx); display: flex; align-items: center; justify-content: center; gap: 12rpx; height: 100rpx;
    background: rgba(255,255,255,0.6); border: 1px solid rgba(255,255,255,0.8); border-radius: 28rpx; box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.05); transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
    &.active { background: linear-gradient(135deg, var(--brand), var(--brand-light)); border-color: transparent; box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.4); .type-name { color: #fff; font-weight: 800; } transform: scale(0.96); }
    .type-icon { margin-right: 4rpx; }
    .type-name { font-size: 30rpx; font-weight: 600; color: var(--text-secondary); transition: color 0.2s; }
  }
}

.textarea-wrap { position: relative;
  .form-textarea { width: 100%; height: 280rpx; background: rgba(255,255,255,0.6); border: 1px solid rgba(191,162,219,0.3); border-radius: 28rpx; padding: 28rpx 32rpx; font-size: 30rpx; color: var(--text-title); box-sizing: border-box; box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02); transition: all 0.3s;
    &:focus { background: #fff; border-color: var(--brand); box-shadow: 0 0 0 4rpx rgba(191,162,219,0.2); }
  }
  .char-count { position: absolute; right: 28rpx; bottom: 28rpx; font-size: 24rpx; color: var(--text-secondary); font-weight: 600; }
}

.picker-row {
  display: flex; justify-content: space-between; align-items: center; height: 104rpx;
  background: rgba(255,255,255,0.6); border: 1px solid rgba(191,162,219,0.3); border-radius: 28rpx; padding: 0 32rpx; box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02); transition: all 0.3s;
  &:active { background: #fff; }
  .picker-label { font-size: 30rpx; color: var(--text-title); font-weight: 700; }
  .picker-value { font-size: 30rpx; color: var(--brand); font-weight: 700; flex: 1; text-align: right; margin-right: 16rpx; }
  .picker-placeholder { font-size: 28rpx; color: var(--text-secondary); font-weight: 600; flex: 1; text-align: right; margin-right: 16rpx; }
  .picker-arrow { font-size: 36rpx; color: var(--text-muted); }
}

.submit-area {
  padding: 40rpx 0 80rpx; position: relative; z-index: 1;
  .submit-btn {
    background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; border-radius: 36rpx; height: 112rpx; line-height: 112rpx; font-size: 34rpx; font-weight: 800; border: none; box-shadow: 0 12rpx 32rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4); border: 1px solid rgba(255,255,255,0.5); transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
    &[disabled] { opacity: 0.6; }
    &:active { transform: scale(0.95); box-shadow: 0 4rpx 16rpx rgba(191,162,219,0.2); }
  }
}
</style>
