<template>
  <div class="app-container">
    <el-card shadow="never">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span>公海池规则配置</span>
          <el-button type="primary" @click="handleSave" :loading="saving" v-hasPermi="['system:poolConfig:edit']">保存配置</el-button>
        </div>
      </template>

      <el-form ref="configFormRef" :model="configForm" label-width="160px" v-loading="loading">
        <el-form-item label="自动入池开关">
          <el-switch
            v-model="configForm.auto_pool_enabled"
            active-value="1"
            inactive-value="0"
            active-text="开启"
            inactive-text="关闭"
          />
          <div class="config-tip">开启后，系统将每日凌晨2点自动检测超期未跟进的客户并放入公海池</div>
        </el-form-item>

        <el-form-item label="未跟进天数阈值">
          <el-input-number v-model="configForm.pool_days_threshold" :min="1" :max="365" />
          <span class="config-unit">天</span>
          <div class="config-tip">客户超过该天数未跟进，将自动进入公海池</div>
        </el-form-item>

        <el-form-item label="提醒提前天数">
          <el-input-number v-model="configForm.reminder_days_before" :min="1" :max="30" />
          <span class="config-unit">天</span>
          <div class="config-tip">进入公海池前N天，系统会记录提醒日志</div>
        </el-form-item>

        <el-form-item label="每月认领上限">
          <el-input-number v-model="configForm.monthly_claim_limit" :min="1" :max="100" />
          <span class="config-unit">个/人/月</span>
          <div class="config-tip">每位销售人员每月最多可认领的客户数量</div>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 规则说明 -->
    <el-card shadow="never" style="margin-top: 16px;">
      <template #header><span>规则说明</span></template>
      <div class="rule-list">
        <p>1. 公海池列表与认领范围与客户数据权限一致</p>
        <p>2. 认领后的客户将分配给认领人负责跟进</p>
        <p>3. 销售人员也可以主动将自己的客户释放到公海池</p>
        <p>4. 管理员可以强制将公海池客户分配给指定人员</p>
        <p>5. 成交客户不会被自动放入公海池</p>
      </div>
    </el-card>
  </div>
</template>

<script setup name="PoolConfig">
import { listPoolConfig, updatePoolConfig } from '@/api/customer/poolConfig'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const saving = ref(false)

const configForm = reactive({
  auto_pool_enabled: '1',
  pool_days_threshold: 30,
  reminder_days_before: 3,
  monthly_claim_limit: 10
})

// 原始配置列表（用于构造更新请求）
const configList = ref([])

/** 加载配置 */
function loadConfig() {
  loading.value = true
  listPoolConfig().then(response => {
    configList.value = response.data || []
    configList.value.forEach(item => {
      if (item.configKey === 'pool_days_threshold' || item.configKey === 'reminder_days_before' || item.configKey === 'monthly_claim_limit') {
        configForm[item.configKey] = parseInt(item.configValue) || 0
      } else {
        configForm[item.configKey] = item.configValue
      }
    })
    loading.value = false
  })
}

/** 保存配置 */
function handleSave() {
  saving.value = true
  const updateList = Object.keys(configForm).map(key => ({
    configKey: key,
    configValue: String(configForm[key])
  }))
  updatePoolConfig(updateList).then(() => {
    ElMessage.success('配置保存成功')
    saving.value = false
    loadConfig()
  }).catch(() => {
    saving.value = false
  })
}

onMounted(() => {
  loadConfig()
})
</script>

<style scoped>
.config-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  line-height: 1.6;
}
.config-unit {
  margin-left: 8px;
  color: #606266;
}
.rule-list p {
  margin: 8px 0;
  font-size: 14px;
  color: #606266;
  line-height: 1.8;
}
</style>
