<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view class="form-card">
      <view class="card-title">基本信息</view>
      
      <view class="form-item">
        <text class="form-label required">用户昵称</text>
        <input class="form-input" v-model="user.nickName" placeholder="请输入昵称" />
      </view>

      <view class="form-item">
        <text class="form-label required">手机号码</text>
        <input class="form-input" v-model="user.phonenumber" placeholder="请输入手机号码" type="tel" maxlength="11" />
      </view>

      <view class="form-item">
        <text class="form-label required">邮箱</text>
        <input class="form-input" v-model="user.email" placeholder="请输入邮箱" type="text" />
      </view>

      <view class="form-item">
        <text class="form-label required">性别</text>
        <view class="radio-group">
          <view class="radio-item" :class="{ 'active': user.sex === '0' }" @click="user.sex = '0'">
            <text class="radio-icon">👨</text>
            <text class="radio-text">男</text>
          </view>
          <view class="radio-item" :class="{ 'active': user.sex === '1' }" @click="user.sex = '1'">
            <text class="radio-icon">👩</text>
            <text class="radio-text">女</text>
          </view>
        </view>
      </view>
    </view>

    <view class="submit-area">
      <button class="submit-btn" @click="submit" :disabled="submitting">
        {{ submitting ? '提交中...' : '保存修改' }}
      </button>
    </view>
  </view>
</template>

<script setup>
  import { getUserProfile, updateUserProfile } from "@/api/system/user"
  import { ref, getCurrentInstance } from "vue"

  const { proxy } = getCurrentInstance()
  const submitting = ref(false)
  
  const user = ref({
    nickName: "",
    phonenumber: "",
    email: "",
    sex: ""
  })

  function getUser() {
    getUserProfile().then(response => {
      user.value = response.data
    })
  }

  function validate() {
    if (!user.value.nickName || !user.value.nickName.trim()) {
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
    return true
  }

  async function submit() {
    if (!validate()) return
    submitting.value = true
    try {
      const res = await updateUserProfile(user.value)
      if (res.code === 200) {
        proxy.$modal.msgSuccess("修改成功")
        setTimeout(() => { uni.navigateBack() }, 1500)
      } else {
        proxy.$modal.msgError(res.msg || "修改失败")
      }
    } catch (error) {
    } finally {
      submitting.value = false
    }
  }

  getUser()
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

.radio-group {
  display: flex; gap: 24rpx;
  .radio-item {
    flex: 1; height: 100rpx;
    background: rgba(255,255,255,0.6);
    border: 1px solid rgba(191,162,219,0.3);
    border-radius: 28rpx;
    display: flex; justify-content: center; align-items: center; gap: 12rpx;
    transition: all 0.3s;
    &.active {
      background: linear-gradient(135deg, var(--brand), var(--brand-light));
      border-color: transparent; box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.4);
      .radio-text, .radio-icon { color: #fff; font-weight: 800; }
      transform: scale(0.96);
    }
    .radio-text { font-size: 30rpx; font-weight: 600; color: var(--text-secondary); transition: color 0.2s; }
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
  .form-item .form-input, .radio-group .radio-item { background: rgba(15,23,42,0.6); }
}
</style>
