<template>
  <view class="register-page" :class="{ 'dark-mode': $isDark }">
    <view class="ambient-blob top-blob"></view>
    <view class="ambient-blob bottom-blob"></view>

    <view class="status-safe"></view>

    <view class="register-shell">
      <view class="topbar">
        <view class="nav-back" @click="handleUserLogin">&#8249;</view>
        <view class="nav-copy">
          <text class="nav-title">账号注册</text>
          <text class="nav-sub">欢迎加入 {{ globalConfig?.appInfo?.appName || '企业管理平台' }}</text>
        </view>
      </view>

      <view class="hero-card">
        <view class="hero-badge">Create Account</view>
        <view class="hero-main">
          <image class="hero-logo" :src="globalConfig.appInfo.logo" mode="aspectFit" />
          <view class="hero-copy">
            <text class="hero-title">创建你的企业账号</text>
            <text class="hero-desc">完善基础信息后即可开始使用移动端办公能力，注册成功后可直接返回登录。</text>
          </view>
        </view>
      </view>

      <scroll-view class="register-scroll" scroll-y>
        <view class="register-card">
          <view class="section-card">
            <view class="section-head">
              <text class="section-title">账号信息</text>
              <text class="section-sub">用于登录系统和完成身份校验</text>
            </view>

            <view class="field-grid two-col">
              <view class="field glass-field">
                <text class="field-label">用户名</text>
                <input v-model="registerForm.username" class="field-input" type="text" placeholder="请输入 2-20 位用户名" maxlength="20" />
              </view>

              <view class="field glass-field">
                <text class="field-label">真实姓名</text>
                <input v-model="registerForm.realName" class="field-input" type="text" placeholder="请输入真实姓名" maxlength="30" />
              </view>

              <view class="field glass-field">
                <text class="field-label">登录密码</text>
                <input v-model="registerForm.password" class="field-input" type="password" placeholder="请输入 5-20 位密码" maxlength="20" />
              </view>

              <view class="field glass-field">
                <text class="field-label">确认密码</text>
                <input v-model="registerForm.confirmPassword" class="field-input" type="password" placeholder="请再次输入密码" maxlength="20" />
              </view>
            </view>
          </view>

          <view class="section-card accent-card">
            <view class="section-head">
              <text class="section-title">实名认证</text>
              <text class="section-sub">用于实名入职及企业内部身份识别</text>
            </view>

            <view class="field glass-field">
              <text class="field-label">身份证号</text>
              <input
                v-model="registerForm.idCard"
                class="field-input"
                type="text"
                placeholder="请输入 18 位身份证号"
                maxlength="18"
                @blur="onIdCardBlur"
              />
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
              <text class="section-sub">选择你的部门与岗位角色，注册后会自动绑定</text>
            </view>

            <view class="field-grid two-col">
              <picker mode="selector" :range="deptFlatList" range-key="label" @change="onDeptChange">
                <view class="field glass-field picker-field">
                  <text class="field-label">所属部门</text>
                  <view class="picker-value" :class="{ placeholder: !registerForm.deptId }">
                    <text>{{ deptLabel || '请选择部门' }}</text>
                    <text class="picker-arrow">›</text>
                  </view>
                </view>
              </picker>

              <picker mode="selector" :range="roleOptions" range-key="roleName" @change="onRoleChange">
                <view class="field glass-field picker-field">
                  <text class="field-label">角色岗位</text>
                  <view class="picker-value" :class="{ placeholder: !registerForm.roleId }">
                    <text>{{ roleLabel || '请选择角色' }}</text>
                    <text class="picker-arrow">›</text>
                  </view>
                </view>
              </picker>
            </view>
          </view>

          <view class="section-card">
            <view class="section-head">
              <text class="section-title">联系信息</text>
              <text class="section-sub">手机号必填，邮箱可选</text>
            </view>

            <view class="field-grid two-col">
              <view class="field glass-field">
                <text class="field-label">手机号</text>
                <input v-model="registerForm.phonenumber" class="field-input" type="number" placeholder="请输入手机号" maxlength="11" />
              </view>

              <view class="field glass-field">
                <text class="field-label">邮箱</text>
                <input v-model="registerForm.email" class="field-input" type="text" placeholder="选填，用于通知" maxlength="50" />
              </view>
            </view>
          </view>

          <view v-if="captchaEnabled" class="section-card compact-card">
            <view class="section-head compact">
              <text class="section-title">安全验证</text>
              <text class="section-sub">输入图形验证码后即可提交注册</text>
            </view>

            <view class="captcha-panel">
              <view class="field glass-field captcha-field">
                <text class="field-label">验证码</text>
                <input v-model="registerForm.code" type="number" class="field-input" placeholder="请输入验证码" maxlength="4" />
              </view>
              <image :src="codeUrl" @click="getCode" class="captcha-img" mode="aspectFit" />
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

      <view class="agreement-bar">
        <text class="agreement-text">注册即代表你同意平台账号规范与企业内部管理要求。</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance, onMounted } from 'vue'
import { getCodeImg, register as registerApi, registerDeptTree, registerRoleList } from '@/api/login'
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import { useConfigStore } from '@/store'

const { proxy } = getCurrentInstance()
const globalConfig = useConfigStore().config

const codeUrl = ref('')
const captchaEnabled = ref(true)
const deptFlatList = ref([])
const roleOptions = ref([])
const idCardInfo = ref(null)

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
  code: '',
  uuid: ''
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
    roleOptions.value = rRes.data || []
  } catch (e) {
    uni.showToast({ title: '加载部门或角色失败', icon: 'none' })
  }
}

function getCode() {
  getCodeImg().then(res => {
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = 'data:image/gif;base64,' + res.img
      registerForm.value.uuid = res.uuid
    }
  })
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
}

function onRoleChange(e) {
  const index = Number(e.detail.value)
  const row = roleOptions.value[index]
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
  if (!form.phonenumber || !/^1[3-9]\d{9}$/.test(form.phonenumber)) {
    proxy.$modal.msgError('请输入正确手机号')
    return
  }
  if (form.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
    proxy.$modal.msgError('邮箱格式不正确')
    return
  }
  if (!form.code && captchaEnabled.value) {
    proxy.$modal.msgError('请输入验证码')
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
      if (captchaEnabled.value) {
        getCode()
      }
    })
}

onMounted(() => {
  loadRegisterMeta()
  getCode()
})
</script>

<style lang="scss" scoped>
.register-page {
  position: relative;
  min-height: 100vh;
  background: #f8fafc;
  overflow: hidden;
  font-family: -apple-system, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
}

.ambient-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  z-index: 0;
  opacity: 0.7;
  pointer-events: none;
}

.top-blob {
  width: 78vw;
  height: 78vw;
  top: -18vh;
  right: -18vw;
  background: rgba(191, 162, 219, 0.55);
}

.bottom-blob {
  width: 74vw;
  height: 74vw;
  left: -22vw;
  bottom: -14vh;
  background: rgba(154, 209, 224, 0.38);
}

.status-safe {
  height: env(safe-area-inset-top);
  height: constant(safe-area-inset-top);
}

.register-shell {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  padding: 24rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
  padding: 24rpx 28rpx calc(28rpx + constant(safe-area-inset-bottom));
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 24rpx;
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
  background: rgba(255, 255, 255, 0.68);
  border: 1px solid rgba(255, 255, 255, 0.85);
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

.hero-card,
.register-card {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.88);
  box-shadow: 0 20rpx 50rpx rgba(15, 23, 42, 0.08);
}

.hero-card {
  border-radius: 34rpx;
  padding: 28rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.hero-badge {
  align-self: flex-start;
  padding: 10rpx 18rpx;
  border-radius: 999rpx;
  background: rgba(191, 162, 219, 0.16);
  color: #7c3aed;
  font-size: 22rpx;
  font-weight: 800;
  letter-spacing: 0.5rpx;
}

.hero-main {
  display: flex;
  align-items: center;
  gap: 24rpx;
}

.hero-logo {
  width: 104rpx;
  height: 104rpx;
  border-radius: 28rpx;
  background: rgba(255, 255, 255, 0.8);
  padding: 12rpx;
  box-sizing: border-box;
  box-shadow: 0 12rpx 26rpx rgba(191, 162, 219, 0.14);
  flex-shrink: 0;
}

.hero-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.hero-title {
  font-size: 36rpx;
  font-weight: 800;
  color: #241b38;
}

.hero-desc {
  font-size: 24rpx;
  line-height: 1.7;
  color: #6b7280;
}

.register-scroll {
  flex: 1;
  min-height: 0;
}

.register-card {
  border-radius: 36rpx;
  padding: 28rpx;
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.section-card {
  border-radius: 30rpx;
  padding: 24rpx;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.94), rgba(248, 250, 252, 0.88));
  border: 1px solid rgba(191, 162, 219, 0.14);
  box-shadow: inset 0 1rpx 0 rgba(255, 255, 255, 0.75);
}

.accent-card {
  background: linear-gradient(135deg, rgba(250, 245, 255, 0.96), rgba(255, 255, 255, 0.9));
}

.compact-card {
  padding-bottom: 20rpx;
}

.section-head {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  margin-bottom: 20rpx;
}

.section-head.compact {
  margin-bottom: 16rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 800;
  color: #241b38;
}

.section-sub {
  font-size: 22rpx;
  color: #6b7280;
  line-height: 1.6;
}

.field-grid {
  display: grid;
  gap: 18rpx;
}

.field-grid.two-col {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.field {
  min-width: 0;
}

.glass-field {
  padding: 20rpx 22rpx;
  border-radius: 24rpx;
  background: rgba(255, 255, 255, 0.74);
  border: 1px solid rgba(191, 162, 219, 0.14);
  box-shadow: 0 10rpx 24rpx rgba(15, 23, 42, 0.05);
  box-sizing: border-box;
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 22rpx;
  color: #7a8091;
  font-weight: 700;
}

.field-input,
.picker-value {
  width: 100%;
  min-height: 52rpx;
  font-size: 28rpx;
  color: #241b38;
  line-height: 1.5;
  box-sizing: border-box;
}

.picker-field {
  display: flex;
  flex-direction: column;
}

.picker-value {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.picker-value.placeholder {
  color: #9ca3af;
}

.picker-arrow {
  font-size: 34rpx;
  color: #b39bd1;
  flex-shrink: 0;
}

.id-hint-card {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 6rpx;
}

.hint-chip {
  padding: 10rpx 16rpx;
  border-radius: 999rpx;
  background: rgba(191, 162, 219, 0.14);
  color: #6d28d9;
  font-size: 22rpx;
  font-weight: 700;
}

.captcha-panel {
  display: flex;
  align-items: stretch;
  gap: 16rpx;
}

.captcha-field {
  flex: 1;
}

.captcha-img {
  width: 220rpx;
  height: auto;
  min-height: 112rpx;
  border-radius: 24rpx;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(191, 162, 219, 0.16);
  box-shadow: 0 10rpx 24rpx rgba(15, 23, 42, 0.05);
}

.submit-panel {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  padding-top: 6rpx;
}

.btn-primary {
  width: 100%;
  height: 92rpx;
  border: none;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #8b5cf6, #a78bfa);
  color: #fff;
  font-size: 30rpx;
  font-weight: 800;
  box-shadow: 0 16rpx 34rpx rgba(139, 92, 246, 0.24);
}

.btn-primary::after {
  display: none;
}

.helper-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  font-size: 24rpx;
}

.helper-text {
  color: #6b7280;
}

.helper-link {
  color: #7c3aed;
  font-weight: 700;
}

.agreement-bar {
  padding: 8rpx 16rpx 0;
  text-align: center;
}

.agreement-text {
  font-size: 22rpx;
  line-height: 1.7;
  color: #7a8091;
}

.dark-mode {
  background: #0f172a;
}

.dark-mode .nav-title,
.dark-mode .hero-title,
.dark-mode .section-title,
.dark-mode .field-input,
.dark-mode .picker-value,
.dark-mode .nav-back {
  color: #f8fafc;
}

.dark-mode .nav-sub,
.dark-mode .hero-desc,
.dark-mode .section-sub,
.dark-mode .agreement-text,
.dark-mode .helper-text,
.dark-mode .field-label,
.dark-mode .picker-value.placeholder {
  color: #cbd5e1;
}

.dark-mode .hero-card,
.dark-mode .register-card,
.dark-mode .section-card,
.dark-mode .glass-field,
.dark-mode .captcha-img,
.dark-mode .nav-back {
  background: rgba(15, 23, 42, 0.62);
  border-color: rgba(148, 163, 184, 0.18);
}

.dark-mode .hero-badge,
.dark-mode .hint-chip {
  background: rgba(139, 92, 246, 0.2);
  color: #ddd6fe;
}

@media screen and (max-width: 720rpx) {
  .field-grid.two-col {
    grid-template-columns: 1fr;
  }

  .hero-main {
    align-items: flex-start;
  }

  .captcha-panel {
    flex-direction: column;
  }

  .captcha-img {
    width: 100%;
  }
}
</style>
