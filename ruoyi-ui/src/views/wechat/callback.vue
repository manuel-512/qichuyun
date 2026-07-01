<template>
  <div class="wechat-callback-page">
    <div class="wechat-panel">
      <div class="wechat-mark">
        <svg viewBox="0 0 24 24" width="34" height="34" fill="currentColor" aria-hidden="true">
          <path d="M8.7 10.5a1.2 1.2 0 1 1 0-2.4 1.2 1.2 0 0 1 0 2.4Zm5.6 0a1.2 1.2 0 1 1 0-2.4 1.2 1.2 0 0 1 0 2.4ZM12 4C7.6 4 4 7.1 4 11c0 2.1 1.1 4.1 2.9 5.4L6 18.5l2.4-1.2c1.1.4 2.3.6 3.6.6 4.4 0 8-3.1 8-7S16.4 4 12 4Z" />
        </svg>
      </div>

      <template v-if="state === 'loading'">
        <h2>正在完成微信登录</h2>
        <p>请稍候，正在校验授权结果。</p>
      </template>

      <template v-else-if="state === 'bind'">
        <h2>绑定系统账号</h2>
        <p>首次使用微信登录，请选择一种方式验证已有系统账号并完成绑定。</p>

        <el-tabs v-model="bindMode" class="bind-tabs" stretch>
          <el-tab-pane label="账号密码" name="password" />
          <el-tab-pane label="短信验证码" name="sms" />
        </el-tabs>

        <el-form v-if="bindMode === 'password'" class="bind-form" :model="bindForm" @submit.prevent>
          <el-input v-model="bindForm.username" size="large" placeholder="用户名 / 手机号 / 真实姓名" />
          <el-input v-model="bindForm.password" size="large" type="password" show-password placeholder="密码" @keyup.enter="handleBind" />
          <el-button type="primary" size="large" :loading="binding" @click="handleBind">绑定并登录</el-button>
        </el-form>

        <el-form v-else class="bind-form" :model="smsBindForm" @submit.prevent>
          <el-input v-model="smsBindForm.phonenumber" size="large" maxlength="11" placeholder="请输入手机号" />
          <el-input v-model="smsBindForm.smsCode" size="large" maxlength="6" placeholder="请输入短信验证码" @keyup.enter="handleSmsBind">
            <template #append>
              <el-button :disabled="smsCountdown > 0 || sendingSms" :loading="sendingSms" @click="handleSendSms">
                {{ smsCountdown > 0 ? smsCountdown + 's' : '获取验证码' }}
              </el-button>
            </template>
          </el-input>
          <el-button type="primary" size="large" :loading="binding" @click="handleSmsBind">绑定并登录</el-button>
        </el-form>
      </template>

      <template v-else>
        <h2>微信登录未完成</h2>
        <p>{{ errorText }}</p>
        <el-button type="primary" @click="backToLogin">返回登录</el-button>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import useUserStore from '@/store/modules/user'
import { getToken } from '@/utils/auth'
import { sendSmsLoginCode } from '@/api/login'
import { bindWechatBySmsTicket, bindWechatByTicket, bindWechatCurrent, consumeWechatLoginTicket } from '@/api/wechat'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const state = ref('loading')
const errorText = ref('')
const binding = ref(false)
const bindMode = ref('password')
const bindTicket = ref('')
const sendingSms = ref(false)
const smsCountdown = ref(0)
let smsTimer = null

const bindForm = reactive({
  username: '',
  password: ''
})

const smsBindForm = reactive({
  phonenumber: '',
  smsCode: ''
})

function targetRedirect() {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && redirect ? redirect : '/'
}

async function finishLogin(res) {
  userStore.setToken(res.token)
  userStore.roles = []
  userStore.permissions = []
  router.replace(targetRedirect())
}

async function handleTicket() {
  const error = route.query.error
  if (error) {
    errorText.value = String(error)
    state.value = 'error'
    return
  }

  const ticket = route.query.ticket
  if (!ticket) {
    errorText.value = '缺少微信登录票据，请重新扫码。'
    state.value = 'error'
    return
  }

  try {
    if (route.query.mode === 'bind' && getToken()) {
      await bindWechatCurrent({ ticket })
      ElMessage.success('微信绑定成功')
      router.replace(targetRedirect())
      return
    }

    const res = await consumeWechatLoginTicket({ ticket })
    if (res.bindRequired) {
      bindTicket.value = res.bindTicket
      state.value = 'bind'
      return
    }
    await finishLogin(res)
  } catch (e) {
    errorText.value = e?.msg || e?.message || '微信登录失败，请重新尝试。'
    state.value = 'error'
  }
}

async function handleBind() {
  if (!bindForm.username || !bindForm.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  binding.value = true
  try {
    const res = await bindWechatByTicket({
      ticket: bindTicket.value,
      username: bindForm.username,
      password: bindForm.password
    })
    ElMessage.success('绑定成功')
    await finishLogin(res)
  } catch (e) {
    ElMessage.error(e?.msg || e?.message || '绑定失败')
  } finally {
    binding.value = false
  }
}

function isValidPhone(phone) {
  return /^1[3-9]\d{9}$/.test(phone)
}

function startSmsCountdown() {
  smsCountdown.value = 60
  if (smsTimer) {
    clearInterval(smsTimer)
  }
  smsTimer = setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      clearInterval(smsTimer)
      smsTimer = null
    }
  }, 1000)
}

async function handleSendSms() {
  if (!isValidPhone(smsBindForm.phonenumber)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  sendingSms.value = true
  try {
    await sendSmsLoginCode(smsBindForm.phonenumber)
    ElMessage.success('短信验证码已发送')
    startSmsCountdown()
  } catch (e) {
    ElMessage.error(e?.msg || e?.message || '短信验证码发送失败')
  } finally {
    sendingSms.value = false
  }
}

async function handleSmsBind() {
  if (!isValidPhone(smsBindForm.phonenumber)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  if (!smsBindForm.smsCode) {
    ElMessage.warning('请输入短信验证码')
    return
  }
  binding.value = true
  try {
    const res = await bindWechatBySmsTicket({
      ticket: bindTicket.value,
      phonenumber: smsBindForm.phonenumber,
      smsCode: smsBindForm.smsCode
    })
    ElMessage.success('绑定成功')
    await finishLogin(res)
  } catch (e) {
    ElMessage.error(e?.msg || e?.message || '绑定失败')
  } finally {
    binding.value = false
  }
}

function backToLogin() {
  router.replace('/login')
}

onMounted(handleTicket)

onBeforeUnmount(() => {
  if (smsTimer) {
    clearInterval(smsTimer)
  }
})
</script>

<style lang="scss" scoped>
.wechat-callback-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: #f6f8fb;
}

.wechat-panel {
  width: min(520px, 100%);
  padding: 32px 40px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 18px 45px rgba(15, 23, 42, 0.08);
  text-align: center;

  h2 {
    margin: 18px 0 8px;
    font-size: 22px;
    color: #111827;
  }

  p {
    margin: 0;
    color: #64748b;
    line-height: 1.7;
  }
}

.wechat-mark {
  width: 64px;
  height: 64px;
  margin: 0 auto;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #19be6b;
  background: #e9f8f0;
}

.bind-tabs {
  margin-top: 18px;
}

.bind-form {
  display: grid;
  gap: 14px;
  margin-top: 18px;
  text-align: left;
}
</style>
