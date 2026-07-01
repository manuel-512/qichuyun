<template>
  <div class="login-page">
    <div class="login-container">
      <div
        class="login-card"
        :class="{
          'mode-register': pageMode === 'register',
          'mode-forgot': pageMode === 'forgot',
          'mode-sms-bind': pageMode === 'smsBind',
          'app-panel-open': showAppDownloadPanel
        }"
      >
        <!-- 左侧表单区 -->
        <div class="form-section">
          <div class="brand-lockup" aria-label="起初云">
            <img src="../assets/logo/logo.png" alt="" width="34" height="34" />
            <div>
              <strong>起初云</strong>
              <span>轻松开始，专注今天</span>
            </div>
          </div>

          <!-- 登录表单 -->
          <div v-show="pageMode === 'login'" class="form-content" :class="{ 'fade-out': formFading && pageMode === 'login' }">
            <div class="form-header">
              <p class="welcome-tag">轻松开始，专注今天</p>
              <h1 class="main-title">欢迎回来</h1>
              <p class="typewriter-text">登录起初云，开启高效的一天</p>
            </div>

            <el-form ref="loginRef" :model="loginForm" :rules="loginRules" class="login-form" @submit.prevent="handleLogin">
            <div class="login-mode-tabs">
              <button type="button" :class="{ active: loginType === 'password' }" @click="switchLoginType('password')">密码登录</button>
              <button type="button" :class="{ active: loginType === 'sms' }" @click="switchLoginType('sms')">短信登录</button>
            </div>

            <template v-if="loginType === 'password'">
              <el-form-item prop="username">
                <el-input
                  v-model="loginForm.username"
                  type="text"
                  size="large"
                  auto-complete="off"
                  placeholder="用户名 / 手机号 / 真实姓名"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="password">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  size="large"
                  auto-complete="off"
                  placeholder="密码"
                  class="custom-input"
                  show-password
                  @keyup.enter="handleLogin"
                />
              </el-form-item>

              <el-form-item prop="code" v-if="captchaEnabled">
                <div class="captcha-row">
                  <el-input
                    v-model="loginForm.code"
                    size="large"
                    auto-complete="off"
                    placeholder="验证码"
                    class="custom-input captcha-input"
                    @keyup.enter="handleLogin"
                  />
                  <img :src="codeUrl" @click="getCode" class="captcha-img" alt="验证码" width="128" height="48" decoding="async" />
                </div>
              </el-form-item>
            </template>

            <template v-else>
              <el-form-item prop="phonenumber">
                <el-input
                  v-model="loginForm.phonenumber"
                  type="tel"
                  size="large"
                  auto-complete="off"
                  placeholder="请输入已绑定员工账号的手机号"
                  maxlength="11"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="smsCode">
                <div class="sms-code-row">
                  <el-input
                    v-model="loginForm.smsCode"
                    size="large"
                    auto-complete="off"
                    placeholder="短信验证码"
                    maxlength="6"
                    class="custom-input sms-code-input"
                    @keyup.enter="handleLogin"
                  />
                  <button type="button" class="sms-code-btn" :disabled="smsSending || smsCountdown > 0" @click="handleSendSmsCode">
                    {{ smsCountdown > 0 ? `${smsCountdown}s` : '获取验证码' }}
                  </button>
                </div>
              </el-form-item>
            </template>

            <div class="form-options">
              <label class="remember-label">
                <input type="checkbox" v-model="loginForm.rememberMe" class="remember-checkbox" />
                <span>记住我</span>
              </label>
              <a @click="switchMode('forgot')" class="forgot-link">忘记密码？</a>
            </div>

            <div class="button-group">
              <button type="button" class="register-btn" v-if="register" @click="switchMode('register')">
                注册账号
              </button>
              <button type="button" class="login-btn" :disabled="loading" @click="handleLogin">
                <span v-if="!loading">
                  {{ loginType === 'sms' ? '短信登录' : '登录' }}
                </span>
                <div v-else class="spinner"></div>
              </button>
            </div>
          </el-form>
          </div>

          <!-- 注册表单 -->
          <div v-show="pageMode === 'smsBind'" class="form-content" :class="{ 'fade-out': formFading && pageMode === 'smsBind' }">
            <div class="form-header">
              <p class="welcome-tag">首次绑定</p>
              <h1 class="main-title">绑定员工账号</h1>
              <p class="typewriter-text">该手机号已通过验证，请输入员工账号和密码完成绑定。</p>
            </div>

            <el-form ref="smsBindRef" :model="smsBindForm" :rules="smsBindRules" class="login-form" @submit.prevent="handleSmsBindFirst">
              <el-form-item>
                <el-input
                  :model-value="maskedBindPhone"
                  size="large"
                  disabled
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="username">
                <el-input
                  v-model="smsBindForm.username"
                  type="text"
                  size="large"
                  auto-complete="off"
                  placeholder="员工账号"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="password">
                <el-input
                  v-model="smsBindForm.password"
                  type="password"
                  size="large"
                  auto-complete="off"
                  placeholder="密码"
                  class="custom-input"
                  show-password
                  @keyup.enter="handleSmsBindFirst"
                />
              </el-form-item>

              <div class="button-group">
                <button type="button" class="register-btn" @click="switchMode('login')">
                  返回登录
                </button>
                <button type="button" class="login-btn" :disabled="loading" @click="handleSmsBindFirst">
                  <span v-if="!loading">绑定并登录</span>
                  <div v-else class="spinner"></div>
                </button>
              </div>
            </el-form>
          </div>

          <div v-show="pageMode === 'register'" class="form-content" :class="{ 'fade-out': formFading && pageMode === 'register' }">
            <div class="form-header">
              <h2 class="welcome-tag">创建账号</h2>
              <h1 class="main-title">加入起初云</h1>
              <p class="typewriter-text">开始您的企业管理之旅</p>
            </div>

            <el-form ref="registerRef" :model="registerForm" :rules="registerRules" class="login-form">
              <el-form-item prop="username">
                <el-input
                  v-model="registerForm.username"
                  type="text"
                  size="large"
                  auto-complete="off"
                  placeholder="用户名"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="password">
                <el-input
                  v-model="registerForm.password"
                  type="password"
                  size="large"
                  auto-complete="off"
                  placeholder="密码"
                  class="custom-input"
                  show-password
                />
              </el-form-item>

              <el-form-item prop="confirmPassword">
                <el-input
                  v-model="registerForm.confirmPassword"
                  type="password"
                  size="large"
                  auto-complete="off"
                  placeholder="确认密码"
                  class="custom-input"
                  show-password
                />
              </el-form-item>

              <el-form-item prop="realName">
                <el-input
                  v-model="registerForm.realName"
                  size="large"
                  auto-complete="off"
                  placeholder="真实姓名"
                  maxlength="30"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="idCard">
                <el-input
                  v-model="registerForm.idCard"
                  size="large"
                  auto-complete="off"
                  placeholder="18位身份证号"
                  maxlength="18"
                  class="custom-input"
                  @blur="handleRegisterIdCardBlur"
                />
                <div v-if="registerIdCardInfo" class="register-id-info">
                  <span>{{ registerIdCardInfo.province }}</span>
                  <span>{{ registerIdCardInfo.birthday }}</span>
                  <span>{{ registerIdCardInfo.gender }}</span>
                  <span>{{ registerIdCardInfo.age }}岁</span>
                </div>
              </el-form-item>

              <el-form-item prop="deptId">
                <el-tree-select
                  v-model="registerForm.deptId"
                  :data="deptTreeData"
                  :props="{ value: 'id', label: 'label', children: 'children' }"
                  value-key="id"
                  placeholder="请选择部门"
                  check-strictly
                  clearable
                  class="custom-input"
                  style="width: 100%"
                />
              </el-form-item>

              <el-form-item prop="roleId">
                <el-select v-model="registerForm.roleId" placeholder="请选择角色" style="width: 100%" class="custom-input">
                  <el-option
                    v-for="role in filteredRoleOptions"
                    :key="role.roleId"
                    :label="role.roleName"
                    :value="role.roleId"
                  />
                </el-select>
              </el-form-item>

              <el-form-item prop="phonenumber">
                <el-input
                  v-model="registerForm.phonenumber"
                  size="large"
                  auto-complete="off"
                  placeholder="手机号码"
                  maxlength="11"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="email">
                <el-input
                  v-model="registerForm.email"
                  size="large"
                  auto-complete="off"
                  placeholder="邮箱（可选）"
                  maxlength="50"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="code">
                <div class="sms-code-row">
                  <el-input
                    v-model="registerForm.code"
                    size="large"
                    auto-complete="off"
                    placeholder="短信验证码"
                    maxlength="6"
                    class="custom-input sms-code-input"
                  />
                  <button type="button" class="sms-code-btn" :disabled="registerSmsSending || registerSmsCountdown > 0" @click="handleSendRegisterSmsCode">
                    {{ registerSmsCountdown > 0 ? `${registerSmsCountdown}s` : '获取验证码' }}
                  </button>
                </div>
              </el-form-item>

              <div class="button-group">
                <button type="button" class="register-btn" @click="switchMode('login')">
                  返回登录
                </button>
                <button type="button" class="login-btn" :disabled="loading" @click="handleRegister">
                  <span v-if="!loading">立即注册</span>
                  <div v-else class="spinner"></div>
                </button>
              </div>
            </el-form>
          </div>

          <!-- 忘记密码表单 -->
          <div v-show="pageMode === 'forgot'" class="form-content" :class="{ 'fade-out': formFading && pageMode === 'forgot' }">
            <div class="form-header">
              <h2 class="welcome-tag">重置密码</h2>
              <h1 class="main-title">找回账号</h1>
              <p class="typewriter-text">请联系管理员重置密码</p>
            </div>

            <el-form ref="forgotRef" :model="forgotForm" :rules="forgotRules" class="login-form">
              <el-form-item prop="username">
                <el-input
                  v-model="forgotForm.username"
                  type="text"
                  size="large"
                  auto-complete="off"
                  placeholder="用户名"
                  class="custom-input"
                />
              </el-form-item>

              <el-form-item prop="code" v-if="captchaEnabled">
                <div class="captcha-row">
                  <el-input
                    v-model="forgotForm.code"
                    size="large"
                    auto-complete="off"
                    placeholder="验证码"
                    class="custom-input captcha-input"
                  />
                  <img :src="codeUrl" @click="getCode" class="captcha-img" alt="验证码" width="128" height="48" decoding="async" />
                </div>
              </el-form-item>

              <div class="button-group">
                <button type="button" class="register-btn" @click="switchMode('login')">
                  返回登录
                </button>
                <button type="button" class="login-btn" @click="handleForgot">
                  重置密码
                </button>
              </div>
            </el-form>
          </div>

          <!-- 第三方登录 -->
          <div class="social-login">
            <button type="button" class="social-entry wechat-entry" :disabled="wechatLoginLoading" @click="openWechatLogin">
              <span class="social-icon wechat-icon">
                <svg-icon icon-class="wechat" />
              </span>
              <span class="social-entry-text">{{ wechatLoginLoading ? '正在跳转微信...' : '微信登录' }}</span>
            </button>
            <button type="button" class="social-entry app-entry" :aria-expanded="showAppDownloadPanel" @click="handleAppDownload">
              <span class="social-icon app-icon">
                <svg-icon icon-class="phone" />
              </span>
              <span class="social-entry-text">下载APP</span>
            </button>
          </div>

          <div v-if="showAppDownloadPanel" class="app-download-panel">
            <button type="button" class="download-option android-option" @click="downloadAndroidApp">
              <span>安卓</span>
              <small>下载起初云 APK 安装包</small>
            </button>
            <button type="button" class="download-option ios-option" @click="openIosAppStore">
              <span>苹果</span>
              <small>前往 App Store 下载</small>
            </button>
            <button type="button" class="download-option harmony-option" @click="downloadHarmonyApp">
              <span>鸿蒙</span>
              <small>下载起初云 HarmonyOS 安装包</small>
            </button>
          </div>

        </div>

        <!-- 右侧产品价值区：使用真实图标组件与语义内容，避免大图和持续动画 -->
        <section class="illustration-section" aria-label="起初云产品能力">
          <div class="experience-orbit" aria-hidden="true"></div>
          <div class="experience-mark" aria-hidden="true">
            <img src="../assets/logo/logo.png" alt="" width="42" height="42" />
          </div>

          <article class="feature-card feature-card-customer">
            <span class="feature-icon feature-icon-violet"><svg-icon icon-class="peoples" /></span>
            <div>
              <h2>客户协同</h2>
              <p>统一客户视图，协作跟进更顺畅。</p>
            </div>
          </article>

          <article class="feature-card feature-card-park">
            <span class="feature-icon feature-icon-coral"><svg-icon icon-class="build" /></span>
            <div>
              <h2>园区运营</h2>
              <p>运营管理提效，园区服务更贴心。</p>
            </div>
          </article>

          <article class="feature-card feature-card-ai">
            <span class="feature-icon feature-icon-mint"><svg-icon icon-class="skill" /></span>
            <div>
              <h2>AI 助理</h2>
              <p>智能建议与提醒，让每一步更高效。</p>
            </div>
          </article>

          <div class="experience-copy">
            <h2>连接客户、园区与智能</h2>
            <span></span>
            <p>让工作在一个平台上自然流转，专注创造价值。</p>
          </div>
        </section>
      </div>
    </div>

    <div class="el-login-footer">
      <span>{{ footerContent }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, onMounted, onUnmounted, getCurrentInstance, nextTick } from 'vue'
import { getCodeImg, sendSmsLoginCode, sendSmsRegisterCode, register as registerApi, registerDeptTree, registerRoleList } from "@/api/login"
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import Cookies from "js-cookie"
import { encrypt, decrypt } from "@/utils/jsencrypt"
import useUserStore from '@/store/modules/user'
import defaultSettings from '@/settings'
import { useRoute, useRouter } from 'vue-router'
import { getWechatWebLoginUrl } from '@/api/wechat'

const title = import.meta.env.VITE_APP_TITLE
const footerContent = defaultSettings.footerContent
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()
const wechatLoginLoading = ref(false)
const showAppDownloadPanel = ref(false)
const androidApkUrl = import.meta.env.VITE_APP_ANDROID_APK_URL || '/downloads/qichuyun.apk'
const harmonyAppUrl = import.meta.env.VITE_APP_HARMONY_APP_URL || '/downloads/qichuyun-harmony.app'
const iosAppStoreUrl = import.meta.env.VITE_APP_IOS_APP_STORE_URL || 'https://apps.apple.com/us/app/%E8%B5%B7%E5%88%9D%E4%BA%91/id6762712067'

function handleAppDownload() {
  showAppDownloadPanel.value = !showAppDownloadPanel.value
}

function downloadAndroidApp() {
  window.location.href = androidApkUrl
}

function openIosAppStore() {
  window.location.href = iosAppStoreUrl
}

function downloadHarmonyApp() {
  window.location.href = harmonyAppUrl
}

const openWechatLogin = async () => {
  if (wechatLoginLoading.value) return
  wechatLoginLoading.value = true
  try {
    const res = await getWechatWebLoginUrl({
      mode: 'login',
      redirect: redirect.value || '/'
    })
    window.location.href = res.data
  } catch (e) {
    proxy.$modal.msgError(e?.msg || '微信登录暂不可用')
    wechatLoginLoading.value = false
  }
}

// 页面模式状态
const pageMode = ref('login') // 'login' | 'register' | 'forgot' | 'smsBind'
const formFading = ref(false)

const loginForm = ref({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: "",
  phonenumber: "",
  smsCode: ""
})

const loginType = ref('password')
const smsBindTicket = ref('')
const smsBindPhone = ref('')
const smsBindForm = ref({
  username: "",
  password: ""
})

const maskedBindPhone = computed(() => {
  const phone = smsBindPhone.value || loginForm.value.phonenumber || ''
  if (!/^1[3-9]\d{9}$/.test(phone)) {
    return phone ? `手机号：${phone}` : '手机号已通过短信验证'
  }
  return `手机号：${phone.slice(0, 3)}****${phone.slice(7)}`
})

const loginRules = {
  username: [{ required: true, trigger: "blur", message: "请输入您的账号" }],
  password: [{ required: true, trigger: "blur", message: "请输入您的密码" }],
  code: [{ required: true, trigger: "change", message: "请输入验证码" }],
  phonenumber: [
    { required: true, trigger: "blur", message: "请输入手机号" },
    { pattern: /^1[3-9]\d{9}$/, message: "请输入正确的手机号码", trigger: "blur" }
  ],
  smsCode: [{ required: true, trigger: "change", message: "请输入短信验证码" }]
}

// 注册表单
const smsBindRules = {
  username: [{ required: true, trigger: "blur", message: "请输入员工账号" }],
  password: [{ required: true, trigger: "blur", message: "请输入密码" }]
}

const registerForm = ref({
  username: "",
  password: "",
  confirmPassword: "",
  realName: "",
  idCard: "",
  deptId: null,
  roleId: null,
  phonenumber: "",
  email: "",
  code: "",
  uuid: ""
})

const deptTreeData = ref([])
const roleOptions = ref([])
const registerMetaLoaded = ref(false)
const registerIdCardInfo = ref(null)

const deptRoleKeyMap = {
  100: 'general_manager',
  101: 'admin_manager',
  102: 'sales_manager',
  103: 'finance_manager',
  104: 'promo_manager'
}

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

const equalToPassword = (rule, value, callback) => {
  if (registerForm.value.password !== value) {
    callback(new Error("两次输入的密码不一致"))
  } else {
    callback()
  }
}

const validateIdCardRule = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入身份证号'))
  } else {
    const result = validateIdCard(value)
    if (!result.valid) {
      callback(new Error(result.message))
    } else {
      callback()
    }
  }
}

const registerRules = {
  username: [
    { required: true, trigger: "blur", message: "请输入您的账号" },
    { min: 2, max: 20, message: "用户账号长度必须介于 2 和 20 之间", trigger: "blur" }
  ],
  password: [
    { required: true, trigger: "blur", message: "请输入您的密码" },
    { min: 5, max: 20, message: "用户密码长度必须介于 5 和 20 之间", trigger: "blur" },
    { pattern: /^[^<>"'|\\]+$/, message: "不能包含非法字符：< > \" ' \\ |", trigger: "blur" }
  ],
  confirmPassword: [
    { required: true, trigger: "blur", message: "请再次输入您的密码" },
    { required: true, validator: equalToPassword, trigger: "blur" }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 30, message: '姓名长度为2-30个字符', trigger: 'blur' }
  ],
  idCard: [{ required: true, validator: validateIdCardRule, trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择部门', trigger: 'change' }],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }],
  phonenumber: [
    { required: true, message: '请输入手机号码', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }],
  code: [{ required: true, trigger: "change", message: "请输入短信验证码" }]
}

// 忘记密码表单
const forgotForm = ref({
  username: "",
  code: "",
  uuid: ""
})

const forgotRules = {
  username: [{ required: true, trigger: "blur", message: "请输入您的账号" }],
  code: [{ required: true, trigger: "change", message: "请输入验证码" }]
}

const codeUrl = ref("")
const loading = ref(false)
const smsSending = ref(false)
const smsCountdown = ref(0)
let smsCountdownTimer = null
const registerSmsSending = ref(false)
const registerSmsCountdown = ref(0)
let registerSmsCountdownTimer = null
const captchaEnabled = ref(true)
const register = ref(true) // 开启注册功能
const redirect = ref(undefined)

watch(route, (newRoute) => {
  redirect.value = newRoute.query && newRoute.query.redirect
}, { immediate: true })

watch(() => registerForm.value.deptId, syncRoleForDept)

// 模式切换函数
const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms))

async function switchMode(newMode) {
  if (formFading.value) return

  formFading.value = true
  await sleep(100)

  pageMode.value = newMode
  await sleep(120)
  formFading.value = false

  if (newMode === 'register' && !registerMetaLoaded.value) {
    try {
      const [deptRes, roleRes] = await Promise.all([registerDeptTree(), registerRoleList()])
      deptTreeData.value = deptRes.data || []
      roleOptions.value = (roleRes.data || []).filter(role => !isEmployeeRole(role))
      syncRoleForDept()
      registerMetaLoaded.value = true
    } catch (e) {
      proxy.$modal.msgError('加载部门或角色失败，请稍后重试')
    }
  }

  // 注册使用短信验证码；只有登录/忘记密码仍需要图形验证码
  if ((newMode === 'login' || newMode === 'forgot') && captchaEnabled.value) {
    getCodeImg().then(res => {
      captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
      if (captchaEnabled.value) {
        codeUrl.value = "data:image/gif;base64," + res.img
        const uuid = res.uuid
        loginForm.value.uuid = uuid
        forgotForm.value.uuid = uuid
      }
    })
  }
}

function handleRegisterIdCardBlur() {
  const result = validateIdCard(registerForm.value.idCard)
  if (result.valid) {
    registerIdCardInfo.value = parseIdCard(registerForm.value.idCard)
  } else {
    registerIdCardInfo.value = null
  }
}

// 注册处理
function handleRegister() {
  proxy.$refs.registerRef.validate(valid => {
    if (valid) {
      loading.value = true
      const { confirmPassword, ...payload } = registerForm.value
      registerApi(payload).then(() => {
        proxy.$modal.msgSuccess("注册成功!")
        setTimeout(() => {
          switchMode('login')
          loading.value = false
          registerForm.value = {
            username: "",
            password: "",
            confirmPassword: "",
            realName: "",
            idCard: "",
            deptId: null,
            roleId: null,
            phonenumber: "",
            email: "",
            code: "",
            uuid: registerForm.value.uuid
          }
          registerIdCardInfo.value = null
        }, 1500)
      }).catch(() => {
        loading.value = false
      })
    }
  })
}

// 忘记密码处理
function handleForgot() {
  proxy.$refs.forgotRef.validate(valid => {
    if (valid) {
      proxy.$modal.msgWarning("密码重置功能开发中,请联系管理员")
      setTimeout(() => switchMode('login'), 1000)
    }
  })
}

function switchLoginType(type) {
  loginType.value = type
  proxy.$refs.loginRef?.clearValidate()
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

function startRegisterSmsCountdown() {
  registerSmsCountdown.value = 60
  if (registerSmsCountdownTimer) {
    clearInterval(registerSmsCountdownTimer)
  }
  registerSmsCountdownTimer = setInterval(() => {
    registerSmsCountdown.value -= 1
    if (registerSmsCountdown.value <= 0) {
      clearInterval(registerSmsCountdownTimer)
      registerSmsCountdownTimer = null
    }
  }, 1000)
}

function handleSendSmsCode() {
  proxy.$refs.loginRef.validateField('phonenumber', valid => {
    if (!valid) {
      return
    }
    smsSending.value = true
    sendSmsLoginCode(loginForm.value.phonenumber).then(() => {
      proxy.$modal.msgSuccess("短信验证码已发送")
      startSmsCountdown()
    }).finally(() => {
      smsSending.value = false
    })
  })
}

function handleSendRegisterSmsCode() {
  proxy.$refs.registerRef.validateField('phonenumber', valid => {
    if (!valid) {
      return
    }
    registerSmsSending.value = true
    sendSmsRegisterCode(registerForm.value.phonenumber).then(() => {
      proxy.$modal.msgSuccess("短信验证码已发送")
      startRegisterSmsCountdown()
    }).finally(() => {
      registerSmsSending.value = false
    })
  })
}

function afterLoginSuccess() {
  userStore.getInfo().then(() => {
    loading.value = false

    // 清空 roles，让路由守卫重新生成路由
    userStore.roles = []
    const query = route.query
    const otherQueryParams = Object.keys(query).reduce((acc, cur) => {
      if (cur !== "redirect") {
        acc[cur] = query[cur]
      }
      return acc
    }, {})
    router.push({ path: redirect.value || "/", query: otherQueryParams })
  }).catch(() => {
    loading.value = false
  })
}

function enterSmsBind(result) {
  smsBindTicket.value = result.bindTicket || ''
  smsBindPhone.value = result.phonenumber || loginForm.value.phonenumber
  smsBindForm.value = {
    username: "",
    password: ""
  }
  loading.value = false
  pageMode.value = 'smsBind'
  nextTick(() => {
    proxy.$refs.smsBindRef?.clearValidate()
  })
}

function handleSmsBindFirst() {
  proxy.$refs.smsBindRef.validate(valid => {
    if (!valid) {
      return
    }
    if (!smsBindTicket.value) {
      proxy.$modal.msgError("绑定票据已失效，请重新短信验证")
      switchMode('login')
      return
    }
    loading.value = true
    userStore.smsBindFirst({
      ticket: smsBindTicket.value,
      username: smsBindForm.value.username,
      password: smsBindForm.value.password,
      rememberMe: loginForm.value.rememberMe
    }).then(() => {
      proxy.$modal.msgSuccess("绑定成功")
      afterLoginSuccess()
    }).catch(() => {
      loading.value = false
    })
  })
}

function handleLogin() {
  proxy.$refs.loginRef.validate(valid => {
    if (valid) {
      loading.value = true
      if (loginType.value === 'password' && loginForm.value.rememberMe) {
        Cookies.set("username", loginForm.value.username, { expires: 30 })
        Cookies.set("password", encrypt(loginForm.value.password), { expires: 30 })
        Cookies.set("rememberMe", loginForm.value.rememberMe, { expires: 30 })
      } else if (loginType.value === 'password') {
        Cookies.remove("username")
        Cookies.remove("password")
        Cookies.remove("rememberMe")
      }
      const loginAction = loginType.value === 'sms' ? userStore.smsLogin(loginForm.value) : userStore.login(loginForm.value)
      loginAction.then((result = {}) => {
        if (loginType.value === 'sms' && result.bindRequired) {
          enterSmsBind(result)
          return
        }
        afterLoginSuccess()
      }).catch(() => {
        loading.value = false
        if (loginType.value === 'password' && captchaEnabled.value) {
          getCode()
        }
      })
    }
  })
}
function getCode() {
  getCodeImg().then(res => {
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = "data:image/gif;base64," + res.img
      const uuid = res.uuid
      loginForm.value.uuid = uuid
      forgotForm.value.uuid = uuid
    }
  })
}

function getCookie() {
  const username = Cookies.get("username")
  const password = Cookies.get("password")
  const rememberMe = Cookies.get("rememberMe")
  loginForm.value = {
    username: username === undefined ? loginForm.value.username : username,
    password: password === undefined ? loginForm.value.password : decrypt(password),
    rememberMe: rememberMe === undefined ? false : Boolean(rememberMe),
    code: loginForm.value.code,
    uuid: loginForm.value.uuid,
    phonenumber: loginForm.value.phonenumber,
    smsCode: loginForm.value.smsCode
  }
}

onMounted(() => {
  getCode()
  getCookie()
})

onUnmounted(() => {
  if (smsCountdownTimer) {
    clearInterval(smsCountdownTimer)
  }
  if (registerSmsCountdownTimer) {
    clearInterval(registerSmsCountdownTimer)
  }
})
</script>

<style lang="scss" scoped>
// ========== 全局布局 ==========
.login-page {
  min-height: 100vh;
  background: #F8F5FF;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: 'Inter', 'Noto Sans SC', 'PingFang SC', sans-serif;
}

.login-page.reduce-motion {
  .bg-pattern,
  .bg-pattern::after,
  .login-card,
  .form-section,
  .login-form,
  .social-login,
  .illustration-section,
  .character-container,
  .floating-emoji,
  .cursor {
    animation: none !important;
    transition: none !important;
  }

  .bg-pattern,
  .illustration-section {
    transform: none !important;
  }
}

// ========== 背景汽车图案 ==========
.bg-pattern {
  position: absolute;
  inset: -10%;
  width: 120%;
  height: 120%;
  opacity: 0.15; /* 基础透明度 */
  pointer-events: none;
  
  /* 基础层：超细线智能蜂巢 */
  background-image: url("data:image/svg+xml,%3Csvg width='56' height='100' viewBox='0 0 56 100' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M28 66L0 50L0 16L28 0L56 16L56 50L28 66L28 100' fill='none' stroke='%23000000' stroke-width='0.6'/%3E%3Cpath d='M28 0L28 34L0 50L0 84L28 100L56 84L56 50L28 34' fill='none' stroke='%23000000' stroke-width='0.6'/%3E%3C/svg%3E");
  background-size: 56px 100px;
  
  /* 边缘消散遮罩：让蜂巢在屏幕边缘像雾一样自然消失 */
  -webkit-mask-image: radial-gradient(circle at center, black 25%, transparent 85%);
  mask-image: radial-gradient(circle at center, black 25%, transparent 85%);
  
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  z-index: 0;
}

/* 艺术修饰层：用伪元素生成一个缓慢呼吸的“智能光晕” */
.bg-pattern::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 70vw;
  height: 70vw;
  /* 这里的 rgba(100, 150, 255, 0.06) 是一种极其微弱的科技蓝紫光。
     如果你页面是纯黑白灰调，可以改成 rgba(0, 0, 0, 0.05) */
  background: radial-gradient(circle, rgba(100, 150, 255, 0.06) 0%, transparent 60%);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
  z-index: -1;
  
  /* 注入灵魂：8秒一个周期的极缓呼吸动画，只改变缩放和透明度，性能极佳 */
  animation: ambient-breathe 8s ease-in-out infinite alternate;
}

/* 呼吸光晕的动画关键帧 */
@keyframes ambient-breathe {
  0% {
    transform: translate(-50%, -50%) scale(0.8);
    opacity: 0.4;
  }
  100% {
    transform: translate(-50%, -50%) scale(1.1);
    opacity: 1;
  }
}
// ========== 顶部导航栏 ==========
.top-nav {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  padding: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  z-index: 20;
  color: #4A4A4A;
}

.nav-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  color: #8B5CF6;

  &:hover {
    background: rgba(255, 255, 255, 0.8);
  }
}

.nav-icon-item {
  cursor: pointer;
  transition: color 0.3s;

  &:hover {
    color: #8B5CF6;
  }
}

// ========== 主容器 ==========
.login-container {
  width: 100%;
  max-width: 1100px;
  padding: 16px;
  margin: 0 auto;
  z-index: 10;

  @media (min-width: 640px) {
    padding: 32px;
  }
}

// ========== 登录卡片 ==========
.login-card {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(40px);
  border-radius: 32px;
  padding: 24px;
  box-sizing: border-box;
  box-shadow: 0 30px 60px -15px rgba(0, 0, 0, 0.1);
  border: 1px solid white;
  display: flex;
  align-items: center;
  animation: cardFadeIn 0.8s cubic-bezier(0.16, 1, 0.3, 1);
  transition: all 0.8s cubic-bezier(0.4, 0, 0.2, 1);
  transform-style: preserve-3d;

  // 镜像翻转效果
  &.flipped {
    flex-direction: row-reverse;

    .form-section {
      padding-left: 0;
      padding-right: 0;
    }

    .illustration-section {
      padding-right: 0;
      padding-left: 60px;

      @media (max-width: 1023px) {
        padding-left: 0;
      }
    }
  }

  @media (min-width: 640px) {
    padding: 36px;
  }

  @media (min-width: 768px) {
    padding: 48px;
  }

  @media (max-width: 767px) {
    flex-direction: column;
    gap: 24px;

    // 移动端禁用翻转
    &.flipped {
      flex-direction: column !important;
    }
  }
}

.login-card.app-panel-open {
  .form-header {
    margin-bottom: 32px;
  }

  .button-group {
    margin-bottom: 24px;
  }

  .download-option {
    min-height: 66px;
    padding: 8px 12px;
  }
}

@keyframes cardFadeIn {
  from {
    opacity: 0;
    transform: translateY(40px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

// ========== 表单区域 ==========
.form-section {
  flex: 1;
  width: 100%;
  max-width: 384px;
  animation: fadeInLeft 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.3s both;
  transform: translateZ(40px);
  position: relative;
}

.form-content {
  transition: opacity 0.4s ease, transform 0.4s ease;

  &.fade-out {
    opacity: 0;
    transform: translateX(-30px);
    pointer-events: none;
  }
}

@keyframes fadeInLeft {
  from {
    opacity: 0;
    transform: translateX(-20px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.form-header {
  margin-bottom: 48px;
}

.welcome-tag {
  color: #8B5CF6;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 2px;
  text-transform: uppercase;
  margin: 0 0 16px 0;
}

.main-title {
  font-size: 48px;
  font-weight: 900;
  color: #2D3748;
  line-height: 1.1;
  margin: 0 0 24px 0;
  letter-spacing: -0.02em;
}

.sub-title {
  color: #4A5568;
}

.typewriter-text {
  color: #718096;
  font-size: 15px;
  font-weight: 500;
  min-height: 24px;
  line-height: 1.6;
  display: block;
  word-break: break-word;
}

.cursor {
  color: #8B5CF6;
  font-weight: 300;
  margin-left: 4px;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

// ========== 表单样式 ==========
.login-form {
  animation: fadeIn 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.5s both;

  :deep(.el-form-item) {
    margin-bottom: 16px;
  }

  :deep(.el-form-item__error) {
    padding-top: 4px;
    font-size: 12px;
  }
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

// ========== 输入框样式 ==========
:deep(.custom-input) {
  .el-input__wrapper {
    background: #F7FAFC;
    border: 2px solid transparent;
    border-radius: 16px;
    padding: 16px 20px;
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
    transition: all 0.3s;

    &:hover {
      background: #EDF2F7;
    }

    &.is-focus {
      background: white;
      border-color: #8B5CF6;
      box-shadow: 0 0 0 3px rgba(139, 92, 246, 0.1);
    }
  }

  .el-input__inner {
    color: #2D3748;
    font-weight: 500;
    font-size: 15px;

    &::placeholder {
      color: #A0AEC0;
    }
  }
}

.login-mode-tabs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-bottom: 16px;
  padding: 4px;
  background: #F7FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 14px;
}

.login-mode-tabs button {
  border: 0;
  background: transparent;
  color: #718096;
  font-weight: 700;
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.login-mode-tabs button.active {
  background: #fff;
  color: #8B5CF6;
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.08);
}

.sms-code-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.sms-code-input {
  flex: 1;
}

.sms-code-btn {
  width: 112px;
  height: 48px;
  border: 0;
  border-radius: 12px;
  background: #2D3748;
  color: #fff;
  font-weight: 700;
  cursor: pointer;
  transition: opacity 0.2s;
}

.sms-code-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

// ========== 验证码 ==========
.captcha-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.captcha-input {
  flex: 1;
}

.captcha-img {
  height: 48px;
  border-radius: 12px;
  cursor: pointer;
  border: 2px solid #E2E8F0;
  transition: opacity 0.2s;

  &:hover {
    opacity: 0.8;
  }
}

// ========== 表单选项 ==========
.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 8px 0 32px;
  padding: 0 8px;
}

.remember-label {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #718096;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: color 0.3s;

  &:hover {
    color: #4A5568;
  }
}

.remember-checkbox {
  width: 16px;
  height: 16px;
  accent-color: #8B5CF6;
  cursor: pointer;
}

.forgot-link {
  color: #A0AEC0;
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  transition: color 0.3s;

  &:hover {
    color: #8B5CF6;
  }
}

// ========== 按钮组 ==========
.button-group {
  display: flex;
  gap: 16px;
  margin-bottom: 48px;
}

.register-btn {
  flex: 1;
  background: white;
  border: 2px solid #E2E8F0;
  color: #4A5568;
  font-weight: 700;
  font-size: 15px;
  padding: 16px;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);

  &:hover {
    border-color: #CBD5E0;
    color: #2D3748;
  }
}

.login-btn {
  flex: 1.5;
  background: #8B5CF6;
  border: none;
  color: white;
  font-weight: 700;
  font-size: 15px;
  padding: 16px;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 8px 16px rgba(139, 92, 246, 0.3);
  display: flex;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  gap: 8px;

  &:hover:not(:disabled) {
    background: #7C3AED;
    transform: translateY(-2px);
    box-shadow: 0 12px 20px rgba(139, 92, 246, 0.4);
  }

  &:active:not(:disabled) {
    transform: translateY(0);
  }

  &:disabled {
    opacity: 0.7;
    cursor: not-allowed;
  }

  .arrow-icon {
    transition: transform 0.3s;
  }

  &:hover .arrow-icon {
    transform: translateX(4px);
  }
}

.spinner {
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.register-id-info {
  margin-top: 8px;
  font-size: 12px;
  color: #10b981;
  span {
    margin-right: 10px;
  }
}

// ========== 第三方登录 ==========
.social-login {
  display: flex;
  gap: 16px;
  align-items: center;
  animation: fadeIn 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.7s both;
}

.social-entry {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  border: none;
  padding: 0;
  background: transparent;
  cursor: pointer;
  color: inherit;

  &:disabled {
    cursor: not-allowed;
    opacity: 0.7;
  }
}

.social-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #F7FAFC;
  border: 1px solid #E2E8F0;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  color: #A0AEC0;
}

.social-entry:hover .social-icon {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.wechat-entry:hover .social-icon {
  background: #07C160;
  color: white;
  border-color: #07C160;
}

.app-entry:hover .social-icon {
  background: #2563eb;
  color: white;
  border-color: #2563eb;
}

.social-entry-text {
  font-size: 14px;
  font-weight: 700;
  color: #475569;
}

.app-download-panel {
  margin-top: 16px;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  animation: fadeIn 0.2s ease both;
}

.download-option {
  min-height: 92px;
  border: 1px solid #E2E8F0;
  border-radius: 14px;
  background: #F8FAFC;
  color: #1F2937;
  text-align: left;
  padding: 12px 14px;
  cursor: pointer;
  transition: all 0.2s;
  overflow-wrap: anywhere;

  span {
    display: block;
    font-size: 14px;
    font-weight: 800;
    margin-bottom: 6px;
  }

  small {
    display: block;
    color: #64748B;
    font-size: 12px;
    line-height: 1.35;
  }

  &:hover {
    background: #fff;
    border-color: #93C5FD;
    box-shadow: 0 8px 18px rgba(37, 99, 235, 0.12);
    transform: translateY(-1px);
  }
}

.android-option:hover {
  border-color: #86EFAC;
  box-shadow: 0 8px 18px rgba(22, 163, 74, 0.12);
}

.ios-option:hover {
  border-color: #93C5FD;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.12);
}

.harmony-option:hover {
  border-color: #F0ABFC;
  box-shadow: 0 8px 18px rgba(192, 38, 211, 0.12);
}

.el-login-footer {
  position: fixed;
  left: 16px;
  right: 16px;
  bottom: 18px;
  z-index: 3;
  color: rgba(71, 85, 105, 0.72);
  font-size: 12px;
  line-height: 1.5;
  text-align: center;
  pointer-events: none;
}

// ========== 插图区域 ==========
.illustration-section {
  flex: 1;
  display: none;
  justify-content: center;
  align-items: center;
  position: relative;
  animation: fadeInRight 0.8s cubic-bezier(0.16, 1, 0.3, 1) 0.4s both;
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  pointer-events: none;
  transform: translateZ(100px);
  padding-right: 60px;

  @media (min-width: 1024px) {
    display: flex;
  }
}

@keyframes fadeInRight {
  from {
    opacity: 0;
    transform: translateX(100px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.character-container {
  position: relative;
  animation: float 5s ease-in-out infinite;

}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-20px); }
}

.character-img {
  width: 100%;
  max-width: 240px;
  height: auto;
  object-fit: contain;
  filter: drop-shadow(-20px 20px 30px rgba(0, 0, 0, 0.15));
}

.floating-emoji {
  position: absolute;
  background: white;
  border: 1px solid #E2E8F0;
  border-radius: 16px;
  padding: 12px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  font-size: 32px;
}

.emoji-1 {
  top: 10%;
  left: 5%;
  animation: floatEmoji1 4s ease-in-out infinite;
}

.emoji-2 {
  bottom: 20%;
  right: 5%;
  font-size: 24px;
  padding: 8px;
  animation: floatEmoji2 3.5s ease-in-out infinite;
}

@keyframes floatEmoji1 {
  0%, 100% { transform: translateY(0) rotate(-10deg); }
  50% { transform: translateY(-15px) rotate(10deg); }
}

@keyframes floatEmoji2 {
  0%, 100% { transform: translateY(0) rotate(5deg); }
  50% { transform: translateY(15px) rotate(-5deg); }
}

// ========== 响应式 ==========
@media (max-width: 768px) {
  .login-page {
    align-items: flex-start;
    overflow-y: auto;
    overflow-x: hidden;
    padding: 24px 12px 56px;
    min-height: 100svh;
  }

  .top-nav {
    display: none;
  }

  .login-container {
    max-width: 100%;
    padding: 0;
  }

  .main-title {
    font-size: 32px;
    margin-bottom: 16px;
  }

  .login-card {
    border-radius: 24px;
    padding: 24px;
    width: 100%;
  }

  .form-section {
    max-width: 100%;
  }

  .form-header {
    margin-bottom: 28px;
  }

  .typewriter-text {
    font-size: 14px;
  }

  .form-options {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .button-group {
    flex-direction: column;
    margin-bottom: 28px;
  }

  .register-btn, .login-btn {
    flex: 1;
  }

  .captcha-row {
    flex-wrap: wrap;
  }

  .captcha-img {
    width: 100%;
    max-width: 140px;
  }

  .social-login {
    gap: 16px;
    flex-wrap: wrap;
  }

  .app-download-panel {
    grid-template-columns: 1fr;
  }
}

</style>

<style lang="scss" scoped>
/* 轻盈中庭：默认登录态单屏呈现，保留原有业务能力 */
.login-page {
  --login-violet: #7c4dff;
  --login-violet-deep: #6d3df0;
  --login-violet-soft: #f2edff;
  --login-ink: #20263a;
  --login-muted: #738096;
  --login-line: #e4e7f0;
  --login-coral: #ff7557;
  --login-mint: #3bc6a4;
  display: block;
  width: 100vw;
  height: 100svh;
  min-height: 640px;
  padding: 0;
  overflow: hidden;
  background: #fbfbfd;
  color: var(--login-ink);
  font-family: "PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif;
}

.login-container {
  width: 100%;
  max-width: none;
  height: 100%;
  padding: 0;
}

.login-card {
  display: grid;
  grid-template-columns: minmax(470px, 42%) minmax(0, 58%);
  width: 100%;
  height: 100%;
  max-height: none;
  padding: 0;
  overflow: hidden;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
  transform: none !important;
  transition: none;
}

.form-section {
  position: relative;
  z-index: 3;
  display: flex;
  flex: none;
  width: 100%;
  max-width: none;
  min-width: 0;
  height: 100%;
  padding: clamp(92px, 11vh, 126px) clamp(52px, 6vw, 98px) 72px;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  background: rgba(255, 255, 255, 0.96);
}

.brand-lockup {
  position: absolute;
  top: clamp(34px, 5vh, 56px);
  left: clamp(42px, 5vw, 82px);
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--login-ink);
}

.brand-lockup img {
  width: 34px;
  height: 34px;
  object-fit: contain;
}

.brand-lockup strong,
.brand-lockup span {
  display: block;
}

.brand-lockup strong {
  font-size: 21px;
  line-height: 1.2;
  letter-spacing: 0.02em;
}

.brand-lockup span {
  margin-top: 5px;
  color: #929bad;
  font-size: 12px;
  line-height: 1;
}

.form-content {
  width: min(100%, 438px);
  max-width: 438px;
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.form-content.fade-out {
  opacity: 0;
  transform: translateY(6px);
}

.form-header {
  margin-bottom: 28px;
  padding-bottom: 0;
  border-bottom: 0;
}

.welcome-tag {
  margin: 0 0 10px;
  color: var(--login-violet);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.main-title {
  margin: 0 0 10px;
  color: var(--login-ink);
  font-size: clamp(34px, 3vw, 44px);
  font-weight: 750;
  line-height: 1.16;
  letter-spacing: -0.025em;
}

.typewriter-text {
  min-height: 0;
  margin: 0;
  color: var(--login-muted);
  font-size: 15px;
  line-height: 1.65;
}

.login-mode-tabs {
  display: flex;
  height: 46px;
  margin: 0 0 26px;
  padding: 0;
  gap: 34px;
  border: 0;
  border-bottom: 1px solid var(--login-line);
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.login-mode-tabs button {
  position: relative;
  flex: none;
  height: 46px;
  padding: 0 3px;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: #566176;
  font-size: 15px;
  font-weight: 650;
  box-shadow: none;
}

.login-mode-tabs button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--login-violet);
  content: "";
  opacity: 0;
  transform: scaleX(0.65);
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.login-mode-tabs button.active {
  color: var(--login-violet);
  background: transparent;
  box-shadow: none;
}

.login-mode-tabs button.active::after {
  opacity: 1;
  transform: scaleX(1);
}

.login-form {
  animation: none;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.login-form :deep(.el-form-item__error) {
  padding-top: 3px;
  font-size: 12px;
}

.custom-input :deep(.el-input__wrapper),
.custom-input :deep(.el-select__wrapper) {
  min-height: 56px;
  padding: 0 18px;
  border: 1px solid var(--login-line);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: none;
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.custom-input :deep(.el-input__wrapper:hover),
.custom-input :deep(.el-select__wrapper:hover) {
  border-color: #c9c2ea;
}

.custom-input :deep(.el-input__wrapper.is-focus),
.custom-input :deep(.el-select__wrapper.is-focused) {
  border-color: var(--login-violet);
  box-shadow: 0 0 0 3px rgba(124, 77, 255, 0.1);
}

.custom-input :deep(.el-input__inner) {
  color: var(--login-ink);
  font-size: 15px;
}

.custom-input :deep(.el-input__inner::placeholder) {
  color: #a6afbf;
}

.captcha-row,
.sms-code-row {
  width: 100%;
  gap: 12px;
}

.captcha-img {
  width: 132px;
  height: 56px;
  flex: 0 0 132px;
  border: 1px solid var(--login-line);
  border-radius: 10px;
  background: #f6f7fb;
  object-fit: cover;
}

.sms-code-btn {
  width: 124px;
  height: 56px;
  border: 1px solid #d9d3f4;
  border-radius: 10px;
  background: #faf8ff;
  color: var(--login-violet);
  font-size: 14px;
  font-weight: 700;
}

.form-options {
  margin: 3px 0 24px;
  padding: 0;
}

.remember-label,
.forgot-link {
  font-size: 13px;
}

.remember-checkbox {
  accent-color: var(--login-violet);
}

.forgot-link {
  color: #7d8799;
}

.forgot-link:hover {
  color: var(--login-violet);
}

.button-group {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0 0 28px;
}

.login-btn,
.register-btn {
  width: 100%;
  min-height: 56px;
  flex: none;
  padding: 0 22px;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 700;
}

.login-btn {
  order: 1;
  border: 1px solid transparent;
  background: linear-gradient(120deg, var(--login-violet), var(--login-violet-deep));
  box-shadow: 0 10px 24px rgba(109, 61, 240, 0.18);
}

.login-btn:hover:not(:disabled) {
  background: linear-gradient(120deg, #7040f0, #6534e7);
  box-shadow: 0 12px 28px rgba(109, 61, 240, 0.24);
  transform: translateY(-1px);
}

.register-btn {
  order: 2;
  border: 1px solid #dcd6f6;
  background: #fff;
  color: var(--login-violet);
  box-shadow: none;
}

.register-btn:hover {
  border-color: #bfb2f0;
  color: var(--login-violet-deep);
  background: #faf8ff;
}

.spinner {
  width: 19px;
  height: 19px;
}

.social-login {
  position: relative;
  display: flex;
  justify-content: center;
  gap: 42px;
  padding-top: 24px;
  animation: none;
}

.social-login::before {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 1px;
  background: var(--login-line);
  content: "";
}

.social-entry {
  gap: 8px;
}

.social-icon {
  width: 34px;
  height: 34px;
  border: 1px solid var(--login-line);
  background: #fff;
  color: #7f899b;
  box-shadow: none;
}

.social-icon .svg-icon {
  width: 17px;
  height: 17px;
}

.social-entry-text {
  color: #4f5a6d;
  font-size: 13px;
}

.wechat-entry:hover .social-icon {
  border-color: #91d9b7;
  background: #eefaf4;
  color: #10a85f;
}

.app-entry:hover .social-icon {
  border-color: #c9bff1;
  background: #f6f3ff;
  color: var(--login-violet);
}

.app-download-panel {
  position: absolute;
  z-index: 12;
  right: clamp(28px, 5vw, 76px);
  bottom: 84px;
  left: clamp(28px, 5vw, 76px);
  margin: 0;
  padding: 14px;
  gap: 10px;
  border: 1px solid var(--login-line);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 18px 50px rgba(45, 39, 79, 0.14);
}

.download-option {
  min-height: 82px;
  border-color: #eceaf3;
  border-radius: 10px;
  background: #fafafd;
}

.illustration-section {
  position: relative;
  display: block !important;
  width: 100%;
  height: 100%;
  padding: 0;
  overflow: hidden;
  pointer-events: auto;
  transform: none !important;
  transition: none;
  background:
    radial-gradient(circle at 80% 14%, rgba(139, 92, 246, 0.13), transparent 38%),
    radial-gradient(circle at 18% 42%, rgba(255, 117, 87, 0.09), transparent 32%),
    radial-gradient(circle at 80% 88%, rgba(139, 92, 246, 0.1), transparent 35%),
    #fbfaff;
  animation: none;
}

.experience-orbit {
  position: absolute;
  top: 21%;
  left: 27%;
  width: 58%;
  height: 48%;
  border: 1px solid rgba(124, 77, 255, 0.36);
  border-radius: 50%;
  transform: rotate(-11deg);
}

.experience-mark {
  position: absolute;
  top: 43%;
  left: 61%;
  display: grid;
  width: 106px;
  height: 106px;
  place-items: center;
  border: 1px dashed rgba(124, 77, 255, 0.24);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 16px 42px rgba(91, 67, 158, 0.1);
}

.experience-mark img {
  width: 48px;
  height: 48px;
  object-fit: contain;
}

.feature-card {
  position: absolute;
  display: flex;
  width: min(31%, 300px);
  min-width: 234px;
  min-height: 154px;
  padding: 24px;
  align-items: flex-start;
  gap: 16px;
  border: 1px solid rgba(160, 145, 213, 0.28);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 14px 36px rgba(77, 61, 128, 0.06);
}

.feature-card h2 {
  margin: 2px 0 14px;
  color: var(--login-ink);
  font-size: 17px;
  line-height: 1.35;
}

.feature-card p {
  margin: 0;
  color: var(--login-muted);
  font-size: 13px;
  line-height: 1.75;
}

.feature-card-customer {
  top: 15%;
  right: 13%;
}

.feature-card-park {
  top: 38%;
  left: 13%;
  border-color: rgba(255, 117, 87, 0.22);
}

.feature-card-ai {
  right: 8%;
  bottom: 19%;
  border-color: rgba(59, 198, 164, 0.25);
}

.feature-icon {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  place-items: center;
  border-radius: 50%;
}

.feature-icon .svg-icon {
  width: 18px;
  height: 18px;
}

.feature-icon-violet {
  background: #f0ebff;
  color: var(--login-violet);
}

.feature-icon-coral {
  background: #fff0eb;
  color: var(--login-coral);
}

.feature-icon-mint {
  background: #eaf9f4;
  color: var(--login-mint);
}

.experience-copy {
  position: absolute;
  bottom: 8%;
  left: 14%;
  max-width: 470px;
}

.experience-copy h2 {
  margin: 0;
  color: var(--login-ink);
  font-size: clamp(24px, 2.4vw, 34px);
  line-height: 1.3;
  letter-spacing: -0.02em;
}

.experience-copy span {
  display: block;
  width: 42px;
  height: 3px;
  margin: 16px 0;
  border-radius: 3px;
  background: var(--login-coral);
}

.experience-copy p {
  margin: 0;
  color: var(--login-muted);
  font-size: 14px;
  line-height: 1.7;
}

.el-login-footer {
  right: auto;
  bottom: 14px;
  left: clamp(34px, 4vw, 64px);
  width: calc(42% - clamp(68px, 8vw, 128px));
  color: #9aa2b1;
  font-size: 11px;
  text-align: left;
}

.mode-register,
.mode-forgot {
  grid-template-columns: 1fr;
  overflow-y: auto;
  background: #fbfaff;
}

.mode-register .illustration-section,
.mode-forgot .illustration-section,
.mode-register .social-login,
.mode-forgot .social-login,
.mode-register .app-download-panel,
.mode-forgot .app-download-panel {
  display: none !important;
}

.mode-register .form-section,
.mode-forgot .form-section {
  width: min(100%, 980px);
  height: auto;
  min-height: 100%;
  margin: 0 auto;
  padding: 96px 48px 54px;
  background: transparent;
}

.mode-register .brand-lockup,
.mode-forgot .brand-lockup {
  left: 48px;
}

.mode-register .form-content {
  width: 100%;
  max-width: 900px;
}

.mode-register .login-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.mode-register .button-group {
  grid-column: 1 / -1;
  flex-direction: row;
}

.mode-register .login-btn,
.mode-register .register-btn {
  width: auto;
  flex: 1;
}

.mode-forgot .form-content {
  width: min(100%, 480px);
  max-width: 480px;
}

@media (max-width: 1180px) {
  .login-card {
    grid-template-columns: minmax(440px, 46%) minmax(0, 54%);
  }

  .form-section {
    padding-right: 58px;
    padding-left: 58px;
  }

  .feature-card {
    min-width: 210px;
    padding: 20px;
  }

  .feature-card-park {
    left: 8%;
  }

  .experience-copy {
    left: 10%;
  }

  .el-login-footer {
    width: calc(46% - 80px);
  }
}

@media (max-width: 960px) {
  .login-page {
    min-height: 620px;
    background:
      radial-gradient(circle at 100% 0, rgba(139, 92, 246, 0.12), transparent 40%),
      radial-gradient(circle at 0 100%, rgba(255, 117, 87, 0.08), transparent 34%),
      #fff;
  }

  .login-card {
    display: block;
  }

  .form-section {
    width: min(100%, 580px);
    margin: 0 auto;
    padding-right: 54px;
    padding-left: 54px;
    background: transparent;
  }

  .illustration-section {
    display: none !important;
  }

  .brand-lockup {
    left: 54px;
  }

  .el-login-footer {
    left: 50%;
    width: min(90%, 480px);
    text-align: center;
    transform: translateX(-50%);
  }
}

@media (max-width: 600px) {
  .login-page {
    min-height: 600px;
  }

  .form-section {
    width: 100%;
    padding: 74px 24px 40px;
  }

  .brand-lockup {
    top: 24px;
    left: 24px;
  }

  .brand-lockup span {
    display: none;
  }

  .main-title {
    font-size: 32px;
  }

  .form-header {
    margin-bottom: 16px;
  }

  .login-mode-tabs {
    height: 42px;
    margin-bottom: 16px;
  }

  .login-mode-tabs button {
    height: 42px;
  }

  .login-form :deep(.el-form-item) {
    margin-bottom: 10px;
  }

  .custom-input :deep(.el-input__wrapper),
  .custom-input :deep(.el-select__wrapper),
  .captcha-img,
  .sms-code-btn {
    min-height: 50px;
    height: 50px;
  }

  .captcha-img {
    width: 116px;
    flex-basis: 116px;
  }

  .social-login {
    gap: 24px;
    padding-top: 14px;
  }

  .button-group {
    gap: 10px;
    margin-bottom: 18px;
  }

  .login-btn,
  .register-btn {
    min-height: 50px;
  }

  .app-download-panel {
    right: 16px;
    bottom: 66px;
    left: 16px;
    grid-template-columns: 1fr;
  }

  .mode-register .form-section,
  .mode-forgot .form-section {
    padding: 84px 24px 48px;
  }

  .mode-register .brand-lockup,
  .mode-forgot .brand-lockup {
    left: 24px;
  }

  .mode-register .login-form {
    grid-template-columns: 1fr;
  }

  .mode-register .button-group {
    grid-column: 1;
    flex-direction: column;
  }
}

@media (max-height: 780px) and (min-width: 961px) {
  .form-section {
    padding-top: 74px;
    padding-bottom: 42px;
  }

  .brand-lockup {
    top: 24px;
  }

  .form-header {
    margin-bottom: 18px;
  }

  .login-mode-tabs {
    margin-bottom: 18px;
  }

  .login-form :deep(.el-form-item) {
    margin-bottom: 12px;
  }

  .custom-input :deep(.el-input__wrapper),
  .custom-input :deep(.el-select__wrapper),
  .captcha-img,
  .sms-code-btn {
    min-height: 50px;
    height: 50px;
  }

  .button-group {
    margin-bottom: 18px;
  }

  .login-btn,
  .register-btn {
    min-height: 50px;
  }

  .social-login {
    padding-top: 18px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-page *,
  .login-page *::before,
  .login-page *::after {
    scroll-behavior: auto !important;
    transition-duration: 0.01ms !important;
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
  }
}
</style>
