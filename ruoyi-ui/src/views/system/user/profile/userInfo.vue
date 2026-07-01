<template>
   <div class="user-info-card">
      <el-form ref="userRef" :model="form" :rules="rules" label-position="top" class="profile-form">
         <div class="form-grid">
            <el-form-item label="用户昵称" prop="nickName">
               <el-input v-model="form.nickName" maxlength="30" placeholder="请输入用户昵称" clearable>
                  <template #prefix>
                     <el-icon><User /></el-icon>
                  </template>
               </el-input>
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
               <el-input v-model="form.email" maxlength="50" placeholder="请输入邮箱地址" clearable>
                  <template #prefix>
                     <el-icon><Message /></el-icon>
                  </template>
               </el-input>
            </el-form-item>
         </div>

         <el-form-item label="手机号码" prop="phonenumber" class="phone-item">
            <div class="phone-control">
               <el-input v-model="form.phonenumber" maxlength="11" placeholder="请输入新手机号" clearable>
                  <template #prefix>
                     <el-icon><Iphone /></el-icon>
                  </template>
               </el-input>
               <el-button
                  class="code-button"
                  :disabled="!phoneChanged || smsCountdown > 0"
                  :loading="smsSending"
                  @click="sendCode"
               >
                  {{ smsCountdown > 0 ? `${smsCountdown}s` : '发送验证码' }}
               </el-button>
            </div>
            <p class="field-hint" :class="{ warning: phoneChanged }">
               {{ phoneChanged ? '检测到手机号变更，保存前需要完成短信验证码校验。' : '手机号未变更时无需验证码。' }}
            </p>
         </el-form-item>

         <el-form-item v-if="phoneChanged" label="短信验证码" prop="smsCode">
            <el-input v-model="form.smsCode" maxlength="6" placeholder="请输入6位短信验证码" clearable>
               <template #prefix>
                  <el-icon><Lock /></el-icon>
               </template>
            </el-input>
         </el-form-item>

         <el-form-item label="性别" class="sex-item">
            <el-radio-group v-model="form.sex" class="sex-group">
               <el-radio-button value="0">男</el-radio-button>
               <el-radio-button value="1">女</el-radio-button>
               <el-radio-button value="2">保密</el-radio-button>
            </el-radio-group>
         </el-form-item>

         <div class="form-actions">
            <el-button type="primary" size="large" :loading="saving" @click="submit">
               保存资料
            </el-button>
            <el-button size="large" @click="close">关闭页面</el-button>
         </div>
      </el-form>
   </div>
</template>

<script setup>
import { updateUserProfile, sendProfilePhoneCode } from "@/api/system/user"
import { Iphone, Lock, Message, User } from "@element-plus/icons-vue"

const props = defineProps({
  user: {
    type: Object
  }
})

const emit = defineEmits(["refresh"])
const { proxy } = getCurrentInstance()

const form = ref({})
const originalPhone = ref("")
const saving = ref(false)
const smsSending = ref(false)
const smsCountdown = ref(0)
let smsTimer = null

const phoneChanged = computed(() => {
  return (form.value.phonenumber || "") !== (originalPhone.value || "")
})

const validateSmsCode = (rule, value, callback) => {
  if (!phoneChanged.value) {
    callback()
    return
  }
  if (!value) {
    callback(new Error("请输入短信验证码"))
    return
  }
  if (!/^\d{6}$/.test(value)) {
    callback(new Error("请输入6位短信验证码"))
    return
  }
  callback()
}

const rules = ref({
  nickName: [{ required: true, message: "用户昵称不能为空", trigger: "blur" }],
  email: [{ required: true, message: "邮箱地址不能为空", trigger: "blur" }, { type: "email", message: "请输入正确的邮箱地址", trigger: ["blur", "change"] }],
  phonenumber: [{ required: true, message: "手机号码不能为空", trigger: "blur" }, { pattern: /^1[3-9]\d{9}$/, message: "请输入正确的手机号码", trigger: "blur" }],
  smsCode: [{ validator: validateSmsCode, trigger: "blur" }]
})

function startCountdown() {
  smsCountdown.value = 60
  window.clearInterval(smsTimer)
  smsTimer = window.setInterval(() => {
    smsCountdown.value -= 1
    if (smsCountdown.value <= 0) {
      window.clearInterval(smsTimer)
      smsTimer = null
    }
  }, 1000)
}

function sendCode() {
  proxy.$refs.userRef.validateField("phonenumber", valid => {
    if (!valid || !phoneChanged.value) {
      return
    }
    smsSending.value = true
    sendProfilePhoneCode(form.value.phonenumber).then(() => {
      proxy.$modal.msgSuccess("短信验证码已发送")
      startCountdown()
    }).finally(() => {
      smsSending.value = false
    })
  })
}

/** 提交按钮 */
function submit() {
  proxy.$refs.userRef.validate(valid => {
    if (valid) {
      saving.value = true
      updateUserProfile(form.value).then(() => {
        proxy.$modal.msgSuccess("修改成功")
        props.user.nickName = form.value.nickName
        props.user.phonenumber = form.value.phonenumber
        props.user.email = form.value.email
        props.user.sex = form.value.sex
        originalPhone.value = form.value.phonenumber
        form.value.smsCode = ""
        emit("refresh")
      }).finally(() => {
        saving.value = false
      })
    }
  })
}

/** 关闭按钮 */
function close() {
  proxy.$tab.closePage()
}

// 回显当前登录用户信息
watch(() => props.user, user => {
  if (user) {
    originalPhone.value = user.phonenumber || ""
    form.value = { nickName: user.nickName, phonenumber: user.phonenumber, email: user.email, sex: user.sex || "2", smsCode: "" }
  }
},{ immediate: true })

watch(phoneChanged, changed => {
  if (!changed) {
    form.value.smsCode = ""
    proxy.$refs.userRef?.clearValidate("smsCode")
  }
})

onBeforeUnmount(() => {
  if (smsTimer) {
    window.clearInterval(smsTimer)
  }
})
</script>

<style lang="scss" scoped>
.user-info-card {
  padding: 10px 0 0;
}

.profile-form {
  max-width: 920px;

  :deep(.el-form-item__label) {
    color: var(--text-secondary, #6B5B7F);
    font-weight: 700;
    line-height: 1.2;
  }

  :deep(.el-input__wrapper) {
    min-height: 44px;
    border-radius: 14px;
    background: #F8FAFC;
    box-shadow: 0 0 0 1px rgba(139, 92, 246, 0.12) inset;
  }

  :deep(.el-input__wrapper.is-focus) {
    background: #fff;
    box-shadow: 0 0 0 1px var(--brand-primary, #8B5CF6) inset, 0 0 0 3px rgba(139, 92, 246, 0.12);
  }
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.phone-control {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 132px;
  gap: 12px;
  width: 100%;
}

.code-button {
  height: 44px;
  border-radius: 14px;
  font-weight: 700;
}

.field-hint {
  margin: 8px 0 0;
  color: var(--text-placeholder, #A593B5);
  font-size: 13px;
  line-height: 1.5;

  &.warning {
    color: #B7791F;
  }
}

.sex-group {
  :deep(.el-radio-button__inner) {
    min-width: 76px;
    font-weight: 700;
  }
}

.form-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;

  .el-button {
    min-width: 118px;
    border-radius: 14px;
    font-weight: 800;
  }
}

@media (max-width: 768px) {
  .form-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .phone-control {
    grid-template-columns: 1fr;
  }

  .code-button {
    width: 100%;
  }
}
</style>
