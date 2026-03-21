<template>
  <view class="login-page">
    <!-- 梦幻环境光晕 background -->
    <view class="ambient-blob top-blob"></view>
    <view class="ambient-blob bottom-blob"></view>
    
    <!-- 启动页 (Splash Screen) -->
    <view v-if="showSplash" class="splash-screen active">
      <view class="particles">
        <!-- 简单的粒子效果点缀 -->
        <view class="particle" style="top:20%; left:30%; animation-delay: 0s;"></view>
        <view class="particle" style="top:60%; left:80%; animation-delay: 1s;"></view>
        <view class="particle" style="top:40%; left:60%; animation-delay: 2s;"></view>
      </view>
      <view class="splash-logo-wrap">
        <view class="splash-logo">
          <svg viewBox="0 0 24 24"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/></svg>
        </view>
      </view>
      <text class="splash-brand">起初云</text>
      <text class="splash-sub">Enterprise Management</text>
      
      <view class="splash-loader">
        <view class="splash-loader-bar"></view>
      </view>
    </view>

    <!-- 登录页 (Login Form) -->
    <view v-else class="login-screen" :class="{ 'animating-in': !showSplash }">
      <!-- 状态栏占位 (如果设置为沉浸式) -->
      <view class="status-bar" :style="{ height: statusBarHeight + 'px' }"></view>

      <view class="login-inner" :class="{ 'mode-switching': isAnimating }">
        <!-- 登录表单 -->
        <view v-show="formMode === 'login'" class="form-container">
        <text class="login-title">欢迎回来。</text>
        <text class="login-sub">登录您的企业账户。</text>
        
        <!-- 账号输入 -->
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
        
        <!-- 密码输入 -->
        <view class="field">
          <text class="field-label">密码</text>
          <input 
            v-model="loginForm.password" 
            type="password" 
            class="field-input" 
            placeholder="请输入密码" 
            maxlength="20"
          />
        </view>
        
        <!-- 验证码 (如果开启) -->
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
        
        <!-- 记住密码 与 辅助链接 -->
        <view class="login-row">
          <view class="remember" @click="toggleRemember">
            <view class="checkbox" :class="{ checked: rememberMe }">
              <text class="checkbox-inner" v-if="rememberMe">✓</text>
            </view>
            <text>记住我</text>
          </view>
          <text @click="switchMode('forgot')" class="text-blue forgot">忘记密码?</text>
        </view>

        <!-- 登录按钮 -->
        <button class="btn-primary" @click="handleLogin">登录</button>

        <!-- 注册链接 -->
        <view class="register-link" v-if="register">
          <text class="text-grey1">还没有账号？</text>
          <text @click="switchMode('register')" class="text-blue link">立即注册</text>
        </view>

        <!-- 协议提示 -->
        <view class="agreement-row">
          <text class="text-grey1">登录即代表同意</text>
          <text @click="handleUserAgrement" class="text-blue link">《用户协议》</text>
          <text class="text-grey1">与</text>
          <text @click="handlePrivacy" class="text-blue link">《隐私协议》</text>
        </view>
      </view>

      <!-- 注册表单 -->
      <view v-show="formMode === 'register'" class="form-container">
        <text class="login-title">创建账号</text>
        <text class="login-sub">加入起初云企业管理系统</text>

        <!-- 用户名输入 -->
        <view class="field">
          <text class="field-label">用户名</text>
          <input
            v-model="registerForm.username"
            class="field-input"
            type="text"
            placeholder="请输入用户名"
            maxlength="20"
          />
        </view>

        <!-- 密码输入 -->
        <view class="field">
          <text class="field-label">密码</text>
          <input
            v-model="registerForm.password"
            type="password"
            class="field-input"
            placeholder="请输入密码"
            maxlength="20"
          />
        </view>

        <!-- 确认密码 -->
        <view class="field">
          <text class="field-label">确认密码</text>
          <input
            v-model="registerForm.confirmPassword"
            type="password"
            class="field-input"
            placeholder="请再次输入密码"
            maxlength="20"
          />
        </view>

        <!-- 验证码 -->
        <view class="field" v-if="captchaEnabled">
          <text class="field-label">验证码</text>
          <view class="captcha-row">
            <input
              v-model="registerForm.code"
              type="number"
              class="field-input captcha-input"
              placeholder="请输入验证码"
              maxlength="4"
            />
            <image :src="codeUrl" @click="getCode" class="captcha-img" mode="aspectFit"></image>
          </view>
        </view>

        <!-- 注册按钮 -->
        <button class="btn-primary" @click="handleRegister">立即注册</button>

        <!-- 返回登录 -->
        <view class="register-link">
          <text class="text-grey1">已有账号？</text>
          <text @click="switchMode('login')" class="text-blue link">返回登录</text>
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
    
  </view>
</template>

<script setup>
import { ref, getCurrentInstance, onMounted } from "vue"
import { onLoad } from "@dcloudio/uni-app"
import { getRememberMe, getRememberedUsername, getRefreshToken, getToken } from '@/utils/auth'
import { getCodeImg, register as registerApi } from '@/api/login'
import { useConfigStore, useUserStore } from '@/store'
import { refreshAccessTokenIfNeeded } from '@/utils/request'

const { proxy } = getCurrentInstance()
const globalConfig = useConfigStore().config
const userStore = useUserStore()

// --- UI 状态 ---
// 全局标记：APP 生命周期内只显示一次启动页（冷启动时）
// 退出登录回到此页时不再显示
const showSplash = ref(!getApp().globalData?._splashShown)
const statusBarHeight = ref(20)

// 页面模式状态
const formMode = ref('login') // 'login' | 'register' | 'forgot'
const isAnimating = ref(false)

// 获取状态栏高度
try {
  const sysInfo = uni.getSystemInfoSync()
  statusBarHeight.value = sysInfo.statusBarHeight || 20
} catch (e) {
  console.warn('读取状态栏高度失败', e)
}

// --- 原有登录业务逻辑变量 ---
const codeUrl = ref("")
const captchaEnabled = ref(true)
const register = ref(false) // 是否开启注册
const rememberMe = ref(false)

const loginForm = ref({
  username: "admin",
  password: "admin123",
  code: "",
  uuid: ""
})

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

// 切换记住我
function toggleRemember() {
  rememberMe.value = !rememberMe.value
}

// 模式切换函数
function switchMode(target) {
  if (isAnimating.value) return
  isAnimating.value = true
  formMode.value = target
  setTimeout(() => isAnimating.value = false, 400)

  // 切换模式时刷新验证码
  if (captchaEnabled.value) {
    getCode()
  }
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
  proxy.$tab.redirectTo(`/pages/register`)
}

// 隐私协议
function handlePrivacy() {
  let site = globalConfig?.appInfo?.agreements?.[0]
  if(site) {
    proxy.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
  }
}

// 用户协议
function handleUserAgrement() {
  let site = globalConfig?.appInfo?.agreements?.[1]
  if(site) {
    proxy.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
  }
}

// 获取图形验证码
function getCode() {
  console.log('=== 开始获取验证码 ===')
  getCodeImg().then(res => {
    console.log('验证码接口返回:', res)
    console.log('captchaEnabled:', res.captchaEnabled)
    console.log('uuid:', res.uuid)
    console.log('img前10个字符:', res.img ? res.img.substring(0, 10) : 'null')

    // 若依的验证码开关
    captchaEnabled.value = res.captchaEnabled === undefined ? true : res.captchaEnabled
    if (captchaEnabled.value) {
      codeUrl.value = 'data:image/gif;base64,' + res.img
      console.log('codeUrl已设置，长度:', codeUrl.value.length)
      console.log('codeUrl前50个字符:', codeUrl.value.substring(0, 50))
      loginForm.value.uuid = res.uuid
    } else {
      console.log('验证码已禁用')
    }
  }).catch(e => {
     // fallback if backend error
     console.error('获取验证码失败:', e);
     console.error('错误详情:', JSON.stringify(e))
  }).finally(() => {
    console.log('=== 验证码获取流程结束 ===')
    // 确保无论验证码获取成功还是失败，都能关闭splash，避免死锁
    setTimeout(() => {
       showSplash.value = false
       // 标记全局已展示过启动页，后续退出登录不再显示
       try { getApp().globalData._splashShown = true } catch(e) { console.warn('设置 splash 标记失败', e) }
    }, 1500)
  })
}

// 登录校验拦截
async function handleLogin() {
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
  }).then(() => {
    proxy.$modal.closeLoading()
    loginSuccess()
  }).catch(() => {
    proxy.$modal.closeLoading()
    if (captchaEnabled.value) {
      getCode() // 失败刷新验证码
    }
  })
}

// 登录成功后，获取信息并跳转
function loginSuccess() {
  userStore.getInfo().then(res => {
    if (userStore.profileComplete) {
      proxy.$tab.reLaunch('/pages/index')
    } else {
      proxy.$tab.reLaunch('/pages/profile/complete')
    }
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
    refreshAccessTokenIfNeeded().then(() => {
      showSplash.value = false
      try { getApp().globalData._splashShown = true } catch (e) { console.warn('设置 splash 标记失败', e) }
      loginSuccess()
    }).catch(() => {
      getCode()
    })
    return
  }

  getCode()
})

onMounted(() => {
  // 兜底：如果网络请求由于某种原因没有触发 finally，2.5秒后强制关闭Splash
  setTimeout(() => {
    if (showSplash.value) {
      showSplash.value = false
      try { getApp().globalData._splashShown = true } catch(e) { console.warn('设置 splash 标记失败', e) }
    }
  }, 2500)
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

/* ================== Splash Screen ================== */
.splash-screen {
  position: absolute;
  inset: 0;
  background: rgba(252, 250, 251, 0.4); /* 半透明暖白底 */
  backdrop-filter: blur(40px);
  -webkit-backdrop-filter: blur(40px);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  z-index: 999;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.8s cubic-bezier(0.34, 1.56, 0.64, 1), transform 0.8s cubic-bezier(0.34, 1.56, 0.64, 1);
  transform: scale(1.04);
  
  &.active {
    opacity: 1;
    transform: scale(1);
    pointer-events: auto;
  }
  
  .splash-logo-wrap {
    width: 96px; height: 96px;
    background: linear-gradient(135deg, rgba(255,255,255,0.8), rgba(255,255,255,0.3));
    border-radius: 28px;
    display: flex; justify-content: center; align-items: center;
    box-shadow: 0 16px 40px rgba(191,162,219,0.3), inset 0 2px 4px rgba(255,255,255,1);
    border: 1px solid rgba(255,255,255,0.8);
    backdrop-filter: blur(20px);
    animation: float 4s cubic-bezier(0.4, 0, 0.2, 1) infinite;
  }

  .splash-logo {
    width: 64px;
    height: 64px;
    display: flex;
    justify-content: center;
    align-items: center;
    
    svg {
      width: 36px;
      height: 36px;
      stroke: var(--brand);
      fill: none;
      stroke-width: 2.5;
      stroke-linecap: round;
      stroke-linejoin: round;
    }
  }
  
  .splash-brand {
    margin-top: 36px;
    font-size: 34px;
    font-weight: 800;
    color: var(--text-title);
    letter-spacing: -0.02em;
    text-shadow: 0 4px 12px rgba(191,162,219,0.3);
  }
  
  .splash-sub {
    margin-top: 12px;
    font-size: 11px;
    color: var(--text-muted);
    letter-spacing: 0.25em;
    text-transform: uppercase;
    font-weight: 700;
  }
  
  .splash-loader {
    margin-top: 60px;
    width: 100px;
    height: 4px;
    background: rgba(191,162,219,0.2);
    border-radius: 2px;
    overflow: hidden;
    position: relative;
    box-shadow: inset 0 1px 2px rgba(0,0,0,0.05);
    
    .splash-loader-bar {
      height: 100%;
      width: 0%;
      background: linear-gradient(90deg, var(--brand), var(--brand-light));
      border-radius: 2px;
      animation: splashLoad 2s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
      box-shadow: 0 2px 8px rgba(191,162,219,0.6);
    }
  }
}

/* 粒子背景动画 */
.particles {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  
  .particle {
    position: absolute;
    width: 4px;
    height: 4px;
    background: rgba(191, 162, 219, 0.6);
    border-radius: 50%;
    animation: breathe 3s ease-in-out infinite;
    box-shadow: 0 0 8px rgba(191,162,219,0.8);
  }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-12px); box-shadow: 0 24px 48px rgba(191,162,219,0.4), inset 0 2px 4px rgba(255,255,255,1); }
}
@keyframes splashLoad {
  0% { width: 0%; }
  50% { width: 60%; }
  100% { width: 100%; }
}
@keyframes breathe {
  0%, 100% { opacity: 0.3; transform: scale(1); }
  50% { opacity: 0.9; transform: scale(1.6); }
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
  
  .agreement-row {
    text-align: center;
    font-size: 11px;
    color: var(--text-muted);

    .link {
      color: var(--brand);
      font-weight: 600;
    }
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
