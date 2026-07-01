<template>
  <div class="profile-complete">
    <!-- 蜂巢背景 -->
    <div class="bg-pattern"></div>

    <div class="complete-container">
      <div class="complete-header">
        <h2>完善个人信息</h2>
        <p>请完善以下信息后继续使用系统</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="complete-form">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="请输入真实姓名" maxlength="30" />
        </el-form-item>

        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="请输入18位身份证号" maxlength="18" @blur="handleIdCardBlur" />
          <div v-if="idCardInfo" class="id-info">
            <span>{{ idCardInfo.province }}</span>
            <span>{{ idCardInfo.birthday }}</span>
            <span>{{ idCardInfo.gender }}</span>
            <span>{{ idCardInfo.age }}岁</span>
          </div>
        </el-form-item>

        <el-form-item label="所属角色" prop="roleId">
          <el-select
            v-model="form.roleId"
            placeholder="请选择所属角色"
            style="width: 100%"
          >
            <el-option
              v-for="role in roleOptions"
              :key="role.roleId"
              :label="role.roleName"
              :value="role.roleId"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="手机号码" prop="phonenumber">
          <el-input v-model="form.phonenumber" placeholder="请输入手机号码" maxlength="11" />
        </el-form-item>

        <el-form-item label="邮箱地址" prop="email">
          <el-input v-model="form.email" placeholder="请输入邮箱地址（可选）" maxlength="50" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" :loading="loading" @click="handleSubmit" class="submit-btn">
            提交信息
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, getCurrentInstance, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { updateUserProfile, roleListSelect } from '@/api/system/user'
import { validateIdCard, parseIdCard } from '@/utils/idcard'
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const router = useRouter()
const userStore = useUserStore()

const form = ref({
  realName: '',
  idCard: '',
  roleId: null,
  phonenumber: '',
  email: ''
})

const roleOptions = ref([])
const idCardInfo = ref(null)
const loading = ref(false)

// 验证身份证号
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

const rules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 30, message: '姓名长度为2-30个字符', trigger: 'blur' }
  ],
  idCard: [
    { required: true, validator: validateIdCardRule, trigger: 'blur' }
  ],
  roleId: [
    { required: true, message: '请选择所属角色', trigger: 'change' }
  ],
  phonenumber: [
    { required: true, message: '请输入手机号码', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

// 身份证号失焦时解析信息
function handleIdCardBlur() {
  const result = validateIdCard(form.value.idCard)
  if (result.valid) {
    idCardInfo.value = parseIdCard(form.value.idCard)
  } else {
    idCardInfo.value = null
  }
}

// 获取角色列表
function getRoleList() {
  return roleListSelect().then(res => {
    console.log('=== 角色API返回 ===')
    console.log('res:', res)
    console.log('res.data:', res.data)
    roleOptions.value = res.data
    console.log('roleOptions.value:', roleOptions.value)
  }).catch(err => {
    console.error('=== 角色API错误 ===', err)
  })
}

// 提交表单
function handleSubmit() {
  proxy.$refs.formRef.validate(valid => {
    if (valid) {
      loading.value = true
      updateUserProfile(form.value).then(() => {
        proxy.$modal.msgSuccess('信息完善成功')
        // 刷新页面以重新加载路由和权限
        setTimeout(() => {
          window.location.href = '/'
        }, 1000)
      }).catch(() => {
        loading.value = false
      })
    }
  })
}

onMounted(async () => {
  await getRoleList()

  // 自动填充用户已有信息
  form.value.realName = userStore.realName
  form.value.idCard = userStore.idCard
  form.value.roleId = userStore.roleId
  form.value.phonenumber = userStore.phonenumber
  form.value.email = userStore.email
})
</script>

<style lang="scss" scoped>
.profile-complete {
  min-height: 100vh;
  background: #F8F5FF;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  font-family: 'Inter', 'Noto Sans SC', 'PingFang SC', sans-serif;
}

// 蜂巢背景
.bg-pattern {
  position: absolute;
  inset: -10%;
  width: 120%;
  height: 120%;
  opacity: 0.15;
  pointer-events: none;
  background-image: url("data:image/svg+xml,%3Csvg width='56' height='100' viewBox='0 0 56 100' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M28 66L0 50L0 16L28 0L56 16L56 50L28 66L28 100' fill='none' stroke='%23000000' stroke-width='0.6'/%3E%3Cpath d='M28 0L28 34L0 50L0 84L28 100L56 84L56 50L28 34' fill='none' stroke='%23000000' stroke-width='0.6'/%3E%3C/svg%3E");
  background-size: 56px 100px;
  -webkit-mask-image: radial-gradient(circle at center, black 25%, transparent 85%);
  mask-image: radial-gradient(circle at center, black 25%, transparent 85%);
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  z-index: 0;
}

.bg-pattern::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 70vw;
  height: 70vw;
  background: radial-gradient(circle, rgba(100, 150, 255, 0.06) 0%, transparent 60%);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  pointer-events: none;
  z-index: -1;
  animation: ambient-breathe 8s ease-in-out infinite alternate;
}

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

.complete-container {
  width: 100%;
  max-width: 600px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(40px);
  border-radius: 20px;
  padding: 40px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
  border: 1px solid white;
  position: relative;
  z-index: 1;
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}

.complete-header {
  text-align: center;
  margin-bottom: 32px;

  h2 {
    font-size: 28px;
    font-weight: 700;
    color: #1f2937;
    margin: 0 0 8px 0;
  }

  p {
    font-size: 14px;
    color: #6b7280;
    margin: 0;
  }
}

.complete-form {
  .submit-btn {
    width: 100%;
    height: 44px;
    font-size: 16px;
    font-weight: 600;
  }
}

.id-info {
  margin-top: 8px;
  font-size: 13px;
  color: #10b981;

  span {
    margin-right: 12px;
  }
}
</style>
