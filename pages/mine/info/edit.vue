<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="form-card">
      <view class="card-title">编辑资料</view>

      <view class="profile-mini">
        <view class="mini-avatar">
          <text>{{ displayNameChar }}</text>
        </view>
        <view class="mini-copy">
          <text class="mini-name">{{ user.realName || user.nickName || user.userName || '个人资料' }}</text>
          <text class="mini-sub">手机号变更需要短信验证</text>
        </view>
      </view>

      <view class="form-item">
        <text class="form-label required">用户昵称</text>
        <input class="form-input" v-model="user.nickName" placeholder="请输入昵称" />
      </view>

      <view class="form-item">
        <text class="form-label required">手机号码</text>
        <view class="phone-control">
          <input class="form-input phone-input" v-model="user.phonenumber" placeholder="请输入手机号码" type="tel" maxlength="11" />
          <button class="code-btn" :disabled="!phoneChanged || smsCountdown > 0" @click="sendCode">
            {{ smsCountdown > 0 ? `${smsCountdown}s` : '发送验证码' }}
          </button>
        </view>
        <text class="field-hint" :class="{ warning: phoneChanged }">
          {{ phoneChanged ? '检测到手机号变更，保存前需要完成短信验证码校验。' : '手机号未变更时无需验证码。' }}
        </text>
      </view>

      <view class="form-item" v-if="phoneChanged">
        <text class="form-label required">短信验证码</text>
        <input class="form-input" v-model="user.smsCode" placeholder="请输入6位短信验证码" type="number" maxlength="6" />
      </view>

      <view class="form-item">
        <text class="form-label required">邮箱</text>
        <input class="form-input" v-model="user.email" placeholder="请输入邮箱" type="text" />
      </view>

      <view class="form-item">
        <text class="form-label required">性别</text>
        <view class="radio-group">
          <view class="radio-item" :class="{ active: user.sex === '0' }" @click="user.sex = '0'">
            <text class="radio-text">男</text>
          </view>
          <view class="radio-item" :class="{ active: user.sex === '1' }" @click="user.sex = '1'">
            <text class="radio-text">女</text>
          </view>
          <view class="radio-item" :class="{ active: user.sex === '2' }" @click="user.sex = '2'">
            <text class="radio-text">保密</text>
          </view>
        </view>
      </view>
    </view>

    <view class="submit-area">
      <button class="submit-btn" @click="submit" :disabled="submitting">
        {{ submitting ? '提交中...' : '保存修改' }}
      </button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { getUserProfile, updateUserProfile, sendProfilePhoneCode } from "@/api/system/user"
import { computed, getCurrentInstance, onBeforeUnmount, ref, watch } from "vue"
import { useUserStore } from '@/store'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const submitting = ref(false)
const smsSending = ref(false)
const smsCountdown = ref(0)
let smsTimer = null
const originalPhone = ref("")

const user = ref({
  nickName: "",
  phonenumber: "",
  email: "",
  sex: "2",
  smsCode: ""
})

const displayNameChar = computed(() => {
  const name = user.value.nickName || user.value.realName || user.value.userName || '用'
  return String(name).substring(0, 1)
})

const phoneChanged = computed(() => {
  return String(user.value.phonenumber || '') !== String(originalPhone.value || '')
})

function startCountdown() {
  smsCountdown.value = 60
  clearInterval(smsTimer)
  smsTimer = setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      clearInterval(smsTimer)
      smsTimer = null
    }
  }, 1000)
}

function getUser() {
  getUserProfile().then(response => {
    const data = response.data || {}
    user.value = {
      ...data,
      sex: data.sex ?? '2',
      smsCode: ""
    }
    originalPhone.value = data.phonenumber || ""
  })
}

function validate() {
  if (!user.value.nickName || !String(user.value.nickName).trim()) {
    proxy.$modal.msgError('用户昵称不能为空')
    return false
  }
  const phoneReg = /^1[3-9]\d{9}$/
  if (!user.value.phonenumber || !phoneReg.test(user.value.phonenumber)) {
    proxy.$modal.msgError('请输入正确的手机号码')
    return false
  }
  const emailReg = /^[a-zA-Z0-9_.-]+@[a-zA-Z0-9-]+(\.[a-zA-Z0-9-]+)*\.[a-zA-Z0-9]{2,6}$/
  if (!user.value.email || !emailReg.test(user.value.email)) {
    proxy.$modal.msgError('请输入正确的邮箱地址')
    return false
  }
  if (user.value.sex === undefined || user.value.sex === "") {
    proxy.$modal.msgError('请选择性别')
    return false
  }
  if (phoneChanged.value) {
    if (!user.value.smsCode || !/^\d{6}$/.test(user.value.smsCode)) {
      proxy.$modal.msgError('请输入6位短信验证码')
      return false
    }
  }
  return true
}

function sendCode() {
  if (!phoneChanged.value) {
    proxy.$modal.msgWarning('请先修改手机号，再发送验证码')
    return
  }
  const phoneReg = /^1[3-9]\d{9}$/
  if (!user.value.phonenumber || !phoneReg.test(user.value.phonenumber)) {
    proxy.$modal.msgError('请输入正确的手机号码')
    return
  }
  smsSending.value = true
  sendProfilePhoneCode(user.value.phonenumber).then(() => {
    proxy.$modal.msgSuccess('短信验证码已发送')
    startCountdown()
  }).catch(() => {
  }).finally(() => {
    smsSending.value = false
  })
}

async function submit() {
  if (!validate()) return
  submitting.value = true
  try {
    const payload = {
      ...user.value
    }
    const res = await updateUserProfile(payload)
    if (res.code === 200) {
      proxy.$modal.msgSuccess("修改成功")
      try {
        await userStore.getInfo()
      } catch (e) {}
      setTimeout(() => { uni.navigateBack() }, 1200)
    } else {
      proxy.$modal.msgError(res.msg || "修改失败")
    }
  } catch (error) {
  } finally {
    submitting.value = false
  }
}

getUser()

watch(phoneChanged, changed => {
  if (!changed) {
    user.value.smsCode = ""
  }
})

onBeforeUnmount(() => {
  if (smsTimer) {
    clearInterval(smsTimer)
  }
})
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding: 32rpx;
  position: relative;
  overflow: hidden;
}

.ambient-blob {
  position: absolute;
  top: -10vh;
  right: -20vw;
  width: 70vw;
  height: 70vw;
  border-radius: 50%;
  background: rgba(191, 162, 219, 0.4);
  filter: blur(80px);
  z-index: 0;
  pointer-events: none;
}

.form-card {
  position: relative;
  z-index: 1;
  background: rgba(255,255,255,0.7);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  padding: 40rpx 32rpx;
  margin-top: 16rpx;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
}

.card-title {
  font-size: 34rpx;
  font-weight: 800;
  color: var(--text-title);
  margin-bottom: 28rpx;
  padding-bottom: 24rpx;
  border-bottom: 1px solid rgba(191,162,219,0.2);
}

.profile-mini {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 28rpx;
  padding: 20rpx;
  border-radius: 28rpx;
  background: rgba(191,162,219,0.08);
}

.mini-avatar {
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  text {
    color: #fff;
    font-size: 34rpx;
    font-weight: 800;
  }
}

.mini-copy {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.mini-name {
  font-size: 28rpx;
  font-weight: 800;
  color: var(--text-title);
}

.mini-sub {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.form-item {
  margin-bottom: 32rpx;
}

.form-label {
  font-size: 26rpx;
  color: var(--text-title);
  margin-bottom: 16rpx;
  display: block;
  font-weight: 800;
  letter-spacing: 0.02em;
}

.required::before {
  content: '* ';
  color: var(--error);
}

.form-input {
  width: 100%;
  height: 100rpx;
  background: rgba(255,255,255,0.6);
  border: 1px solid rgba(191,162,219,0.3);
  border-radius: 28rpx;
  padding: 0 32rpx;
  font-size: 30rpx;
  color: var(--text-title);
  box-sizing: border-box;
  transition: all 0.3s ease;
  box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02);
}

.phone-control {
  display: flex;
  gap: 16rpx;
  align-items: stretch;
}

.phone-input {
  flex: 1;
}

.code-btn {
  width: 180rpx;
  height: 100rpx;
  line-height: 100rpx;
  padding: 0;
  border-radius: 28rpx;
  background: rgba(191,162,219,0.12);
  color: var(--brand);
  font-size: 24rpx;
  font-weight: 800;
  border: 1px solid rgba(191,162,219,0.28);
}

.code-btn[disabled] {
  opacity: 0.55;
}

.field-hint {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
  line-height: 1.5;
}

.field-hint.warning {
  color: #B7791F;
}

.radio-group {
  display: flex;
  gap: 16rpx;
}

.radio-item {
  flex: 1;
  height: 100rpx;
  background: rgba(255,255,255,0.6);
  border: 1px solid rgba(191,162,219,0.3);
  border-radius: 28rpx;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: all 0.3s;
}

.radio-item.active {
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  border-color: transparent;
  box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.4);
}

.radio-text {
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-secondary);
}

.radio-item.active .radio-text {
  color: #fff;
  font-weight: 800;
}

.submit-area {
  padding: 60rpx 0 80rpx;
  position: relative;
  z-index: 1;
}

.submit-btn {
  background: linear-gradient(135deg, var(--brand), var(--brand-light));
  color: #fff;
  border-radius: 36rpx;
  height: 112rpx;
  line-height: 112rpx;
  font-size: 34rpx;
  font-weight: 800;
  border: none;
  box-shadow: 0 12rpx 32rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4);
  border: 1px solid rgba(255,255,255,0.5);
}

.submit-btn[disabled] {
  opacity: 0.6;
}

.dark-mode {
  .form-card {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
  }

  .form-input,
  .radio-item,
  .profile-mini {
    background: rgba(15,23,42,0.6);
  }
}
</style>
