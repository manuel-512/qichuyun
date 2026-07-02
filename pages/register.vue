<template>
  <view class="register-page" :class="{ 'dark-mode': $isDark }">
    <view class="status-safe"></view>

    <view class="topbar">
      <view class="nav-back" @click="handleUserLogin">&#8249;</view>
      <view class="nav-copy">
        <text class="nav-title">账号注册</text>
        <text class="nav-sub">欢迎加入 {{ globalConfig?.appInfo?.appName || '企业管理平台' }}</text>
      </view>
    </view>

    <scroll-view class="register-scroll" scroll-y>
      <view class="register-card">
        <view class="section-card">
          <view class="section-head">
            <text class="section-title">账号信息</text>
            <text class="section-sub">用于登录系统和完成身份校验</text>
          </view>

          <view class="field">
            <text class="field-label">用户名</text>
            <input v-model="registerForm.username" class="field-input" type="text" placeholder="请输入 2-20 位用户名" maxlength="20" />
          </view>

          <view class="field">
            <text class="field-label">真实姓名</text>
            <input v-model="registerForm.realName" class="field-input" type="text" placeholder="请输入真实姓名" maxlength="30" />
          </view>

          <view class="field">
            <text class="field-label">登录密码</text>
            <view class="password-input-wrap">
              <input
                v-model="registerForm.password"
                class="field-input password-input"
                :type="passwordVisible ? 'text' : 'password'"
                placeholder="请输入 5-20 位密码"
                maxlength="20"
              />
              <view class="password-toggle" @click="passwordVisible = !passwordVisible">
                <uni-icons :type="passwordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
              </view>
            </view>
          </view>

          <view class="field">
            <text class="field-label">确认密码</text>
            <view class="password-input-wrap">
              <input
                v-model="registerForm.confirmPassword"
                class="field-input password-input"
                :type="confirmPasswordVisible ? 'text' : 'password'"
                placeholder="请再次输入密码"
                maxlength="20"
              />
              <view class="password-toggle" @click="confirmPasswordVisible = !confirmPasswordVisible">
                <uni-icons :type="confirmPasswordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
              </view>
            </view>
          </view>
        </view>

        <view class="section-card">
          <view class="section-head">
            <text class="section-title">实名认证</text>
            <text class="section-sub">用于企业内部身份识别</text>
          </view>

          <view class="field">
            <text class="field-label">身份证号</text>
            <input v-model="registerForm.idCard" class="field-input" type="text" placeholder="请输入 18 位身份证号" maxlength="18" @blur="onIdCardBlur" />
          </view>

          <view v-if="idCardInfo" class="id-hint-card">
            <view class="hint-chip">{{ idCardInfo.province }}</view>
            <view class="hint-chip">{{ idCardInfo.birthday }}</view>
            <view class="hint-chip">{{ idCardInfo.gender }}</view>
            <view class="hint-chip">{{ idCardInfo.age }}岁</view>
          </view>
        </view>

        <view class="section-card">
          <view class="section-head">
            <text class="section-title">组织归属</text>
            <text class="section-sub">选择你的部门与岗位角色</text>
          </view>

          <AppPickerField
            :model-value="registerForm.deptId"
            :options="deptFlatList"
            value-key="id"
            title="选择所属部门"
            @change="onDeptChange"
          >
            <view class="field picker-field">
              <text class="field-label">所属部门</text>
              <view class="picker-value" :class="{ placeholder: !registerForm.deptId }">
                <text>{{ deptLabel || '请选择部门' }}</text>
                <text class="picker-arrow">›</text>
              </view>
            </view>
          </AppPickerField>

          <AppPickerField
            :model-value="registerForm.roleId"
            :options="filteredRoleOptions"
            range-key="roleName"
            value-key="roleId"
            title="选择角色岗位"
            @change="onRoleChange"
          >
            <view class="field picker-field">
              <text class="field-label">角色岗位</text>
              <view class="picker-value" :class="{ placeholder: !registerForm.roleId }">
                <text>{{ roleLabel || '请选择角色' }}</text>
                <text class="picker-arrow">›</text>
              </view>
            </view>
          </AppPickerField>
        </view>

        <view class="section-card">
          <view class="section-head">
            <text class="section-title">联系信息</text>
            <text class="section-sub">手机号必须通过短信验证码校验</text>
          </view>

          <view class="field">
            <text class="field-label">手机号</text>
            <input v-model="registerForm.phonenumber" class="field-input" type="number" placeholder="请输入手机号" maxlength="11" />
          </view>

          <view class="field">
            <text class="field-label">短信验证码</text>
            <view class="sms-row">
              <input v-model="registerForm.code" class="field-input sms-input" type="number" placeholder="请输入短信验证码" maxlength="6" />
              <button class="sms-btn" :disabled="smsCountdown > 0 || sendingSms" @click="handleSendSms">
                {{ smsCountdown > 0 ? smsCountdown + 's' : '获取验证码' }}
              </button>
            </view>
          </view>

          <view class="field">
            <text class="field-label">邮箱</text>
            <input v-model="registerForm.email" class="field-input" type="text" placeholder="选填，用于通知" maxlength="50" />
          </view>
        </view>

        <view class="submit-panel">
          <button @click="handleRegister" class="btn-primary">立即注册</button>

          <view class="helper-row">
            <text class="helper-text">已有账号？</text>
            <text @click="handleUserLogin" class="helper-link">返回登录</text>
          </view>
        </view>
      </view>
    </scroll-view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted, onBeforeUnmount } from 'vue'
import { register as registerApi, registerDeptTree, registerRoleList, sendSmsRegisterCode } from '@/api/login'
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import { useConfigStore } from '@/store'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const globalConfig = useConfigStore().config

const deptFlatList = ref([])
const roleOptions = ref([])
const idCardInfo = ref(null)
const sendingSms = ref(false)
const smsCountdown = ref(0)
const passwordVisible = ref(false)
const confirmPasswordVisible = ref(false)
let smsTimer = null

const deptRoleKeyMap = {
  100: 'general_manager',
  101: 'admin_manager',
  102: 'sales_manager',
  103: 'finance_manager',
  104: 'promo_manager'
}

const registerForm = ref({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  idCard: '',
  deptId: null,
  roleId: null,
  phonenumber: '',
  email: '',
  code: ''
})

const deptLabel = computed(() => {
  const id = registerForm.value.deptId
  if (id == null) return ''
  const row = deptFlatList.value.find(d => d.id === id)
  return row ? row.label : ''
})

const roleLabel = computed(() => {
  const id = registerForm.value.roleId
  if (id == null) return ''
  const row = roleOptions.value.find(r => r.roleId === id)
  return row ? row.roleName : ''
})

function isEmployeeRole(role) {
  const roleKey = (role?.roleKey || '').trim()
  return roleKey === 'employee' || roleKey.endsWith('_staff')
}

function roleOptionsForDept(deptId) {
  const roleKey = deptRoleKeyMap[Number(deptId)]
  if (!roleKey) return roleOptions.value
  return roleOptions.value.filter(role => role.roleKey === roleKey)
}

const filteredRoleOptions = computed(() => roleOptionsForDept(registerForm.value.deptId))

function syncRoleForDept() {
  const options = roleOptionsForDept(registerForm.value.deptId)
  if (!options.some(role => role.roleId === registerForm.value.roleId)) {
    registerForm.value.roleId = options.length === 1 ? options[0].roleId : null
  }
}

function flattenDeptTree(nodes, out = [], prefix = '') {
  if (!nodes || !nodes.length) return out
  for (const n of nodes) {
    const label = prefix ? `${prefix} / ${n.label}` : (n.label || '')
    if (n.id != null) {
      out.push({ id: n.id, label })
    }
    if (n.children && n.children.length) {
      flattenDeptTree(n.children, out, label)
    }
  }
  return out
}

async function loadRegisterMeta() {
  try {
    const [dRes, rRes] = await Promise.all([registerDeptTree(), registerRoleList()])
    deptFlatList.value = flattenDeptTree(dRes.data || [])
    roleOptions.value = (rRes.data || []).filter(role => !isEmployeeRole(role))
    syncRoleForDept()
  } catch (e) {
    uni.showToast({ title: '加载部门或角色失败', icon: 'none' })
  }
}

function onIdCardBlur() {
  const value = registerForm.value.idCard
  if (!value) {
    idCardInfo.value = null
    return
  }
  const result = validateIdCard(value)
  idCardInfo.value = result.valid ? parseIdCard(value) : null
}

function onDeptChange(e) {
  const index = Number(e.detail.value)
  const row = deptFlatList.value[index]
  registerForm.value.deptId = row ? row.id : null
  syncRoleForDept()
}

function onRoleChange(e) {
  const index = Number(e.detail.value)
  const row = filteredRoleOptions.value[index]
  registerForm.value.roleId = row ? row.roleId : null
}

function handleUserLogin() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
    return
  }
  proxy.$tab.reLaunch('/pages/login')
}

function isValidPhone(phone) {
  return /^1[3-9]\d{9}$/.test(phone)
}

function startSmsCountdown() {
  smsCountdown.value = 60
  if (smsTimer) clearInterval(smsTimer)
  smsTimer = setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      clearInterval(smsTimer)
      smsTimer = null
    }
  }, 1000)
}

async function handleSendSms() {
  const phone = registerForm.value.phonenumber
  if (!isValidPhone(phone)) {
    proxy.$modal.msgError('请输入正确手机号')
    return
  }
  sendingSms.value = true
  try {
    await sendSmsRegisterCode(phone)
    uni.showToast({ title: '验证码已发送', icon: 'success' })
    startSmsCountdown()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || '短信验证码发送失败')
  } finally {
    sendingSms.value = false
  }
}

function handleRegister() {
  const form = registerForm.value
  if (!form.username || form.username.length < 2 || form.username.length > 20) {
    proxy.$modal.msgError('用户名为 2-20 个字符')
    return
  }
  if (!form.password || form.password.length < 5 || form.password.length > 20) {
    proxy.$modal.msgError('密码为 5-20 个字符')
    return
  }
  if (form.password !== form.confirmPassword) {
    proxy.$modal.msgError('两次输入的密码不一致')
    return
  }
  if (!form.realName || form.realName.trim().length < 2 || form.realName.trim().length > 30) {
    proxy.$modal.msgError('真实姓名为 2-30 个字符')
    return
  }
  const idCardResult = validateIdCard((form.idCard || '').trim())
  if (!idCardResult.valid) {
    proxy.$modal.msgError(idCardResult.message)
    return
  }
  if (!form.deptId) {
    proxy.$modal.msgError('请选择部门')
    return
  }
  if (!form.roleId) {
    proxy.$modal.msgError('请选择角色')
    return
  }
  if (!isValidPhone(form.phonenumber)) {
    proxy.$modal.msgError('请输入正确手机号')
    return
  }
  if (!form.code) {
    proxy.$modal.msgError('请输入短信验证码')
    return
  }
  if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
    proxy.$modal.msgError('邮箱格式不正确')
    return
  }

  proxy.$modal.loading('注册中，请耐心等待...')
  const { confirmPassword, ...payload } = form
  payload.idCard = (payload.idCard || '').trim().toUpperCase()
  payload.realName = (payload.realName || '').trim()

  registerApi(payload)
    .then(() => {
      proxy.$modal.closeLoading()
      uni.showModal({
        title: '系统提示',
        content: `账号 ${registerForm.value.username} 注册成功，是否返回登录？`,
        success(res) {
          if (res.confirm) {
            uni.redirectTo({ url: '/pages/login' })
          }
        }
      })
    })
    .catch(() => {
      proxy.$modal.closeLoading()
    })
}

onMounted(loadRegisterMeta)

onBeforeUnmount(() => {
  if (smsTimer) clearInterval(smsTimer)
})
</script>

<style lang="scss" scoped>
.register-page {
  min-height: 100vh;
  background: #f8fafc;
  padding: 24rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  font-family: -apple-system, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
}

.status-safe {
  height: env(safe-area-inset-top);
  height: constant(safe-area-inset-top);
}

.topbar {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.nav-back {
  width: 72rpx;
  height: 72rpx;
  border-radius: 24rpx;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 44rpx;
  color: #2b2340;
  box-shadow: 0 12rpx 30rpx rgba(15, 23, 42, 0.08);
}

.nav-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.nav-title {
  font-size: 40rpx;
  font-weight: 800;
  color: #241b38;
}

.nav-sub {
  font-size: 24rpx;
  color: #6b7280;
  line-height: 1.6;
}

.register-scroll {
  flex: 1;
  min-height: 0;
}

.register-card {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.section-card,
.submit-panel {
  background: #fff;
  border-radius: 28rpx;
  padding: 28rpx;
  box-shadow: 0 12rpx 32rpx rgba(15, 23, 42, 0.06);
}

.section-head {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  margin-bottom: 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #111827;
}

.section-sub {
  font-size: 24rpx;
  color: #6b7280;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  margin-bottom: 20rpx;
}

.field:last-child {
  margin-bottom: 0;
}

.field-label {
  font-size: 24rpx;
  font-weight: 700;
  color: #374151;
}

.field-input,
.picker-value {
  min-height: 78rpx;
  border-radius: 18rpx;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  padding: 0 22rpx;
  box-sizing: border-box;
  font-size: 28rpx;
  color: #111827;
}

.password-input-wrap {
  position: relative;
  display: flex;
  align-items: center;
  width: 100%;
}

.password-input {
  padding-right: 88rpx;
}

.password-toggle {
  position: absolute;
  top: 0;
  right: 14rpx;
  bottom: 0;
  width: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2;
}

.password-toggle:active {
  opacity: 0.65;
}

.picker-value {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.placeholder {
  color: #9ca3af;
}

.picker-arrow {
  font-size: 34rpx;
  color: #9ca3af;
}

.id-hint-card {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.hint-chip {
  padding: 8rpx 14rpx;
  border-radius: 999rpx;
  background: #ecfdf5;
  color: #059669;
  font-size: 22rpx;
  font-weight: 700;
}

.sms-row {
  display: flex;
  gap: 14rpx;
  align-items: center;
}

.sms-input {
  flex: 1;
  min-width: 0;
}

.sms-btn {
  width: 190rpx;
  height: 78rpx;
  line-height: 78rpx;
  padding: 0;
  border-radius: 18rpx;
  background: #2563eb;
  color: #fff;
  font-size: 24rpx;
  font-weight: 700;
}

.sms-btn[disabled] {
  background: #cbd5e1;
  color: #fff;
}

.btn-primary {
  height: 88rpx;
  line-height: 88rpx;
  border-radius: 22rpx;
  background: #2563eb;
  color: #fff;
  font-size: 30rpx;
  font-weight: 800;
}

.helper-row {
  display: flex;
  justify-content: center;
  gap: 8rpx;
  margin-top: 22rpx;
  font-size: 24rpx;
}

.helper-text {
  color: #6b7280;
}

.helper-link {
  color: #2563eb;
  font-weight: 800;
}
</style>
