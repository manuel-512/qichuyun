<template>
  <el-dialog
    :model-value="visible"
    title="微信登录"
    width="360px"
    :close-on-click-modal="false"
    @close="closeModal"
  >
    <div class="wechat-login-panel">
      <div class="wechat-icon">
        <svg viewBox="0 0 24 24" width="34" height="34" fill="currentColor" aria-hidden="true">
          <path d="M8.7 10.5a1.2 1.2 0 1 1 0-2.4 1.2 1.2 0 0 1 0 2.4Zm5.6 0a1.2 1.2 0 1 1 0-2.4 1.2 1.2 0 0 1 0 2.4ZM12 4C7.6 4 4 7.1 4 11c0 2.1 1.1 4.1 2.9 5.4L6 18.5l2.4-1.2c1.1.4 2.3.6 3.6.6 4.4 0 8-3.1 8-7S16.4 4 12 4Z" />
        </svg>
      </div>
      <p>将跳转到微信开放平台完成扫码授权。</p>
      <el-button type="primary" :loading="loading" @click="startWechatLogin">继续微信登录</el-button>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getWechatWebLoginUrl } from '@/api/wechat'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible'])
const route = useRoute()
const loading = ref(false)

function closeModal() {
  emit('update:visible', false)
}

async function startWechatLogin() {
  loading.value = true
  try {
    const res = await getWechatWebLoginUrl({
      mode: 'login',
      redirect: route.query?.redirect || '/'
    })
    window.location.href = res.data
  } catch (e) {
    ElMessage.error(e?.msg || '微信登录暂不可用')
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.wechat-login-panel {
  display: grid;
  gap: 18px;
  justify-items: center;
  text-align: center;
  padding: 10px 0 4px;

  p {
    margin: 0;
    color: #606266;
    line-height: 1.6;
  }
}

.wechat-icon {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #19be6b;
  background: #e9f8f0;
}
</style>
