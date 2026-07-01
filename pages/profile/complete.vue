<template>
  <view class="complete-page">
    <view class="status-bar" :style="{ height: statusBarHeight + 'px' }"></view>

    <view class="complete-container">
      <view class="header">
        <text class="title">完善个人信息</text>
        <text class="subtitle">请完善以下信息后继续使用系统</text>
      </view>

      <view class="form">
        <!-- 真实姓名 -->
        <view class="field">
          <text class="field-label">真实姓名 <text class="required">*</text></text>
          <input
            v-model="form.realName"
            class="field-input"
            placeholder="请输入真实姓名"
            maxlength="30"
          />
        </view>

        <!-- 身份证号 -->
        <view class="field">
          <text class="field-label">身份证号 <text class="required">*</text></text>
          <input
            v-model="form.idCard"
            class="field-input"
            placeholder="请输入18位身份证号"
            maxlength="18"
            @blur="handleIdCardBlur"
          />
          <view v-if="idCardInfo" class="id-info">
            <text>{{ idCardInfo.province }}</text>
            <text>{{ idCardInfo.birthday }}</text>
            <text>{{ idCardInfo.gender }}</text>
            <text>{{ idCardInfo.age }}岁</text>
          </view>
        </view>

        <!-- 所属角色 -->
        <view class="field">
          <text class="field-label">所属角色 <text class="required">*</text></text>
          <AppPickerField
            :model-value="form.roleId"
            :options="roleList"
            range-key="roleName"
            value-key="roleId"
            title="选择所属角色"
            @change="handleRoleChange"
          >
            <view class="picker-input">
              <text :class="form.roleId ? '' : 'placeholder'">
                {{ selectedRoleName || '请选择所属角色' }}
              </text>
              <text class="arrow">›</text>
            </view>
          </AppPickerField>
        </view>

        <!-- 手机号码 -->
        <view class="field">
          <text class="field-label">手机号码 <text class="required">*</text></text>
          <input
            v-model="form.phonenumber"
            class="field-input"
            type="number"
            placeholder="请输入手机号码"
            maxlength="11"
          />
        </view>

        <!-- 邮箱地址 -->
        <view class="field">
          <text class="field-label">邮箱地址</text>
          <input
            v-model="form.email"
            class="field-input"
            placeholder="请输入邮箱地址（可选）"
            maxlength="50"
          />
        </view>

        <!-- 提交按钮 -->
        <button class="submit-btn" @click="handleSubmit">提交信息</button>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, getCurrentInstance, onMounted } from 'vue'
import { roleListSelect, updateUserProfile } from '@/api/system/user'
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import { useUserStore } from '@/store'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

const statusBarHeight = ref(20)
const form = ref({
  realName: '',
  idCard: '',
  roleId: null,
  phonenumber: '',
  email: ''
})

const roleList = ref([])
const selectedRoleName = ref('')
const idCardInfo = ref(null)

function isEmployeeRole(role) {
  const roleKey = (role?.roleKey || '').trim()
  return roleKey === 'employee' || roleKey.endsWith('_staff')
}

// 身份证号失焦验证
function handleIdCardBlur() {
  if (!form.value.idCard) return

  const result = validateIdCard(form.value.idCard)
  if (result.valid) {
    idCardInfo.value = parseIdCard(form.value.idCard)
  } else {
    idCardInfo.value = null
    uni.showToast({ title: result.message, icon: 'none' })
  }
}

// 角色选择
function handleRoleChange(e) {
  const index = e.detail.value
  form.value.roleId = roleList.value[index].roleId
  selectedRoleName.value = roleList.value[index].roleName
}

// 获取角色列表
function getRoleList() {
  roleListSelect().then(res => {
    roleList.value = (res.data || []).filter(role => !isEmployeeRole(role))
  })
}

// 表单验证
function validateForm() {
  if (!form.value.realName) {
    uni.showToast({ title: '请输入真实姓名', icon: 'none' })
    return false
  }

  if (!form.value.idCard) {
    uni.showToast({ title: '请输入身份证号', icon: 'none' })
    return false
  }

  const idCardResult = validateIdCard(form.value.idCard)
  if (!idCardResult.valid) {
    uni.showToast({ title: idCardResult.message, icon: 'none' })
    return false
  }

  if (!form.value.roleId) {
    uni.showToast({ title: '请选择所属角色', icon: 'none' })
    return false
  }

  if (!form.value.phonenumber) {
    uni.showToast({ title: '请输入手机号码', icon: 'none' })
    return false
  }

  const phonePattern = /^1[3-9]\d{9}$/
  if (!phonePattern.test(form.value.phonenumber)) {
    uni.showToast({ title: '请输入正确的手机号码', icon: 'none' })
    return false
  }

  if (form.value.email) {
    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
    if (!emailPattern.test(form.value.email)) {
      uni.showToast({ title: '请输入正确的邮箱地址', icon: 'none' })
      return false
    }
  }

  return true
}

// 提交表单
function handleSubmit() {
  if (!validateForm()) return

  proxy.$modal.loading('提交中...')
  updateUserProfile(form.value).then(() => {
    proxy.$modal.closeLoading()
    uni.showToast({ title: '信息完善成功', icon: 'success' })
    setTimeout(() => {
      userStore.getInfo().then(() => {
        uni.reLaunch({ url: '/pages/index' })
      })
    }, 1500)
  }).catch(() => {
    proxy.$modal.closeLoading()
  })
}

onMounted(() => {
  const systemInfo = uni.getSystemInfoSync()
  statusBarHeight.value = systemInfo.statusBarHeight || 20
  getRoleList()
})
</script>

<style lang="scss" scoped>
.complete-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.complete-container {
  padding: 40px 24px;
}

.header {
  text-align: center;
  margin-bottom: 32px;

  .title {
    display: block;
    font-size: 28px;
    font-weight: 700;
    color: #ffffff;
    margin-bottom: 8px;
  }

  .subtitle {
    display: block;
    font-size: 14px;
    color: rgba(255, 255, 255, 0.8);
  }
}

.form {
  background: #ffffff;
  border-radius: 16px;
  padding: 24px;
}

.field {
  margin-bottom: 20px;

  .field-label {
    display: block;
    font-size: 14px;
    font-weight: 600;
    color: #374151;
    margin-bottom: 8px;

    .required {
      color: #ef4444;
    }
  }

  .field-input {
    width: 100%;
    height: 48px;
    background: #f9fafb;
    border: 1px solid #e5e7eb;
    border-radius: 12px;
    padding: 0 16px;
    font-size: 14px;
    color: #111827;
    box-sizing: border-box;
  }

  .picker-input {
    width: 100%;
    height: 48px;
    background: #f9fafb;
    border: 1px solid #e5e7eb;
    border-radius: 12px;
    padding: 0 16px;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .placeholder {
      color: #9ca3af;
    }

    .arrow {
      font-size: 24px;
      color: #9ca3af;
      transform: rotate(90deg);
    }
  }

  .id-info {
    margin-top: 8px;
    font-size: 12px;
    color: #10b981;

    text {
      margin-right: 12px;
    }
  }
}

.submit-btn {
  width: 100%;
  height: 48px;
  background: linear-gradient(135deg, #667eea, #764ba2);
  border: none;
  border-radius: 12px;
  color: #ffffff;
  font-size: 16px;
  font-weight: 600;
  margin-top: 12px;

  &::after {
    border: none;
  }
}
</style>
