<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="form-card">
      <view class="card-title">修改密码</view>
      
      <view class="form-item">
        <text class="form-label required">旧密码</text>
        <input class="form-input" type="password" v-model="user.oldPassword" placeholder="请输入旧密码" />
      </view>

      <view class="form-item">
        <text class="form-label required">新密码</text>
        <input class="form-input" type="password" v-model="user.newPassword" placeholder="请输入新密码 (6-20位)" maxlength="20" />
      </view>

      <view class="form-item">
        <text class="form-label required">确认密码</text>
        <input class="form-input" type="password" v-model="user.confirmPassword" placeholder="请确认新密码" maxlength="20" />
      </view>
    </view>

    <view class="submit-area">
      <button class="submit-btn" @click="submit" :disabled="submitting">
        {{ submitting ? '提交中...' : '确认修改' }}
      </button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
  import { updateUserPwd } from "@/api/system/user"
  import { ref, reactive, getCurrentInstance } from "vue"
  import AppOverlayHost from '@/components/AppOverlayHost.vue'

  const { proxy } = getCurrentInstance()
  const submitting = ref(false)
  
  const user = reactive({
    oldPassword: "",
    newPassword: "",
    confirmPassword: ""
  })

  function validate() {
    if (!user.oldPassword) {
      proxy.$modal.msgError('旧密码不能为空')
      return false
    }
    if (!user.newPassword) {
      proxy.$modal.msgError('新密码不能为空')
      return false
    }
    if (user.newPassword.length < 6 || user.newPassword.length > 20) {
      proxy.$modal.msgError('新密码长度应在 6 到 20 个字符')
      return false
    }
    if (!user.confirmPassword) {
      proxy.$modal.msgError('确认密码不能为空')
      return false
    }
    if (user.newPassword !== user.confirmPassword) {
      proxy.$modal.msgError('两次输入的密码不一致')
      return false
    }
    return true
  }

  async function submit() {
    if (!validate()) return
    submitting.value = true
    try {
      const res = await updateUserPwd(user.oldPassword, user.newPassword)
      if (res.code === 200) {
        proxy.$modal.msgSuccess("修改成功")
        setTimeout(() => { uni.navigateBack() }, 1500)
      } else {
        proxy.$modal.msgError(res.msg || "修改失败")
      }
    } catch (e) {
    } finally {
      submitting.value = false
    }
  }
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding: 32rpx;
  position: relative;
  overflow: hidden;
}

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
  border-radius: 36rpx;
  padding: 40rpx 32rpx;
  margin-top: 16rpx;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  .card-title {
    font-size: 34rpx;
    font-weight: 800;
    color: var(--text-title);
    margin-bottom: 32rpx;
    padding-bottom: 24rpx;
    border-bottom: 1px solid rgba(191,162,219,0.2);
  }
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.form-item {
  margin-bottom: 32rpx;

  .form-label {
    font-size: 26rpx;
    color: var(--text-title);
    margin-bottom: 16rpx;
    display: block;
    font-weight: 800;
    letter-spacing: 0.02em;

    &.required::before {
      content: '* ';
      color: var(--error);
    }
  }

  .form-input {
    width: 100%; height: 100rpx;
    background: rgba(255,255,255,0.6);
    border: 1px solid rgba(191,162,219,0.3);
    border-radius: 28rpx; padding: 0 32rpx;
    font-size: 30rpx; color: var(--text-title);
    box-sizing: border-box; transition: all 0.3s ease;
    box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02);
    
    &:focus { background: #fff; border-color: var(--brand); box-shadow: 0 0 0 4rpx rgba(191,162,219,0.2); }
  }
}

.submit-area {
  padding: 60rpx 0 80rpx; position: relative; z-index: 1;

  .submit-btn {
    background: linear-gradient(135deg, var(--brand), var(--brand-light));
    color: #fff; border-radius: 36rpx;
    height: 112rpx; line-height: 112rpx;
    font-size: 34rpx; font-weight: 800; border: none;
    box-shadow: 0 12rpx 32rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4);
    border: 1px solid rgba(255,255,255,0.5);
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);

    &[disabled] { opacity: 0.6; }
    &:active { transform: scale(0.95); box-shadow: 0 4rpx 16rpx rgba(191,162,219,0.2); }
  }
}

.dark-mode {
  .form-card { background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); }
  .form-item .form-input { background: rgba(15,23,42,0.6); }
}
</style>
