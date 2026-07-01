<template>
  <div class="excel-import">
    <el-upload
      :action="uploadUrl"
      :before-upload="handleBeforeUpload"
      :on-success="handleSuccess"
      :on-error="handleError"
      :show-file-list="false"
      :auto-upload="autoUpload"
      accept=".xlsx,.xls"
      :disabled="disabled"
    >
      <el-button type="primary" :disabled="disabled">
        <el-icon><Upload /></el-icon>
        {{ buttonText }}
      </el-button>
    </el-upload>
    <el-button v-if="templateUrl" type="success" plain @click="downloadTemplate">
      <el-icon><Download /></el-icon>
      下载模板
    </el-button>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { getXlsx } from '@/utils/lazy-loaders'

const props = defineProps({
  uploadUrl: {
    type: String,
    default: '#'
  },
  templateUrl: String,
  buttonText: {
    type: String,
    default: '导入Excel'
  },
  autoUpload: {
    type: Boolean,
    default: false
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['success', 'error'])

const handleBeforeUpload = (file) => {
  const isExcel = /\.(xlsx|xls)$/.test(file.name)
  if (!isExcel) {
    ElMessage.error('只能上传Excel文件')
    return false
  }

  if (!props.autoUpload) {
    parseExcel(file)
    return false
  }
  return true
}

const parseExcel = async (file) => {
  const XLSX = await getXlsx()
  const reader = new FileReader()
  reader.onload = (e) => {
    try {
      const data = new Uint8Array(e.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const firstSheet = workbook.Sheets[workbook.SheetNames[0]]
      const jsonData = XLSX.utils.sheet_to_json(firstSheet)
      emit('success', jsonData)
      ElMessage.success('导入成功')
    } catch (error) {
      emit('error', error)
      ElMessage.error('解析失败')
    }
  }
  reader.readAsArrayBuffer(file)
}

const handleSuccess = (response) => {
  emit('success', response)
  ElMessage.success('上传成功')
}

const handleError = (error) => {
  emit('error', error)
  ElMessage.error('上传失败')
}

const downloadTemplate = () => {
  window.open(props.templateUrl, '_blank')
}
</script>

<style scoped>
.excel-import {
  display: flex;
  gap: 10px;
}
</style>
