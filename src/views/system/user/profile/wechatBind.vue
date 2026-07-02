<template>
  <div class="wechat-bind-container">
    <div class="bind-hero">
      <div>
        <p class="eyebrow">微信绑定</p>
        <h4 class="section-title">统一管理微信授权</h4>
        <p class="section-desc">同一个微信账号绑定到当前系统账号。Web 端走网站应用授权，App 端走移动应用授权。</p>
      </div>
      <el-button v-if="!bindInfo.bound" type="primary" :loading="binding" @click="handleBind">
        {{ binding ? '正在绑定' : '立即绑定' }}
      </el-button>
      <el-button v-if="bindInfo.bound" type="danger" plain :loading="unbinding" @click="handleUnbind">
        解除绑定
      </el-button>
    </div>

    <el-skeleton v-if="loading" :rows="2" animated />

    <div v-else class="bind-list">
      <div class="bind-status">
        <div class="status-icon" :class="{ success: bindInfo.bound }">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
            <rect x="3" y="4" width="18" height="14" rx="2" />
            <path d="M8 21h8M12 18v3" />
          </svg>
        </div>
        <div class="status-info">
          <p class="status-text">微信绑定状态</p>
          <p class="status-detail">{{ bindInfo.bound ? '已绑定，可用于微信登录' : '未绑定，绑定后即可用微信登录' }}</p>
          <p v-if="bindInfo.nickname" class="status-detail">微信昵称: {{ bindInfo.nickname }}</p>
          <p v-if="bindInfo.bindTime" class="status-detail">绑定时间: {{ parseTime(bindInfo.bindTime) }}</p>
        </div>
      </div>

      <div class="bind-status muted">
        <div class="status-icon">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
            <path d="M7 7h10M7 12h10M7 17h6" />
          </svg>
        </div>
        <div class="status-info">
          <p class="status-text">授权方式</p>
          <p class="status-detail">Web 端：网站应用；App 端：移动应用。绑定结果合并为同一套微信登录能力。</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, getCurrentInstance } from 'vue'
import { useRouter } from 'vue-router'
import { getWechatBindStatus, getWechatWebLoginUrl, unbindWechat } from '@/api/wechat'
import { parseTime } from '@/utils/ruoyi'

const { proxy } = getCurrentInstance()
const router = useRouter()

const loading = ref(false)
const binding = ref(false)
const unbinding = ref(false)
const bindInfo = reactive({
  bound: false,
  nickname: '',
  bindTime: ''
})

async function getBindStatus() {
  loading.value = true
  try {
    const res = await getWechatBindStatus()
    Object.assign(bindInfo, {
      bound: !!res.data.bindStatus && res.data.bindStatus !== '0',
      nickname: res.data.nickname || '',
      bindTime: res.data.bindTime || ''
    })
  } catch (e) {
    proxy.$modal.msgError('获取微信绑定状态失败')
  } finally {
    loading.value = false
  }
}

async function handleBind() {
  binding.value = true
  try {
    const res = await getWechatWebLoginUrl({
      mode: 'bind',
      redirect: router.currentRoute.value.fullPath || '/user/profile/wechat'
    })
    window.location.href = res.data
  } catch (e) {
    proxy.$modal.msgError(e?.msg || '微信绑定暂不可用')
  } finally {
    binding.value = false
  }
}

function handleUnbind() {
  proxy.$modal.confirm('确定要解除微信绑定吗？').then(() => {
    unbinding.value = true
    unbindWechat().then(() => {
      proxy.$modal.msgSuccess('解绑成功')
      getBindStatus()
    }).finally(() => {
      unbinding.value = false
    })
  }).catch(() => {})
}

onMounted(getBindStatus)
</script>

<style lang="scss" scoped>
.wechat-bind-container {
  padding: 20px 0;
}

.bind-hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
  padding: 18px;
  border: 1px solid rgba(139, 92, 246, 0.12);
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(255,255,255,0.95), rgba(243,232,255,0.6));
}

.eyebrow {
  margin: 0 0 6px;
  font-size: 12px;
  font-weight: 800;
  color: var(--brand-primary, #8B5CF6);
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #303133;
}

.section-desc {
  margin: 8px 0 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
}

.bind-list {
  display: grid;
  gap: 14px;
}

.bind-status {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;

  &.muted {
    background: #fafbfc;
  }
}

.status-icon {
  flex: 0 0 48px;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  background: #f3f4f6;

  &.success {
    color: #19be6b;
    background: #e9f8f0;
  }
}

.status-info {
  flex: 1;
  min-width: 0;
}

.status-text {
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.status-detail {
  margin: 2px 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

@media (max-width: 640px) {
  .bind-hero,
  .bind-status {
    align-items: flex-start;
    flex-wrap: wrap;
  }
}
</style>
