<template>
  <div class="register">
    <div class="register-bg">
      <div class="bg-gradient"></div>
      <div class="bg-grid"></div>
      <div class="bg-orb bg-orb-1"></div>
      <div class="bg-orb bg-orb-2"></div>
    </div>
    <div class="register-card">
      <el-form ref="registerRef" :model="registerForm" :rules="registerRules" class="register-form">
        <div class="form-header">
          <h3 class="form-title">创建账号</h3>
          <p class="form-desc">注册一个新的 {{ title }} 账号</p>
        </div>
      <el-form-item prop="username">
        <el-input 
          v-model="registerForm.username" 
          type="text" 
          size="large" 
          auto-complete="off" 
          placeholder="账号"
        >
          <template #prefix><svg-icon icon-class="user" class="el-input__icon input-icon" /></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="registerForm.password"
          type="password"
          size="large" 
          auto-complete="off"
          placeholder="密码"
          @keyup.enter="handleRegister"
        >
          <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="confirmPassword">
        <el-input
          v-model="registerForm.confirmPassword"
          type="password"
          size="large" 
          auto-complete="off"
          placeholder="确认密码"
          @keyup.enter="handleRegister"
        >
          <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
        </el-input>
      </el-form-item>
      <el-form-item prop="realName">
        <el-input v-model="registerForm.realName" size="large" auto-complete="off" placeholder="真实姓名" maxlength="30" />
      </el-form-item>
      <el-form-item prop="idCard">
        <el-input
          v-model="registerForm.idCard"
          size="large"
          auto-complete="off"
          placeholder="18位身份证号"
          maxlength="18"
          @blur="handleIdCardBlur"
        />
        <div v-if="idCardInfo" class="id-card-hint">
          <span>{{ idCardInfo.province }}</span>
          <span>{{ idCardInfo.birthday }}</span>
          <span>{{ idCardInfo.gender }}</span>
          <span>{{ idCardInfo.age }}岁</span>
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
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item prop="roleId">
        <el-select v-model="registerForm.roleId" placeholder="请选择角色" style="width: 100%">
          <el-option v-for="role in roleOptions" :key="role.roleId" :label="role.roleName" :value="role.roleId" />
        </el-select>
      </el-form-item>
      <el-form-item prop="phonenumber">
        <el-input v-model="registerForm.phonenumber" size="large" auto-complete="off" placeholder="手机号码" maxlength="11" />
      </el-form-item>
      <el-form-item prop="email">
        <el-input v-model="registerForm.email" size="large" auto-complete="off" placeholder="邮箱（可选）" maxlength="50" />
      </el-form-item>
      <el-form-item prop="code" v-if="captchaEnabled">
        <el-input
          size="large" 
          v-model="registerForm.code"
          auto-complete="off"
          placeholder="验证码"
          style="width: 63%"
          @keyup.enter="handleRegister"
        >
          <template #prefix><svg-icon icon-class="validCode" class="el-input__icon input-icon" /></template>
        </el-input>
        <div class="register-code">
          <img :src="codeUrl" @click="getCode" class="register-code-img" width="117" height="44" decoding="async" />
        </div>
      </el-form-item>
      <el-form-item style="width:100%;">
        <el-button
          :loading="loading"
          size="large"
          type="primary"
          class="register-btn"
          @click.prevent="handleRegister"
        >
          <span v-if="!loading">注 册</span>
          <span v-else>注 册 中...</span>
        </el-button>
        <div style="float: right;">
          <router-link class="link-type" :to="'/login'">使用已有账户登录</router-link>
        </div>
      </el-form-item>
    </el-form>
    </div>
    <div class="el-register-footer">
      <span>{{ footerContent }}</span>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { ElMessageBox } from "element-plus"
import { getCodeImg, register, registerDeptTree, registerRoleList } from "@/api/login"
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import defaultSettings from '@/settings'

const title = import.meta.env.VITE_APP_TITLE
const footerContent = defaultSettings.footerContent
const router = useRouter()
const { proxy } = getCurrentInstance()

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
const idCardInfo = ref(null)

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
    { pattern: /^[^<>"'|\\]+$/, message: "不能包含非法字符：< > \" ' \\\ |", trigger: "blur" }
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

const codeUrl = ref("")
const loading = ref(false)
const captchaEnabled = ref(true)

function handleIdCardBlur() {
  const result = validateIdCard(registerForm.value.idCard)
  if (result.valid) {
    idCardInfo.value = parseIdCard(registerForm.value.idCard)
  } else {
    idCardInfo.value = null
  }
}

function handleRegister() {
  proxy.$refs.registerRef.validate(valid => {
    if (valid) {
      loading.value = true
      const { confirmPassword, ...payload } = registerForm.value
      register(payload).then(res => {
        loading.value = false
        const username = registerForm.value.username
        ElMessageBox.alert("<font color='red'>恭喜你，您的账号 " + username + " 注册成功！</font>", "系统提示", {
          dangerouslyUseHTMLString: true,
          type: "success",
        }).then(() => {
          router.push("/login")
        }).catch(() => {})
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
      registerForm.value.uuid = res.uuid
    }
  })
}

async function loadRegisterMeta() {
  try {
    const [deptRes, roleRes] = await Promise.all([registerDeptTree(), registerRoleList()])
    deptTreeData.value = deptRes.data || []
    roleOptions.value = roleRes.data || []
  } catch (e) {
    proxy.$modal.msgError('加载部门或角色失败，请刷新页面重试')
  }
}

onMounted(() => {
  getCode()
  loadRegisterMeta()
})
</script>

<style lang='scss' scoped>
.register {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  position: relative;
  overflow: hidden;
  background: #0F172A;
}

// 动态背景
.register-bg {
  position: absolute;
  inset: 0;
  z-index: 0;

  .bg-gradient {
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, #0F172A 0%, #1E293B 50%, #0F172A 100%);
  }

  .bg-grid {
    position: absolute;
    inset: 0;
    background-image:
      linear-gradient(rgba(37, 99, 235, 0.03) 1px, transparent 1px),
      linear-gradient(90deg, rgba(37, 99, 235, 0.03) 1px, transparent 1px);
    background-size: 60px 60px;
  }

  .bg-orb {
    position: absolute;
    border-radius: 50%;
    filter: blur(80px);
    opacity: 0.4;
    animation: float 20s ease-in-out infinite;
  }

  .bg-orb-1 {
    width: 400px;
    height: 400px;
    background: radial-gradient(circle, #2563EB, transparent 70%);
    top: -10%;
    right: -5%;
  }

  .bg-orb-2 {
    width: 300px;
    height: 300px;
    background: radial-gradient(circle, #06B6D4, transparent 70%);
    bottom: -10%;
    left: -5%;
    animation-delay: -7s;
  }
}

@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(30px, -20px) scale(1.05); }
  66% { transform: translate(-20px, 20px) scale(0.95); }
}

.register-card {
  width: 420px;
  max-width: 90vw;
  max-height: 92vh;
  overflow-y: auto;
  background: #ffffff;
  border-radius: 20px;
  padding: 48px 40px;
  position: relative;
  z-index: 1;
  box-shadow: 0 25px 60px rgba(0, 0, 0, 0.3);
}

.id-card-hint {
  margin-top: 6px;
  font-size: 12px;
  color: #10b981;
  span {
    margin-right: 8px;
  }
}

.register-form {
  width: 100%;

  .form-header {
    margin-bottom: 28px;
  }

  .form-title {
    font-family: 'Poppins', 'PingFang SC', sans-serif;
    font-size: 24px;
    font-weight: 700;
    color: #0F172A;
    margin: 0 0 6px 0;
  }

  .form-desc {
    font-size: 14px;
    color: #64748B;
    margin: 0;
  }

  .el-input {
    height: 44px;
    input {
      height: 44px;
    }
  }

  .input-icon {
    height: 39px;
    width: 14px;
    margin-left: 0px;
  }
}

.register-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  border: none;
  letter-spacing: 0.05em;
  transition: all 0.3s ease;

  &:hover {
    background: linear-gradient(135deg, #1D4ED8, #2563EB);
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(37, 99, 235, 0.4);
  }
}

.register-code {
  width: 33%;
  height: 44px;
  float: right;
  img {
    cursor: pointer;
    vertical-align: middle;
    border-radius: 8px;
  }
}

.el-register-footer {
  height: 40px;
  line-height: 40px;
  position: fixed;
  bottom: 0;
  width: 100%;
  text-align: center;
  color: rgba(255, 255, 255, 0.4);
  font-family: 'Open Sans', Arial, sans-serif;
  font-size: 12px;
  letter-spacing: 1px;
  z-index: 1;
}

.register-code-img {
  height: 44px;
  padding-left: 12px;
}

@media (max-width: 768px) {
  .register-card {
    padding: 32px 20px;
    border-radius: 16px;
    max-width: 95vw;
  }

  .register-form {
    .form-header { margin-bottom: 20px; }
    .form-title { font-size: 20px; }
    .form-desc { font-size: 13px; }

    .el-input { height: 42px; input { height: 42px; } }
  }

  .register-btn { height: 42px; font-size: 15px; }
  .register-code-img { height: 42px; }

  .bg-orb-1 { width: 250px; height: 250px; }
  .bg-orb-2 { width: 200px; height: 200px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .register-card {
    padding: 40px 36px;
    width: 400px;
  }
}
</style>
