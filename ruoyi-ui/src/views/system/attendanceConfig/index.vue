<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>考勤规则配置</span>
      </template>

      <el-form ref="configFormRef" :model="configForm" label-width="150px">
        <el-divider content-position="left">上下班时间</el-divider>
        <el-form-item label="夏季上班时间">
          <el-time-picker v-model="configForm.summer_work_start_time" format="HH:mm" value-format="HH:mm" placeholder="5月1日-9月30日" />
          <span style="margin-left: 10px; color: #64748B; font-size: 12px;">5月1日-9月30日</span>
        </el-form-item>
        <el-form-item label="冬季上班时间">
          <el-time-picker v-model="configForm.winter_work_start_time" format="HH:mm" value-format="HH:mm" placeholder="10月1日-次年4月30日" />
          <span style="margin-left: 10px; color: #64748B; font-size: 12px;">10月1日-次年4月30日</span>
        </el-form-item>
        <el-form-item label="下班时间">
          <el-time-picker v-model="configForm.work_end_time" format="HH:mm" value-format="HH:mm" placeholder="选择下班时间" />
        </el-form-item>

        <el-divider content-position="left">迟到早退规则</el-divider>
        <el-form-item label="迟到宽限时间(分钟)">
          <el-input-number v-model.number="configForm.late_grace_minutes" :min="0" :max="60" />
        </el-form-item>
        <el-form-item label="早退宽限时间(分钟)">
          <el-input-number v-model.number="configForm.early_grace_minutes" :min="0" :max="60" />
        </el-form-item>

        <el-divider content-position="left">年假管理</el-divider>
        <el-form-item label="年假额度(天)">
          <el-input-number v-model.number="configForm.annual_leave_days" :min="0" :max="30" />
          <span style="margin-left: 10px; color: #64748B; font-size: 12px;">修改后需点击"同步年假额度"按钮更新所有员工</span>
        </el-form-item>
        <el-form-item label="年假管理">
          <el-button type="warning" @click="handleSyncQuota">同步年假额度</el-button>
          <span style="margin-left: 10px; color: #64748B; font-size: 12px;">将配置的年假天数同步到所有员工</span>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSave">保存配置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup name="AttendanceConfig">
import { ref, onMounted, getCurrentInstance } from 'vue'
import { listConfig, updateConfigByKey } from '@/api/system/attendanceConfig'
import request from '@/utils/request'

const { proxy } = getCurrentInstance()

const configFormRef = ref()
const configForm = ref({
  summer_work_start_time: '',
  winter_work_start_time: '',
  work_end_time: '',
  late_grace_minutes: 0,
  early_grace_minutes: 0,
  annual_leave_days: 5
})

const configMap = ref({})

function loadConfig() {
  listConfig({}).then(response => {
    const configs = response.rows
    if (!configs || configs.length === 0) {
      console.warn('没有获取到配置数据')
      return
    }

    configs.forEach(item => {
      configMap.value[item.configKey] = item
      const key = item.configKey
      const value = item.configValue

      // 直接赋值，不检查属性是否存在
      if (item.configType === 'number') {
        configForm.value[key] = Number(value)
      } else {
        configForm.value[key] = value
      }
    })

    console.log('配置加载完成:', configForm.value)
    console.log('夏季上班时间:', configForm.value.summer_work_start_time)
    console.log('冬季上班时间:', configForm.value.winter_work_start_time)
  }).catch(error => {
    console.error('加载配置失败:', error)
  })
}

function handleSave() {
  const promises = []
  Object.keys(configForm.value).forEach(key => {
    promises.push(updateConfigByKey(key, String(configForm.value[key])))
  })
  Promise.all(promises).then(() => {
    proxy.$modal.msgSuccess("保存成功")
    loadConfig()
  })
}

function handleSyncQuota() {
  proxy.$modal.confirm('确认将当前配置的年假天数同步到所有员工？').then(() => {
    const year = new Date().getFullYear()
    // 先初始化,再更新
    request({
      url: `/system/annualLeave/batchInit/${year}`,
      method: 'post'
    }).then(initRes => {
      if (initRes.code === 200) {
        // 初始化成功后,再更新
        request({
          url: `/system/annualLeave/batchUpdate/${year}`,
          method: 'post'
        }).then(updateRes => {
          if (updateRes.code === 200) {
            proxy.$modal.msgSuccess('同步成功：' + initRes.msg + '，' + updateRes.msg)
          } else {
            proxy.$modal.msgError(updateRes.msg || '更新失败')
          }
        })
      } else {
        proxy.$modal.msgError(initRes.msg || '初始化失败')
      }
    }).catch(err => {
      proxy.$modal.msgError('同步失败：' + (err.msg || '网络异常'))
    })
  }).catch(() => {})
}

onMounted(() => {
  loadConfig()
})
</script>
