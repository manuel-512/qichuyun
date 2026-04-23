<template>
  <div class="wechat-login-container">
    <div class="wechat-login-modal" v-if="visible">
      <div class="modal-overlay" @click="closeModal"></div>
      <div class="modal-content">
        <div class="modal-header">
          <h3>微信扫码登录</h3>
          <button class="close-btn" @click="closeModal">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18"></line>
              <line x1="6" y1="6" x2="18" y2="18"></line>
            </svg>
          </button>
        </div>
        
        <div class="modal-body">
          <!-- 二维码区域 -->
          <div class="qrcode-area" v-if="!loading && !error && !needBind">
            <div class="qrcode-box">
              <div v-if="qrCodeUrl" class="qrcode-image">
                <img :src="qrCodeUrl" alt="微信登录二维码" />
              </div>
              <div v-else class="qrcode-placeholder">
                <div class="qrcode-svg" ref="qrcodeRef"></div>
              </div>
              
              <!-- 扫码成功遮罩 -->
              <div class="scan-success-overlay" v-if="scanStatus === '1'">
                <div class="success-icon">✓</div>
                <p>扫描成功</p>
                <p class="sub-text">请在手机上确认登录</p>
              </div>
              
              <!-- 二维码过期遮罩 -->
              <div class="expired-overlay" v-if="isExpired">
                <div class="expired-icon">✕</div>
                <p>二维码已过期</p>
                <button class="refresh-btn" @click="refreshQrCode">刷新二维码</button>
              </div>
            </div>
            
            <p class="qrcode-tip">
              <span v-if="scanStatus === '0'">请使用微信扫一扫登录</span>
              <span v-else-if="scanStatus === '1'" class="scanning">等待确认...</span>
            </p>
            
            <!-- 倒计时 -->
            <div class="countdown" v-if="countdown > 0 && !isExpired">
              <span>{{ countdown }}秒后过期</span>
            </div>
          </div>
          
          <!-- 加载中 -->
          <div class="loading-area" v-if="loading">
            <div class="spinner"></div>
            <p>正在生成二维码...</p>
          </div>
          
          <!-- 错误提示 -->
          <div class="error-area" v-if="error">
            <div class="error-icon">!</div>
            <p>{{ error }}</p>
            <button class="retry-btn" @click="initWechatLogin">重试</button>
          </div>
          
          <!-- 需要绑定账号提示 -->
          <div class="bind-area" v-if="needBind">
            <div class="bind-icon">
              <svg viewBox="0 0 24 24" width="48" height="48" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z"/>
                <path d="M12 6v6l4 2"/>
              </svg>
            </div>
            <h4>首次微信登录</h4>
            <p>您的微信账号尚未绑定系统账号</p>
            <p class="sub-text">请使用账号密码登录后绑定微信</p>
            <button class="back-btn" @click="backToLogin">返回账号登录</button>
          </div>
        </div>
        
        <!-- 测试按钮（仅开发环境显示） -->
        <div class="test-area" v-if="isDev">
          <el-divider>测试功能</el-divider>
          <div class="test-btns">
            <el-button size="small" @click="simulateScan">模拟扫码</el-button>
            <el-button size="small" type="primary" @click="simulateConfirm" :disabled="scanStatus !== '1'">模拟确认</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onUnmounted, nextTick, watch } from 'vue'
import { generateQrCode, checkScanStatus, mockScan, mockConfirm } from '@/api/wechat'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'loginSuccess', 'needBind'])

// 开发环境判断
const isDev = computed(() => import.meta.env.DEV)

// 状态
const loading = ref(false)
const error = ref('')
const qrCodeUrl = ref('')
const sceneCode = ref('')
const scanStatus = ref('0') // 0-待扫描 1-已扫描 2-已确认 3-已过期
const needBind = ref(false)
const countdown = ref(300)
const checkTimer = ref(null)
const countdownTimer = ref(null)
const qrcodeRef = ref(null)

// 是否已过期
const isExpired = computed(() => countdown.value <= 0)

// 初始化微信登录
const initWechatLogin = async () => {
  loading.value = true
  error.value = ''
  needBind.value = false
  scanStatus.value = '0'
  countdown.value = 300
  
  try {
    const res = await generateQrCode()
    if (res.code === 200) {
      sceneCode.value = res.data.sceneCode
      countdown.value = parseInt(res.data.expireSeconds) || 300
      
      // 如果有返回二维码URL则使用，否则使用微信JS-SDK生成
      if (res.data.qrCodeUrl) {
        qrCodeUrl.value = res.data.qrCodeUrl
      } else {
        // 使用场景码生成二维码
        generateWechatQrCode(res.data.appid, res.data.sceneCode)
      }
      
      // 开始轮询检查状态
      startCheckStatus()
      // 开始倒计时
      startCountdown()
    } else {
      error.value = res.msg || '生成二维码失败'
    }
  } catch (err) {
    error.value = '网络错误，请重试'
    console.error('生成二维码失败:', err)
  } finally {
    loading.value = false
  }
}

// 生成微信登录二维码（使用微信JS-SDK方式）
const generateWechatQrCode = (appid, sceneCode) => {
  // 这里可以使用 qrcode.js 生成二维码
  // 或者使用微信提供的扫码登录方式
  // 简化起见，生成一个包含微信授权URL的二维码
  const redirectUri = encodeURIComponent(window.location.origin + '/wechat/callback')
  const wechatAuthUrl = `https://open.weixin.qq.com/connect/qrconnect?appid=${appid}&redirect_uri=${redirectUri}&response_type=code&scope=snsapi_login&state=${sceneCode}#wechat_redirect`
  
  // 使用 QRCode.js 生成二维码
  nextTick(() => {
    if (qrcodeRef.value && window.QRCode) {
      new window.QRCode(qrcodeRef.value, {
        text: wechatAuthUrl,
        width: 180,
        height: 180,
        colorDark: '#000000',
        colorLight: '#ffffff',
        correctLevel: window.QRCode.CorrectLevel.H
      })
    }
  })
}

// 开始轮询检查状态
const startCheckStatus = () => {
  clearInterval(checkTimer.value)
  checkTimer.value = setInterval(async () => {
    if (!sceneCode.value || isExpired.value) {
      clearInterval(checkTimer.value)
      return
    }
    
    try {
      const res = await checkScanStatus(sceneCode.value)
      if (res.code === 200) {
        const data = res.data
        scanStatus.value = data.status
        
        if (data.status === '2') {
          // 已确认登录
          clearInterval(checkTimer.value)
          clearInterval(countdownTimer.value)
          if (data.token) {
            emit('loginSuccess', data.token)
            closeModal()
          }
        } else if (data.status === '3') {
          // 已过期
          clearInterval(checkTimer.value)
        } else if (data.needBind) {
          // 需要绑定
          needBind.value = true
          clearInterval(checkTimer.value)
          clearInterval(countdownTimer.value)
          emit('needBind', data.openid)
        }
      }
    } catch (err) {
      console.error('检查状态失败:', err)
    }
  }, 2000) // 每2秒检查一次
}

// 开始倒计时
const startCountdown = () => {
  clearInterval(countdownTimer.value)
  countdownTimer.value = setInterval(() => {
    if (countdown.value > 0) {
      countdown.value--
    } else {
      clearInterval(countdownTimer.value)
      clearInterval(checkTimer.value)
    }
  }, 1000)
}

// 刷新二维码
const refreshQrCode = () => {
  initWechatLogin()
}

// 关闭弹窗
const closeModal = () => {
  emit('update:visible', false)
  clearInterval(checkTimer.value)
  clearInterval(countdownTimer.value)
}

// 返回账号登录
const backToLogin = () => {
  needBind.value = false
  closeModal()
}

// 模拟扫码（测试用）
const simulateScan = async () => {
  if (!sceneCode.value) return
  try {
    await mockScan(sceneCode.value)
    scanStatus.value = '1'
  } catch (err) {
    console.error('模拟扫码失败:', err)
  }
}

// 模拟确认（测试用）
const simulateConfirm = async () => {
  if (!sceneCode.value) return
  try {
    const res = await mockConfirm(sceneCode.value, 1) // 使用用户ID 1 测试
    if (res.code === 200 && res.data.token) {
      emit('loginSuccess', res.data.token)
      closeModal()
    }
  } catch (err) {
    console.error('模拟确认失败:', err)
  }
}

// 监听弹窗显示
watch(() => props.visible, (newVal) => {
  if (newVal) {
    initWechatLogin()
  } else {
    clearInterval(checkTimer.value)
    clearInterval(countdownTimer.value)
  }
})

onUnmounted(() => {
  clearInterval(checkTimer.value)
  clearInterval(countdownTimer.value)
})
</script>

<style lang="scss" scoped>
.wechat-login-container {
  .wechat-login-modal {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 9999;
    display: flex;
    align-items: center;
    justify-content: center;
    
    .modal-overlay {
      position: absolute;
      inset: 0;
      background: rgba(0, 0, 0, 0.5);
      backdrop-filter: blur(4px);
    }
    
    .modal-content {
      position: relative;
      background: white;
      border-radius: 20px;
      width: 90%;
      max-width: 400px;
      box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
      overflow: hidden;
    }
    
    .modal-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 20px 24px;
      border-bottom: 1px solid #f0f0f0;
      
      h3 {
        margin: 0;
        font-size: 18px;
        font-weight: 600;
        color: #1a1a1a;
      }
      
      .close-btn {
        background: none;
        border: none;
        cursor: pointer;
        color: #999;
        padding: 4px;
        border-radius: 8px;
        transition: all 0.2s;
        
        &:hover {
          background: #f5f5f5;
          color: #333;
        }
      }
    }
    
    .modal-body {
      padding: 32px 24px;
      text-align: center;
    }
  }
  
  .qrcode-area {
    .qrcode-box {
      position: relative;
      width: 180px;
      height: 180px;
      margin: 0 auto 20px;
      border-radius: 12px;
      overflow: hidden;
      border: 1px solid #e8e8e8;
      
      .qrcode-image,
      .qrcode-placeholder {
        width: 100%;
        height: 100%;
        display: flex;
        align-items: center;
        justify-content: center;
        background: #fafafa;
      }
      
      .qrcode-image img {
        width: 100%;
        height: 100%;
        object-fit: contain;
      }
      
      .scan-success-overlay,
      .expired-overlay {
        position: absolute;
        inset: 0;
        background: rgba(255, 255, 255, 0.95);
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        
        .success-icon,
        .expired-icon {
          width: 48px;
          height: 48px;
          border-radius: 50%;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 24px;
          margin-bottom: 12px;
        }
        
        .success-icon {
          background: #52c41a;
          color: white;
        }
        
        .expired-icon {
          background: #ff4d4f;
          color: white;
        }
        
        p {
          margin: 0;
          font-size: 14px;
          color: #333;
        }
        
        .sub-text {
          font-size: 12px;
          color: #999;
          margin-top: 4px;
        }
      }
      
      .refresh-btn {
        margin-top: 12px;
        padding: 6px 16px;
        background: #07c160;
        color: white;
        border: none;
        border-radius: 6px;
        font-size: 13px;
        cursor: pointer;
        transition: opacity 0.2s;
        
        &:hover {
          opacity: 0.9;
        }
      }
    }
    
    .qrcode-tip {
      margin: 0 0 12px;
      font-size: 14px;
      color: #666;
      
      .scanning {
        color: #07c160;
        animation: pulse 1.5s infinite;
      }
    }
    
    .countdown {
      font-size: 12px;
      color: #999;
    }
  }
  
  .loading-area,
  .error-area,
  .bind-area {
    padding: 20px 0;
    
    .spinner {
      width: 40px;
      height: 40px;
      border: 3px solid #f3f3f3;
      border-top: 3px solid #07c160;
      border-radius: 50%;
      animation: spin 1s linear infinite;
      margin: 0 auto 16px;
    }
    
    .error-icon,
    .bind-icon {
      width: 56px;
      height: 56px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      margin: 0 auto 16px;
      color: #ff4d4f;
    }
    
    .error-icon {
      background: #fff1f0;
      font-size: 28px;
      font-weight: bold;
    }
    
    .bind-icon {
      background: #e6f7ff;
      color: #1890ff;
    }
    
    h4 {
      margin: 0 0 8px;
      font-size: 16px;
      color: #333;
    }
    
    p {
      margin: 0 0 4px;
      font-size: 14px;
      color: #666;
    }
    
    .sub-text {
      font-size: 13px;
      color: #999;
    }
    
    .retry-btn,
    .back-btn {
      margin-top: 20px;
      padding: 10px 24px;
      background: #07c160;
      color: white;
      border: none;
      border-radius: 8px;
      font-size: 14px;
      cursor: pointer;
      transition: opacity 0.2s;
      
      &:hover {
        opacity: 0.9;
      }
    }
    
    .back-btn {
      background: #1890ff;
    }
  }
  
  .test-area {
    padding: 0 24px 20px;
    
    .test-btns {
      display: flex;
      gap: 12px;
      justify-content: center;
    }
  }
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}
</style>
