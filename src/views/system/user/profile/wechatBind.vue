<template>
  <div class="wechat-bind-container">
    <h4 class="section-title">微信绑定</h4>
    
    <!-- 加载中 -->
    <div v-if="loading" class="loading-wrapper">
      <el-skeleton :rows="2" animated />
    </div>
    
    <!-- 已绑定状态 -->
    <div v-else-if="isBound" class="bind-status bound">
      <div class="status-icon success">
        <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/>
          <polyline points="22 4 12 14.01 9 11.01"/>
        </svg>
      </div>
      <div class="status-info">
        <p class="status-text">已绑定微信</p>
        <p class="status-detail" v-if="bindInfo.nickname">
          微信昵称: {{ bindInfo.nickname }}
        </p>
        <p class="status-detail" v-if="bindInfo.bindTime">
          绑定时间: {{ parseTime(bindInfo.bindTime) }}
        </p>
      </div>
      <el-button 
        type="danger" 
        plain 
        class="bind-btn"
        :loading="unbinding"
        @click="handleUnbind"
      >
        解除绑定
      </el-button>
    </div>
    
    <!-- 未绑定状态 -->
    <div v-else class="bind-status unbound">
      <div class="status-icon">
        <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z"/>
          <path d="M12 6v6l4 2"/>
        </svg>
      </div>
      <div class="status-info">
        <p class="status-text">未绑定微信</p>
        <p class="status-detail">绑定微信后可以使用微信扫码快速登录</p>
      </div>
      <el-button 
        type="primary" 
        class="bind-btn"
        :loading="binding"
        @click="handleBind"
      >
        立即绑定
      </el-button>
    </div>
    
    <!-- 微信绑定弹窗 -->
    <el-dialog
      v-model="bindDialogVisible"
      title="微信扫码绑定"
      width="400px"
      :close-on-click-modal="false"
    >
      <div class="bind-dialog-content">
        <div v-if="bindLoading" class="dialog-loading">
          <el-skeleton :rows="3" animated />
        </div>
        <div v-else class="qrcode-wrapper">
          <div class="qrcode-box">
            <div ref="qrcodeRef" class="qrcode"></div>
            <div v-if="scanSuccess" class="scan-overlay">
              <div class="success-mark">✓</div>
              <p>扫描成功</p>
            </div>
          </div>
          <p class="qrcode-tip">请使用微信扫一扫完成绑定</p>
          <p class="qrcode-sub-tip">二维码有效期5分钟</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, getCurrentInstance } from 'vue'
import { getWechatBindStatus, bindWechat, unbindWechat, generateQrCode, checkScanStatus } from '@/api/wechat'
import { parseTime } from '@/utils/ruoyi'

const { proxy } = getCurrentInstance()

// 状态
const loading = ref(false)
const binding = ref(false)
const unbinding = ref(false)
const isBound = ref(false)
const bindInfo = ref({})
const bindDialogVisible = ref(false)
const bindLoading = ref(false)
const scanSuccess = ref(false)
const qrcodeRef = ref(null)
const checkTimer = ref(null)
const sceneCode = ref('')

// 获取绑定状态
const getBindStatus = async () => {
  loading.value = true
  try {
    const res = await getWechatBindStatus()
    if (res.code === 200) {
      isBound.value = res.data.bindStatus === '1'
      bindInfo.value = {
        nickname: res.data.nickname,
        avatar: res.data.avatar,
        bindTime: res.data.bindTime
      }
    }
  } catch (err) {
    console.error('获取绑定状态失败:', err)
  } finally {
    loading.value = false
  }
}

// 打开绑定弹窗
const handleBind = async () => {
  bindDialogVisible.value = true
  bindLoading.value = true
  scanSuccess.value = false
  
  try {
    const res = await generateQrCode()
    if (res.code === 200) {
      sceneCode.value = res.data.sceneCode
      
      // 生成二维码
      nextTick(() => {
        if (qrcodeRef.value && window.QRCode) {
          // 清除旧的二维码
          qrcodeRef.value.innerHTML = ''
          
          // 生成微信授权URL
          const appid = res.data.appid
          const redirectUri = encodeURIComponent(window.location.origin + '/wechat/bind/callback')
          const wechatAuthUrl = `https://open.weixin.qq.com/connect/qrconnect?appid=${appid}&redirect_uri=${redirectUri}&response_type=code&scope=snsapi_login&state=${sceneCode.value}#wechat_redirect`
          
          new window.QRCode(qrcodeRef.value, {
            text: wechatAuthUrl,
            width: 200,
            height: 200,
            colorDark: '#000000',
            colorLight: '#ffffff',
            correctLevel: window.QRCode.CorrectLevel.H
          })
          
          // 开始轮询检查扫码状态
          startCheckBindStatus()
        }
      })
    }
  } catch (err) {
    proxy.$modal.msgError('生成二维码失败')
  } finally {
    bindLoading.value = false
  }
}

// 轮询检查绑定状态
const startCheckBindStatus = () => {
  clearInterval(checkTimer.value)
  let checkCount = 0
  const maxCheckCount = 150 // 5分钟 (每2秒检查一次)
  
  checkTimer.value = setInterval(async () => {
    checkCount++
    if (checkCount > maxCheckCount) {
      clearInterval(checkTimer.value)
      proxy.$modal.msgWarning('二维码已过期，请重新获取')
      bindDialogVisible.value = false
      return
    }
    
    try {
      const res = await checkScanStatus(sceneCode.value)
      if (res.code === 200) {
        const data = res.data
        
        if (data.status === '1') {
          // 已扫描
          scanSuccess.value = true
        } else if (data.status === '2' && data.openid) {
          // 已确认，可以执行绑定
          clearInterval(checkTimer.value)
          bindDialogVisible.value = false
          
          // 执行绑定
          doBind(data.openid, data.unionid, data.nickname, data.avatar)
        }
      }
    } catch (err) {
      console.error('检查状态失败:', err)
    }
  }, 2000)
}

// 执行绑定
const doBind = async (openid, unionid, nickname, avatar) => {
  binding.value = true
  try {
    const res = await bindWechat({
      openid,
      unionid,
      nickname,
      avatar
    })
    
    if (res.code === 200) {
      proxy.$modal.msgSuccess('绑定成功')
      getBindStatus()
    } else {
      proxy.$modal.msgError(res.msg || '绑定失败')
    }
  } catch (err) {
    proxy.$modal.msgError('绑定失败')
  } finally {
    binding.value = false
  }
}

// 解除绑定
const handleUnbind = () => {
  proxy.$modal.confirm('确定要解除微信绑定吗？解除后将无法使用微信扫码登录').then(() => {
    unbinding.value = true
    unbindWechat().then(res => {
      if (res.code === 200) {
        proxy.$modal.msgSuccess('解绑成功')
        getBindStatus()
      } else {
        proxy.$modal.msgError(res.msg || '解绑失败')
      }
    }).catch(() => {
      proxy.$modal.msgError('解绑失败')
    }).finally(() => {
      unbinding.value = false
    })
  }).catch(() => {})
}

onMounted(() => {
  getBindStatus()
})
</script>

<style lang="scss" scoped>
.wechat-bind-container {
  padding: 20px 0;
  
  .section-title {
    margin: 0 0 20px;
    font-size: 16px;
    font-weight: 600;
    color: #1a1a1a;
    padding-bottom: 12px;
    border-bottom: 1px solid #f0f0f0;
  }
  
  .bind-status {
    display: flex;
    align-items: center;
    padding: 20px;
    border-radius: 12px;
    background: #fafafa;
    
    &.bound {
      background: #f6ffed;
      border: 1px solid #b7eb8f;
      
      .status-icon {
        color: #52c41a;
        background: white;
      }
    }
    
    &.unbound {
      background: #f5f5f5;
      border: 1px solid #d9d9d9;
      
      .status-icon {
        color: #999;
        background: white;
      }
    }
    
    .status-icon {
      width: 56px;
      height: 56px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 16px;
      flex-shrink: 0;
    }
    
    .status-info {
      flex: 1;
      
      .status-text {
        margin: 0 0 4px;
        font-size: 16px;
        font-weight: 600;
        color: #1a1a1a;
      }
      
      .status-detail {
        margin: 0;
        font-size: 13px;
        color: #666;
      }
    }
    
    .bind-btn {
      margin-left: 16px;
    }
  }
}

.bind-dialog-content {
  padding: 20px;
  text-align: center;
  
  .qrcode-wrapper {
    .qrcode-box {
      position: relative;
      width: 200px;
      height: 200px;
      margin: 0 auto 20px;
      border-radius: 8px;
      overflow: hidden;
      border: 1px solid #e8e8e8;
      
      .qrcode {
        width: 100%;
        height: 100%;
      }
      
      .scan-overlay {
        position: absolute;
        inset: 0;
        background: rgba(255, 255, 255, 0.95);
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        
        .success-mark {
          width: 48px;
          height: 48px;
          border-radius: 50%;
          background: #52c41a;
          color: white;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 24px;
          margin-bottom: 8px;
        }
        
        p {
          margin: 0;
          font-size: 14px;
          color: #333;
        }
      }
    }
    
    .qrcode-tip {
      margin: 0 0 8px;
      font-size: 14px;
      color: #333;
    }
    
    .qrcode-sub-tip {
      margin: 0;
      font-size: 12px;
      color: #999;
    }
  }
}
</style>
