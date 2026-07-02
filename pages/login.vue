<template>
  <view class="login-page">
    <!-- 梦幻环境光晕 background -->
    <view class="ambient-blob top-blob"></view>
    <view class="ambient-blob bottom-blob"></view>

    <!-- 欢迎页 (Welcome Screen) -->
    <view v-if="stage === 'welcome'" class="welcome-screen active">
      <view class="welcome-content">
        <view class="welcome-badge">
          <image src="/static/icons/sparkles.svg" class="badge-icon" mode="aspectFit" />
          <text class="badge-text">灵感之境</text>
        </view>

        <text class="welcome-title">漫步云端，</text>
        <text class="welcome-title welcome-title-accent">触碰灵感。</text>

        <text class="welcome-desc">打破边界的束缚，在静谧与朦胧中，探索属于您的无垠空间。每一次停留，都是心灵的呼吸。</text>

        <view class="welcome-btn" @click="stage = 'login'">
          <text class="welcome-btn-text">开启旅程</text>
        </view>
      </view>
    </view>

    <!-- 登录页 (Login Form) -->
    <view v-if="stage === 'login'" class="login-screen" :class="{ 'animating-in': stage === 'login' }">
      <!-- 状态栏占位 (如果设置为沉浸式) -->
      <view class="status-bar" :style="{ height: statusBarHeight + 'px' }"></view>

      <view class="login-inner" :class="{ 'mode-switching': isAnimating }">
                   <!-- 登录表单 -->
        <view v-show="formMode === 'login'" class="form-container">
        <text class="login-title">欢迎回来</text>
        <text class="login-sub">登录您的企业账户</text>

        <view class="login-mode-tabs">
          <view class="login-mode-tab" :class="{ active: loginType === 'password' }" @click="switchLoginType('password')">密码登录</view>
          <view class="login-mode-tab" :class="{ active: loginType === 'sms' }" @click="switchLoginType('sms')">短信登录</view>
        </view>

        <template v-if="loginType === 'password'">
          <view class="field">
            <text class="field-label">用户名</text>
            <input
              v-model="loginForm.username"
              class="field-input"
              type="text"
              placeholder="请输入用户名/手机号"
              maxlength="30"
            />
          </view>

          <view class="field">
            <text class="field-label">密码</text>
            <view class="password-input-wrap">
              <input
                v-model="loginForm.password"
                :type="loginPasswordVisible ? 'text' : 'password'"
                class="field-input password-input"
                placeholder="请输入密码"
                maxlength="20"
              />
              <view class="password-toggle" @click="loginPasswordVisible = !loginPasswordVisible">
                <uni-icons :type="loginPasswordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
              </view>
            </view>
          </view>

          <view class="field" v-if="captchaEnabled">
            <text class="field-label">验证码</text>
            <view class="captcha-row">
              <input
                v-model="loginForm.code"
                type="number"
                class="field-input captcha-input"
                placeholder="验证码"
                maxlength="4"
              />
              <image :src="codeUrl" @click="getCode" class="captcha-img" mode="aspectFit"></image>
            </view>
          </view>
        </template>

        <template v-else>
          <view class="field">
            <text class="field-label">手机号</text>
            <input
              v-model="loginForm.phonenumber"
              class="field-input"
              type="number"
              placeholder="请输入手机号"
              maxlength="11"
            />
          </view>

          <view class="field">
            <text class="field-label">短信验证码</text>
            <view class="sms-code-row">
              <input
                v-model="loginForm.smsCode"
                type="number"
                class="field-input sms-code-input"
                placeholder="请输入验证码"
                maxlength="6"
              />
              <button class="sms-code-btn" :disabled="smsSending || smsCountdown > 0" @click="handleSendSmsCode">{{ smsCountdown > 0 ? `${smsCountdown}s` : '获取验证码' }}</button>
            </view>
          </view>
        </template>

        <view class="login-row">
          <view class="remember" @click="toggleRemember">
            <view class="checkbox" :class="{ checked: rememberMe }">
              <text class="checkbox-inner" v-if="rememberMe">✓</text>
            </view>
            <text>记住我</text>
          </view>
          <text @click="switchMode('forgot')" class="text-blue forgot">忘记密码?</text>
        </view>

        <button class="btn-primary" @click="handleLogin">{{ loginType === 'sms' ? '短信登录' : '登录' }}</button>

        <button
          v-if="isAppleLoginVisible"
          class="btn-apple"
          :disabled="appleLoading"
          @click="handleAppleLogin"
        >
          <text class="apple-mark"></text>
          <text>{{ appleLoading ? '苹果授权中...' : '通过Apple登录' }}</text>
        </button>

        <!-- #ifdef APP -->
        <button v-if="isWechatLoginEnabled" class="btn-wechat" :disabled="wechatLoading" @click="handleWechatLogin">
          <text class="wechat-dot"></text>
          <text>{{ wechatLoading ? '微信授权中...' : '微信登录' }}</text>
        </button>
        <!-- #endif -->

        <view class="register-link" v-if="register">
          <text class="text-grey1">还没有账号？</text>
          <text @click="handleUserRegister" class="text-blue link">立即注册</text>
        </view>

      </view>

      <!-- 短信首次登录绑定 -->
      <view v-show="formMode === 'smsBind'" class="form-container">
        <text class="login-title">绑定员工账号</text>
        <text class="login-sub">该手机号已通过短信验证，请输入员工账号和密码完成绑定</text>

        <view class="field">
          <text class="field-label">已验证手机号</text>
          <input
            :value="maskedSmsBindPhone"
            class="field-input"
            type="text"
            disabled
          />
        </view>

        <view class="field">
          <text class="field-label">员工账号</text>
          <input
            v-model="smsBindForm.username"
            class="field-input"
            type="text"
            placeholder="请输入员工账号"
            maxlength="30"
          />
        </view>

        <view class="field">
          <text class="field-label">密码</text>
          <view class="password-input-wrap">
            <input
              v-model="smsBindForm.password"
              :type="smsBindPasswordVisible ? 'text' : 'password'"
              class="field-input password-input"
              placeholder="请输入密码"
              maxlength="20"
            />
            <view class="password-toggle" @click="smsBindPasswordVisible = !smsBindPasswordVisible">
              <uni-icons :type="smsBindPasswordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
            </view>
          </view>
        </view>

        <button class="btn-primary" :disabled="smsBindLoading" @click="handleSmsBindFirst">
          {{ smsBindLoading ? '绑定中...' : '绑定并登录' }}
        </button>

        <view class="register-link">
          <text @click="returnToSmsLogin" class="text-blue link">返回短信登录</text>
        </view>
      </view>

      <!-- 注册表单 -->
      <view v-show="formMode === 'register'" class="form-container">
        <text class="login-title">创建账号</text>
        <text class="login-sub">加入起初云企业管理系统</text>

        <button class="btn-primary" @click="handleUserRegister">前往注册</button>

        <!-- 返回登录 -->
        <view class="register-link">
          <text class="text-grey1">已有账号？</text>
          <text @click="switchMode('login')" class="text-blue link">返回登录</text>
        </view>
      </view>

      <!-- 微信首次登录绑定 -->
      <view v-show="formMode === 'wechatBind'" class="form-container">
        <text class="login-title">绑定系统账号</text>
        <text class="login-sub">首次微信登录，请验证已有企业账户并完成绑定</text>

        <view class="login-mode-tabs">
          <view class="login-mode-tab" :class="{ active: wechatBindType === 'password' }" @click="wechatBindType = 'password'">账号密码</view>
          <view class="login-mode-tab" :class="{ active: wechatBindType === 'sms' }" @click="wechatBindType = 'sms'">短信验证</view>
        </view>

        <template v-if="wechatBindType === 'password'">
          <view class="field">
            <text class="field-label">用户名</text>
            <input
              v-model="wechatBindForm.username"
              class="field-input"
              type="text"
              placeholder="请输入用户名/手机号"
              maxlength="30"
            />
          </view>

          <view class="field">
            <text class="field-label">密码</text>
            <view class="password-input-wrap">
              <input
                v-model="wechatBindForm.password"
                :type="wechatBindPasswordVisible ? 'text' : 'password'"
                class="field-input password-input"
                placeholder="请输入密码"
                maxlength="20"
              />
              <view class="password-toggle" @click="wechatBindPasswordVisible = !wechatBindPasswordVisible">
                <uni-icons :type="wechatBindPasswordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
              </view>
            </view>
          </view>
        </template>

        <template v-else>
          <view class="field">
            <text class="field-label">手机号码</text>
            <input
              v-model="wechatBindSmsForm.phonenumber"
              class="field-input"
              type="number"
              placeholder="请输入已绑定员工账号的手机号"
              maxlength="11"
            />
          </view>

          <view class="field">
            <text class="field-label">短信验证码</text>
            <view class="sms-code-row">
              <input
                v-model="wechatBindSmsForm.smsCode"
                type="number"
                class="field-input sms-code-input"
                placeholder="请输入验证码"
                maxlength="6"
              />
              <button class="sms-code-btn" :disabled="wechatBindSmsSending || wechatBindSmsCountdown > 0" @click="handleSendWechatBindSmsCode">
                {{ wechatBindSmsCountdown > 0 ? `${wechatBindSmsCountdown}s` : '获取验证码' }}
              </button>
            </view>
          </view>
        </template>

        <button class="btn-primary" :disabled="wechatBindLoading" @click="handleWechatBind">
          {{ wechatBindLoading ? '绑定中...' : '绑定并登录' }}
        </button>

        <view class="register-link">
          <text @click="switchMode('login')" class="text-blue link">返回账号登录</text>
        </view>
      </view>

      <view v-show="formMode === 'appleBind'" class="form-container">
        <text class="login-title">绑定系统账号</text>
        <text class="login-sub">首次 Apple 登录，请验证已有企业账户并完成绑定</text>

        <view class="login-mode-tabs">
          <view class="login-mode-tab" :class="{ active: appleBindType === 'password' }" @click="appleBindType = 'password'">账号密码</view>
          <view class="login-mode-tab" :class="{ active: appleBindType === 'sms' }" @click="appleBindType = 'sms'">短信验证</view>
        </view>

        <template v-if="appleBindType === 'password'">
          <view class="field">
            <text class="field-label">用户名</text>
            <input
              v-model="appleBindForm.username"
              class="field-input"
              type="text"
              placeholder="请输入用户名/手机号"
              maxlength="30"
            />
          </view>

          <view class="field">
            <text class="field-label">密码</text>
            <view class="password-input-wrap">
              <input
                v-model="appleBindForm.password"
                :type="appleBindPasswordVisible ? 'text' : 'password'"
                class="field-input password-input"
                placeholder="请输入密码"
                maxlength="20"
              />
              <view class="password-toggle" @click="appleBindPasswordVisible = !appleBindPasswordVisible">
                <uni-icons :type="appleBindPasswordVisible ? 'eye-slash' : 'eye'" size="22" color="#8a94a6" />
              </view>
            </view>
          </view>
        </template>

        <template v-else>
          <view class="field">
            <text class="field-label">手机号</text>
            <input
              v-model="appleBindSmsForm.phonenumber"
              class="field-input"
              type="number"
              placeholder="请输入已绑定员工账号的手机号"
              maxlength="11"
            />
          </view>

          <view class="field">
            <text class="field-label">短信验证码</text>
            <view class="sms-code-row">
              <input
                v-model="appleBindSmsForm.smsCode"
                type="number"
                class="field-input sms-code-input"
                placeholder="请输入验证码"
                maxlength="6"
              />
              <button class="sms-code-btn" :disabled="appleBindSmsSending || appleBindSmsCountdown > 0" @click="handleSendAppleBindSmsCode">
                {{ appleBindSmsCountdown > 0 ? `${appleBindSmsCountdown}s` : '获取验证码' }}
              </button>
            </view>
          </view>
        </template>

        <button class="btn-primary" :disabled="appleBindLoading" @click="handleAppleBind">
          {{ appleBindLoading ? '绑定中...' : '绑定并登录' }}
        </button>

        <view class="register-link">
          <text @click="switchMode('login')" class="text-blue link">返回账号登录</text>
        </view>
      </view>

      <!-- 忘记密码表单 -->
      <view v-show="formMode === 'forgot'" class="form-container">
        <text class="login-title">重置密码</text>
        <text class="login-sub">请联系管理员重置密码</text>

        <!-- 用户名输入 -->
        <view class="field">
          <text class="field-label">用户名</text>
          <input
            v-model="forgotForm.username"
            class="field-input"
            type="text"
            placeholder="请输入用户名"
            maxlength="20"
          />
        </view>

        <!-- 验证码 -->
        <view class="field" v-if="captchaEnabled">
          <text class="field-label">验证码</text>
          <view class="captcha-row">
            <input
              v-model="forgotForm.code"
              type="number"
              class="field-input captcha-input"
              placeholder="请输入验证码"
              maxlength="4"
            />
            <image :src="codeUrl" @click="getCode" class="captcha-img" mode="aspectFit"></image>
          </view>
        </view>

        <!-- 重置按钮 -->
        <button class="btn-primary" @click="handleForgot">重置密码</button>

        <!-- 返回登录 -->
        <view class="register-link">
          <text @click="switchMode('login')" class="text-blue link">返回登录</text>
        </view>
      </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, computed, getCurrentInstance } from "vue"
import { onLoad, onUnload } from "@dcloudio/uni-app"
import { getRememberMe, getRememberedUsername, getRefreshToken, getToken } from '@/utils/auth'
import { getCodeImg, sendSmsLoginCode, register as registerApi } from '@/api/login'
import { useUserStore } from '@/store'
import { refreshAccessTokenIfNeeded } from '@/utils/request'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import { getWechatLoginProvider } from '@/platform-native/wechat'
import { getHarmonyFeatureDisabledMessage, isHarmonyFeatureEnabled } from '@/utils/platform/HarmonyFeatureFlags'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

// --- UI 状态 ---
// 页面阶段：welcome(欢迎页) / login(登录页)；同 APP 生命周期内再次进入本页则直达登录
function resolveLoginStage() {
  try {
    const app = getApp()
    if (app.globalData?._splashShown) return 'login'
    app.globalData._splashShown = true
    return 'welcome'
  } catch (e) {
    return 'welcome'
  }
}
const stage = ref(resolveLoginStage())
const statusBarHeight = ref(20)
const isIOSPlatform = ref(false)
const isAppleLoginVisible = ref(false)
const isWechatLoginEnabled = ref(isHarmonyFeatureEnabled('wechatLogin'))

// 页面模式状态
const formMode = ref('login') // 'login' | 'register' | 'forgot' | 'smsBind' | 'wechatBind' | 'appleBind'
const isAnimating = ref(false)

function isIOSSystemInfo(sysInfo = {}) {
  return [
    sysInfo.platform,
    sysInfo.osName,
    sysInfo.system,
    sysInfo.model,
    sysInfo.deviceModel
  ].some(value => /ios|iphone|ipad|ipod/i.test(String(value || '')))
}

// 获取状态栏高度
try {
  const sysInfo = uni.getSystemInfoSync()
  statusBarHeight.value = sysInfo.statusBarHeight || 20
  isIOSPlatform.value = isIOSSystemInfo(sysInfo)
  const osVersion = String(sysInfo.osVersion || '')
  const majorVersion = Number.parseInt(osVersion.split('.')[0], 10)
  isAppleLoginVisible.value = isIOSPlatform.value && Number.isFinite(majorVersion) && majorVersion >= 13
} catch (e) {
  console.warn('读取状态栏高度失败', e)
}

// --- 原有登录业务逻辑变量 ---
const codeUrl = ref("")
const captchaEnabled = ref(true)
const register = ref(true) // 是否开启注册
const rememberMe = ref(false)

const loginForm = ref({
  username: "",
  password: "",
  code: "",
  uuid: "",
  phonenumber: "",
  smsCode: ""
})

const loginType = ref('password')
const loginPasswordVisible = ref(false)
const smsSending = ref(false)
const smsCountdown = ref(0)
let smsCountdownTimer = null
const smsBindLoading = ref(false)
const smsBindTicket = ref('')
const smsBindPhone = ref('')
const smsBindPasswordVisible = ref(false)
const smsBindForm = ref({
  username: '',
  password: ''
})
const wechatLoading = ref(false)
const appleLoading = ref(false)
const wechatBindLoading = ref(false)
const wechatBindTicket = ref('')
const wechatBindType = ref('password')
const wechatBindPasswordVisible = ref(false)
const wechatBindForm = ref({
  username: '',
  password: ''
})
const wechatBindSmsForm = ref({
  phonenumber: '',
  smsCode: ''
})
const wechatBindSmsSending = ref(false)
const wechatBindSmsCountdown = ref(0)
let wechatBindSmsTimer = null
const appleBindLoading = ref(false)
const appleBindTicket = ref('')
const appleBindType = ref('password')
const appleBindPasswordVisible = ref(false)
const appleBindForm = ref({
  username: '',
  password: ''
})
const appleBindSmsForm = ref({
  phonenumber: '',
  smsCode: ''
})
const appleBindSmsSending = ref(false)
const appleBindSmsCountdown = ref(0)
let appleBindSmsTimer = null

// 注册表单
const registerForm = ref({
  username: "",
  password: "",
  confirmPassword: "",
  code: "",
  uuid: ""
})

// 忘记密码表单
const forgotForm = ref({
  username: "",
  code: "",
  uuid: ""
})

const maskedSmsBindPhone = computed(() => {
  const phone = smsBindPhone.value || loginForm.value.phonenumber || ''
  if (/^1[3-9]\d{9}$/.test(phone)) {
    return `${phone.slice(0, 3)}****${phone.slice(7)}`
  }
  return phone || '手机号已通过短信验证'
})

// 切换记住我
function toggleRemember() {
  rememberMe.value = !rememberMe.value
}

// 模式切换函数
function switchMode(target) {
  if (isAnimating.value) return
  if (target === 'register') {
    handleUserRegister()
    return
  }
  isAnimating.value = true
  formMode.value = target
  setTimeout(() => isAnimating.value = false, 400)

  // 切换模式时刷新验证码
  if (captchaEnabled.value) {
    getCode()
  }
}

function returnToSmsLogin() {
  loginType.value = 'sms'
  switchMode('login')
}

function enterSmsBind(result = {}) {
  smsBindTicket.value = result.bindTicket || ''
  smsBindPhone.value = result.phonenumber || loginForm.value.phonenumber
  smsBindForm.value = {
    username: '',
    password: ''
  }
  formMode.value = 'smsBind'
  uni.showToast({ title: '请先绑定员工账号', icon: 'none' })
}

// 注册处理
function handleRegister() {
  if (!registerForm.value.username) {
    proxy.$modal.msgError("请输入用户名")
    return
  }
  if (!registerForm.value.password) {
    proxy.$modal.msgError("请输入密码")
    return
  }
  if (registerForm.value.password !== registerForm.value.confirmPassword) {
    proxy.$modal.msgError("两次输入的密码不一致")
    return
  }
  if (!registerForm.value.code && captchaEnabled.value) {
    proxy.$modal.msgError("请输入验证码")
    return
  }

  proxy.$modal.loading("注册中...")
  registerApi(registerForm.value).then(() => {
    proxy.$modal.closeLoading()
    uni.showToast({ title: '注册成功', icon: 'success' })
    setTimeout(() => {
      switchMode('login')
      registerForm.value = { username: "", password: "", confirmPassword: "", code: "", uuid: "" }
    }, 1500)
  }).catch(() => {
    proxy.$modal.closeLoading()
    if (captchaEnabled.value) {
      getCode()
    }
  })
}

// 忘记密码处理
function handleForgot() {
  uni.showToast({ title: '请联系管理员重置密码', icon: 'none' })
  setTimeout(() => switchMode('login'), 1500)
}

// 用户注册跳转
function handleUserRegister() {
  proxy.$tab.navigateTo(`/pages/register`)
}

// 获取图形验证码
function getCode() {
  console.log('=== 开始获取验证码 ===')
  getCodeImg().then(res => {
    console.log('验证码接口返回', res)
    console.log('captchaEnabled:', res.captchaEnabled)
    console.log('uuid:', res.uuid)
    console.log('img前10个字符', res.img ? res.img.substring(0, 10) : 'null')

    // 若依的验证码开关
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = 'data:image/gif;base64,' + res.img
      console.log('codeUrl已设置，长度:', codeUrl.value.length)
      console.log('codeUrl前50个字符', codeUrl.value.substring(0, 50))
      loginForm.value.uuid = res.uuid
    } else {
      console.log('验证码已禁用')
    }
  }).catch(e => {
     // fallback if backend error
     console.error('获取验证码失败', e);
     console.error('错误详情:', JSON.stringify(e))
  })
}

// 登录类型切换
function switchLoginType(type) {
  loginType.value = type
}

function startSmsCountdown() {
  smsCountdown.value = 60
  if (smsCountdownTimer) {
    clearInterval(smsCountdownTimer)
  }
  smsCountdownTimer = setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      clearInterval(smsCountdownTimer)
      smsCountdownTimer = null
    }
  }, 1000)
}

function startWechatBindSmsCountdown() {
  wechatBindSmsCountdown.value = 60
  if (wechatBindSmsTimer) {
    clearInterval(wechatBindSmsTimer)
  }
  wechatBindSmsTimer = setInterval(() => {
    wechatBindSmsCountdown.value -= 1
    if (wechatBindSmsCountdown.value <= 0) {
      clearInterval(wechatBindSmsTimer)
      wechatBindSmsTimer = null
    }
  }, 1000)
}

function startAppleBindSmsCountdown() {
  appleBindSmsCountdown.value = 60
  if (appleBindSmsTimer) {
    clearInterval(appleBindSmsTimer)
  }
  appleBindSmsTimer = setInterval(() => {
    appleBindSmsCountdown.value -= 1
    if (appleBindSmsCountdown.value <= 0) {
      clearInterval(appleBindSmsTimer)
      appleBindSmsTimer = null
    }
  }, 1000)
}

function isValidPhone(phone) {
  return /^1[3-9]\d{9}$/.test(phone || '')
}

function handleSendSmsCode() {
  const phone = loginForm.value.phonenumber
  if (!isValidPhone(phone)) {
    proxy.$modal.msgError("请输入正确的手机号码")
    return
  }
  smsSending.value = true
  sendSmsLoginCode(phone).then(() => {
    proxy.$modal.msgSuccess("短信验证码已发送")
    startSmsCountdown()
  }).finally(() => {
    smsSending.value = false
  })
}

function handleSendWechatBindSmsCode() {
  const phone = wechatBindSmsForm.value.phonenumber
  if (!isValidPhone(phone)) {
    proxy.$modal.msgError("请输入正确的手机号码")
    return
  }
  wechatBindSmsSending.value = true
  sendSmsLoginCode(phone).then(() => {
    proxy.$modal.msgSuccess("短信验证码已发送")
    startWechatBindSmsCountdown()
  }).finally(() => {
    wechatBindSmsSending.value = false
  })
}

function handleSendAppleBindSmsCode() {
  const phone = appleBindSmsForm.value.phonenumber
  if (!isValidPhone(phone)) {
    proxy.$modal.msgError("请输入正确的手机号码")
    return
  }
  appleBindSmsSending.value = true
  sendSmsLoginCode(phone).then(() => {
    proxy.$modal.msgSuccess("短信验证码已发送")
    startAppleBindSmsCountdown()
  }).finally(() => {
    appleBindSmsSending.value = false
  })
}

// 登录校验拦截
async function handleLogin() {
  if (loginType.value === 'sms') {
    if (!isValidPhone(loginForm.value.phonenumber)) {
      proxy.$modal.msgError("请输入正确的手机号码")
      return
    }
    if (!loginForm.value.smsCode) {
      proxy.$modal.msgError("请输入短信验证码")
      return
    }
    proxy.$modal.loading("登录中，请耐心等待...")
    smsCodeLogin()
    return
  }

  if (loginForm.value.username === "") {
    proxy.$modal.msgError("请输入账号")
  } else if (loginForm.value.password === "") {
    proxy.$modal.msgError("请输入密码")
  } else if (loginForm.value.code === "" && captchaEnabled.value) {
    proxy.$modal.msgError("请输入验证码")
  } else {
    proxy.$modal.loading("登录中，请耐心等待...")
    pwdLogin()
  }
}

// 密码登录
async function pwdLogin() {
  userStore.login({
    ...loginForm.value,
    rememberMe: rememberMe.value
  }).then((result = {}) => {
    proxy.$modal.closeLoading()
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  }).catch(() => {
    proxy.$modal.closeLoading()
    if (captchaEnabled.value) {
      getCode() // 失败刷新验证码
    }
  })
}

// 短信验证码登录
async function smsCodeLogin() {
  userStore.smsLogin({
    phonenumber: loginForm.value.phonenumber,
    smsCode: loginForm.value.smsCode,
    rememberMe: rememberMe.value
  }).then((result = {}) => {
    proxy.$modal.closeLoading()
    if (result.bindRequired) {
      enterSmsBind(result)
      return
    }
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  }).catch(() => {
    proxy.$modal.closeLoading()
  })
}

async function handleSmsBindFirst() {
  if (!smsBindTicket.value) {
    proxy.$modal.msgError('绑定票据已失效，请重新短信验证')
    returnToSmsLogin()
    return
  }
  if (!smsBindForm.value.username) {
    proxy.$modal.msgError('请输入员工账号')
    return
  }
  if (!smsBindForm.value.password) {
    proxy.$modal.msgError('请输入密码')
    return
  }
  if (smsBindLoading.value) {
    return
  }
  smsBindLoading.value = true
  try {
    const result = await userStore.smsBindFirst({
      ticket: smsBindTicket.value,
      username: smsBindForm.value.username,
      password: smsBindForm.value.password,
      phonenumber: smsBindPhone.value || loginForm.value.phonenumber,
      rememberMe: rememberMe.value
    })
    smsBindTicket.value = ''
    uni.showToast({ title: '绑定成功', icon: 'success' })
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || e || '绑定失败')
  } finally {
    smsBindLoading.value = false
  }
}

function appendAppleAuthCandidates(source, candidates = []) {
  if (!source || typeof source !== 'object') return candidates
  candidates.push(source)
  ;['authResult', 'appleInfo', 'userInfo', 'result'].forEach(key => {
    if (source[key] && typeof source[key] === 'object') {
      candidates.push(source[key])
    }
  })
  return candidates
}

function pickAppleAuthValue(candidates, fields) {
  for (const item of candidates) {
    for (const field of fields) {
      const value = item?.[field]
      if (value == null) continue
      if (typeof value === 'string') {
        const trimmed = value.trim()
        if (trimmed) return trimmed
      } else if (typeof value === 'object') {
        return value
      } else {
        return value
      }
    }
  }
  return ''
}

function normalizeAppleInfo(...sources) {
  const candidates = []
  sources.forEach(source => appendAppleAuthCandidates(source, candidates))
  const identityToken = pickAppleAuthValue(candidates, ['identityToken', 'identity_token', 'idToken', 'id_token'])
  return {
    identityToken,
    authorizationCode: pickAppleAuthValue(candidates, ['authorizationCode', 'authorization_code', 'code']),
    user: pickAppleAuthValue(candidates, ['user', 'userId', 'userID', 'openid', 'sub']),
    email: pickAppleAuthValue(candidates, ['email']),
    fullName: pickAppleAuthValue(candidates, ['fullName', 'full_name', 'nickname', 'nickName'])
  }
}

function requestAppleInfo() {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'apple',
      success: (loginRes) => {
        const loginAppleInfo = normalizeAppleInfo(loginRes)
        if (loginAppleInfo.identityToken) {
          resolve(loginAppleInfo)
          return
        }

        uni.getUserInfo({
          provider: 'apple',
          success: (info) => {
            const appleInfo = normalizeAppleInfo(loginRes, info)
            if (appleInfo.identityToken) {
              resolve(appleInfo)
              return
            }
            console.warn('[AppleLogin] identityToken missing from authorization response', {
              loginKeys: Object.keys(loginRes || {}),
              userInfoKeys: Object.keys(info || {}),
              authResultKeys: Object.keys(info?.authResult || {}),
              appleInfoKeys: Object.keys(info?.appleInfo || {})
            })
            reject(new Error('未获取到 Apple identityToken，请重新授权'))
          },
          fail: (error) => {
            console.warn('[AppleLogin] getUserInfo failed after uni.login', error)
            reject(new Error('未获取到 Apple identityToken，请重新授权'))
          }
        })
      },
      fail: reject
    })
  })
}

function resolveAppleFullName(fullName) {
  if (!fullName) return ''
  if (typeof fullName === 'string') return fullName
  const parts = [
    fullName.givenName,
    fullName.middleName,
    fullName.familyName
  ].filter(Boolean)
  return parts.join(' ')
}

async function handleAppleLogin() {
  if (!isAppleLoginVisible.value) {
    uni.showToast({ title: '当前系统版本暂不支持 Apple 登录', icon: 'none' })
    return
  }
  if (appleLoading.value) return
  appleLoading.value = true
  try {
    const appleInfo = await requestAppleInfo()
    const result = await userStore.appleLogin({
      identityToken: appleInfo.identityToken,
      user: appleInfo.user,
      email: appleInfo.email,
      fullName: resolveAppleFullName(appleInfo.fullName),
      rememberMe: rememberMe.value
    })
    if (result.bindRequired) {
      appleBindTicket.value = result.bindTicket
      formMode.value = 'appleBind'
      uni.showToast({ title: '请先绑定系统账号', icon: 'none' })
      return
    }
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  } catch (e) {
    const message = e?.msg || e?.message || e?.errMsg || 'Apple 登录失败'
    proxy.$modal.msgError(message.length > 18 ? `${message.slice(0, 18)}...` : message)
  } finally {
    appleLoading.value = false
  }
}

async function handleWechatLogin() {
  if (wechatLoading.value) return
  if (!isHarmonyFeatureEnabled('wechatLogin')) {
    uni.showToast({ title: getHarmonyFeatureDisabledMessage('wechatLogin'), icon: 'none' })
    return
  }
  const provider = getWechatLoginProvider()
  if (!provider) {
    uni.showToast({ title: '当前平台暂不支持微信登录', icon: 'none' })
    return
  }
  wechatLoading.value = true
  try {
    const code = await provider.requestWechatCode()
    const result = await userStore.wechatLogin({
      code,
      rememberMe: rememberMe.value
    })
    if (result.bindRequired) {
      wechatBindTicket.value = result.bindTicket
      formMode.value = 'wechatBind'
      uni.showToast({ title: '请先绑定系统账号', icon: 'none' })
      return
    }
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '微信登录失败')
  } finally {
    wechatLoading.value = false
  }
}

async function handleAppleBind() {
  if (!appleBindTicket.value) {
    proxy.$modal.msgError('Apple 授权已失效，请重新点击通过 Apple 登录')
    formMode.value = 'login'
    return
  }

  if (appleBindType.value === 'sms') {
    if (!isValidPhone(appleBindSmsForm.value.phonenumber)) {
      proxy.$modal.msgError('请输入正确的手机号码')
      return
    }
    if (!appleBindSmsForm.value.smsCode) {
      proxy.$modal.msgError('请输入短信验证码')
      return
    }
    appleBindLoading.value = true
    try {
      const result = await userStore.bindAppleBySms({
        ticket: appleBindTicket.value,
        phonenumber: appleBindSmsForm.value.phonenumber,
        smsCode: appleBindSmsForm.value.smsCode,
        rememberMe: rememberMe.value
      })
      uni.showToast({ title: '绑定成功', icon: 'success' })
      if (enterTrustedPrimaryBind(result)) {
        return
      }
      loginSuccess()
    } catch (e) {
      proxy.$modal.msgError(e?.msg || e?.message || '绑定失败')
    } finally {
      appleBindLoading.value = false
    }
    return
  }

  if (!appleBindForm.value.username) {
    proxy.$modal.msgError('请输入账号')
    return
  }
  if (!appleBindForm.value.password) {
    proxy.$modal.msgError('请输入密码')
    return
  }
  appleBindLoading.value = true
  try {
    const result = await userStore.bindApple({
      ticket: appleBindTicket.value,
      username: appleBindForm.value.username,
      password: appleBindForm.value.password,
      rememberMe: rememberMe.value
    })
    uni.showToast({ title: '绑定成功', icon: 'success' })
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '绑定失败')
  } finally {
    appleBindLoading.value = false
  }
}

async function handleWechatBind() {
  if (!isHarmonyFeatureEnabled('wechatBind')) {
    uni.showToast({ title: getHarmonyFeatureDisabledMessage('wechatBind'), icon: 'none' })
    return
  }
  if (wechatBindType.value === 'sms') {
    if (!isValidPhone(wechatBindSmsForm.value.phonenumber)) {
      proxy.$modal.msgError('请输入正确的手机号码')
      return
    }
    if (!wechatBindSmsForm.value.smsCode) {
      proxy.$modal.msgError('请输入短信验证码')
      return
    }
    wechatBindLoading.value = true
    try {
      const result = await userStore.bindWechatBySms({
        ticket: wechatBindTicket.value,
        phonenumber: wechatBindSmsForm.value.phonenumber,
        smsCode: wechatBindSmsForm.value.smsCode,
        rememberMe: rememberMe.value
      })
      uni.showToast({ title: '绑定成功', icon: 'success' })
      if (enterTrustedPrimaryBind(result)) {
        return
      }
      loginSuccess()
    } catch (e) {
      proxy.$modal.msgError(e?.msg || e?.message || '绑定失败')
    } finally {
      wechatBindLoading.value = false
    }
    return
  }

  if (!wechatBindForm.value.username) {
    proxy.$modal.msgError('请输入账号')
    return
  }
  if (!wechatBindForm.value.password) {
    proxy.$modal.msgError('请输入密码')
    return
  }
  wechatBindLoading.value = true
  try {
    const result = await userStore.bindWechat({
      ticket: wechatBindTicket.value,
      username: wechatBindForm.value.username,
      password: wechatBindForm.value.password,
      rememberMe: rememberMe.value
    })
    uni.showToast({ title: '绑定成功', icon: 'success' })
    if (enterTrustedPrimaryBind(result)) {
      return
    }
    loginSuccess()
  } catch (e) {
    proxy.$modal.msgError(e?.msg || e?.message || '绑定失败')
  } finally {
    wechatBindLoading.value = false
  }
}

function enterTrustedPrimaryBind(result = {}) {
  if (!result.trustedPrimaryBindRequired) {
    return false
  }
  proxy.$tab.reLaunch('/pages/trusted-device/bind-primary')
  return true
}

// 登录成功后，获取信息并跳转
function loginSuccess() {
  userStore.getInfo().then(res => {
    if (userStore.profileComplete) {
      // 触发事件，通知App.vue上传CID
      uni.$emit('userLoginSuccess')
      proxy.$tab.reLaunch('/pages/index')
    } else {
      proxy.$tab.reLaunch('/pages/profile/complete')
    }
  }).catch(error => {
    const message = error?.msg || error?.message || error?.errMsg || '获取用户信息失败，请重新登录后再试'
    proxy.$modal.msgError(message.length > 22 ? `${message.slice(0, 22)}...` : message)
  })
}

// --- 生命周期检查 ---
onLoad(() => {
  rememberMe.value = getRememberMe()
  const rememberedUsername = getRememberedUsername()
  if (rememberedUsername) {
    loginForm.value.username = rememberedUsername
    loginForm.value.password = ""
  }

  if (getToken()) {
    proxy.$tab.reLaunch('/pages/index')
    return
  }

  if (getRefreshToken()) {
    refreshAccessTokenIfNeeded().then((result = {}) => {
      if (enterTrustedPrimaryBind(result)) {
        return
      }
      loginSuccess()
    }).catch(() => {
      getCode()
    })
    return
  }

  getCode()
})

onUnload(() => {
  if (smsCountdownTimer) {
    clearInterval(smsCountdownTimer)
  }
  if (wechatBindSmsTimer) {
    clearInterval(wechatBindSmsTimer)
  }
  if (appleBindSmsTimer) {
    clearInterval(appleBindSmsTimer)
  }
})

</script>

<style lang="scss" scoped>
/* 引入类似 Inter 字体，在移动端通常用系统默认即可，这里统一排版 */
.login-page {
  width: 100%;
  min-height: 100vh;
  position: relative;
  background-color: var(--bg-base);
  font-family: -apple-system, 'SF Pro Display', 'PingFang SC', 'Helvetica Neue', sans-serif;
  overflow: hidden;
}

/* ================== Environment Blobs ================== */
.ambient-blob {
  position: absolute; border-radius: 50%; filter: blur(90px);
  z-index: 0; opacity: 0.65; pointer-events: none;
  animation: float-blob 12s ease-in-out infinite alternate;
}
.top-blob {
  width: 80vw; height: 80vw; background: rgba(191, 162, 219, 0.5); /* 紫色光晕 */
  top: -20vh; right: -20vw;
}
.bottom-blob {
  width: 70vw; height: 70vw; background: rgba(154, 209, 224, 0.4); /* 青蓝色光晕 */
  bottom: -10vh; left: -20vw; animation-duration: 15s; animation-direction: alternate-reverse;
}
@keyframes float-blob {
  0% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(-30px, 40px) scale(1.1); }
  100% { transform: translate(20px, -20px) scale(0.95); }
}

/* ================== Welcome Screen ================== */
.welcome-screen {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  z-index: 999;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.6s ease;
  padding: 0 32px 56px;

  &.active {
    opacity: 1;
    pointer-events: auto;
  }

  .welcome-content {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
    animation: welcomeIn 0.8s ease 0.2s both;
  }

  .welcome-badge {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-radius: 999px;
    border: 0.5px solid rgba(255, 255, 255, 0.4);
    background: rgba(255, 255, 255, 0.2);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    align-self: flex-start;
    margin-bottom: 24px;
  }

  .badge-icon {
    width: 14px;
    height: 14px;
  }

  .badge-text {
    font-size: 11px;
    font-weight: 700;
    color: var(--brand);
    letter-spacing: 0.1em;
  }

  .welcome-title {
    font-size: 34px;
    font-weight: 600;
    color: var(--text-title);
    line-height: 1.4;
    margin-bottom: 4px;
  }

  .welcome-title-accent {
    color: var(--brand);
    margin-bottom: 16px;
  }

  .welcome-desc {
    font-size: 13px;
    font-weight: 500;
    color: rgba(109, 79, 133, 0.8);
    line-height: 2;
    max-width: 260px;
    letter-spacing: 0.05em;
    margin-bottom: 40px;
  }

  .welcome-btn {
    width: 100%;
    height: 56px;
    border-radius: 16px;
    background: linear-gradient(135deg, rgba(197, 163, 219, 0.9), rgba(176, 136, 201, 0.9));
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    border: 0.5px solid rgba(255, 255, 255, 0.3);
    box-shadow: 0 8px 30px rgba(176, 136, 201, 0.4);
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all 0.3s ease;

    &:active {
      transform: scale(0.98);
      box-shadow: 0 4px 20px rgba(176, 136, 201, 0.3);
    }
  }

  .welcome-btn-text {
    font-size: 14px;
    font-weight: 700;
    color: #fff;
    letter-spacing: 0.2em;
    margin-left: 0.2em;
  }
}

@keyframes welcomeIn {
  from { opacity: 0; transform: translateY(15px); }
  to { opacity: 1; transform: translateY(0); }
}

/* ================== Login Form ================== */
.login-screen {
  position: relative;
  z-index: 2;
  min-height: 100vh;
  background-color: transparent; /* 改为透明让底层blob透上来 */

  &.animating-in .form-container {
    animation: formSlideUp 0.8s cubic-bezier(0.34, 1.56, 0.64, 1) backwards;
    animation-delay: 0.1s;
  }

  .login-inner {
    padding: 0 32px;
    padding-top: 12vh;
    display: flex;
    flex-direction: column;
    position: relative;

    &.mode-switching {
      pointer-events: none;
    }
  }

  @keyframes formSlideUp {
    from { opacity: 0; transform: translateY(40px) scale(0.98); }
    to { opacity: 1; transform: translateY(0) scale(1); }
  }

  .form-container {
    opacity: 1;
    transform: translateX(0);
    transition: opacity 0.3s ease, transform 0.3s ease;

    background: rgba(255, 255, 255, 0.65);
    backdrop-filter: blur(30px);
    -webkit-backdrop-filter: blur(30px);
    border-radius: 40px;
    padding: 48px 32px;
    border: 1px solid rgba(255, 255, 255, 0.8);
    box-shadow: 0 8px 40px rgba(191,162,219,0.2), inset 0 2px 4px rgba(255,255,255,1);
    margin-bottom: 40px;
  }

  .login-title {
    font-size: 32px;
    font-weight: 800;
    color: var(--text-title);
    line-height: 1.2;
    letter-spacing: -0.02em;
    margin-bottom: 12px;
  }

  .login-sub {
    font-size: 14px;
    color: var(--text-secondary);
    font-weight: 600;
    margin-bottom: 48px;
    letter-spacing: 0.05em;
  }

  .field {
    margin-bottom: 16px;
    display: flex;
    flex-direction: column;

    .field-label {
      font-size: 11px;
      color: var(--text-secondary);
      margin-bottom: 6px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      margin-left: 4px;
    }

    .field-input {
      width: 100%;
      height: 56px;
      background: rgba(255, 255, 255, 0.7);
      backdrop-filter: blur(12px);
      border: 1px solid rgba(255, 255, 255, 0.9);
      border-radius: 18px;
      padding: 0 20px;
      color: var(--text-title);
      font-size: 15px;
      font-weight: 700;
      box-sizing: border-box;
      transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
      box-shadow: 0 2px 6px rgba(0,0,0,0.02);

      &:focus {
        background: #fff;
        border-color: var(--brand);
        box-shadow: 0 8px 20px rgba(191,162,219,0.2), inset 0 2px 4px rgba(0,0,0,0.02);
        transform: translateY(-2px);
      }
    }

    .password-input-wrap {
      position: relative;
      display: flex;
      align-items: center;
      width: 100%;

      .password-input {
        padding-right: 58px;
      }

      .password-toggle {
        position: absolute;
        top: 0;
        right: 10px;
        bottom: 0;
        width: 44px;
        display: flex;
        align-items: center;
        justify-content: center;
        z-index: 2;

        &:active {
          opacity: 0.65;
        }
      }
    }
  }

  .login-mode-tabs {
    display: flex;
    gap: 8px;
    padding: 4px;
    margin-bottom: 16px;
    background: rgba(255, 255, 255, 0.55);
    border: 1px solid rgba(255, 255, 255, 0.85);
    border-radius: 18px;
  }

  .login-mode-tab {
    flex: 1;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 14px;
    color: var(--text-secondary);
    font-size: 13px;
    font-weight: 800;
  }

  .login-mode-tab.active {
    background: #fff;
    color: var(--brand);
    box-shadow: 0 6px 16px rgba(0,0,0,0.08);
  }

  .sms-code-row {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .sms-code-input {
    flex: 1;
  }

  .sms-code-btn {
    width: 112px;
    height: 56px;
    padding: 0;
    margin: 0;
    border: 0;
    border-radius: 16px;
    background: var(--brand);
    color: #fff;
    font-size: 13px;
    font-weight: 800;
    line-height: 56px;
  }

  .sms-code-btn[disabled] {
    opacity: 0.55;
  }

  .captcha-row {
    display: flex;
    align-items: center;
    gap: 12px;

    .captcha-input {
      flex: 1;
    }

    .captcha-img {
      width: 120px;
      height: 56px;
      border-radius: 16px;
      background: rgba(255, 255, 255, 0.8);
      border: 1px solid rgba(255, 255, 255, 0.9);
      box-shadow: 0 4px 12px rgba(191,162,219,0.1);
      transition: all 0.3s ease;

      &:active {
        transform: scale(0.95);
      }
    }

  }

  .login-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 8px;
    margin-bottom: 32px;
    font-size: 12px;
    padding: 0 4px;

    .remember {
      display: flex;
      align-items: center;
      gap: 8px;
      color: var(--text-secondary);
      font-weight: 500;

      .checkbox {
        width: 18px;
        height: 18px;
        border: 1px solid var(--text-disabled);
        border-radius: 4px;
        background: var(--bg-card);
        display: flex;
        justify-content: center;
        align-items: center;
        transition: all 0.2s;

        &.checked {
          background: var(--brand);
          border-color: var(--brand);
        }

        .checkbox-inner {
          color: var(--text-inverse);
          font-size: 12px;
          font-weight: bold;
        }
      }
    }

    .forgot-group {
      display: flex;
      align-items: center;
      gap: 4px;

      .text-grey1 {
        color: var(--text-muted);
      }
      .forgot {
        color: var(--brand);
        font-weight: 700;
      }
    }
  }

  .btn-primary {
    width: 100%;
    height: 60px;
    background: linear-gradient(135deg, var(--brand), var(--brand-light));
    border: 2px solid rgba(255,255,255,0.5);
    border-radius: 20px;
    color: var(--text-inverse);
    font-size: 17px;
    font-weight: 800;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 24px;
    box-shadow: 0 12px 32px rgba(191,162,219,0.4), inset 0 2px 4px rgba(255,255,255,0.4);
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);

    &:active {
      transform: scale(0.94);
      box-shadow: 0 4px 12px rgba(191,162,219,0.2);
    }

    &::after {
      border: none;
    }
  }

  .btn-apple,
  .btn-wechat {
    width: 100%;
    height: 52px;
    border-radius: 18px;
    font-size: 15px;
    font-weight: 800;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    margin: -10px 0 18px;
    box-shadow: 0 8px 22px rgba(19, 150, 91, 0.10);

    &::after {
      border: none;
    }

    &:active {
      transform: scale(0.98);
      }
    }

  .btn-apple {
    background: #111;
    color: #fff;
    border: 1px solid #111;
    min-height: 44px;
    height: 44px;
    border-radius: 12px;
    padding: 0 18px;
    box-shadow: 0 8px 22px rgba(0, 0, 0, 0.14);
  }

  .apple-mark {
    font-size: 17px;
    font-weight: 900;
    letter-spacing: 0;
  }

  .btn-wechat {
    border: 1px solid rgba(7, 193, 96, 0.28);
    background: rgba(255, 255, 255, 0.72);
    color: #13965b;
    box-shadow: 0 8px 22px rgba(19, 150, 91, 0.10);
  }

  .wechat-dot {
    width: 18px;
    height: 18px;
    border-radius: 50%;
    background: #07c160;
    display: inline-block;
    box-shadow: inset 6px -3px 0 rgba(255, 255, 255, 0.24);
  }

  .register-link {
    text-align: center;
    font-size: 13px;
    margin-top: 16px;

    .text-grey1 {
      color: var(--text-muted);
    }

    .link {
      color: var(--brand);
      font-weight: 700;
    }
  }
}
</style>
