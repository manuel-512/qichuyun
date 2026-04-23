<template>
  <div class="login-page" :class="{ 'reduce-motion': !motionEnabled }" @mousemove="handleMouseMove" @mouseleave="handleMouseLeave">
    <!-- 背景汽车图案 -->
    <div class="bg-pattern" :style="motionEnabled ? { transform: `translate(${bgTransform.x}px, ${bgTransform.y}px)` } : { transform: 'none' }"></div>

    <!-- 顶部导航栏 -->
    <nav class="top-nav">
      <div class="nav-left">
        <div class="nav-icon">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 21V5a2 2 0 0 1 2-2h6l2 2h6a2 2 0 0 1 2 2v2" />
            <path d="M13 13h8l-4 8-4-8z" />
          </svg>
        </div>
      </div>
      <div class="nav-right">
        <svg class="nav-icon-item" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M9 19c-5 1.5-5-2.5-7-3m14 6v-3.87a3.37 3.37 0 0 0-.94-2.61c3.14-.35 6.44-1.54 6.44-7A5.44 5.44 0 0 0 20 4.77 5.07 5.07 0 0 0 19.91 1S18.73.65 16 2.48a13.38 13.38 0 0 0-7 0C6.27.65 5.09 1 5.09 1A5.07 5.07 0 0 0 5 4.77a5.44 5.44 0 0 0-1.5 3.78c0 5.42 3.3 6.61 6.44 7A3.37 3.37 0 0 0 9 18.13V22" />
        </svg>
      </div>
    </nav>

    <!-- 主内容卡片 -->
    <div class="login-container">
      <div
        class="login-card"
        :class="{ flipped: isFlipped }"
        :style="motionEnabled
          ? {
            transform: `perspective(1200px) rotateX(${cardTransform.rotateX}deg) rotateY(${cardTransform.rotateY}deg) translateX(${cardTransform.x}px) translateY(${cardTransform.y}px)`,
            transformStyle: 'preserve-3d'
          }
          : {
            transform: 'none',
            transformStyle: 'preserve-3d'
          }"
      >
        <!-- 左侧表单区 -->
        <div class="form-section">
          <!-- 登录表单 -->
          <div v-show="pageMode === 'login'" class="form-content" :class="{ 'fade-out': formFading && pageMode === 'login' }">
            <div class="form-header">
              <h2 class="welcome-tag">Hi, 欢迎来到</h2>
              <h1 class="main-title">
                起初云<br/>
              </h1>
              <p class="typewriter-text">{{ currentTypewriterText }}<span class="cursor">|</span></p>
            </div>

            <el-form ref="loginRef" :model="loginForm" :rules="loginRules" class="login-form" @submit.prevent="handleLogin">
            <!-- 用户名 -->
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

            <!-- 密码 -->
            <el-form-item prop="password">
              <el-input
                v-model="loginForm.password"
                type="password"
                size="large"
                auto-complete="off"
                placeholder="密码"
                class="custom-input"
                @keyup.enter="handleLogin"
              />
            </el-form-item>

            <!-- 验证码 -->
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

            <!-- 记住密码 -->
            <div class="form-options">
              <label class="remember-label">
                <input type="checkbox" v-model="loginForm.rememberMe" class="remember-checkbox" />
                <span>记住我</span>
              </label>
              <a @click="switchMode('forgot')" class="forgot-link">忘记密码？</a>
            </div>

            <!-- 按钮组 -->
            <div class="button-group">
              <button type="button" class="register-btn" v-if="register" @click="switchMode('register')">
                注册账号
              </button>
              <button type="button" class="login-btn" :disabled="loading" @click="handleLogin">
                <span v-if="!loading">
                  立即登录
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" class="arrow-icon">
                    <line x1="5" y1="12" x2="19" y2="12" />
                    <polyline points="12 5 19 12 12 19" />
                  </svg>
                </span>
                <div v-else class="spinner"></div>
              </button>
            </div>
          </el-form>
          </div>

          <!-- 注册表单 -->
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
                    v-for="role in roleOptions"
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

              <el-form-item prop="code" v-if="captchaEnabled">
                <div class="captcha-row">
                  <el-input
                    v-model="registerForm.code"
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
            <div class="social-icon github-icon">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
                <path d="M9 19c-5 1.5-5-2.5-7-3m14 6v-3.87a3.37 3.37 0 0 0-.94-2.61c3.14-.35 6.44-1.54 6.44-7A5.44 5.44 0 0 0 20 4.77 5.07 5.07 0 0 0 19.91 1S18.73.65 16 2.48a13.38 13.38 0 0 0-7 0C6.27.65 5.09 1 5.09 1A5.07 5.07 0 0 0 5 4.77a5.44 5.44 0 0 0-1.5 3.78c0 5.42 3.3 6.61 6.44 7A3.37 3.37 0 0 0 9 18.13V22" />
              </svg>
            </div>
            <div class="social-icon twitter-icon">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
                <path d="M23 3a10.9 10.9 0 01-3.14 1.53 4.48 4.48 0 00-7.86 3v1A10.66 10.66 0 013 4s-4 9 5 13a11.64 11.64 0 01-7 2c9 5 20 0 20-11.5a4.5 4.5 0 00-.08-.83A7.72 7.72 0 0023 3z" />
              </svg>
            </div>
            <div class="social-icon wechat-icon" @click="openWechatLogin" title="微信登录">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
                <path d="M8.64 10.96a1.44 1.44 0 1 1 0-2.88 1.44 1.44 0 0 1 0 2.88zm6.72 0a1.44 1.44 0 1 1 0-2.88 1.44 1.44 0 0 1 0 2.88zM12 4.8c-4.42 0-8 3.13-8 7 0 2.18 1.15 4.14 2.96 5.42L6 19.2l2.35-1.18c1.12.33 2.34.52 3.65.52 4.42 0 8-3.13 8-7s-3.58-7-8-7z" />
              </svg>
            </div>
          </div>

          <!-- 微信登录弹窗 -->
          <WechatLogin 
            v-model:visible="wechatLoginVisible" 
            @loginSuccess="handleWechatLoginSuccess"
            @needBind="handleWechatNeedBind"
          />
        </div>

        <!-- 右侧插图区（可选） -->
        <div class="illustration-section" :style="motionEnabled ? { transform: `translateX(${charTransform.x}px) translateY(${charTransform.y}px)` } : { transform: 'none' }">
          <div class="character-container">
            <picture>
              <source srcset="../assets/images/naruto.webp" type="image/webp" />
              <img
                src="../assets/images/naruto.png"
                alt="角色"
                class="character-img"
                width="1280"
                height="3268"
                decoding="async"
                fetchpriority="high"
                loading="eager"
              />
            </picture>
            <div class="floating-emoji emoji-1">🚗</div>
            <div class="floating-emoji emoji-2">✨</div>
          </div>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted, getCurrentInstance } from 'vue'
import { getCodeImg, register as registerApi, registerDeptTree, registerRoleList } from "@/api/login"
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import Cookies from "js-cookie"
import { encrypt, decrypt } from "@/utils/jsencrypt"
import useUserStore from '@/store/modules/user'
import defaultSettings from '@/settings'
import { useRoute, useRouter } from 'vue-router'
import WechatLogin from '@/components/WechatLogin/index.vue'

const title = import.meta.env.VITE_APP_TITLE
const footerContent = defaultSettings.footerContent
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()
const { proxy } = getCurrentInstance()

// 微信登录弹窗显示状态
const wechatLoginVisible = ref(false)

// 打开微信登录弹窗
const openWechatLogin = () => {
  wechatLoginVisible.value = true
}

// 微信登录成功处理
const handleWechatLoginSuccess = (token) => {
  // 设置token并登录
  userStore.setToken(token)
  userStore.getInfo().then(() => {
    router.push({ path: redirect.value || "/" })
  })
}

// 微信需要绑定处理
const handleWechatNeedBind = (openid) => {
  // 显示提示信息，引导用户使用账号密码登录后绑定
  proxy.$modal.msgInfo("请使用账号密码登录后，在个人中心绑定微信")
  wechatLoginVisible.value = false
}

// 页面模式状态
const pageMode = ref('login') // 'login' | 'register' | 'forgot'
const isFlipped = ref(false)
const formFading = ref(false)

const loginForm = ref({
  username: "",
  password: "",
  rememberMe: false,
  code: "",
  uuid: ""
})

const loginRules = {
  username: [{ required: true, trigger: "blur", message: "请输入您的账号" }],
  password: [{ required: true, trigger: "blur", message: "请输入您的密码" }],
  code: [{ required: true, trigger: "change", message: "请输入验证码" }]
}

// 注册表单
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
  code: [{ required: true, trigger: "change", message: "请输入验证码" }]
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
const captchaEnabled = ref(true)
const register = ref(true) // 开启注册功能
const redirect = ref(undefined)

// 打字机效果
const typewriterTexts = [
  "我不宅，只是缺少一个陪我探索世界的人",
  "在这里，发现更多有趣的灵魂",
  "用代码编织梦想，用设计点亮生活"
]
const currentTypewriterText = ref("")
const currentTextIndex = ref(0)
const isDeleting = ref(false)
const typewriterCharIndex = ref(0)
let typewriterTimer = null

function clearTypewriterTimer() {
  if (typewriterTimer != null) {
    clearTimeout(typewriterTimer)
    typewriterTimer = null
  }
}

function scheduleTypewriter(step) {
  clearTypewriterTimer()
  typewriterTimer = setTimeout(runTypewriterStep, step)
}

function runTypewriterStep() {
  typewriterTimer = null
  const fullText = typewriterTexts[currentTextIndex.value]

  if (!isDeleting.value) {
    if (typewriterCharIndex.value < fullText.length) {
      typewriterCharIndex.value += 1
      currentTypewriterText.value = fullText.slice(0, typewriterCharIndex.value)
      scheduleTypewriter(100)
    } else {
      clearTypewriterTimer()
      typewriterTimer = setTimeout(() => {
        typewriterTimer = null
        isDeleting.value = true
        runTypewriterStep()
      }, 2000)
    }
  } else {
    if (typewriterCharIndex.value > 0) {
      typewriterCharIndex.value -= 1
      currentTypewriterText.value = fullText.slice(0, typewriterCharIndex.value)
      scheduleTypewriter(50)
    } else {
      isDeleting.value = false
      currentTextIndex.value = (currentTextIndex.value + 1) % typewriterTexts.length
      scheduleTypewriter(100)
    }
  }
}

function startTypewriter() {
  clearTypewriterTimer()
  currentTypewriterText.value = ""
  currentTextIndex.value = 0
  typewriterCharIndex.value = 0
  isDeleting.value = false
  runTypewriterStep()
}

// 鼠标位置和3D效果
const mouseX = ref(0)
const mouseY = ref(0)
const bgTransform = ref({ x: 0, y: 0 })
const cardTransform = ref({ rotateX: 0, rotateY: 0, x: 0, y: 0 })
const charTransform = ref({ x: 0, y: 0 })
const motionEnabled = ref(true)
let motionMql
let pointerMql
let widthMql

const resetMotionTransforms = () => {
  bgTransform.value = { x: 0, y: 0 }
  cardTransform.value = { rotateX: 0, rotateY: 0, x: 0, y: 0 }
  charTransform.value = { x: 0, y: 0 }
}

const updateMotionSetting = () => {
  const enabled = !(
    (motionMql && motionMql.matches) ||
    (pointerMql && pointerMql.matches) ||
    (widthMql && widthMql.matches)
  )
  if (motionEnabled.value && !enabled) {
    resetMotionTransforms()
  }
  motionEnabled.value = enabled
}

const bindMql = (mql) => {
  if (!mql) return
  if (mql.addEventListener) {
    mql.addEventListener('change', updateMotionSetting)
  } else if (mql.addListener) {
    mql.addListener(updateMotionSetting)
  }
}

const unbindMql = (mql) => {
  if (!mql) return
  if (mql.removeEventListener) {
    mql.removeEventListener('change', updateMotionSetting)
  } else if (mql.removeListener) {
    mql.removeListener(updateMotionSetting)
  }
}

// 鼠标移动处理（3D视差效果）
const handleMouseMove = (e) => {
  if (!motionEnabled.value) {
    return
  }
  const x = (e.clientX / window.innerWidth - 0.5)
  const y = (e.clientY / window.innerHeight - 0.5)

  mouseX.value = x
  mouseY.value = y

  // 背景反向移动
  bgTransform.value = { x: x * 30, y: y * 30 }

  // 卡片3D倾斜
  cardTransform.value = {
    rotateX: -y * 10,
    rotateY: x * 10,
    x: x * 20,
    y: y * 20
  }

  // 角色深度移动
  charTransform.value = { x: x * 60, y: y * 60 }
}

// 鼠标离开重置
const handleMouseLeave = () => {
  resetMotionTransforms()
}

watch(route, (newRoute) => {
  redirect.value = newRoute.query && newRoute.query.redirect
}, { immediate: true })

// 模式切换函数
const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms))

async function switchMode(newMode) {
  if (formFading.value) return

  formFading.value = true
  await sleep(200)

  pageMode.value = newMode
  isFlipped.value = (newMode !== 'login')

  await sleep(400)
  formFading.value = false

  if (newMode === 'register' && !registerMetaLoaded.value) {
    try {
      const [deptRes, roleRes] = await Promise.all([registerDeptTree(), registerRoleList()])
      deptTreeData.value = deptRes.data || []
      roleOptions.value = roleRes.data || []
      registerMetaLoaded.value = true
    } catch (e) {
      proxy.$modal.msgError('加载部门或角色失败，请稍后重试')
    }
  }

  // 切换模式时刷新验证码并同步uuid
  if (captchaEnabled.value) {
    getCodeImg().then(res => {
      captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
      if (captchaEnabled.value) {
        codeUrl.value = "data:image/gif;base64," + res.img
        const uuid = res.uuid
        // 同步更新所有表单的uuid
        loginForm.value.uuid = uuid
        registerForm.value.uuid = uuid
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
        if (captchaEnabled.value) {
          getCode()
        }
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

function handleLogin() {
  proxy.$refs.loginRef.validate(valid => {
    if (valid) {
      loading.value = true
      if (loginForm.value.rememberMe) {
        Cookies.set("username", loginForm.value.username, { expires: 30 })
        Cookies.set("password", encrypt(loginForm.value.password), { expires: 30 })
        Cookies.set("rememberMe", loginForm.value.rememberMe, { expires: 30 })
      } else {
        Cookies.remove("username")
        Cookies.remove("password")
        Cookies.remove("rememberMe")
      }
      userStore.login(loginForm.value).then(() => {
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
      }).catch(() => {
        loading.value = false
        if (captchaEnabled.value) {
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
      // 同步更新所有表单的uuid
      loginForm.value.uuid = uuid
      registerForm.value.uuid = uuid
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
    rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
  }
}

onMounted(() => {
  getCode()
  getCookie()
  startTypewriter()
  if (typeof window !== 'undefined') {
    motionMql = window.matchMedia('(prefers-reduced-motion: reduce)')
    pointerMql = window.matchMedia('(pointer: coarse)')
    widthMql = window.matchMedia('(max-width: 768px)')
    updateMotionSetting()
    bindMql(motionMql)
    bindMql(pointerMql)
    bindMql(widthMql)
  }
})

onUnmounted(() => {
  clearTypewriterTimer()
  unbindMql(motionMql)
  unbindMql(pointerMql)
  unbindMql(widthMql)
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
  gap: 24px;
  animation: fadeIn 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.7s both;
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

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }

  &.github-icon:hover {
    background: #2D3748;
    color: white;
    border-color: #2D3748;
  }

  &.twitter-icon:hover {
    background: #1DA1F2;
    color: white;
    border-color: #1DA1F2;
  }

  &.wechat-icon:hover {
    background: #07C160;
    color: white;
    border-color: #07C160;
  }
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
    padding: 24px 12px 32px;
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
  }
}

</style>
